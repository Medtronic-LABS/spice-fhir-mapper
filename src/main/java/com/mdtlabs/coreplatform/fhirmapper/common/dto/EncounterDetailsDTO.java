package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.Date;
import java.util.Objects;

import lombok.Data;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;

/**
 * <p>
 * This is a DTO class for Encounter Details entity.
 * </p>
 *
 * @author Nandhakumar karthikeyan Created on Feb 05, 2024.
 */
@Data
public class EncounterDetailsDTO {

    private String id;

    private String patientReference;

    private boolean referred;

    private String memberId;

    private Date startTime;

    private Date endTime;

    private String householdId;

    private ProvenanceDTO provenance;

    private Double latitude;

    private Double longitude;

    private String visitCount;

    public String getPatientReference() {
        if (Objects.nonNull(this.patientReference) && !this.patientReference.contains(Constants.FHIR_RESOURCE_PATIENT)) {
            this.patientReference = Constants.FHIR_RESOURCE_PATIENT + Constants.FORWARD_SLASH + this.patientReference;
        }
        return this.patientReference;
    }

    public String getId() {
        if (!this.id.contains(Constants.FHIR_RESOURCE_ENCOUNTER)) {
            this.id = Constants.FHIR_RESOURCE_ENCOUNTER + Constants.FORWARD_SLASH + this.id;
        }
        return this.id;
    }

}
