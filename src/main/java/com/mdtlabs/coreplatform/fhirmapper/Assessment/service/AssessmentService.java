package com.mdtlabs.coreplatform.fhirmapper.Assessment.service;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * <p>
 * This class is a service class to perform operation on Assessment
 * operations.
 * </p>
 *
 * @author Nandhakumar karthikeyan created on Feb 05, 2024
 */
public interface AssessmentService {

    /**
     * Create Assessment For the patient
     *
     * @param assessmentDTO assessment Details
     * @return AssessmentResponse
     */
    public ResponseEntity<FhirResponseDTO> createAssessment(@RequestBody AssessmentDTO assessmentDTO);

}
