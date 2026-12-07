# `POST /patient/followup-list` — FHIR Query Reference

Explains how the follow-up list API resolves patients into the four follow-up
buckets — **SCREENED**, **OVERDUE**, **MISSED_VISIT**, **LTF** (lost to
follow-up) — and exactly which FHIR resources/search parameters are used to
do it. `REFERRED` is a sibling type that shares the SCREENED code path and is
included for completeness.

The membership decision for all four types is made **entirely from FHIR
resources** (`RelatedPerson`, `ServiceRequest`, `Appointment`, `Encounter`,
`Patient`, `Observation`, `Organization`). No SQL/JPA query in `spice-service`
or `fhir-mapper` decides who belongs in a bucket — the internal Postgres DB
(`CallRegister`/`CallRegisterDetail`) is only used afterwards, in
`spice-service`, to attach call/retry status to a list that FHIR already
produced.

## Call chain

```
spice_web / reporting_web
   │  POST /spice-service/patient/followup-list  { followUpType, unionId[], siteId, ... }
   ▼
spice-service : PatientController.getFollowUpListByUnionIds()
   ▼
spice-service : PatientServiceImpl.getFollowUpListByUnionIds()
   │   - applyFollowUpGeographicScope(): resolves unionId (SCREENED/REFERRED)
   │     or siteId → FHIR Organization ids (OVERDUE/MISSED_VISIT/LTF)
   │     via admin-service (AdminServiceApiInterface)
   ▼  Feign: FhirServiceApiInterface.getFollowUpListByUnionIds()
      (@FeignClient name="fhir-service", url=${app.fhir-service} → fhir-mapper)
   ▼
fhir-mapper : PatientController.getFollowUpListByUnionIds()
   ▼
fhir-mapper : PatientServiceImpl.getFollowUpListByUnionIds()
   │   - builds & issues FHIR search queries (RestApiUtil → RestTemplate GET)
   ▼  HTTP GET  ${app.fhir-server-url} (HAPI_SERVER_URL)
      fhir-server (generic HAPI FHIR JPA server, no custom resource providers
      for this flow — search params are served by HAPI's stock search engine)
   ▲
   (FHIR Bundle) back up through fhir-mapper → spice-service
   │
spice-service : back in PatientServiceImpl
   │   - enrichFollowUpListWithCallRegister() / applyCallRegisterFilters()
   │     — JPA lookups against CallRegister / CallRegisterDetail, joined on
   │     encounterId/memberId, purely to attach callStatus/retryAttempts/
   │     lastCallDate and apply callStatus/remainingAttempts filters.
   ▼
Response: SuccessResponse<FollowUpListDTO>
```

Key files:
- `spice-service/spice-service/.../patient/controller/PatientController.java` (`/patient/followup-list`)
- `spice-service/spice-service/.../patient/service/impl/PatientServiceImpl.java` (`getFollowUpListByUnionIds`, `applyFollowUpGeographicScope`, `applyReferredDateSince`, call-register enrichment)
- `spice-service/spice-service/.../apiinterface/FhirServiceApiInterface.java` (Feign client → fhir-mapper)
- `fhir-mapper/.../patient/controller/PatientController.java` (`/followup-list`)
- `fhir-mapper/.../patient/service/impl/PatientServiceImpl.java` (all FHIR query building — `getFollowUpListByUnionIds` and helpers)
- `fhir-mapper/.../common/enums/FollowUpType.java` (bucket enum + thresholds)
- `fhir-mapper/.../common/Constants.java` (search-param templates, day thresholds)
- `fhir-mapper/.../common/util/RestApiUtil.java` (actual HTTP GET to the FHIR server, pagination via `Bundle.link("next")`)

## Request shape

