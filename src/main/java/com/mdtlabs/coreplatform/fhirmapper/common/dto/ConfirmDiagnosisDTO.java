package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p>
 * This is a DTO class for Diagnosis Details.
 * </p>
 *
 * @author Divya Created on Sep 09, 2024.
 */
@Data
public class ConfirmDiagnosisDTO {

    private String type;

    private String patientReference;

    private String memberReference;

    private String nationalId;

    List<DiagnosisDTO> confirmDiagnosis;

    private String diagnosisNotes;

    private ProvenanceDTO provenanceDTO;

    private Boolean isConfirmDiagnosis;

    private List<Map<String, String>> diagnosis;

    private List<String> mentalHealthLevels;

}