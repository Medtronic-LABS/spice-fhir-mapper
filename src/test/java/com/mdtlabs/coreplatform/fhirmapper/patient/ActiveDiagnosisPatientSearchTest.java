package com.mdtlabs.coreplatform.fhirmapper.patient;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;

class ActiveDiagnosisPatientSearchTest {

    @Test
    void appendHealthConditionUsesTheActiveDiagnosisIdentifier() {
        String base = "Patient?active=true";

        String hypertension = ActiveDiagnosisPatientSearch.appendHealthCondition(base, "Hypertension");
        String diabetes = ActiveDiagnosisPatientSearch.appendHealthCondition(base, Constants.DIABETES_LOWERCASE);
        String both = ActiveDiagnosisPatientSearch.appendHealthCondition(base, Constants.BOTH_LOWERCASE);

        Assertions.assertEquals(base + diagnosisClause(Constants.HYPERTENSION), hypertension);
        Assertions.assertEquals(base + diagnosisClause(Constants.DIABETES), diabetes);
        Assertions.assertTrue(both.contains(diagnosisClause(Constants.DIABETES)));
        Assertions.assertTrue(both.contains(diagnosisClause(Constants.HYPERTENSION)));
        Assertions.assertTrue(both.indexOf(Constants.DIABETES) < both.indexOf(Constants.HYPERTENSION));
        Assertions.assertEquals(base, ActiveDiagnosisPatientSearch.appendHealthCondition(base, null));
        Assertions.assertEquals(base, ActiveDiagnosisPatientSearch.appendHealthCondition(base, "unknown"));
    }

    @Test
    void encounterFilterMatchesEnrollmentAndNcd() {
        String url = ActiveDiagnosisPatientSearch.appendEncounterTypeFilter("Patient?active=true");

        Assertions.assertTrue(url.contains(Constants.HAS_ENCOUNTER_TYPE_IDENTIFIER));
        Assertions.assertTrue(url.contains(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL
                + Constants.VERTICAL_BAR + Constants.ENROLLMENT));
        Assertions.assertTrue(url.contains(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL
                + Constants.VERTICAL_BAR + Constants.NCD));
    }

    @Test
    void diagnosisCountUrlUsesTheSameScopeForEveryCohort() {
        List<Long> villages = List.of(11L, 22L);

        String hypertension = ActiveDiagnosisPatientSearch.diagnosisPatientCountUrl(villages, Constants.HYPERTENSION_LOWERCASE,
                "2026-10-01T00:00:00", "2026-10-31T23:59:59");
        String diabetes = ActiveDiagnosisPatientSearch.diagnosisPatientCountUrl(villages, Constants.DIABETES_LOWERCASE,
                "2026-10-01T00:00:00", "2026-10-31T23:59:59");
        String both = ActiveDiagnosisPatientSearch.diagnosisPatientCountUrl(villages, Constants.BOTH_LOWERCASE,
                "2026-10-01T00:00:00", "2026-10-31T23:59:59");

        Assertions.assertEquals(withoutDiagnosis(hypertension), withoutDiagnosis(diabetes));
        Assertions.assertEquals(withoutDiagnosis(hypertension), withoutDiagnosis(both));
        for (String url : List.of(hypertension, diabetes, both)) {
            Assertions.assertTrue(url.startsWith(Constants.PATIENT_TOTAL_PARAMS));
            Assertions.assertFalse(url.startsWith("Condition?"));
            Assertions.assertTrue(url.contains(Constants.TOTAL_COUNT_PARAM));
            Assertions.assertTrue(url.contains("active-diagnosis"));
            Assertions.assertFalse(url.contains("clinical-status"));
            Assertions.assertFalse(url.contains("date=ge"));
            Assertions.assertFalse(url.contains("date=le"));
            Assertions.assertFalse(url.contains("participant="));
            Assertions.assertTrue(url.contains(FhirIdentifierConstants.UNION_SYSTEM_URL + Constants.VERTICAL_BAR + "11"));
            Assertions.assertTrue(url.contains(FhirIdentifierConstants.UNION_SYSTEM_URL + Constants.VERTICAL_BAR + "22"));
            Assertions.assertFalse(url.contains(Constants.HAS_ENCOUNTER_TYPE_IDENTIFIER));
            Assertions.assertFalse(url.contains(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL));
        }
        Assertions.assertTrue(hypertension.contains(diagnosisClause(Constants.HYPERTENSION)));
        Assertions.assertFalse(hypertension.contains(diagnosisClause(Constants.DIABETES)));
        Assertions.assertTrue(diabetes.contains(diagnosisClause(Constants.DIABETES)));
        Assertions.assertFalse(diabetes.contains(diagnosisClause(Constants.HYPERTENSION)));
        Assertions.assertTrue(both.contains(diagnosisClause(Constants.DIABETES)));
        Assertions.assertTrue(both.contains(diagnosisClause(Constants.HYPERTENSION)));
    }

    @Test
    void enrollmentDateRangeUsesTheGivenBoundsOnTheEnrollmentAtParameter() {
        String url = ActiveDiagnosisPatientSearch.appendEnrollmentDateRange("Patient?active=true",
                "2026-10-01T00:00:00", "2026-10-31T23:59:59");

        Assertions.assertEquals("Patient?active=true&enrollment-at=ge2026-10-01T00:00:00"
                + "&enrollment-at=le2026-10-31T23:59:59", url);
    }

