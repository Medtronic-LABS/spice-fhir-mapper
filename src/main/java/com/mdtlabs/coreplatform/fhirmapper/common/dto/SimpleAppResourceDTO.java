package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.time.Instant;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p>
 * The current version of a resource: FOUND (with the resource as FHIR JSON), NOT_FOUND or DELETED.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SimpleAppResourceDTO {

    private String status;

    private Long version;

    private Instant lastUpdated;

    /** The {@code meta.lastUpdated} of version 1; null when unknown. */
    private Instant createdAt;

    /** The resource as FHIR JSON, as fhir-server returned it. */
    private String resource;
}
