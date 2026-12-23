package com.mdtlabs.coreplatform.fhirmapper.common;

import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;

/**
 * <p>
 * Extension URLs for attributes moved out of FHIR {@code identifier} (UHIS-2960).
 * </p>
 * <p>
 * Rule: {@code identifier} holds only business IDs and search keys; every other attribute is an
 * extension (or a native FHIR element). URLs follow the existing pattern
 * {@code BASE_URL + "fhir/StructureDefinition/<name>"} (see {@link FhirIdentifierConstants#IS_PREGNANT_EXTENSION_URL}).
 * Read and write these only through {@link com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirAttributes}.
 * </p>
 */
public final class FhirExtensionConstants {

    private static final String STRUCTURE_DEFINITION = "fhir/StructureDefinition/";

    // Phase 1 (UHIS-3089)
    /** Encounter type copied onto a vital Observation (was identifier {@code <base>type}). */
    public static final String OBSERVATION_ENCOUNTER_TYPE_EXTENSION_URL = url("observation-encounter-type");
    public static final String VILLAGE_NAME_EXTENSION_URL = url("village-name");
    /** Client-supplied update time, epoch millis as valueString (FHIR valueInteger is 32-bit). */
    public static final String UPDATED_AT_EXTENSION_URL = url("updated-at");
    public static final String CLOSED_REASON_EXTENSION_URL = url("closed-reason");
    public static final String DISABILITY_PERSONS_COUNT_EXTENSION_URL = url("disability-persons-count");

    // Phase 2 (UHIS-2964)
    /** Client creation time, epoch millis as valueString (household Group and member RelatedPerson). */
    public static final String CREATED_AT_EXTENSION_URL = url("created-at");
    /** Server modification time, epoch millis as valueString (household Group and member RelatedPerson). */
    public static final String MODIFIED_TIME_EXTENSION_URL = url("modified-time");
    public static final String IS_HOUSEHOLD_HEAD_EXTENSION_URL = url("is-household-head");
    public static final String HOUSEHOLD_REFERENCE_ID_EXTENSION_URL = url("household-reference-id");
    public static final String HOUSEHOLD_TYPE_EXTENSION_URL = url("household-type");
    public static final String MONTHLY_INCOME_EXTENSION_URL = url("monthly-income");
    public static final String HOUSEHOLD_HEAD_OCCUPATION_EXTENSION_URL = url("household-head-occupation");

    private FhirExtensionConstants() {
    }

    private static String url(String name) {
        return StringUtil.concatString(FhirIdentifierConstants.BASE_URL, STRUCTURE_DEFINITION, name);
    }
}
