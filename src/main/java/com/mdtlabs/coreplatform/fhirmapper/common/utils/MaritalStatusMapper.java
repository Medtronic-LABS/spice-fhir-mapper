package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;

/**
 * Maps marital status string values to FHIR CodeableConcept using v3-MaritalStatus.
 * Shared by FhirAssessmentMapper and PatientConverter to avoid duplicate code.
 */
public final class MaritalStatusMapper {

    private static final String V3_MARITAL_STATUS_SYSTEM = "http://terminology.hl7.org/CodeSystem/v3-MaritalStatus";

    private MaritalStatusMapper() {
    }

    /**
     * Maps marital status string (married, single, unmarried, or other) to FHIR CodeableConcept.
     *
     * @param maritalStatus the marital status string; null or blank returns null
     * @return CodeableConcept with v3-MaritalStatus coding, or null if input is blank
     */
    public static CodeableConcept toCodeableConcept(String maritalStatus) {
        if (StringUtils.isBlank(maritalStatus)) {
            return null;
        }
        String code;
        String display;
        switch (maritalStatus.toLowerCase()) {
            case "married" -> {
                code = "M";
                display = "Married";
            }
            case "single" -> {
                code = "S";
                display = "Single";
            }
            case "unmarried" -> {
                code = "U";
                display = "Unmarried";
            }
            default -> {
                code = maritalStatus;
                display = maritalStatus;
            }
        }
        CodeableConcept concept = new CodeableConcept();
        concept.addCoding(new Coding(V3_MARITAL_STATUS_SYSTEM, code, display));
        concept.setText(display);
        return concept;
    }
}
