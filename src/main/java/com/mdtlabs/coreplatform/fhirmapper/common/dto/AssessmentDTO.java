package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.Date;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for AssessmentDTO entity.
 * </p>
 *
 * @author Nandhakumar karthikeyan Created on Feb 05, 2024.
 */
@Data
public class AssessmentDTO {

    private String id;

    private String householdId;

    private String assessmentType;

    private String patientStatus;

    private AssessmentDetailsDTO assessmentDetails;

    private String patientId;

    private String patientReference;

    private String memberId;

    private Date startTime;

    private Date endTime;

    private boolean referred;

    private String referredReasons;

    private Long visitNumber;

    private ProvenanceDTO provenance;

    private Double latitude;

    private Double longitude;

    private SummaryDTO summary;

    public EncounterDetailsDTO getEncounter() {
        EncounterDetailsDTO encounterDetailsDTO = new EncounterDetailsDTO();
        encounterDetailsDTO.setId(this.id);
        encounterDetailsDTO.setLatitude(this.latitude);
        encounterDetailsDTO.setLongitude(this.longitude);
        encounterDetailsDTO.setHouseholdId(this.householdId);
        encounterDetailsDTO.setEndTime(this.endTime);
        encounterDetailsDTO.setStartTime(this.startTime);
        encounterDetailsDTO.setProvenance(this.provenance);
        encounterDetailsDTO.setReferred(this.referred);
        encounterDetailsDTO.setPatientReference(this.patientReference);
        encounterDetailsDTO.setVisitNumber(this.visitNumber);
        encounterDetailsDTO.setMemberId(this.memberId);
        return encounterDetailsDTO;
    }

}