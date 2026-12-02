package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import lombok.Data;

/**
 * <p>
 * DTO returning every metric shown on the SK App Dashboard screen ({@code DashboardFragment}) for a
 * user within a date range, optionally scoped to a single SS (Shasthya Shebika), computed live from
 * the FHIR store so it can be used to validate the SK App Dashboard's counts without depending on the
 * Report DB ETL pipeline. Mirrors the mobile app's local {@code getDashboardCounts} /
 * {@code getMaternalDashboardCounts} Room queries for the subset of columns that dashboard screen
 * actually renders, so values are expected to match the on-device dashboard exactly for the same
 * user/date-range/SS selection.
 * </p>
 * <p>
 * Deliberately <b>not</b> a field-for-field mirror of the Room queries: {@code screened}, {@code
 * referred}, {@code registered}, {@code assessed}, {@code dispensed}, {@code investigated}, {@code
 * nutritionistLifestyleCount}, {@code psychologicalNotesCount}, {@code tbAssessmentCount}, and {@code
 * tbContactTracingCount} are columns the Room query computes but {@code DashboardFragment} never
 * reads, so they are intentionally omitted here.
 * </p>
 */
@Data
public class SkDashboardServiceCountDTO {

    private String userId;

    private Long ssId;

    private String startDate;

    private String endDate;

    /** Mobile: pregnantWomenRegistrationCount ('pwprofile' encounters). */
    private long pregnancyRegistration;

    /** Mobile: ancCount ('anc' encounters). */
    private long ancServices;

    /**
     * Mobile: {@code pwIdentifiedFirst4MonthsWithAncCount}. One open pregnancy with an in-range
     * ANC visit on a local day from the last menstrual period through four calendar months later.
     */
    private long pwRegisteredWithIn3AndReceivedAnc;

    /** Mobile: anc3PlusCount. */
    private long threeOrMoreAncServices;

    /** Mobile: pregnancyOutcomeCount ('pregnancyoutcome' encounters). */
    private long pregnancyOutcome;

    /**
     * Mobile: {@code pncWithin72HoursCount}. In-range {@code pnc_mother} visits made on the delivery
     * day or up to 3 calendar days after it (caller's local days), as in the SK report (UHIS-3636).
     */
    private long pncWithin72Hours;

    /**
     * Mobile: {@code pncAfter72HoursCount}. Every other in-range {@code pnc_mother} visit, including
     * one with no usable delivery time. Together with {@link #pncWithin72Hours} this is the old
     * {@code pncServices} count.
     */
    private long pncAfter72Hours;

    /** Mobile: highRiskPregnantWomenCount ('anc' encounters tagged HIGH_RISK_PW*). */
    private long highriskPregnantWomen;

    /** Mobile: childVisitCount ('childhood_visit' encounters). */
    private long under2childrenCounselled;

    /**
     * Mobile: householdRegisteredCount, as actually computed by {@code RoomHelperImpl.getDashboardCounts}
     * (NOT the {@code 0} the Room {@code getDashboardCounts} query itself hardcodes) — i.e. {@code
     * HouseholdDAO.getHouseholdRegisteredCount}, counting the local {@code Household} table's own
     * {@code created_at}/{@code sub_village_id}. Unrelated to {@code 'enrollment'} encounters (those
     * are per-member, not per-household) and not practitioner-scoped.
     */
    private long houseHoldsRegistered;

    /** Mobile: familyPlanningCount ('family_planning' encounters). */
    private long familyPlanningCounselled;

    /** Mobile: ncdScreeningFirstServiceCount (first in-range 'ncd' encounter; cataract-camp is excluded). */
    private long ncdScreening;

    /** Mobile: ncdFollowUpReferralCount ('ncd' or cataract-camp encounters with an ACTIVE referral). */
    private long ncdReferred;

    /** Mobile: ncdFollowUpAssessmentCount (later 'ncd' encounters; cataract-camp is excluded). */
    private long ncdFollowUpAssessment;

    /** Mobile: totalNcdServicesCount ('ncd' + cataract-in-camp-tagged 'cataract' encounters). */
    private long totalNcdServices;

    /** Mobile: linkedToCareCount. */
    private long linkedToCare;

    /** Mobile: eyeCareCount ('eye_care' encounters). Kept separate from {@link #cataractCount}: the SK
     *  App Dashboard shows these as two distinct cards (CARD_TOTAL_EYE_SCREENING / CARD_CATARACT_SCREENING). */
    private long eyeCareCount;

    /** Mobile: cataractCount ('cataract' encounters). See {@link #eyeCareCount}. */
    private long cataractCount;

    /** Mobile: glassesSoldCustomStatusCount (encounters tagged GLASSES_SOLD). */
    private long glassesSold;

    /** Mobile: otherServicesCount ('other_services' encounters). */
    private long otherServices;

    /** Mobile: ncdServicesInCataractCampCount ('cataract' encounters tagged NCD_SERVICE_IN_CATARACT_CAMP). */
    private long ncdServicesInCataractCampCount;

    /** Mobile: patientsReferredForOperationCount ('cataract' encounters tagged REFERRED_FOR_OPERATION). */
    private long patientsReferredForOperationCount;
}
