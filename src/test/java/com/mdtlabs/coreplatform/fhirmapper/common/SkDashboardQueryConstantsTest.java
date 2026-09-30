package com.mdtlabs.coreplatform.fhirmapper.common;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Guards the SK App Dashboard "walk every page" queries: {@code RestApiUtil.getAllPagesForCurrentUser}
 * fetches a single page when the URL already carries {@code _getpagesoffset}, so these URLs must
 * carry only {@code _count} and let the paging loop append the offset itself.
 */
class SkDashboardQueryConstantsTest {

    private static final String OFFSET_KEY = "_getpagesoffset";

    @Test
    void encounterByVillageAndDateQueryDoesNotPreemptPaging() {
        String url = String.format(Constants.ENCOUNTER_BY_VILLAGE_AND_DATE_QUERY, "v|1", "2026-01-01", "2026-01-31",
                Constants.SK_DASHBOARD_COUNT_PAGE_SIZE);
        Assertions.assertFalse(url.contains(OFFSET_KEY));
        Assertions.assertTrue(url.contains("_count=" + Constants.SK_DASHBOARD_COUNT_PAGE_SIZE));
    }

    @Test
    void encounterByVillageAllPagesQueryDoesNotPreemptPaging() {
        String url = String.format(Constants.ENCOUNTER_BY_VILLAGE_ALL_PAGES_QUERY, "v|1",
                Constants.SK_DASHBOARD_COUNT_PAGE_SIZE);
        Assertions.assertFalse(url.contains(OFFSET_KEY));
        Assertions.assertTrue(url.contains("_count=" + Constants.SK_DASHBOARD_COUNT_PAGE_SIZE));
    }

    @Test
    void groupByVillageQueryDoesNotPreemptPaging() {
        String url = String.format(Constants.GROUP_BY_VILLAGE_QUERY, "v|1", Constants.SK_DASHBOARD_COUNT_PAGE_SIZE);
        Assertions.assertFalse(url.contains(OFFSET_KEY));
        Assertions.assertTrue(url.contains("_count=" + Constants.SK_DASHBOARD_COUNT_PAGE_SIZE));
    }
}
