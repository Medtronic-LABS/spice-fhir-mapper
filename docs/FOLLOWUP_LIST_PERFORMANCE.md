# Follow-up list performance (`POST /spice-service/patient/followup-list`)

This note covers why the nurse follow-up list was slow for **SCREENED**, **OVERDUE**,
**MISSED_VISIT** and **LTF**, what was changed in fhir-mapper, and what is still left to do.
For the exact FHIR queries, see [PATIENT_FOLLOWUP_LIST_FHIR_QUERIES.md](PATIENT_FOLLOWUP_LIST_FHIR_QUERIES.md).

## How the list works (short version)

1. **Scan.** fhir-mapper pages through the primary FHIR search (200 per page).
   - SCREENED uses ServiceRequest first.
   - OVERDUE, MISSED_VISIT and LTF use Appointment first.
2. **Eligibility.** Each page is checked in Java, which drops the members that don't belong
   in the list.
3. **Count.** The scan walks **every** page so `totalCount` is exact (UHIS-3300). It stops at
   500 pages or 60 seconds, whichever comes first.
4. **Return.** It slices out `skip`/`limit` (usually 15 rows) and fills in the display fields
   (Patient, vitals, CVD risk, diagnosis, referred site).

The database is not the bottleneck. Planner stats on the FHIR tables are fine, and each FHIR
query takes about 20–120 ms. The time goes into **how many** FHIR calls fhir-mapper makes, one
after another, for each request.

## What changed

**Round 1 (all types):**

- Display enrichment now runs only for the returned page, not for every scanned candidate.
  If a detail filter is set (`referredSite`, `cvdRisk`, `diagnosisType`, `riskStatus`,
  `patientType`), it still runs for every candidate, because those filters need the data
  before counting.
- `RestApiUtil.getNextPage` now sends HAPI's next link as a `URI`. Before, RestTemplate
  encoded the link again on every page, so `%` turned into `%25`, then `%2525`, and so on.

**Round 2 (OVERDUE, MISSED_VISIT, LTF):**

| Change | Why it's safe |
|---|---|
| The `ncdmedicalreview` Encounter lookup (it finds `lastReviewDate`) now uses batches of 50 members (was 25) and runs up to 4 batches at once on a shared pool of 16 threads | The results are applied on the request thread in batch order, so they're the same as the serial run. |
| That lookup gets `date=ge<UTC today − 91d>` for OVERDUE and `date=ge<UTC today − 367d>` for MISSED_VISIT (bucket max + 2 days margin); LTF gets no floor | A member whose latest review is older than the floor can't be in that bucket. With no review found, `lastReviewDate` stays null, and the eligibility check already rejects null. |
| That lookup is now paged (`getAllPagesForCurrentUser`) | It's still one call when the results fit in `_count`. Before, a single page sorted by `-date` across the whole batch could cut off members whose latest review was old. |
| The Appointment-first search uses `_include=Appointment:actor:RelatedPerson` (was `Appointment:actor`) | Only the RelatedPerson is read. The untyped include also pulled the Patient, so each page had about 600 entries instead of about 400. |
| The Appointment-first search adds `date=le<UTC today + 1>` | Each member has exactly one medical-review Appointment (checked on training: 12,211 Appointments for 12,211 members), and one that isn't due yet fails the `nextMedicalReviewDate` gate in every bucket. |

New settings (in `application.yml`):

| Env var | Default | Meaning |
|---|---|---|
| `FOLLOWUP_PARALLEL_LOOKUPS` | 4 | Batches one request runs at once. Set it to `1` to run serially (rollback switch). |
| `FOLLOWUP_LOOKUP_POOL_SIZE` | 16 | Threads shared by all requests on one fhir-mapper pod. This caps the extra load on fhir-server. |

Why a dedicated pool: fhir-mapper pods have 2 CPUs. With that, `CompletableFuture`'s default
async executor starts a **new thread per task**, which has no cap. With prod at about 5×
training, that could mean up to 80 parallel FHIR queries from one request. The bounded pool
keeps it at 4 per request and 16 per pod (64 at most with 4 HPA pods). fhir-server has 2
replicas with a Hikari pool of 100 each, so that load is fine.

The `metrics` log line still counts these calls. Each batch counts as one call, and the
parallel step adds its wall-clock time.

---

## SCREENED

**Issue.** Training log for unions 1–8, `limit=15`, no filters, on the old build:

```
followUpType=SCREENED primaryResource=SERVICE_REQUEST pages=42
fhirCallCount=890 fhirExecutionMs=59146 totalExecutionMs=60107
Backfill scan hit the safety time cap of 60000ms after 42 pages (found 3841, needed 15)
```

That's about 21 enrichment calls per page (about 1.4 s per page) just to show 15 rows. It
hit the 60 s cap, so `totalCount` was also wrong (too low).

**Fix applied.** Round 1: enrich only the returned page, and fix the next-link re-encoding.
Now each page is about 1 FHIR call (about 0.3 s).

**Expected.** About 10–20 s on training with an exact count. Confirm it with the `metrics`
log line after deploying.

**Prod (about 5× training).** About 5× the pages means it will probably hit the 60 s cap
again, so `totalCount` would come back too low. Round 2 doesn't change SCREENED. See
proposals 1 and 4.

