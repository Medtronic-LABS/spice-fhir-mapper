package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.MetaCodeDetails;
import lombok.Data;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * This is a DTO class for Medical review Details.
 * </p>
 *
 * @author Nanthinee sugumar Created on Mar 27, 2024.
 */
@Data
public class MedicalReviewDTO {

    List<String> pregnancyDetailsDTO;

    List<String> presentingComplaints;

    private String presentingComplaintsNotes;

    List<String> obstetricExamination;

    private Double fundalHeight;

    private Double fetalHeartRate;

    private String obstetricExaminationNotes;

    private String clinicalNotes;

    private Map<String, List<MetaCodeDetails>> codes;

    private boolean referred;

    private String id;

    private String memberId;

    private String patientReference;

    private String encounterReference;

    private String encounter;

    List<PregnancyDetailsDTO> pregnancyDetailsDTOList;

    private ProvenanceDTO provenance;

    private Double latitude;

    private Double longitude;

    private String householdId;

    private String visitCount;

    private Date endTime;

    private Date startTime;

    private String patientId;

    public EncounterDetailsDTO getEncounter() {
        EncounterDetailsDTO encounterDetailsDTO = new EncounterDetailsDTO();
        encounterDetailsDTO.setId(this.id);
        encounterDetailsDTO.setLatitude(this.latitude);
        encounterDetailsDTO.setLatitude(this.longitude);
        encounterDetailsDTO.setHouseholdId(this.householdId);
        encounterDetailsDTO.setEndTime(this.endTime);
        encounterDetailsDTO.setStartTime(this.startTime);
        encounterDetailsDTO.setProvenance(this.provenance);
        encounterDetailsDTO.setReferred(this.referred);
        encounterDetailsDTO.setPatientReference(this.patientReference);
        encounterDetailsDTO.setVisitCount(this.visitCount);
        encounterDetailsDTO.setMemberId(this.memberId);
        return encounterDetailsDTO;
    }
}