`PatientRequestDTO` carries, among others:
- `followUpType` — `SCREENED` | `REFERRED` | `OVERDUE` | `MISSED_VISIT` | `LTF`
- `unionId` (list) — required for SCREENED/REFERRED
- `siteId` — required for OVERDUE/MISSED_VISIT/LTF ("tele-support" types); resolved from `patientFilter.upazilaIds` via admin-service into FHIR **Organization** ids before the FHIR call
- `skip` / `limit` — pagination
- `dateRange` / `customDate` — optional window filter on `nextMedicalReviewDate` (tele-support only)
- `callStatus`, `remainingAttempts` — post-FHIR filters applied against local `CallRegister` data
- `patientFilter.cvdRisk|diagnosisType|riskStatus|patientType`, `searchText`, `villageId` — additional in-memory filters applied after FHIR enrichment

## Bucket definitions (`FollowUpType` enum)

```java
public boolean isTeleSupport()          { return this == OVERDUE || this == MISSED_VISIT || this == LTF; }
public boolean isServiceRequestBased()  { return this == SCREENED || this == REFERRED; }

public boolean matchesTeleSupportEligibility(long overdueDays) {
    return switch (this) {
        case OVERDUE      -> overdueDays >= 1  && overdueDays <= 89;
        case MISSED_VISIT -> overdueDays >= 90 && overdueDays <= 365;
        case LTF          -> overdueDays > 365;
        default -> false;
    };
}
```

`overdueDays` = complete calendar days between **today** and the member's
`lastReviewDate` (the `period.start` of their latest `ncdmedicalreview`
Encounter). Thresholds live in `fhirmapper/common/Constants.java`:

| Constant | Value |
|---|---|
| `TELE_SUPPORT_OVERDUE_MIN_DAYS` / `MAX_DAYS` | 1 / 89 |
| `TELE_SUPPORT_MISSED_VISIT_MIN_DAYS` / `MAX_DAYS` | 90 / 365 |
| `SCREENED_FOLLOWUP_GRACE_PERIOD_DAYS` | 5 |
| `FOLLOW_UP_BACKFILL_PAGE_SIZE` / `MAX_PAGES` / `MAX_DURATION_MS` | 200 / 500 / 60 000 |

## Step 1 — base population: `RelatedPerson` search (all types)

Built in `buildFollowUpRelatedPersonUrl`, fetched via
`fetchFollowUpRelatedPersons` → `restApiUtil.getBatchRequest`.

**Default path** (`app.followup.optimized-query-enabled=false`, or when
`searchText` is present): RelatedPerson remains the primary search resource
as documented below.

