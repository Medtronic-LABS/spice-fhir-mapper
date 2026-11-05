package com.mdtlabs.coreplatform.fhirmapper.common;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Pins the PNC 72-hour window and the member encounter searches used by the SK dashboard.
 */
class ConstantsTest {

    @Test
    void pncWithinWindowIsSeventyTwoHoursInWholeSeconds() {
        long expectedSeconds = 72L * 60L * 60L;
        long actualSeconds = Constants.PNC_WITHIN_WINDOW_SECONDS;
        Assertions.assertEquals(expectedSeconds, actualSeconds);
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
