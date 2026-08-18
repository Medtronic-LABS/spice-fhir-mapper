package com.mdtlabs.coreplatform.fhirmapper.common.constants;

import java.util.Set;

/**
 * <p>
 * Resource-type classification for HAPI FHIR DB Partition Mode (UHIS-1882/UHIS-1883): every
 * write must land on the district partition (clinical data) or the shared {@code DEFAULT}
 * partition (master/reference data).
 * </p>
 * <p>
 * {@link #MASTER_DATA_RESOURCE_TYPES} is a verbatim port of the backfill list in fhir-server's
 * Flyway migration {@code V2026_08_02_000__Partition_Mode_Composite_Keys.sql}. The two repos
 * have no shared source of truth for this list - if that migration's list changes, update this
 * one by hand.
 * </p>
 */
public final class FhirPartitionConstants {

    // Location is deliberately excluded: every Location fhir-mapper creates (household address,
    // assessment/encounter GPS) belongs to exactly one district, so it's clinical data and must
    // route to the district partition like Patient/Group/Encounter, not the shared DEFAULT one.
    public static final Set<String> MASTER_DATA_RESOURCE_TYPES = Set.of(
            "Practitioner", "PractitionerRole", "Organization", "HealthcareService",
            "CodeSystem", "ValueSet", "ConceptMap", "NamingSystem", "StructureDefinition",
            "StructureMap", "SearchParameter", "OperationDefinition", "CompartmentDefinition",
            "CapabilityStatement", "TerminologyCapabilities", "ImplementationGuide");

    /** HAPI partition name for shared/master-data resources (partition_id = 0). */
    public static final String DEFAULT_PARTITION = "DEFAULT";

    private FhirPartitionConstants() {
    }
}
