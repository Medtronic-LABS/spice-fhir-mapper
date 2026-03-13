package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.Date;
import java.util.Objects;

import lombok.Data;
import org.hl7.fhir.r4.model.ResourceType;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;

/**
 * <p>
 * This is a DTO class for Referral Details.
 * </p>
 *
 * @author Nandhakumar karthikeyan Created on Mar 20, 2024.
 */
@Data
public class ReferralDetailsDTO {

    private String encounterId;

    private String type;

    private Date nextVisitDate;

    private String householdId;

    private String referredReason;

    private String referredSiteId;

    private String referralFacilityType;

    private String referredClinicianId;

    private String patientReference;

    private Date dateOfDelivery;

    private String patientId;

    private String memberId;

    private String category;

    private boolean referred;

    private boolean autoReferral;

    private ProvenanceDTO provenance;

    private String patientStatus;

    private String currentPatientStatus;

    private String encounterType;

    private String assessmentName;

    private Date dateOfOnset;

    private boolean isTbIMRCompleted;

    private String tbConfirmationStatus;

    private String previousTbStatus;

    private String contactTracingStatus;

    public String getPatientReference() {
        if (Objects.nonNull(this.patientReference) && !this.patientReference.contains(ResourceType.Patient.toString())) {
            this.patientReference = ResourceType.Patient + Constants.FORWARD_SLASH + this.patientReference;
        }
        return this.patientReference;
    }

    public String getEncounterId() {
        if (Objects.nonNull(this.encounterId) && !this.encounterId.contains(ResourceType.Encounter.toString())) {
            this.encounterId = ResourceType.Encounter + Constants.FORWARD_SLASH + this.encounterId;
        }
        return this.encounterId;
    }

    public EncounterDetailsDTO getEncounter() {
        EncounterDetailsDTO encounterDetailsDTO = new EncounterDetailsDTO();
        encounterDetailsDTO.setProvenance(this.provenance);
        encounterDetailsDTO.setMemberId(this.memberId);
        encounterDetailsDTO.setPatientReference(this.patientReference);
        return encounterDetailsDTO;
    }
}