    @Test
    void diagnosisCountUrlWithARangeLimitsThePopulationByRegistrationDateOnly() {
        List<Long> villages = List.of(11L, 22L);

        for (String condition : List.of(Constants.HYPERTENSION_LOWERCASE, Constants.DIABETES_LOWERCASE,
                Constants.BOTH_LOWERCASE)) {
            String url = ActiveDiagnosisPatientSearch.diagnosisPatientCountUrl(villages, condition,
                    "2026-10-01T00:00:00", "2026-10-31T23:59:59");

            Assertions.assertTrue(url.contains("&enrollment-at=ge2026-10-01T00:00:00"));
            Assertions.assertTrue(url.contains("&enrollment-at=le2026-10-31T23:59:59"));
            Assertions.assertTrue(url.endsWith(Constants.AND + Constants.TOTAL_COUNT_PARAM));
            Assertions.assertTrue(url.contains(FhirIdentifierConstants.UNION_SYSTEM_URL + Constants.VERTICAL_BAR + "22"));
            Assertions.assertFalse(url.contains(Constants.HAS_ENCOUNTER_TYPE_IDENTIFIER));
            Assertions.assertTrue(url.contains("active-diagnosis"));
            Assertions.assertFalse(url.contains("_has:Condition:subject:date"));
            Assertions.assertFalse(url.contains("participant="));
        }
    }

    @Test
    void diagnosisCountUrlWithoutBothBoundsAddsNoDateClause() {
        List<Long> villages = List.of(11L);

        Assertions.assertFalse(ActiveDiagnosisPatientSearch
                .diagnosisPatientCountUrl(villages, Constants.BOTH_LOWERCASE, null, null).contains("enrollment-at"));
        Assertions.assertFalse(ActiveDiagnosisPatientSearch
                .diagnosisPatientCountUrl(villages, Constants.BOTH_LOWERCASE, "2026-10-01T00:00:00", null)
                .contains("enrollment-at"));
        Assertions.assertFalse(ActiveDiagnosisPatientSearch
                .diagnosisPatientCountUrl(villages, Constants.BOTH_LOWERCASE, null, "2026-10-31T23:59:59")
                .contains("enrollment-at"));
    }

    @Test
    void diagnosisCountUrlWithoutADateRangeOmitsTheEncounterGate() {
        List<Long> villages = List.of(11L);

        for (String condition : List.of(Constants.HYPERTENSION_LOWERCASE, Constants.DIABETES_LOWERCASE,
                Constants.BOTH_LOWERCASE)) {
            String url = ActiveDiagnosisPatientSearch.diagnosisPatientCountUrl(villages, condition, null, null);

            Assertions.assertFalse(url.contains(Constants.HAS_ENCOUNTER_TYPE_IDENTIFIER));
            Assertions.assertFalse(url.contains(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL));
            Assertions.assertTrue(url.contains("active-diagnosis"));
            Assertions.assertTrue(url.endsWith(Constants.AND + Constants.TOTAL_COUNT_PARAM));
        }
    }

    @Test
    void diagnosisCountUrlWithARangeStillRejectsAnEmptyVillageScope() {
        List<Long> noVillages = List.of();

        Assertions.assertThrows(IllegalArgumentException.class, () -> ActiveDiagnosisPatientSearch
                .diagnosisPatientCountUrl(noVillages, Constants.BOTH_LOWERCASE, "2026-10-01T00:00:00",
                        "2026-10-31T23:59:59"));
    }

    @Test
    void diagnosisCountUrlRejectsAnEmptyVillageScope() {
        List<Long> noVillages = List.of();
        List<Long> missingScope = null;
        List<Long> oneVillage = List.of(11L);

        Assertions.assertThrows(IllegalArgumentException.class,
                () -> ActiveDiagnosisPatientSearch.diagnosisPatientCountUrl(noVillages, Constants.HYPERTENSION_LOWERCASE,
                        "2026-10-01T00:00:00", "2026-10-31T23:59:59"));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> ActiveDiagnosisPatientSearch.diagnosisPatientCountUrl(missingScope, Constants.DIABETES_LOWERCASE,
                        "2026-10-01T00:00:00", "2026-10-31T23:59:59"));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> ActiveDiagnosisPatientSearch.diagnosisPatientCountUrl(oneVillage, "unknown",
                        "2026-10-01T00:00:00", "2026-10-31T23:59:59"));
    }

    @Test
    void unionIdentifiersMatchThePatientListFormat() {
        List<String> identifiers = ActiveDiagnosisPatientSearch.unionIdentifiers(List.of("11", "22"));

        Assertions.assertEquals(List.of(
                FhirIdentifierConstants.UNION_SYSTEM_URL + Constants.VERTICAL_BAR + "11",
                FhirIdentifierConstants.UNION_SYSTEM_URL + Constants.VERTICAL_BAR + "22"), identifiers);
        Assertions.assertTrue(ActiveDiagnosisPatientSearch.unionIdentifiers(List.of()).isEmpty());
    }

    private String diagnosisClause(String disease) {
        return Constants.HAS_CONDITION_ACTIVE_DIAGNOSIS
                + FhirIdentifierConstants.PATIENT_STATUS_DIAGNOSIS_SYSTEM_URL
                + Constants.VERTICAL_BAR + disease;
    }

    private String withoutDiagnosis(String url) {
        return url.replace(diagnosisClause(Constants.HYPERTENSION), "")
                .replace(diagnosisClause(Constants.DIABETES), "");
    }
}
