package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p>
 * A read of one resource for simple-app-service's worker; without a partition it is looked up across partitions.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SimpleAppResourceRequestDTO {

    /** Null: look the resource up across partitions. */
    private Integer partitionId;

    private String resourceType;

    private String id;

    /** Also read version 1 for the creation time. */
    private boolean withCreationTime;
}
