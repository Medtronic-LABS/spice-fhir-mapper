package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p>
 * A patient's Conditions, MedicationRequests and Appointments to look up.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SimpleAppPatientRecordsRequestDTO {

    private Integer partitionId;

    private String patientId;

    private List<String> resourceTypes;

    /** Leave out Conditions that are not a current, coded diagnosis. */
    private boolean requireCodedConditions;
}
