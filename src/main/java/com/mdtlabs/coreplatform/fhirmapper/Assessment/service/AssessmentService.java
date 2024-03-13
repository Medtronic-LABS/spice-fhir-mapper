package com.mdtlabs.coreplatform.fhirmapper.Assessment.service;

import java.util.List;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralTicketDTO;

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

    /**
     * <p>
     * To create TB workflow
     * </p>
     *
     * @param assessmentDto assessment Details
     * @return ResponseEntity - FhirResponseDTO
     */
     public ResponseEntity<FhirResponseDTO> createTB(AssessmentDTO assessmentDto);

    /**
     * Get Patient Referral Ticket by PatientId
     * @param patientId patient Id
     * @param serviceRequestId service Request Id
     * @return List of Tickets
     */
     public List<ReferralTicketDTO> getReferralTicketes(String patientId, String serviceRequestId);

    }