**Optimized path** (`app.followup.optimized-query-enabled=true`, browse only —
`searchText` still uses RelatedPerson-first): see
[Optimized primary search](#optimized-primary-search-feature-flagged) below.

Base template (`Constants.RELATED_PERSON_LIST_PARAMS`):
```
RelatedPerson?_count=%s&_getpagesoffset=%s&active=true&_sort=-_lastUpdated
```

Scope filter, appended by type:
- **SCREENED / REFERRED** — `&identifier=<UNION_SYSTEM_URL>|<unionId>,...` (one search value per requested union)
- **OVERDUE / MISSED_VISIT / LTF** — `&identifier=<ORGANIZATION_ID_SYSTEM_URL>|<siteId>,...` (comma-joined FHIR **Organization** ids resolved from the requested health facilities)

Registration filter, appended by type (`appendFollowUpTypeFilters`):
- **SCREENED / REFERRED** — `&identifier:not=<PATIENT_REGISTERED_SYSTEM_URL>|true` — excludes members already fully registered as a Patient (only unenrolled/newly-screened members are candidates)
- **OVERDUE / MISSED_VISIT / LTF** — `&identifier=<PATIENT_REGISTERED_SYSTEM_URL>|true` — only fully registered/enrolled members are candidates

Optional: `appendFollowUpVillageFilter` adds `&identifier=<VILLAGE_SYSTEM_URL>|<villageId>` when a village filter is present.

Example (tele-support):
```
GET {HAPI_SERVER_URL}RelatedPerson?_count=200&_getpagesoffset=0&active=true&_sort=-_lastUpdated
    &identifier=<BASE_URL>organization-id|<orgFhirId1>,<BASE_URL>organization-id|<orgFhirId2>
    &identifier=<BASE_URL>patient-registered|true
```

Pagination follows the returned `Bundle.link("next")` cursor rather than
recomputing `_getpagesoffset`, so results don't drift under concurrent writes
(bounded by the backfill page/duration caps above).

Fields extracted per `RelatedPerson` (`mapRelatedPersonToFollowUpList`):
`name.text`, `gender`, `birthDate` (→ age), `telecom` (→ phone), `address.city`
(→ sub-village), and identifiers `patient-id`, `union-id`, `village-id`,
`identity-type`, `national-id`, `village-name`.

## Step 2 — type-specific enrichment + eligibility

### SCREENED / REFERRED — `ServiceRequest`

`enrichFollowUpListWithServiceRequests` batches member ids (chunks of `app.follow-up.enrichment-chunk-size`, default 50) and
issues:
```
ServiceRequest?_count=9999&_sort=-_id&performer=RelatedPerson/<id1>,RelatedPerson/<id2>,...
```
For each member, picks the best matching `ServiceRequest` (status/identifier
match for the requested type, else most recent `authoredOn`) and extracts:

| FHIR field | Mapped to |
|---|---|
| `authoredOn` | `screeningDateTime` / `createdAt` |
| `occurrenceDateTimeType` | `nextMedicalReviewDate` / `assessmentDate` |
| `patientInstruction` | `referredReasons` (split on `/`) |
| `status == active` | `referAssessment = true` |
| identifier `referral-facility-type` (or linked Organization ref) | `referredSite` |
| linked Encounter id | `encounterId` / `screeningLogId` |

`isServiceRequestMatchingFollowUpType`:
- **SCREENED** — identifier `patient-status` = `SCREENED` or `REFERRED`
- **REFERRED** — identifier `category` = `NCD` and `status == active`

**Eligibility:**
- SCREENED — `screeningDateTime` present AND `daysSincePast(screeningDateTime) > 5`
- REFERRED — `serviceRequestId` + `screeningDateTime` present AND `referAssessment == true`

### OVERDUE / MISSED_VISIT / LTF — `Appointment` + `Encounter`

**`Appointment`** (`fetchAppointmentDatesByMemberId`):
```
Appointment?actor=RelatedPerson/<id1>,RelatedPerson/<id2>,...&_sort=-_lastUpdated&_count=9999
```
Reads identifier `appointment-type` and `start`; keeps the latest appointment
where `appointment-type == medicalreview` → `followUp.nextMedicalReviewDate`.

**`Encounter`** (`fetchLatestEncountersByMemberId`):
```
Encounter?participant=RelatedPerson/<id1>,...&identifier=<ENCOUNTER_TYPE_SYSTEM_URL>|ncdmedicalreview&_sort=-date&_count=<max(memberIds*5,25)>
```
Picks the Encounter with the latest `period.start` per member. Extracts:

| FHIR field | Mapped to |
|---|---|
| `period.start` | `lastReviewDate` — the date the bucket math runs against |
| NCD `patient-status` extension | `patientType` (controlled/uncontrolled) |
| NCD `has-symptoms` extension | `hasSymptoms` |

**Eligibility** (`isEligibleForTeleSupportFollowUp`):
```java
if (nextMedicalReviewDate == null || lastReviewDate == null) return false;
if (daysSincePast(nextMedicalReviewDate) < 1) return false;   // hasn't missed the scheduled visit yet
return followUpType.matchesTeleSupportEligibility(daysSincePast(lastReviewDate));
```
`nextMedicalReviewDate` (from the Appointment) only **gates** entry — the
member must have already missed a scheduled `medicalreview` appointment. The
**bucket itself** (OVERDUE vs MISSED_VISIT vs LTF) is selected purely by how
many days have passed since `lastReviewDate` (from the Encounter).

## Step 3 — cross-cutting enrichment (all types)

Every enrichment step (Steps 1–3) splits its ids into chunks of
`app.follow-up.enrichment-chunk-size` (default 50) and fetches the chunks in parallel via
`fetchChunksInParallel` on a fixed pool of `app.follow-up.enrichment-parallelism` threads
(default 6, shared by the pod; 1 = serial). Workers only do the FHIR GET and parse. Results are
applied to the DTOs on the request thread in chunk order, and the steps still run one after
another in the same sequence. `UserContextAsync` carries the user (district partition) and the
internal assertion to the workers. Any chunk failure fails the request with its original exception.
`fhirCallCount` stays exact. `fhirExecutionMs` becomes the sum of per-call times, so it can exceed
wall time when calls overlap.

- **`Patient`** — `enrichFollowUpListWithPatients`:
  ```
  Patient?_count=9999&identifier=<PATIENT_ID_SYSTEM_URL>|<patientId1>,<PATIENT_ID_SYSTEM_URL>|<patientId2>,...
  ```
  Extracts the `enrollment` extension → `enrollmentAt`, plus (via
  `patientConverter.convertToPatientDetails`) `cvdRiskLevel`, `cvdRiskScore`,
  `isReferred`, confirmed diagnoses, identity type/value.

- **`Observation`** (BP/glucose) — `enrichFollowUpListWithCvdRiskFromEncounters`:
  resolves the latest "vitals" Encounter per member (assessment-family types +
  `ncdmedicalreview`), then
  ```
  Observation?encounter=Encounter/<id1>,Encounter/<id2>,...   (batched)
  ```
  Extracts systolic/diastolic BP and glucose readings to compute
  `riskStatus` (high/low/normal) and `crisisLastReading` (BP ≥160/110 or
  RBS/FBS ≥15) — a computed risk value distinct from the stored
  `Patient.riskLevel`.

- **Red-risk / patient-type detail** (tele-support only, skipped for OVERDUE,
  only run when requested via filters) — `enrichFollowUpListWithRedRiskDetails`:
  ```
  Encounter?participant=RelatedPerson/<id1>,...&identifier=<ENCOUNTER_TYPE_SYSTEM_URL>|ncdmedicalreview&_sort=-date&_count=<max(memberIds*20,50)>
  ```
  Walks full Encounter history to compute `ncdMedicalReviewCount`,
  `firstMedicalReviewDate`, latest `hasSymptoms`/`patientType`.

- **`Organization`** — `enrichReferralSiteNames`:
  ```
  Organization?_id=<id1>,<id2>,...&_count=9999
  ```
  Resolves `referredSite` (an Organization id) into a display name.

- `enrichFollowUpListWithLatestAssessmentCvd` and
  `enrichFollowUpListWithConfirmDiagnosis` (tele-support fallback, filter-gated)
  hit `Observation`/related resources for CVD score/diagnosis backfill using
  the same batched-GET pattern.

## Step 4 — final in-memory filters (no further FHIR calls)

- `applyFollowUpTypeEligibilityFilter` — the membership decision described above
- `applyTeleSupportDateRangeFilter` — optional `daily`/`weekly`/`monthly`/`customDate` window on `nextMedicalReviewDate` (`daily` maps to *yesterday*, since same-day can never satisfy the ≥1-day-overdue gate)
- `applyNurseFollowUpFilters` — `referredSite`, `cvdRisk`, `diagnosisType`, `patientType`, `riskStatus`, and a compound "Red Risk" rule:
  - OVERDUE: `crisisLastReading == true` only
  - MISSED_VISIT / LTF: (`patientType == UNCONTROLLED` AND ≥3 months since first/last medical review AND ≥1 follow-up visit AND (`cvdRiskScore > 10%` OR `hasSymptoms`)) OR `crisisLastReading == true`

## Step 5 — back in spice-service (post-FHIR, DB-only)

Once the FHIR bundle is mapped and returned to `spice-service`:
- `enrichFollowUpListWithCallRegister` — JPA lookup against `CallRegister`/`CallRegisterDetail`, joined by `encounterId`/`memberId`, attaches `callRegisterId`, `callInitiated`, `callCompleted`, `retryAttempts`, `callStatus`, `lastCallDate`
- `applyCallRegisterFilters` — applies `callStatus`, `remainingAttempts`, `daysSinceLastCall` filters
- `applyReferredDateSince` — sets `referredDateSince`:
  - SCREENED: `screeningDateTime + app.followup-referral-in-days` (default 2 days)
  - OVERDUE / MISSED_VISIT / LTF: `nextMedicalReviewDate` as-is

Relevant `@Value` config (`spice-service` `PatientServiceImpl`):
`app.followup-call-attempts` (default 5), `app.followup.retry-attempts.overdue`
/`.missed-visit`/`.lost-to`/`.screening` (default 3 each),
`app.followup-referral-in-days` (default 2).

## fhir-server side

`fhir-server` is a stock HAPI FHIR JPA server (`ca.uhn.fhir.jpa.starter.*`) —
there are no custom resource providers for `RelatedPerson`, `ServiceRequest`,
`Appointment`, `Encounter`, `Patient`, `Observation`, or `Organization` in
this flow. Every search above (`identifier=`, `participant=`, `performer=`,
`actor=`, `_sort`, `_count`, `_getpagesoffset`) is served by HAPI's generic
JPA search engine. The only project-specific pieces relevant here are custom
**SearchParameter** definitions installed via Flyway migration (e.g.
`src/main/resources/db/migration/V2024_05__Insert_SearchParameter_Extension.sql`),
which register the `identifier`-based search params (`patient-registered`,
`organization-id`, `union-id`, `village-id`, `patient-id`, etc.) used above.

Calls from `fhir-mapper` go through `followUpFhirGet` /
`followUpFhirGetAllPages`, which use `RestApiUtil.getBatchRequestForCurrentUser`
/ `getAllPagesForCurrentUser` (UHIS-1885). Under partition mode that prefixes
the caller's district onto `${app.fhir-server-url}` (e.g.
`http://fhirserver:8091/fhir/{districtCode}/Appointment?...`) instead of
HAPI's `_ALL` cross-partition tenant. If the user has no single district, the
read still falls back to `_ALL`. Writes never use this path.

