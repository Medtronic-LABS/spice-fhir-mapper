package com.mdtlabs.coreplatform.fhirmapper.common;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Pins the PNC within-72-hours day window and the member encounter searches used by the SK dashboard, and the SPICE
 * link lookup and SimpleApp sync constants (UHIS-3461).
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

    @Test
    void theSpiceLinkLookupStaysBelowTheMeasuredSearchLimit() {
        Assertions.assertTrue(Constants.SPICE_LINK_LOOKUP_BATCH_SIZE < 31);
        Assertions.assertTrue(Constants.SPICE_LINK_MEMBERS_BY_BASE_ENTITY_IDS.contains("_revinclude=Patient:link"));
        Assertions.assertTrue(Constants.SPICE_LINK_MEMBERS_BY_BASE_ENTITY_IDS.contains("_sort=_id"));
        Assertions.assertTrue(Constants.SPICE_LINK_LIVE_ORGANIZATIONS.startsWith("Organization?_id="));
        Assertions.assertEquals("/members-by-id", Constants.SPICE_LINK_MEMBERS_PATH);
        Assertions.assertTrue(Constants.SPICE_LINK_MEMBERS_BY_IDS.startsWith("RelatedPerson?_id="));
        Assertions.assertTrue(Constants.SPICE_LINK_MEMBERS_BY_IDS.contains("_revinclude=Patient:link"));
        Assertions.assertFalse(Constants.SPICE_LINK_MEMBERS_BY_IDS.contains("active="), "an inactive member is reported, not hidden");
    }

    @Test
    void theSimpleAppSyncLiteralsMatchTheContract() {
        Assertions.assertEquals("/simpleapp-sync", Constants.SIMPLEAPP_SYNC_BASE_PATH);
        Assertions.assertEquals("DEFAULT", Constants.SIMPLEAPP_SYNC_DEFAULT_TENANT);
        Assertions.assertTrue(Constants.SIMPLEAPP_SYNC_TYPE.matcher("MedicationRequest").matches());
        Assertions.assertFalse(Constants.SIMPLEAPP_SYNC_TYPE.matcher("Patient?x=1").matches());
        Assertions.assertTrue(Constants.SIMPLEAPP_SYNC_ID.matcher("simpleapp-49-condition").matches());
        Assertions.assertFalse(Constants.SIMPLEAPP_SYNC_ID.matcher("6/0").matches());
        Assertions.assertTrue(Constants.SIMPLEAPP_SYNC_CODE.matcher("http://loinc.org|85354-9").matches());
        Assertions.assertFalse(Constants.SIMPLEAPP_SYNC_CODE.matcher("85354-9").matches());
        Assertions.assertEquals("actor", Constants.SIMPLEAPP_SYNC_PATIENT_PARAMS.get("Appointment"));
        Assertions.assertEquals("id,meta", Constants.SIMPLEAPP_SYNC_ELEMENTS);
        Assertions.assertEquals("id,meta,code,clinicalStatus,verificationStatus", Constants.SIMPLEAPP_SYNC_CODED_ELEMENTS);
        Assertions.assertFalse(Constants.SIMPLEAPP_SYNC_CHANGES_SEARCH.contains(":missing"));
        Assertions.assertFalse(Constants.SIMPLEAPP_SYNC_PATIENT_RECORDS_SEARCH.contains(":missing"));
    }

    @Test
    void theSimpleAppCallerChecks_coverBothPathTrees_andSubscriptionsMatchSimpleAppService() {
        Assertions.assertEquals("/simpleapp-sync/**", Constants.SIMPLEAPP_SYNC_PATHS);
        Assertions.assertEquals("/spice-link/**", Constants.SPICE_LINK_PATHS);
        Assertions.assertEquals("${app.simpleapp-sync.hook-base-url:}", Constants.SIMPLEAPP_SYNC_PROP_HOOK_BASE_URL);
        Assertions.assertTrue(Constants.SIMPLEAPP_SYNC_PROP_RESOURCE_TYPES.endsWith(":Patient,Observation,Condition,Appointment,"
                + "MedicationRequest,Encounter,Medication}"));
        Assertions.assertFalse(Constants.SIMPLEAPP_SYNC_PROP_RESOURCE_TYPES.contains("Organization"));
        Assertions.assertEquals("simpleapp-", Constants.SIMPLEAPP_SYNC_SUBSCRIPTION_ID_PREFIX);
        Assertions.assertEquals("X-SimpleApp-Hook-Token", Constants.SIMPLEAPP_SYNC_HOOK_TOKEN_HEADER);
    }
}
