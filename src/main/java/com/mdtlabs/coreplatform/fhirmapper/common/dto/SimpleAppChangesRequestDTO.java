package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.time.Instant;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p>
 * A change search of simple-app-service's sweep or backfill: the current versions of one resource type in one partition written at or after {@code since} (and before {@code before}), optionally filtered by code.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SimpleAppChangesRequestDTO {

    private Integer partitionId;

    private String resourceType;

    private Instant since;

    /** Exclusive upper bound; null for none. */
    private Instant before;

    /** Ids already handled whose {@code meta.lastUpdated} equals {@code since}. */
    private List<String> skipIds;

    /** {@code system|code} filters (an Observation is kept when it has one of them); null for none. */
    private List<String> codes;

    /** Keep only resources that have a code (a Condition without a diagnosis code is never sent). */
    private boolean requireCode;

    private Integer limit;
}