## Summary table

| Type | FHIR resources queried | Key search params | Fields decisive for membership | Bucket rule |
|---|---|---|---|---|
| **SCREENED** | `RelatedPerson` (union-scoped, unregistered only), `ServiceRequest` (`performer=`) | `RelatedPerson?...&identifier=union-id\|<id>&identifier:not=patient-registered\|true`; `ServiceRequest?performer=RelatedPerson/<ids>` | `ServiceRequest.authoredOn` → `screeningDateTime` | `daysSincePast(screeningDateTime) > 5` |
| **OVERDUE** | `RelatedPerson` (org/site-scoped, registered only), `Appointment` (`actor=`), `Encounter` (`identifier=...\|ncdmedicalreview`) | `RelatedPerson?...&identifier=organization-id\|<siteId>&identifier=patient-registered\|true`; `Appointment?actor=...`; `Encounter?participant=...&identifier=encounter-type\|ncdmedicalreview` | `Appointment(type=medicalreview).start` → `nextMedicalReviewDate`; `Encounter.period.start` → `lastReviewDate` | `nextMedicalReviewDate` ≥1 day past AND `daysSincePast(lastReviewDate)` in **1–89** |
| **MISSED_VISIT** | same as OVERDUE | same as OVERDUE | same as OVERDUE | `daysSincePast(lastReviewDate)` in **90–365** |
| **LTF** | same as OVERDUE | same as OVERDUE | same as OVERDUE | `daysSincePast(lastReviewDate)` **> 365** |

