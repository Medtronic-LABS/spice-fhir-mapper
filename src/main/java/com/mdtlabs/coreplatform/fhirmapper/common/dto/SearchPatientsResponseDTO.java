package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import lombok.Data;

import java.util.List;

@Data
public class SearchPatientsResponseDTO {
    private List<PatientDetailsResponseDTO> patientList;
    private String referencePatientId;
}
