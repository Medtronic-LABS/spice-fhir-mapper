package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p>
 * One patient (logical id, no {@code Patient/} prefix), in a partition or across partitions.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SimpleAppPatientRequestDTO {

    /** Null: across partitions. */
    private Integer partitionId;

    private String patientId;
}