All four types additionally batch-fetch `Patient` (by `patient-id` identifier)
for enrollment/CVD/diagnosis details, and `Observation` (by Encounter refs)
for computed BP/glucose `riskStatus`/`crisisLastReading`.

## Optimized primary search (feature-flagged)

Config in `application.yml` / env:

| Property / env | Default | Purpose |
|---|---|---|
| `app.followup.optimized-query-enabled` / `FOLLOWUP_OPTIMIZED_QUERY_ENABLED` | `false` | When true, browse path uses ServiceRequest-first (SCREENED/REFERRED) or Appointment-first (OVERDUE/MISSED_VISIT/LTF) |
| `app.followup.compare-optimized-query` / `FOLLOWUP_COMPARE_OPTIMIZED_QUERY` | `false` | When true with optimized on, also runs the legacy collector and logs memberId set size / symmetric-diff counts (no PII; doubles FHIR load) |

RelatedPerson is **not** removed: it is filtered via chained search parameters
and returned via `_include`. Java eligibility (5-day grace, tele-support buckets,
nurse filters) is unchanged. Encounter is still required for tele-support
`lastReviewDate` / bucket math.

### SCREENED / REFERRED — ServiceRequest-first

```
GET ServiceRequest?_count={pageSize}&_sort=-_lastUpdated
    &performer:RelatedPerson.active=true
    &_include=ServiceRequest:performer
    &performer:RelatedPerson.identifier={UNION_SYSTEM_URL}|{unionId},…
    &performer:RelatedPerson.identifier:not={PATIENT_REGISTERED_SYSTEM_URL}|true
    [&performer:RelatedPerson.identifier={VILLAGE_SYSTEM_URL}|{villageId}]
```

