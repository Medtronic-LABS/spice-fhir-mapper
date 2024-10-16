package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Encounter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FhirUtilsTest {

    @InjectMocks
    FhirUtils fhirUtils;

    @Test
    void getFhirIdsFromResponse() {
        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        Map<String, Object> fhirRes = new HashMap<>();
        Map<String, Object> res = new HashMap<>();

        fhirResponseDTO.setEntry(new ArrayList<>());
        fhirUtils.getFhirIdsFromResponse(fhirResponseDTO);

        fhirResponseDTO.setEntry(List.of(fhirRes));
        fhirUtils.getFhirIdsFromResponse(fhirResponseDTO);

        res.put(Constants.STATUS, Constants.CREATED);
        res.put(Constants.LOCATION, "one/two");
        fhirRes.put(Constants.RESPONSE, res);
        fhirResponseDTO.setEntry(List.of(fhirRes));
        fhirUtils.getFhirIdsFromResponse(fhirResponseDTO);

    }

    @Test
    void getClient() {
        fhirUtils.getClient("", "", "");
    }

    @Test
    void getFhirValidationResult() {
        fhirUtils.getFhirValidationResult(new Encounter());
    }

    @Test
    void setBundle() {
        fhirUtils.setBundle("url", "value", Bundle.HTTPVerb.POST, new Encounter(), new Bundle(), new ProvenanceDTO());
        fhirUtils.setBundle("url", "value", Bundle.HTTPVerb.POST, new Encounter(), new Bundle());

    }

    @Test
    void setBundleUsingId() {
        fhirUtils.setBundleUsingId("url", "value", Bundle.HTTPVerb.POST, new Encounter(), new Bundle(), new ProvenanceDTO());
    }

    @Test
    void testSetBundle() {
    }

    @Test
    void setCreatedBy() {
    }

    @Test
    void getIdFromHistoryUrl() {
    }

    @Test
    void getIdFromReference() {
    }

    @Test
    void getIdFromResourceUrl() {
    }

    @Test
    void getUniqueId() {
    }

    @Test
    void getFhirCodes() {
    }

    @Test
    void initiateCodesMap() {
    }

    @Test
    void initiateMap() {
    }

    @Test
    void getCodeDetails() {
    }

    @Test
    void getFhirBaseUrl() {
    }

    @Test
    void setCodes() {
    }

    @Test
    void getText() {
    }

    @Test
    void getFhirDateString() {
    }

    @Test
    void testToString() {
    }

    @Test
    void createCodeableConcept() {
    }

    @Test
    void convertPregnancyType() {
    }

    @Test
    void getFhirIdentifierUrl() {
    }
}