## OVERDUE (last review 1–89 days ago, appointment missed)

**Issue.** Training log for 38 sites, `limit=15`, on the old build:

```
followUpType=OVERDUE primaryResource=APPOINTMENT pages=11
fhirCallCount=253 candidateCount=2149 eligibleCount=334 totalExecutionMs≈31700
```

| Step | Calls | Time |
|---|---|---|
| `ncdmedicalreview` Encounter (batches of 25, serial) | ~84 | ~10 s |
| Appointment `_getpages` (about 584 entries each) | 10 | ~6.5 s |
| PrescribedFacility ServiceRequest | 78 | ~3.4 s |
| Vitals / Observation / Patient | rest | ~4.5 s |

**Fix applied.**

- Round 1 removes the PrescribedFacility and vitals cost for non-page rows, which takes it
  to about 17–18 s.
- Round 2 cuts the Encounter step to about 43 batches with small windowed results, 4 at a
  time, so about 1–1.5 s.
- The typed include cuts the Appointment page payload by about a third.

**Expected on training.** About 6–8 s. Most of what's left is the Appointment page walk.

**Prod (about 5×).**

- About 55 Appointment pages × ~0.45 s ≈ 25 s.
- About 215 Encounter batches ÷ 4 lanes ≈ 5–6 s.
- So roughly **25–30 s**, which is still too slow. The Appointment walk now dominates. See
  proposals 1–4.

## MISSED_VISIT (last review 90–365 days ago, appointment missed)

**Issue.** Same flow and same Appointment walk as OVERDUE. The candidate set is the same,
since every past-due medical-review Appointment in the sites is scanned. Only the Java bucket
check is different.

**Fix applied.** Same as OVERDUE, but the window is wider (367 days). On training, members
have about 2.8 reviews in that window (versus 0.2 for 91 days), so each batch returns more
rows than OVERDUE. It still usually fits in one page.

**Expected.** A bit slower than OVERDUE, about 7–9 s on training. In prod, the Appointment
walk is the same, so about 30 s.

## LTF (last review more than 365 days ago, appointment missed)

**Issue.** Same as OVERDUE.

**Fix applied.**

- Parallel batches, chunk size 50, paged lookup, typed include and the Appointment date
  bound.
- **No date window.** LTF has no upper age limit, so every review has to be read to find the
  latest. On training, that's about 3.9 reviews per member (max 19). That's about 200 per
  batch against `_count=250`, so a few batches page.

**Expected.** About the same as MISSED_VISIT on training. Same prod outlook.

---

## Proposed next fixes (not done yet)

1. **Cache the eligible member list for a short time** (about 1–2 minutes). Key it on user,
   type, sites/unions and filters.
   - Page 2+, pull-to-refresh and the count call after the first load become instant.
   - The first load still pays the full cost.
   - With up to 4 HPA pods, an in-memory cache misses on other pods. Redis avoids that.
2. **Tele-support: drop the `_include` from the scan.**
   - Eligibility only needs the Appointment (`memberId`, `start`) and the Encounter.
   - The chained `actor:RelatedPerson.*` filters already enforce active, registered, site
     and village.
   - Fetch the RelatedPerson only for the returned page (one `RelatedPerson?_id=` call), or
     for all candidates when a detail filter is set.
   - This makes Appointment pages about 3× smaller: prod Appointment walk ≈ 25 s → ~10 s.
3. **Overlap the work.** Start fetching the next Appointment page while the current page's
   Encounter batches run. The time becomes about the larger of the two, not their sum.
4. **Read model table (the real fix at prod scale).**
   - Keep a Postgres table of follow-up candidates: member, site, union, village, type,
     `nextMedicalReviewDate`, `lastReviewDate`.
   - Update it when ServiceRequests, Appointments and NCD reviews are written.
   - Then listing, filtering, sorting and the exact count become one indexed SQL query,
     instead of hundreds of FHIR calls.
   - This is the only option that keeps SCREENED under the 60 s cap in prod and makes the
     detail filters fast. See the `fhir-listing-to-read-model` skill.
5. **Bound the other parallel paths.** Existing `UserContextAsync.supplyAsync(work)` callers
   still use the default executor. On 2-CPU pods that's thread-per-task with no cap. Move
   them to a bounded executor using the new `supplyAsync(work, executor)` overload.

## Known limits and notes

- **Detail filters stay slow.** With `referredSite` / `cvdRisk` / `diagnosisType` /
  `riskStatus` / `patientType` set, every candidate is still enriched before counting.
- **Sort.** `isCVDRisk` is not handled by `isFollowUpSortRequested`, so that sort is ignored.
- **Training runs an old build.** It still logs full RelatedPerson JSON at INFO, which
  UHIS-3144 removed on `uhis-dev`. Compare the numbers only after deploying this change.
- **How to check after deploy.** Look at the `[getFollowUpListByUnionIds] metrics` log line:
  `pages`, `fhirCallCount`, `fhirExecutionMs`, `candidateCount`, `eligibleCount`,
  `totalExecutionMs`. The estimates above come from training data and logs, not from a
  measured run.