Built by `buildFollowUpServiceRequestFirstUrl`. **No** FHIR-side
`patient-status` filter (preserves legacy preference / eligibility when a
non-SCREENED/REFERRED ServiceRequest's `authoredOn` is used). Preferred
ServiceRequest per member still selected in Java; performer-id batch re-fetch
is skipped when this path already applied the SR.

### OVERDUE / MISSED_VISIT / LTF — Appointment-first

```
GET Appointment?_count={pageSize}&_sort=-_lastUpdated
    &identifier={APPOINTMENT_TYPE_SYSTEM_URL}|medicalreview
    &actor:RelatedPerson.active=true
    &_include=Appointment:actor
    &actor:RelatedPerson.identifier={ORGANIZATION_ID_SYSTEM_URL}|{siteId},…
    &actor:RelatedPerson.identifier={PATIENT_REGISTERED_SYSTEM_URL}|true
    [&actor:RelatedPerson.identifier={VILLAGE_SYSTEM_URL}|{villageId}]
    &date=lt{now, UTC ISO-8601 instant e.g. 2026-11-25T08:15:00Z}
    [&date=ge{window start - 1 day}&date=le{window end + 1 day}]   (dateRange / customDate only)
```

Built by `buildFollowUpAppointmentFirstUrl`. Actor-id Appointment re-fetch is
skipped; `ncdmedicalreview` Encounter enrichment and Java bucket rules remain.

`date` searches `Appointment.start` (= `nextMedicalReviewDate`). A future appointment can never
pass `isEligibleForTeleSupportFollowUp`, and each member has one medical-review Appointment, so
`lt now` only removes rows Java would drop anyway. The optional `ge`/`le` bounds mirror
`resolveFollowUpDateFilter` with a one-day margin each side. The Java checks are unchanged; FHIR
returns a superset of what they accept. The OVERDUE / MISSED_VISIT / LTF day windows stay in Java
because they bucket on `lastReviewDate` (the NCD-review Encounter), not the Appointment. Bounds
are sent as `...Z` (UTC) rather than `+06:00`: RestTemplate's URI template would leave a raw `+`
(decoded as a space) or double-encode a `%2B`.

### Performance metrics log

Each follow-up request logs (no phone/name/nationalId):

`followUpType`, `primaryResource`, `unionCount`, `siteCount`, `skip`, `limit`,
`pages`, `fhirCallCount`, `fhirExecutionMs`, `candidateCount`, `eligibleCount`,
`pageResultCount`, `totalExecutionMs`.
