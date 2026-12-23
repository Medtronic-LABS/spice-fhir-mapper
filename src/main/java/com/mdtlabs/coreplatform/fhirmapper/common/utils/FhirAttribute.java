package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import com.mdtlabs.coreplatform.fhirmapper.common.FhirExtensionConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;

/**
 * An attribute that used to be stored as a FHIR {@code identifier} and is moving to an extension
 * (UHIS-2960). Each entry knows its legacy identifier system, its extension URL, its value type and
 * the rollout phase that switches its writes to the extension.
 */
public enum FhirAttribute {

    OBSERVATION_ENCOUNTER_TYPE(FhirIdentifierConstants.TYPE_SYSTEM_URL,
            FhirExtensionConstants.OBSERVATION_ENCOUNTER_TYPE_EXTENSION_URL, ValueKind.STRING, 1),
    VILLAGE_NAME(FhirIdentifierConstants.VILLAGE_NAME_SYSTEM_URL,
            FhirExtensionConstants.VILLAGE_NAME_EXTENSION_URL, ValueKind.STRING, 1),
    UPDATED_AT(FhirIdentifierConstants.UPDATED_AT_SYSTEM_URL,
            FhirExtensionConstants.UPDATED_AT_EXTENSION_URL, ValueKind.STRING, 1),
    MARITAL_STATUS(FhirIdentifierConstants.MARITAL_STATUS_SYSTEM_URL,
            FhirIdentifierConstants.MARITAL_STATUS_EXTENSION_URL, ValueKind.STRING, 1),
    DISABILITY(FhirIdentifierConstants.DISABILITY_SYSTEM_URL,
            FhirIdentifierConstants.DISABILITY_EXTENSION_URL, ValueKind.STRING, 1),
    CLOSED_REASON(FhirIdentifierConstants.PATIENT_CURRENT_STATUS_CLOSED_REASON,
            FhirExtensionConstants.CLOSED_REASON_EXTENSION_URL, ValueKind.STRING, 1),
    DISABILITY_PERSONS_COUNT(FhirIdentifierConstants.DISABILITY_PERSONS_COUNT_SYSTEM_URL,
            FhirExtensionConstants.DISABILITY_PERSONS_COUNT_EXTENSION_URL, ValueKind.INTEGER, 1),
    CREATED_AT(FhirIdentifierConstants.CREATED_AT_SYSTEM_URL,
            FhirExtensionConstants.CREATED_AT_EXTENSION_URL, ValueKind.STRING, 2),
    MODIFIED_TIME(FhirIdentifierConstants.MODIFIED_DATE_SYSTEM_URL,
            FhirExtensionConstants.MODIFIED_TIME_EXTENSION_URL, ValueKind.STRING, 2),
    IS_HOUSEHOLD_HEAD(FhirIdentifierConstants.IS_HOUSEHOLD_HEAD_SYSTEM_URL,
            FhirExtensionConstants.IS_HOUSEHOLD_HEAD_EXTENSION_URL, ValueKind.BOOLEAN, 2),
    HOUSEHOLD_REFERENCE_ID(FhirIdentifierConstants.HOUSEHOLD_REFERENCE_ID_SYSTEM_URL,
            FhirExtensionConstants.HOUSEHOLD_REFERENCE_ID_EXTENSION_URL, ValueKind.STRING, 2),
    HOUSEHOLD_TYPE(FhirIdentifierConstants.HOUSEHOLD_TYPE_SYSTEM_URL,
            FhirExtensionConstants.HOUSEHOLD_TYPE_EXTENSION_URL, ValueKind.STRING, 2),
    MONTHLY_INCOME(FhirIdentifierConstants.MONTHLY_INCOME_SYSTEM_URL,
            FhirExtensionConstants.MONTHLY_INCOME_EXTENSION_URL, ValueKind.DECIMAL, 2),
    HOUSEHOLD_HEAD_OCCUPATION(FhirIdentifierConstants.HOUSEHOLD_HEAD_OCCUPATION_SYSTEM_URL,
            FhirExtensionConstants.HOUSEHOLD_HEAD_OCCUPATION_EXTENSION_URL, ValueKind.STRING, 2);

    /** FHIR value[x] type used for the extension. */
    public enum ValueKind { STRING, INTEGER, DECIMAL, BOOLEAN }

    private final String legacySystem;
    private final String extensionUrl;
    private final ValueKind kind;
    private final int phase;

    FhirAttribute(String legacySystem, String extensionUrl, ValueKind kind, int phase) {
        this.legacySystem = legacySystem;
        this.extensionUrl = extensionUrl;
        this.kind = kind;
        this.phase = phase;
    }

    public String getLegacySystem() {
        return legacySystem;
    }

    public String getExtensionUrl() {
        return extensionUrl;
    }

    public ValueKind getKind() {
        return kind;
    }

    public int getPhase() {
        return phase;
    }
}
