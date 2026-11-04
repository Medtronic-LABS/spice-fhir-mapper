package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class DashboardDetailsTest {

    @Test
    void encounterCountsRoundTrip() {
        DashboardDetails details = new DashboardDetails();
        details.setRegistered(12);
        details.setMedicalReview(4);

        Assertions.assertEquals(12, details.getRegistered());
        Assertions.assertEquals(4, details.getMedicalReview());
        Assertions.assertEquals(0, details.getScreened());
    }

    @Test
    void diagnosisCountsRoundTripAndDefaultToZero() {
        DashboardDetails details = new DashboardDetails();
        Assertions.assertEquals(0, details.getHypertensionOnly());
        Assertions.assertEquals(0, details.getDiabetesOnly());
        Assertions.assertEquals(0, details.getHypertensionAndDiabetes());

        details.setHypertensionOnly(15);
        details.setDiabetesOnly(10);
        details.setHypertensionAndDiabetes(5);

        Assertions.assertEquals(15, details.getHypertensionOnly());
        Assertions.assertEquals(10, details.getDiabetesOnly());
        Assertions.assertEquals(5, details.getHypertensionAndDiabetes());
    }

    @Test
    void diagnosisCountsAreSerializedUnderTheirApiNames() throws Exception {
        DashboardDetails details = new DashboardDetails();
        details.setHypertensionOnly(15);
        details.setDiabetesOnly(10);
        details.setHypertensionAndDiabetes(5);

        JsonNode json = new ObjectMapper().valueToTree(details);

        Assertions.assertEquals(15, json.get("hypertensionOnly").asLong());
        Assertions.assertEquals(10, json.get("diabetesOnly").asLong());
        Assertions.assertEquals(5, json.get("hypertensionAndDiabetes").asLong());
        Assertions.assertFalse(json.has("bothConditions"));
    }
}
