package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.Date;
import java.util.List;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for GeneralMedical Details.
 * </p>
 *
 * @author Nandhakumar karthikeyan Created on Mar 20, 2024.
 */
@Data
public class GeneralMedicalReviewDTO {

    private String id;

    private List<String> presentingComplaints;

    private String presentingComplaintsNotes;

    private List<String> systemicExaminations;

    private String systemicExaminationsNotes;

    private String clinicalNotes;

    private String patientReference;

    private String patientId;

    private boolean referred;

    private String memberId;

    private Date startTime;

    private Date endTime;

    private ProvenanceDTO provenance;

    private Double latitude;

    private Double longitude;

    public EncounterDetailsDTO getEncounter() {
        EncounterDetailsDTO  encounterDetailsDTO = new EncounterDetailsDTO();
        encounterDetailsDTO.setId(this.id);
        encounterDetailsDTO.setLatitude(this.latitude);
        encounterDetailsDTO.setLongitude(this.longitude);
        encounterDetailsDTO.setEndTime(this.endTime);
        encounterDetailsDTO.setStartTime(this.startTime);
        encounterDetailsDTO.setProvenance(this.provenance);
        encounterDetailsDTO.setReferred(this.referred);
        encounterDetailsDTO.setPatientReference(this.patientReference);
        encounterDetailsDTO.setMemberId(this.memberId);
        encounterDetailsDTO.setPatientReference(this.patientReference);
        return encounterDetailsDTO;
    }

}
