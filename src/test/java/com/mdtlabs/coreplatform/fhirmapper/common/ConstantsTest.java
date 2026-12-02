package com.mdtlabs.coreplatform.fhirmapper.common;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Pins the PNC within-72-hours day window and the member encounter searches used by the SK dashboard.
 */
class ConstantsTest {

    @Test
    void pncWithinWindowIsThreeCalendarDaysAfterDelivery() {
        Assertions.assertEquals(3, Constants.PNC_WITHIN_WINDOW_DAYS);
    }

    @Test
    void dashboardAcceptsTheSameCompactServiceSlugsAsTheDevice() {
        Assertions.assertEquals("pncmother", Constants.PNC_MOTHER_COMPACT_LOWERCASE);
        Assertions.assertEquals("familyplanning", Constants.FAMILY_PLANNING_COMPACT_LOWERCASE);
        Assertions.assertNotEquals(Constants.PNC_MOTHER_LOWERCASE, Constants.PNC_MOTHER_COMPACT_LOWERCASE);
        Assertions.assertNotEquals(Constants.FAMILY_PLANNING_LOWERCASE, Constants.FAMILY_PLANNING_COMPACT_LOWERCASE);
    }

    @Test
    void pwProfileSearchesPageWithoutAPresetOffset() {
        String participantUrl = String.format(Constants.ENCOUNTER_BY_MEMBERS_AND_TYPES_QUERY,
                "RelatedPerson/1", Constants.PWPROFILE, Constants.SK_DASHBOARD_COUNT_PAGE_SIZE);
        String subjectUrl = String.format(Constants.ENCOUNTER_BY_MEMBER_SUBJECTS_AND_TYPES_QUERY,
                "RelatedPerson/1", Constants.PWPROFILE, Constants.SK_DASHBOARD_COUNT_PAGE_SIZE);

        Assertions.assertTrue(participantUrl.startsWith("Encounter?participant=RelatedPerson/1"));
        Assertions.assertTrue(subjectUrl.startsWith("Encounter?subject=RelatedPerson/1"));
        Assertions.assertFalse(participantUrl.contains("_getpagesoffset"));
        Assertions.assertFalse(subjectUrl.contains("_getpagesoffset"));
        Assertions.assertTrue(participantUrl.contains("_count=" + Constants.SK_DASHBOARD_COUNT_PAGE_SIZE));
        Assertions.assertTrue(subjectUrl.contains("_count=" + Constants.SK_DASHBOARD_COUNT_PAGE_SIZE));
    }
}
