package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.Set;
import java.util.TreeSet;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Pins the PO/FO dashboard response contract. Consumers key off these exact JSON names, so a rename
 * (or a reintroduced misspelling) must be a deliberate, test-visible change.
 */
class PractitionerDashboardCountDTOTest {

    @Test
    void serializesTheAgreedFieldNames() {
        JsonNode json = new ObjectMapper().valueToTree(new PractitionerDashboardCountDTO());

        Set<String> fieldNames = new TreeSet<>();
        json.fieldNames().forEachRemaining(fieldNames::add);

        Assertions.assertEquals(new TreeSet<>(Set.of(
                "ncdScreening", "ncdReferred", "ncdFollowUpAssessment", "totalNcdServices", "linkedToCare",
                "totalEyeScreening", "glassesSold", "cataractScreening", "ncdServicesInCataractCamp",
                "patientsReferredForOperation")), fieldNames);
    }
}
