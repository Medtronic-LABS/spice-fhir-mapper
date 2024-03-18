package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for Request entity.
 * </p>
 *
 */
@Data
public class RequestDTO {

    private String villageName;

    private String patientStatus;

    private String assessmentType;

    private String patientId;

    private String ticketId;

    private ProvenanceDTO provenance;

}
