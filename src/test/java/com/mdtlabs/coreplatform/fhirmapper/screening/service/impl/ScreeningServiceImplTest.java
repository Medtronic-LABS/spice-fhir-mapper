package com.mdtlabs.coreplatform.fhirmapper.screening.service.impl;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Group;
import org.hl7.fhir.r4.model.IntegerType;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.ServiceRequest;
import org.hl7.fhir.r4.model.StringType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.ResponseEntity;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaShebikaDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SubVillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserFhirSummaryDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Timezone;
import com.mdtlabs.coreplatform.fhirmapper.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.fhirmapper.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DashboardDetailsRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyInfo;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SkDashboardServiceCountDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;

/**
 * RMNCH cards on {@link ScreeningServiceImpl#getSkDashboardServiceCount}, checked against the
 * rules the in-app dashboard SQL actually applies rather than against the production query text.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ScreeningServiceImplTest {

    private static final String USER_ID = "502713";
    private static final long SK_INTERNAL_ID = 167L;
    private static final ZoneOffset BANGLADESH = ZoneOffset.of(Constants.BD_TIMEZONE_OFFSET);
    private static final Date AUGUST_VISIT = utc("2026-08-15T06:00:00Z");

    @Mock
    private FhirUtils fhirUtils;
    @Mock
    private RestApiUtil restApiUtil;
    @Mock
    private PatientService patientService;
    @Mock
    private AdminServiceApiInterface adminServiceApiInterface;
    @Mock
    private UserServiceApiInterface userServiceApiInterface;

    @InjectMocks
    private ScreeningServiceImpl screeningService;

    private MockedStatic<UserContextHolder> userContextHolder;
    private final List<String> fetchedUrls = new ArrayList<>();

    @BeforeEach
    void setUp() {
        userContextHolder = mockStatic(UserContextHolder.class);
        useTimezone(Constants.BD_TIMEZONE_OFFSET);
        when(fhirUtils.getIdFromReference(anyString())).thenAnswer(invocation -> {
            String reference = invocation.getArgument(0, String.class);
            int slash = reference.lastIndexOf('/');
            return slash < 0 ? reference : reference.substring(slash + 1);
        });
        when(userServiceApiInterface.getUsersByFhirIds(any(), any(), any()))
                .thenReturn(ResponseEntity.ok(List.of(skUser())));
        when(adminServiceApiInterface.getShasthyaShebikasByShasthyaKormiId(any(), any(), anyLong()))
                .thenReturn(List.of(shasthyaShebika(1L, 10L)));
        when(patientService.getPrimaryPregnancyInfoFromPatientVitals(any())).thenReturn(Map.of());
    }

    @AfterEach
    void tearDown() {
        userContextHolder.close();
    }

    @Test
    void rmnchCardsCountQualifyingEncountersAndDropExclusions() {
        Encounter highRisk = encounter("anc-hr", "m-hr", Constants.ANC, USER_ID, AUGUST_VISIT);
        highRisk.addExtension().setUrl(FhirIdentifierConstants.ASSESSMENT_CUSTOM_STATUS_EXTENSION_URL)
                .setValue(new StringType(Constants.HIGH_RISK_PW_TAG + "_EMERGENCY"));
        Encounter plainAnc = encounter("anc-plain", "m-plain", Constants.ANC, USER_ID, AUGUST_VISIT);
        Encounter otherSk = encounter("anc-other", "m-other", Constants.ANC, "999999", AUGUST_VISIT);
        Encounter missingDate = encounter("anc-nodate", "m-nodate", Constants.ANC, USER_ID, null);
        Encounter unassigned = encounter("anc-null-prac", "m-null", Constants.ANC, null, AUGUST_VISIT);

        stub(bundleOf(
                encounter("pw", "m-pw", Constants.PWPROFILE, USER_ID, AUGUST_VISIT),
                highRisk,
                plainAnc,
                otherSk,
                missingDate,
                unassigned,
                encounter("outcome", "m-out", Constants.PREGNANCYOUTCOME, USER_ID, AUGUST_VISIT),
                encounter("pnc", "m-pnc", Constants.PNC_MOTHER, USER_ID, AUGUST_VISIT),
                encounter("neonate", "m-neo", Constants.PNC_NEONATE, USER_ID, AUGUST_VISIT),
                encounter("child", "m-child", Constants.CHILDHOOD_VISIT, USER_ID, AUGUST_VISIT),
                encounter("fp", "m-fp", Constants.FAMILY_PLANNING, USER_ID, AUGUST_VISIT),
                encounter("other", "m-os", Constants.OTHER_SERVICES, USER_ID, AUGUST_VISIT)),
                new Bundle(),
                bundleOf(household(AUGUST_VISIT), household(utc("1970-01-01T00:00:00Z"))));

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(augustRequest());

        Assertions.assertEquals(1L, response.getPregnancyRegistration());
        Assertions.assertEquals(3L, response.getAncServices());
        Assertions.assertEquals(1L, response.getHighriskPregnantWomen());
        Assertions.assertEquals(1L, response.getPregnancyOutcome());
        Assertions.assertEquals(0L, response.getPncWithin72Hours());
        Assertions.assertEquals(1L, response.getPncAfter72Hours());
        Assertions.assertEquals(1L, response.getUnder2childrenCounselled());
        Assertions.assertEquals(1L, response.getFamilyPlanningCounselled());
        Assertions.assertEquals(1L, response.getOtherServices());
        Assertions.assertEquals(1L, response.getHouseHoldsRegistered());
        Assertions.assertEquals(0L, response.getThreeOrMoreAncServices());
        Assertions.assertEquals(0L, response.getPwRegisteredWithIn3AndReceivedAnc());
    }

    @Test
    void emptyBundleLeavesEveryRmnchCountAtZero() {
        stub(new Bundle(), new Bundle(), new Bundle());

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(augustRequest());

        Assertions.assertEquals(0L, response.getPregnancyRegistration());
        Assertions.assertEquals(0L, response.getAncServices());
        Assertions.assertEquals(0L, response.getPwRegisteredWithIn3AndReceivedAnc());
        Assertions.assertEquals(0L, response.getThreeOrMoreAncServices());
        Assertions.assertEquals(0L, response.getPregnancyOutcome());
        Assertions.assertEquals(0L, response.getPncWithin72Hours());
        Assertions.assertEquals(0L, response.getPncAfter72Hours());
        Assertions.assertEquals(0L, response.getHighriskPregnantWomen());
        Assertions.assertEquals(0L, response.getUnder2childrenCounselled());
        Assertions.assertEquals(0L, response.getHouseHoldsRegistered());
        Assertions.assertEquals(0L, response.getFamilyPlanningCounselled());
        Assertions.assertEquals(0L, response.getOtherServices());
    }

    /**
     * Each in-range PNC mother visit is counted once. Delivery day + 3 is within, whatever the time
     * of day; the fourth day after, a missing or cancelled delivery, a delivery after the visit,
     * and another episode's closer delivery do not pull a visit into the within count. Visits
     * outside the range, for another practitioner, or of neonate type stay out of both counts.
     */
    @Test
    void pncVisitsSplitAtThreeCalendarDaysFromDelivery() {
        Date delivery = utc("2026-08-01T00:00:00Z");
        Date withinVisit = utc("2026-08-02T00:00:00Z");
        Date exactVisit = utc("2026-08-04T00:00:00Z");
        Date afterVisit = utc("2026-08-04T00:00:01Z");
        Date laterVisit = utc("2026-08-05T00:00:00Z");
        Date ownVisit = utc("2026-08-20T00:00:00Z");
        Date fallbackVisit = utc("2026-08-20T12:00:00Z");
        Date julyOutcome = utc("2026-07-01T00:00:00Z");

        Observation cancelledDelivery = deliveryDate("out-cancelled", utc("2026-08-01T00:00:00Z"));
        cancelledDelivery.setStatus(Observation.ObservationStatus.CANCELLED);

        // Local days are +06:00; the shared delivery is 01-Aug 06:00 local.
        stub(bundleOf(
                // WITHIN: delivery day + 1
                pncVisit("pnc-before", "m-before", "ep-before", withinVisit),
                pregnancyOutcome("out-before", "m-before", "ep-before", julyOutcome),
                // WITHIN: exactly 72 h, delivery day + 3
                pncVisit("pnc-exact", "m-exact", "ep-exact", exactVisit),
                pregnancyOutcome("out-exact", "m-exact", "ep-exact", julyOutcome),
                // WITHIN: 72 h + 1 s, still delivery day + 3
                pncVisit("pnc-after", "m-after", "ep-after", afterVisit),
                pregnancyOutcome("out-after", "m-after", "ep-after", julyOutcome),
                // WITHIN: delivery day + 1 (same member as pnc-two-late, counted separately)
                pncVisit("pnc-two-early", "m-two", "ep-two", withinVisit),
                // AFTER: delivery day + 4
                pncVisit("pnc-two-late", "m-two", "ep-two", laterVisit),
                pregnancyOutcome("out-two", "m-two", "ep-two", julyOutcome),
                // AFTER: no delivery for the member
                pncVisit("pnc-missing", "m-missing", "ep-missing", withinVisit),
                // AFTER: own episode (ep-a) delivered 10-Aug = day + 10; ep-b's closer 19-Aug is ignored
                pncVisit("pnc-own", "m-own", "ep-a", ownVisit),
                pregnancyOutcome("out-own-a", "m-own", "ep-a", julyOutcome),
                pregnancyOutcome("out-own-b", "m-own", "ep-b", utc("2026-07-02T00:00:00Z")),
                // WITHIN: own delivery (21-Aug) is after the visit, so falls back to ep-b's 19-Aug = day + 1
                pncVisit("pnc-fallback", "m-fallback", "ep-a", fallbackVisit),
                pregnancyOutcome("out-fallback-a", "m-fallback", "ep-a", utc("2026-08-21T00:00:00Z")),
                pregnancyOutcome("out-fallback-b", "m-fallback", "ep-b", utc("2026-07-03T00:00:00Z")),
                // AFTER: the only delivery is cancelled
                pncVisit("pnc-cancelled", "m-cancelled", "ep-cancelled", withinVisit),
                pregnancyOutcome("out-cancelled", "m-cancelled", "ep-cancelled", julyOutcome),
                // AFTER: delivery (12-Aug) is after the visit (10-Aug)
                pncVisit("pnc-future", "m-future", "ep-future", utc("2026-08-10T00:00:00Z")),
                pregnancyOutcome("out-future", "m-future", "ep-future", utc("2026-08-12T00:00:00Z")),
                // NOT COUNTED: visit outside the August range
                pncVisit("pnc-out", "m-out", "ep-out", utc("2026-07-15T00:00:00Z")),
                pregnancyOutcome("out-out", "m-out", "ep-out", utc("2026-07-14T00:00:00Z")),
                // NOT COUNTED: another practitioner's visit, and a neonate PNC
                encounter("pnc-other", "m-other", Constants.PNC_MOTHER, "999999", withinVisit),
                encounter("pnc-neonate", "m-neo", Constants.PNC_NEONATE, USER_ID, withinVisit)),
                bundleOf(
                        deliveryDate("out-before", delivery),
                        deliveryDate("out-exact", delivery),
                        deliveryDate("out-after", delivery),
                        deliveryDate("out-two", delivery),
                        deliveryDate("out-own-a", utc("2026-08-10T00:00:00Z")),
                        deliveryDate("out-own-b", utc("2026-08-19T00:00:00Z")),
                        deliveryDate("out-fallback-a", utc("2026-08-21T00:00:00Z")),
                        deliveryDate("out-fallback-b", utc("2026-08-19T12:00:00Z")),
                        cancelledDelivery,
                        deliveryDate("out-future", utc("2026-08-12T00:00:00Z")),
                        deliveryDate("out-out", utc("2026-07-14T00:00:00Z"))),
                new Bundle());

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(augustRequest());

        // WITHIN: before, exact, after, two-early, fallback. AFTER: two-late, missing, own, cancelled, future.
        Assertions.assertEquals(5L, response.getPncWithin72Hours());
        Assertions.assertEquals(5L, response.getPncAfter72Hours());
        Assertions.assertEquals(10L, response.getPncWithin72Hours() + response.getPncAfter72Hours());
    }

    /**
     * Regression for the 3/3+ mismatch: the app counts distinct members whose in-range ANC
     * observation is exactly 3. It does not count an open pregnancy whose latest visit number is
     * already 3 or more, and it still counts a closed pregnancy when that third visit is in range.
     */
    @Test
    void thirdAncVisitCountsDistinctMembersNotTheLatestPregnancyVisitNumber() {
        Date inRange = AUGUST_VISIT;
        Date outOfRange = utc("2026-07-01T00:00:00Z");
        Map<String, PregnancyInfo> pregnancies = new HashMap<>();
        pregnancies.put("m-closed", deliveredPregnancy());
        pregnancies.put("m-visit-two", openPregnancy(3));
        pregnancies.put("m-visit-four", openPregnancy(5));
        pregnancies.put("m-cancelled", openPregnancy(3));
        pregnancies.put("m-earlier-third", openPregnancy(3));
        when(patientService.getPrimaryPregnancyInfoFromPatientVitals(any())).thenReturn(pregnancies);

        stub(bundleOf(
                encounter("a1", "m-closed", Constants.ANC, USER_ID, inRange),
                encounter("a2", "m-closed", Constants.ANC, USER_ID, inRange),
                encounter("b", "m-visit-two", Constants.ANC, USER_ID, inRange),
                encounter("c", "m-visit-four", Constants.ANC, USER_ID, inRange),
                encounter("d", "m-string-three", Constants.ANC, USER_ID, inRange),
                encounter("e", "m-cancelled", Constants.ANC, USER_ID, inRange),
                encounter("f-anc", "m-earlier-third", Constants.ANC, USER_ID, outOfRange),
                encounter("f-pw", "m-earlier-third", Constants.PWPROFILE, USER_ID, inRange),
                encounter("g", "m-other-sk", Constants.ANC, "999999", inRange)),
                bundleOf(
                        visitNumber("a1", 3, false),
                        visitNumber("a2", 3, false),
                        visitNumber("b", 2, false),
                        visitNumber("c", 4, false),
                        visitNumber("d", "3"),
                        visitNumber("e", 3, true),
                        visitNumber("f-anc", 3, false),
                        visitNumber("g", 3, false)),
                new Bundle());

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(augustRequest());

        Assertions.assertEquals(6L, response.getAncServices());
        Assertions.assertEquals(2L, response.getThreeOrMoreAncServices());
        Assertions.assertEquals(1L, response.getPregnancyRegistration());
    }

    /**
     * An open pregnancy counts when an in-range ANC visit falls on a local day from the last
     * menstrual period through four calendar months later. The last local day of that window
     * counts. The next local day, a delivered pregnancy, and a stale estimated delivery date do not.
     */
    @Test
    void identifiedWithinFourMonthsUsesLocalCalendarDaysAndOpenPregnancy() {
        Date lmp = utc("2026-01-15T00:00:00Z");
        LocalDate cutoff = LocalDate.now(BANGLADESH).minusDays(Constants.INT_FORTY_FIVE);
        Date staleEdd = Date.from(cutoff.atStartOfDay().toInstant(BANGLADESH));
        Date freshEdd = Date.from(cutoff.plusDays(1).atStartOfDay().toInstant(BANGLADESH));
        Date februaryVisit = utc("2026-02-01T06:00:00Z");

        Map<String, PregnancyInfo> pregnancies = new HashMap<>();
        pregnancies.put("m-same-day", openPregnancy(lmp, null, null));
        pregnancies.put("m-on-lmp", openPregnancy(lmp, null, null));
        pregnancies.put("m-next-day", openPregnancy(lmp, null, null));
        pregnancies.put("m-delivered", openPregnancy(lmp, februaryVisit, null));
        pregnancies.put("m-stale", openPregnancy(lmp, null, staleEdd));
        pregnancies.put("m-fresh", openPregnancy(lmp, null, freshEdd));
        when(patientService.getPrimaryPregnancyInfoFromPatientVitals(any())).thenReturn(pregnancies);

        stub(bundleOf(
                encounter("same", "m-same-day", Constants.ANC, USER_ID, utc("2026-05-15T10:00:00Z")),
                encounter("lmp", "m-on-lmp", Constants.ANC, USER_ID, lmp),
                encounter("next", "m-next-day", Constants.ANC, USER_ID, utc("2026-05-15T20:00:00Z")),
                encounter("del", "m-delivered", Constants.ANC, USER_ID, februaryVisit),
                encounter("stale", "m-stale", Constants.ANC, USER_ID, februaryVisit),
                encounter("fresh", "m-fresh", Constants.ANC, USER_ID, februaryVisit)),
                new Bundle(),
                new Bundle());

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(
                request(utc("2026-01-01T00:00:00Z"), utc("2026-06-30T12:00:00Z")));

        Assertions.assertEquals(3L, response.getPwRegisteredWithIn3AndReceivedAnc());
        Assertions.assertEquals(0L, response.getThreeOrMoreAncServices());
    }

    @Test
    void localDayBoundariesIncludeMidnightAndExcludeAdjacentInstants() {
        Date midnight = utc("2026-07-31T18:00:00Z");
        Date justBefore = utc("2026-07-31T17:59:59Z");
        Date endOfDay = utc("2026-08-01T17:59:59Z");
        Date justAfter = utc("2026-08-01T18:00:00Z");
        stub(bundleOf(
                encounter("midnight", "m1", Constants.ANC, USER_ID, midnight),
                encounter("before", "m2", Constants.ANC, USER_ID, justBefore),
                encounter("end", "m3", Constants.ANC, USER_ID, endOfDay),
                encounter("after", "m4", Constants.ANC, USER_ID, justAfter)),
                new Bundle(),
                bundleOf(household(midnight), household(justBefore), household(endOfDay), household(justAfter)));

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(
                request(utc("2026-08-01T00:00:00Z"), utc("2026-08-01T23:59:59Z")));

        Assertions.assertEquals(2L, response.getAncServices());
        Assertions.assertEquals(2L, response.getHouseHoldsRegistered());
        Assertions.assertTrue(fetchedUrls.stream().anyMatch(url -> url.contains("date=ge2026-07-31T00:00:00")
                && url.contains("date=le2026-08-02T23:59:59")));
    }

    /**
     * A custom range is the UTC date prefix of each bound, applied as inclusive Bangladesh days.
     * {@code 2026-10-30T23:59:59Z} is the morning of 31 October in +06:00 and must not count that day.
     */
    @Test
    void selectedCalendarDatesDoNotIncludeTheNextBangladeshDay() {
        UserContextDTO caller = new UserContextDTO();
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(caller);
        Date localStart = utc("2026-07-31T18:00:00Z");
        Date beforeStart = utc("2026-07-31T17:59:59Z");
        Date localEnd = utc("2026-10-30T17:59:59Z");
        Date nextLocalDay = utc("2026-10-30T18:00:00Z");
        stub(bundleOf(
                encounter("start", "m-start", Constants.PWPROFILE, USER_ID, localStart),
                encounter("before", "m-before", Constants.ANC, USER_ID, beforeStart),
                encounter("end", "m-end", Constants.ANC, USER_ID, localEnd),
                encounter("next", "m-next", Constants.ANC, USER_ID, nextLocalDay),
                encounter("other", "m-other", Constants.ANC, "999999", localEnd)),
                new Bundle(),
                bundleOf(household(localStart), household(beforeStart), household(localEnd),
                        household(nextLocalDay)));

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(
                request(utc("2026-08-01T00:00:00Z"), utc("2026-10-30T23:59:59Z")));

        Assertions.assertEquals(1L, response.getPregnancyRegistration());
        Assertions.assertEquals(1L, response.getAncServices());
        Assertions.assertEquals(2L, response.getHouseHoldsRegistered());

        SkDashboardServiceCountDTO oneDay = screeningService.getSkDashboardServiceCount(
                request(utc("2026-08-01T00:00:00Z"), utc("2026-08-01T23:59:59Z")));
        Assertions.assertEquals(1L, oneDay.getPregnancyRegistration());
        Assertions.assertEquals(0L, oneDay.getAncServices());
        Assertions.assertEquals(1L, oneDay.getHouseHoldsRegistered());

        SkDashboardServiceCountDTO empty = screeningService.getSkDashboardServiceCount(
                request(utc("2026-01-01T00:00:00Z"), utc("2026-01-02T23:59:59Z")));
        Assertions.assertEquals(0L, empty.getPregnancyRegistration());
        Assertions.assertEquals(0L, empty.getAncServices());
        Assertions.assertEquals(0L, empty.getHouseHoldsRegistered());
        Assertions.assertEquals(0L, empty.getNcdScreening());
    }

    /**
     * The device SQL counts screening and follow-up from {@code serviceProvided = 'ncd'} only.
     * A cataract-camp encounter still belongs in the total and in the camp card, and a later plain
     * NCD visit is the first screening even when the camp visit is earlier.
     */
    @Test
    void cataractCampStaysOutOfNcdScreeningAndFollowUp() {
        stub(bundleOf(
                encounter("100", "m1", Constants.NCD, USER_ID, utc("2026-07-01T00:00:00Z")),
                encounter("101", "m1", Constants.NCD, USER_ID, utc("2026-08-10T06:00:00Z")),
                cataractCamp("102", "m1", utc("2026-08-20T06:00:00Z")),
                cataractCamp("200", "m2", utc("2026-08-05T06:00:00Z")),
                encounter("201", "m2", Constants.NCD, USER_ID, utc("2026-08-12T06:00:00Z"))),
                new Bundle(),
                new Bundle());

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(augustRequest());

        Assertions.assertEquals(1L, response.getNcdScreening());
        Assertions.assertEquals(1L, response.getNcdFollowUpAssessment());
        Assertions.assertEquals(4L, response.getTotalNcdServices());
        Assertions.assertEquals(2L, response.getNcdServicesInCataractCampCount());
        Assertions.assertEquals(2L, response.getCataractCount());
    }

    /**
     * A referral is an ACTIVE ServiceRequest. An ONHOLD or UNKNOWN follow-up ticket is not, and two
     * ACTIVE tickets on the same encounter count as one referral. Only the later encounter is a
     * referral, so the first-qualifying-referral rule still counts that one visit.
     */
    @Test
    void ncdReferralCountsEachActiveEncounterOnceAndIgnoresNonReferralTickets() {
        stub(bundleOf(
                encounter("101", "m1", Constants.NCD, USER_ID, AUGUST_VISIT),
                encounter("102", "m1", Constants.NCD, USER_ID, utc("2026-08-20T06:00:00Z")),
                encounter("103", "m2", Constants.NCD, USER_ID, AUGUST_VISIT),
                serviceRequest("101", ServiceRequest.ServiceRequestStatus.ONHOLD),
                serviceRequest("102", ServiceRequest.ServiceRequestStatus.ACTIVE),
                serviceRequest("102", ServiceRequest.ServiceRequestStatus.ACTIVE),
                serviceRequest("103", ServiceRequest.ServiceRequestStatus.UNKNOWN)),
                new Bundle(),
                new Bundle());

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(augustRequest());

        Assertions.assertEquals(1L, response.getNcdReferred());
        Assertions.assertEquals(3L, response.getTotalNcdServices());
        Assertions.assertEquals(2L, response.getNcdScreening());
        Assertions.assertEquals(1L, response.getNcdFollowUpAssessment());
    }

    /**
     * Community ANC encounters name the Patient as subject and the household member as a
     * RelatedPerson participant. Pregnancy vitals are stored against that RelatedPerson.
     */
    @Test
    void pregnancyWindowUsesRelatedPersonParticipantNotPatientSubject() {
        Encounter anc = encounter("301", "patient-1", Constants.ANC, USER_ID, AUGUST_VISIT);
        anc.addParticipant().setIndividual(new Reference("RelatedPerson/rp-1"));
        Encounter other = encounter("302", "patient-2", Constants.ANC, USER_ID, AUGUST_VISIT);
        other.addParticipant().setIndividual(new Reference("RelatedPerson/rp-2"));
        when(patientService.getPrimaryPregnancyInfoFromPatientVitals(any())).thenAnswer(invocation -> {
            List<String> ids = invocation.getArgument(0);
            if (!ids.contains("rp-1") || ids.contains("patient-1")) {
                return Map.of();
            }
            return Map.of("rp-1", openPregnancy(utc("2026-06-01T00:00:00Z"), null, utc("2027-03-01T00:00:00Z")));
        });
        stub(bundleOf(anc, other), new Bundle(), new Bundle());

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(augustRequest());

        Assertions.assertEquals(1L, response.getPwRegisteredWithIn3AndReceivedAnc());
        Assertions.assertEquals(2L, response.getAncServices());
    }

    /**
     * The Kakina 1 Aug - 29 Oct 2026 history: eight in-range referred NCD or cataract-camp visits for
     * four members, two of them on the same day. Only each member's earliest referral is counted.
     */
    @Test
    void ncdReferredCountsTheFirstQualifyingVisitPerMember() {
        stub(bundleOf(
                referredNcd("878195", "878190", utc("2026-10-23T06:00:00Z")),
                referredNcd("876210", "871816", utc("2026-10-21T06:00:00Z")),
                referredCamp("876196", "869425", utc("2026-10-21T06:00:00Z")),
                referredNcd("876180", "869425", utc("2026-10-21T06:00:00Z")),
                referredCamp("874604", "869425", utc("2026-10-19T06:00:00Z")),
                referredNcd("874588", "869425", utc("2026-10-19T06:00:00Z")),
                referredNcd("881873", "876676", utc("2026-10-16T06:00:00Z")),
                referredNcd("881398", "876676", utc("2026-10-11T06:00:00Z")),
                serviceRequest("878195", ServiceRequest.ServiceRequestStatus.ACTIVE),
                serviceRequest("876210", ServiceRequest.ServiceRequestStatus.ACTIVE),
                serviceRequest("876196", ServiceRequest.ServiceRequestStatus.ACTIVE),
                serviceRequest("876180", ServiceRequest.ServiceRequestStatus.ACTIVE),
                serviceRequest("874604", ServiceRequest.ServiceRequestStatus.ACTIVE),
                serviceRequest("874588", ServiceRequest.ServiceRequestStatus.ACTIVE),
                serviceRequest("881873", ServiceRequest.ServiceRequestStatus.ACTIVE),
                serviceRequest("881398", ServiceRequest.ServiceRequestStatus.ACTIVE)),
                new Bundle(),
                new Bundle());

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(
                request(utc("2026-08-01T00:00:00Z"), utc("2026-10-31T18:00:00Z")));

        Assertions.assertEquals(8L, response.getTotalNcdServices());
        Assertions.assertEquals(4L, response.getNcdReferred());
    }

    /** A referral before the range suppresses a later one inside it; a first referral inside the range counts. */
    @Test
    void earlierReferralOutsideTheRangeSuppressesLaterOnes() {
        stub(bundleOf(
                referredNcd("10", "m-early", utc("2026-07-01T06:00:00Z")),
                referredNcd("11", "m-early", AUGUST_VISIT),
                referredNcd("20", "m-only", AUGUST_VISIT),
                serviceRequest("10", ServiceRequest.ServiceRequestStatus.ACTIVE),
                serviceRequest("11", ServiceRequest.ServiceRequestStatus.ACTIVE),
                serviceRequest("20", ServiceRequest.ServiceRequestStatus.ACTIVE)),
                new Bundle(),
                new Bundle());

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(augustRequest());

        Assertions.assertEquals(1L, response.getNcdReferred());
        Assertions.assertEquals(2L, response.getTotalNcdServices());
    }

    /** A non-referral first visit does not block a later referral; a later non-referral adds nothing. */
    @Test
    void firstReferralIsTheEarliestReferredVisitNotTheEarliestVisit() {
        stub(bundleOf(
                referredNcd("10", "m1", utc("2026-07-01T06:00:00Z")),
                referredNcd("11", "m1", AUGUST_VISIT),
                referredNcd("12", "m1", utc("2026-08-20T06:00:00Z")),
                serviceRequest("10", ServiceRequest.ServiceRequestStatus.COMPLETED),
                serviceRequest("11", ServiceRequest.ServiceRequestStatus.ACTIVE),
                serviceRequest("12", ServiceRequest.ServiceRequestStatus.ONHOLD)),
                new Bundle(),
                new Bundle());

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(augustRequest());

        Assertions.assertEquals(1L, response.getNcdReferred());
    }

    @Test
    void sameVisitTimestampKeepsTheSmallerEncounterIdAsTheFirstReferral() {
        Date sameInstant = AUGUST_VISIT;
        stub(bundleOf(
                referredNcd("200", "m1", sameInstant),
                referredNcd("100", "m1", sameInstant),
                serviceRequest("200", ServiceRequest.ServiceRequestStatus.ACTIVE),
                serviceRequest("100", ServiceRequest.ServiceRequestStatus.ACTIVE)),
                new Bundle(),
                new Bundle());

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(augustRequest());

        Assertions.assertEquals(1L, response.getNcdReferred());
        Assertions.assertEquals(1L, response.getNcdScreening());
        Assertions.assertEquals(1L, response.getNcdFollowUpAssessment());
    }

    @Test
    void ncdAndCataractCampShareOneReferralPerHouseholdMember() {
        stub(bundleOf(
                referredCamp("10", "camp-first", utc("2026-08-02T06:00:00Z")),
                referredNcd("11", "camp-first", utc("2026-08-10T06:00:00Z")),
                referredNcd("20", "ncd-first", utc("2026-08-02T06:00:00Z")),
                referredCamp("21", "ncd-first", utc("2026-08-10T06:00:00Z")),
                referredCamp("30", "camps", utc("2026-08-02T06:00:00Z")),
                referredCamp("31", "camps", utc("2026-08-10T06:00:00Z")),
                referredNcd("40", "one", AUGUST_VISIT),
                serviceRequest("10", ServiceRequest.ServiceRequestStatus.ACTIVE),
                serviceRequest("11", ServiceRequest.ServiceRequestStatus.ACTIVE),
                serviceRequest("20", ServiceRequest.ServiceRequestStatus.ACTIVE),
                serviceRequest("21", ServiceRequest.ServiceRequestStatus.ACTIVE),
                serviceRequest("30", ServiceRequest.ServiceRequestStatus.ACTIVE),
                serviceRequest("31", ServiceRequest.ServiceRequestStatus.ACTIVE),
                serviceRequest("40", ServiceRequest.ServiceRequestStatus.ACTIVE)),
                new Bundle(),
                new Bundle());

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(augustRequest());

        Assertions.assertEquals(4L, response.getNcdReferred());
        Assertions.assertEquals(7L, response.getTotalNcdServices());
    }

    /**
     * Two Patient subjects under one RelatedPerson are one member; a Patient-only encounter with no
     * RelatedPerson is not a member, so it is its own first screening and never a referral.
     */
    @Test
    void householdMemberIdentityJoinsPatientSubjectToRelatedPerson() {
        Encounter earlier = patientSubjectEncounter("10", "patient-a", "rp-1", Constants.NCD,
                utc("2026-07-01T06:00:00Z"));
        Encounter later = patientSubjectEncounter("20", "patient-b", "rp-1", Constants.NCD, AUGUST_VISIT);
        Encounter other = patientSubjectEncounter("30", "patient-c", "rp-2", Constants.NCD, AUGUST_VISIT);
        Encounter unlinked = patientSubjectEncounter("40", "patient-d", null, Constants.NCD, AUGUST_VISIT);
        stub(bundleOf(earlier, later, other, unlinked,
                serviceRequest("10", ServiceRequest.ServiceRequestStatus.ACTIVE),
                serviceRequest("20", ServiceRequest.ServiceRequestStatus.ACTIVE),
                serviceRequest("40", ServiceRequest.ServiceRequestStatus.ACTIVE)),
                new Bundle(),
                new Bundle());

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(augustRequest());

        Assertions.assertEquals(0L, response.getNcdReferred());
        Assertions.assertEquals(2L, response.getNcdScreening());
        Assertions.assertEquals(1L, response.getNcdFollowUpAssessment());
        Assertions.assertEquals(3L, response.getTotalNcdServices());
    }

    /** Two household members recorded under one household Group subject stay two members. */
    @Test
    void householdGroupSubjectDoesNotMergeItsMembers() {
        Encounter first = groupSubjectEncounter("10", "hh-1", "rp-1", AUGUST_VISIT);
        Encounter second = groupSubjectEncounter("11", "hh-1", "rp-2", utc("2026-08-20T06:00:00Z"));
        stub(bundleOf(first, second,
                serviceRequest("10", ServiceRequest.ServiceRequestStatus.ACTIVE),
                serviceRequest("11", ServiceRequest.ServiceRequestStatus.ACTIVE)),
                new Bundle(),
                new Bundle());

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(augustRequest());

        Assertions.assertEquals(2L, response.getNcdReferred());
        Assertions.assertEquals(2L, response.getNcdScreening());
        Assertions.assertEquals(0L, response.getNcdFollowUpAssessment());
    }

    @Test
    void thirdAncVisitIsOneHouseholdMemberWhenPatientSubjectsDiffer() {
        Encounter first = patientSubjectEncounter("11", "patient-1", "rp-1", Constants.ANC, AUGUST_VISIT);
        Encounter second = patientSubjectEncounter("12", "patient-2", "rp-1", Constants.ANC, AUGUST_VISIT);
        Encounter fourth = patientSubjectEncounter("13", "patient-3", "rp-2", Constants.ANC, AUGUST_VISIT);
        Encounter missing = patientSubjectEncounter("14", "patient-4", null, Constants.ANC, AUGUST_VISIT);
        stub(bundleOf(first, second, fourth, missing),
                bundleOf(
                        visitNumber("11", 3, false),
                        visitNumber("12", 3, false),
                        visitNumber("13", 4, false),
                        visitNumber("14", 3, false)),
                new Bundle());

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(augustRequest());

        Assertions.assertEquals(4L, response.getAncServices());
        Assertions.assertEquals(1L, response.getThreeOrMoreAncServices());
    }

    @Test
    void linkedToCareUsesTheLatestNcdContactForTheHouseholdMember() {
        Encounter ownNcd = encounter("10", "m1", Constants.NCD, USER_ID, utc("2026-08-05T06:00:00Z"));
        Encounter otherNcd = encounter("11", "m2", Constants.NCD, "999999", utc("2026-08-12T06:00:00Z"));
        Encounter nullPractitioner = encounter("12", "m3", Constants.NCD, null, utc("2026-08-12T06:00:00Z"));
        Encounter camp = cataractCamp("13", "m4", utc("2026-08-08T06:00:00Z"));
        Encounter after = encounter("14", "m5", Constants.NCD, USER_ID, utc("2026-08-25T06:00:00Z"));
        Encounter sharedEarlier = patientSubjectEncounter("15", "patient-1", "rp-shared", Constants.NCD,
                utc("2026-08-04T06:00:00Z"));
        stub(bundleOf(
                ownNcd,
                otherNcd,
                nullPractitioner,
                camp,
                after,
                sharedEarlier,
                encounter("21", "m1", Constants.ENROLLMENT, "999999", utc("2026-08-10T06:00:00Z")),
                encounter("22", "m1", Constants.ENROLLMENT, "999999", utc("2026-08-20T06:00:00Z")),
                encounter("23", "m2", Constants.ENROLLMENT, USER_ID, utc("2026-08-20T06:00:00Z")),
                encounter("24", "m3", Constants.ENROLLMENT, USER_ID, utc("2026-08-20T06:00:00Z")),
                encounter("25", "m4", Constants.ENROLLMENT, USER_ID, utc("2026-08-20T06:00:00Z")),
                encounter("26", "m5", Constants.ENROLLMENT, USER_ID, utc("2026-08-10T06:00:00Z")),
                patientSubjectEncounter("27", "patient-9", "rp-shared", Constants.ENROLLMENT,
                        utc("2026-08-20T06:00:00Z"))),
                new Bundle(),
                new Bundle());

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(augustRequest());

        Assertions.assertEquals(3L, response.getLinkedToCare());
    }

    @Test
    void familyPlanningAcceptsBothServiceSlugsOnceEach() {
        stub(bundleOf(
                encounter("1", "m1", Constants.FAMILY_PLANNING_LOWERCASE, USER_ID, AUGUST_VISIT),
                encounter("2", "m2", Constants.FAMILY_PLANNING_COMPACT_LOWERCASE, USER_ID, AUGUST_VISIT)),
                new Bundle(),
                new Bundle());

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(augustRequest());

        Assertions.assertEquals(2L, response.getFamilyPlanningCounselled());
    }

    /**
     * Exactly 72 h, 71 h 59 m and 72 h 1 m all fall on delivery day + 3 and are within; a delivery
     * after the visit and a missing delivery are after. Each visit lands in exactly one card.
     */
    @Test
    void compactMotherPncUsesTheSameCalendarDaySplit() {
        Date delivery = utc("2026-08-01T00:00:00Z");
        stub(bundleOf(
                pncVisit("pnc-exact", "m-exact", "ep-exact", utc("2026-08-04T00:00:00Z"),
                        Constants.PNC_MOTHER_COMPACT_LOWERCASE),
                pregnancyOutcome("out-exact", "m-exact", "ep-exact", utc("2026-07-01T00:00:00Z")),
                pncVisit("pnc-minute", "m-minute", "ep-minute", utc("2026-08-03T23:59:00Z"),
                        Constants.PNC_MOTHER_COMPACT_LOWERCASE),
                pregnancyOutcome("out-minute", "m-minute", "ep-minute", utc("2026-07-01T00:00:00Z")),
                pncVisit("pnc-over", "m-over", "ep-over", utc("2026-08-04T00:01:00Z"),
                        Constants.PNC_MOTHER_LOWERCASE),
                pregnancyOutcome("out-over", "m-over", "ep-over", utc("2026-07-01T00:00:00Z")),
                pncVisit("pnc-negative", "m-negative", "ep-negative", utc("2026-08-02T00:00:00Z"),
                        Constants.PNC_MOTHER_COMPACT_LOWERCASE),
                pregnancyOutcome("out-negative", "m-negative", "ep-negative", utc("2026-07-01T00:00:00Z")),
                pncVisit("pnc-missing", "m-missing", "ep-missing", utc("2026-08-02T00:00:00Z"),
                        Constants.PNC_MOTHER_COMPACT_LOWERCASE)),
                bundleOf(
                        deliveryDate("out-exact", delivery),
                        deliveryDate("out-minute", delivery),
                        deliveryDate("out-over", delivery),
                        deliveryDate("out-negative", utc("2026-08-03T00:00:00Z"))),
                new Bundle());

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(augustRequest());

        Assertions.assertEquals(3L, response.getPncWithin72Hours());
        Assertions.assertEquals(2L, response.getPncAfter72Hours());
    }

    /**
     * UHIS-3636: a migrated PNC visit is stored at 00:00 local on the visit day. On the delivery
     * day that is before the delivery time, and it must still count as within. Day boundaries are
     * the caller's +06:00 days: delivery day + 3 at 23:59 local is within, the next local midnight
     * is after, and a delivery at 18:30 UTC belongs to the next local day.
     */
    @Test
    void pncComparesLocalCalendarDaysNotExactTimes() {
        stub(bundleOf(
                // delivery 28-Aug 08:32 local, visit 28-Aug 00:00 local (migrated, same day)
                pncVisit("pnc-same-day", "m-same", "ep-same", utc("2026-08-27T18:00:00Z")),
                pregnancyOutcome("out-same", "m-same", "ep-same", utc("2026-07-01T00:00:00Z")),
                // delivery 10-Aug 08:00 local, visit 13-Aug 23:59 local -> day + 3
                pncVisit("pnc-last-minute", "m-last", "ep-last", utc("2026-08-13T17:59:00Z")),
                pregnancyOutcome("out-last", "m-last", "ep-last", utc("2026-07-01T00:00:00Z")),
                // delivery 10-Aug 08:00 local, visit 14-Aug 00:00 local -> day + 4
                pncVisit("pnc-next-day", "m-next", "ep-next", utc("2026-08-13T18:00:00Z")),
                pregnancyOutcome("out-next", "m-next", "ep-next", utc("2026-07-01T00:00:00Z")),
                // delivery 15-Aug 18:30 UTC = 16-Aug 00:30 local, visit 19-Aug 12:00 local -> day + 3
                pncVisit("pnc-local-day", "m-local", "ep-local", utc("2026-08-19T06:00:00Z")),
                pregnancyOutcome("out-local", "m-local", "ep-local", utc("2026-07-01T00:00:00Z"))),
                bundleOf(
                        deliveryDate("out-same", utc("2026-08-28T02:32:00Z")),
                        deliveryDate("out-last", utc("2026-08-10T02:00:00Z")),
                        deliveryDate("out-next", utc("2026-08-10T02:00:00Z")),
                        deliveryDate("out-local", utc("2026-08-15T18:30:00Z"))),
                new Bundle());

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(augustRequest());

        Assertions.assertEquals(3L, response.getPncWithin72Hours());
        Assertions.assertEquals(1L, response.getPncAfter72Hours());
    }

    /** Both PNC slugs follow the inclusive +06:00 local-day window at midnight on either side. */
    @Test
    void motherPncDateFilterUsesTheCallerLocalDay() {
        stub(bundleOf(
                encounter("p1", "m1", Constants.PNC_MOTHER_COMPACT_LOWERCASE, USER_ID, utc("2026-07-31T18:00:00Z")),
                encounter("p2", "m2", Constants.PNC_MOTHER_COMPACT_LOWERCASE, USER_ID, utc("2026-07-31T17:59:59Z")),
                encounter("p3", "m3", Constants.PNC_MOTHER, USER_ID, utc("2026-08-01T17:59:59Z")),
                encounter("p4", "m4", Constants.PNC_MOTHER_COMPACT_LOWERCASE, USER_ID, utc("2026-08-01T18:00:00Z"))),
                new Bundle(),
                new Bundle());

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(
                request(utc("2026-08-01T00:00:00Z"), utc("2026-08-01T23:59:59Z")));

        Assertions.assertEquals(0L, response.getPncWithin72Hours());
        Assertions.assertEquals(2L, response.getPncAfter72Hours());
    }

    private void useTimezone(String offset) {
        UserContextDTO userContextDTO = new UserContextDTO();
        Timezone timezone = new Timezone();
        timezone.setOffset(offset);
        userContextDTO.setTimezone(timezone);
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
    }

    private void stub(Bundle encounters, Bundle observations, Bundle groups) {
        fetchedUrls.clear();
        when(restApiUtil.getAllPagesForCurrentUser(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            fetchedUrls.add(url);
            if (url.startsWith("Group")) {
                return groups;
            }
            if (url.startsWith("Observation")) {
                return observations;
            }
            return encounters;
        });
    }

    private DashboardDetailsRequestDTO augustRequest() {
        return request(utc("2026-08-01T00:00:00Z"), utc("2026-08-31T18:00:00Z"));
    }

    private DashboardDetailsRequestDTO request(Date start, Date end) {
        DashboardDetailsRequestDTO dto = new DashboardDetailsRequestDTO();
        dto.setUserId(USER_ID);
        dto.setCustomDate(Map.of(Constants.START_DATE, start, Constants.END_DATE, end));
        return dto;
    }

    private static Date utc(String instant) {
        return Date.from(Instant.parse(instant));
    }

    private UserFhirSummaryDTO skUser() {
        UserFhirSummaryDTO user = new UserFhirSummaryDTO();
        user.setId(SK_INTERNAL_ID);
        user.setFhirId(USER_ID);
        return user;
    }

    private ShasthyaShebikaDTO shasthyaShebika(Long id, Long subVillageId) {
        SubVillageDTO subVillage = new SubVillageDTO();
        subVillage.setId(subVillageId);
        ShasthyaShebikaDTO ss = new ShasthyaShebikaDTO();
        ss.setId(id);
        ss.setSubVillages(List.of(subVillage));
        return ss;
    }

    private Bundle bundleOf(org.hl7.fhir.r4.model.Resource... resources) {
        Bundle bundle = new Bundle();
        for (org.hl7.fhir.r4.model.Resource resource : resources) {
            bundle.addEntry().setResource(resource);
        }
        return bundle;
    }

    private Encounter encounter(String id, String memberId, String type, String practitionerId, Date visitDate) {
        Encounter encounter = new Encounter();
        encounter.setId(id);
        encounter.setSubject(new Reference("RelatedPerson/" + memberId));
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue(type);
        if (visitDate != null) {
            encounter.getPeriod().setStart(visitDate);
        }
        if (practitionerId != null) {
            encounter.addParticipant().setIndividual(new Reference("Practitioner/" + practitionerId));
        }
        return encounter;
    }

    private Encounter referredNcd(String id, String memberId, Date visitDate) {
        return encounter(id, memberId, Constants.NCD, USER_ID, visitDate);
    }

    private Encounter referredCamp(String id, String memberId, Date visitDate) {
        return cataractCamp(id, memberId, visitDate);
    }

    private Encounter patientSubjectEncounter(String id, String patientId, String relatedPersonId, String type,
                                              Date visitDate) {
        Encounter encounter = encounter(id, patientId, type, USER_ID, visitDate);
        encounter.setSubject(new Reference("Patient/" + patientId));
        if (relatedPersonId != null) {
            encounter.addParticipant().setIndividual(new Reference("RelatedPerson/" + relatedPersonId));
        }
        return encounter;
    }

    private Encounter groupSubjectEncounter(String id, String householdId, String relatedPersonId, Date visitDate) {
        Encounter encounter = encounter(id, householdId, Constants.NCD, USER_ID, visitDate);
        encounter.setSubject(new Reference("Group/" + householdId));
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/" + relatedPersonId));
        return encounter;
    }

    private Encounter cataractCamp(String id, String memberId, Date visitDate) {
        Encounter encounter = encounter(id, memberId, Constants.CATARACT, USER_ID, visitDate);
        encounter.addExtension().setUrl(FhirIdentifierConstants.ASSESSMENT_CUSTOM_STATUS_EXTENSION_URL)
                .setValue(new StringType(Constants.NCD_SERVICE_IN_CATARACT_CAMP_TAG));
        return encounter;
    }

    private ServiceRequest serviceRequest(String encounterId, ServiceRequest.ServiceRequestStatus status) {
        ServiceRequest serviceRequest = new ServiceRequest();
        serviceRequest.setStatus(status);
        serviceRequest.setEncounter(new Reference("Encounter/" + encounterId));
        return serviceRequest;
    }

    private Observation visitNumber(String encounterId, int visitNumber, boolean cancelled) {
        Observation observation = visitNumber(encounterId, String.valueOf(visitNumber));
        observation.setValue(new IntegerType(visitNumber));
        if (cancelled) {
            observation.setStatus(Observation.ObservationStatus.CANCELLED);
        }
        return observation;
    }

    private Observation visitNumber(String encounterId, String visitNumber) {
        Observation observation = new Observation();
        observation.setStatus(Observation.ObservationStatus.FINAL);
        CodeableConcept code = new CodeableConcept();
        code.setText(Constants.ANC_VISIT_NUMBER);
        observation.setCode(code);
        observation.setValue(new StringType(visitNumber));
        observation.setEncounter(new Reference("Encounter/" + encounterId));
        return observation;
    }

    private PregnancyInfo openPregnancy(int ancVisitNo) {
        PregnancyInfo pregnancy = openPregnancy(utc("2026-01-01T00:00:00Z"), null, utc("2026-10-01T00:00:00Z"));
        pregnancy.setAncVisitNo(ancVisitNo);
        return pregnancy;
    }

    private PregnancyInfo deliveredPregnancy() {
        PregnancyInfo pregnancy = openPregnancy(utc("2026-01-01T00:00:00Z"), utc("2026-08-01T00:00:00Z"), null);
        pregnancy.setAncVisitNo(Constants.INT_THREE);
        return pregnancy;
    }

    private PregnancyInfo openPregnancy(Date lmp, Date dateOfDelivery, Date estimatedDelivery) {
        return openPregnancy(lmp, dateOfDelivery, estimatedDelivery, null);
    }

    private PregnancyInfo openPregnancy(Date lmp, Date dateOfDelivery, Date estimatedDelivery, String episodeId) {
        PregnancyInfo pregnancy = new PregnancyInfo();
        pregnancy.setLastMenstrualPeriod(lmp);
        pregnancy.setDateOfDelivery(dateOfDelivery);
        pregnancy.setEstimatedDeliveryDate(estimatedDelivery);
        pregnancy.setPregnancyEpisodeId(episodeId);
        return pregnancy;
    }

    private Encounter pncVisit(String id, String memberId, String episodeId, Date visitDate) {
        return pncVisit(id, memberId, episodeId, visitDate, Constants.PNC_MOTHER);
    }

    private Encounter pncVisit(String id, String memberId, String episodeId, Date visitDate, String serviceType) {
        Encounter encounter = encounter(id, memberId, serviceType, USER_ID, visitDate);
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL)
                .setValue(episodeId);
        return encounter;
    }

    private Encounter pregnancyOutcome(String id, String memberId, String episodeId, Date visitDate) {
        Encounter encounter = encounter(id, memberId, Constants.PREGNANCYOUTCOME, null, visitDate);
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL)
                .setValue(episodeId);
        return encounter;
    }

    private Observation deliveryDate(String encounterId, Date when) {
        Observation observation = new Observation();
        observation.setStatus(Observation.ObservationStatus.FINAL);
        CodeableConcept code = new CodeableConcept();
        code.setText(Constants.DATE_OF_DELIVERY);
        observation.setCode(code);
        observation.setValue(new DateTimeType(when));
        observation.setEncounter(new Reference("Encounter/" + encounterId));
        return observation;
    }

    private Group household(Date createdAt) {
        Group group = new Group();
        group.addIdentifier().setSystem(FhirIdentifierConstants.CREATED_AT_SYSTEM_URL)
                .setValue(String.valueOf(createdAt.getTime()));
        return group;
    }
}
