package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import lombok.Data;

@Data
public class PatientSortRequestDTO {
    
    private boolean isCVDRisk;

    private Boolean isScreeningDueDate;

    private Boolean isLastReviewDate;

    private Boolean isNextReviewDate;
}
