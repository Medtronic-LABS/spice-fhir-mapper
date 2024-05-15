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

    private String referredReason;

    private String referredSiteId;

    private String referredClinicianId;

    private String patient;

    private boolean referred;

    private ProvenanceDTO provenance;

    private String patientStatus;

    private String currentPatientStatus;

    public String getPatient() {
        if (Objects.nonNull(this.patient) && !this.patient.contains(String.valueOf(ResourceType.Patient))) {
            this.patient = ResourceType.Patient + Constants.FORWARD_SLASH + this.patient;
        }
        return this.patient;
    }

}
