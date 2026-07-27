package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ca.uhn.fhir.context.FhirContext;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Encounter;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FhirUtilsTest {

    @InjectMocks
    FhirUtils fhirUtils;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(fhirUtils, "fhirContext", FhirContext.forR4());
    }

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
    void buildClinicalStatus_active() {
        CodeableConcept result = fhirUtils.buildClinicalStatus(true);

        Assertions.assertEquals(Constants.CLINCAL_STATUS_CODE_ACTIVE, result.getCodingFirstRep().getCode());
        Assertions.assertEquals(Constants.CONDITION_CLINCAL_STATUS_SYSTEM, result.getCodingFirstRep().getSystem());
        Assertions.assertEquals(Constants.CLINCAL_STATUS_DISPLAY_ACTIVE, result.getCodingFirstRep().getDisplay());
        Assertions.assertEquals(FhirConstants.ACTIVE, result.getText());
    }

    @Test
    void buildClinicalStatus_inactive() {
        CodeableConcept result = fhirUtils.buildClinicalStatus(false);

        Assertions.assertEquals(Constants.CLINCAL_STATUS_CODE_INACTIVE, result.getCodingFirstRep().getCode());
        Assertions.assertEquals(Constants.CONDITION_CLINCAL_STATUS_SYSTEM, result.getCodingFirstRep().getSystem());
        Assertions.assertEquals(Constants.CLINCAL_STATUS_DISPLAY_INACTIVE, result.getCodingFirstRep().getDisplay());
        Assertions.assertEquals(FhirConstants.INACTIVE, result.getText());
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
        String originalField = (String) ReflectionTestUtils.getField(FhirUtils.class, "fhirIdentifierUrl");
        try {
            // Seeded/injected value present -> returned as-is.
            ReflectionTestUtils.setField(FhirUtils.class, "fhirIdentifierUrl", "http://mdtlabs.com/");
            Assertions.assertEquals("http://mdtlabs.com/", FhirUtils.getFhirIdentifierUrl());

            // A blank injection must NOT clear an already-resolved value (regression guard for the
            // null-identifier bug: empty config should never wipe the env-resolved base).
            ReflectionTestUtils.invokeMethod(fhirUtils, "setFhirIdentifierUrl", "");
            Assertions.assertEquals("http://mdtlabs.com/", FhirUtils.getFhirIdentifierUrl());

            // A non-blank injection overrides.
            ReflectionTestUtils.invokeMethod(fhirUtils, "setFhirIdentifierUrl", "http://override/");
            Assertions.assertEquals("http://override/", FhirUtils.getFhirIdentifierUrl());
        } finally {
            ReflectionTestUtils.setField(FhirUtils.class, "fhirIdentifierUrl", originalField);
        }
    }

    @Test
    void resolveConfiguredIdentifierUrl_prefersSystemPropertyOverEnv() {
        String originalProperty = System.getProperty("app.fhir-identifier-url");
        try {
            System.setProperty("app.fhir-identifier-url", "http://from-property/");
            // Resolves from a source available at class-load (independent of Spring bean-init order),
            // which is what keeps FhirIdentifierConstants.BASE_URL from freezing to null.
            Assertions.assertEquals("http://from-property/", FhirUtils.resolveConfiguredIdentifierUrl());
        } finally {
            if (originalProperty == null) {
                System.clearProperty("app.fhir-identifier-url");
            } else {
                System.setProperty("app.fhir-identifier-url", originalProperty);
            }
        }
    }
}