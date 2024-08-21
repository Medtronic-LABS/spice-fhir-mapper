package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import lombok.Data;

/**
 * This DTO class for Treatment plan.
 *
 * @author Karthick M created on Aug 13, 2024
 */
@Data
public class TreatmentPlanDTO {

    private String memberReference;

    private String patientReference;
 
    private ProvenanceDTO provenance;

    private List<FrequencyDTO> frequencies;

    private String cvdRiskLevel;

    private boolean isPregnancyAnc;

    private boolean isHba1c;

    private boolean isBGDefaultFrequency;

    private FrequencyDTO medicalReviewFrequency;

    private FrequencyDTO bpCheckFrequency;

    private FrequencyDTO bgCheckFrequency;

    private FrequencyDTO hba1cCheckFrequency;

    private FrequencyDTO choCheckFrequency;

    private String carePlanId;

    public List<FrequencyDTO> getMedicalReviewFrequncies(){
        List<FrequencyDTO> frequencies = new ArrayList<>();
        if (!Objects.isNull(this.medicalReviewFrequency)) {
            frequencies.add(this.medicalReviewFrequency);
        }
        if (!Objects.isNull(this.bpCheckFrequency)) {
            frequencies.add(this.bpCheckFrequency);
        }
        if (!Objects.isNull(this.bgCheckFrequency)) {
            frequencies.add(this.bgCheckFrequency);
        }
        if (!Objects.isNull(this.hba1cCheckFrequency)) {
            frequencies.add(this.hba1cCheckFrequency);
        }
        if (!Objects.isNull(this.choCheckFrequency)) {
            frequencies.add(this.choCheckFrequency);
        }
        return frequencies;
    }
}


