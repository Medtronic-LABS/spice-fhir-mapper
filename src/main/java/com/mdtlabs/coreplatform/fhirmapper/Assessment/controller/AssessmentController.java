package com.mdtlabs.coreplatform.fhirmapper.Assessment.controller;


import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.fhirmapper.Assessment.service.AssessmentService;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralTicketDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;

/**
 * <p>
 * This class is a controller class to perform operation on Assessment
 * operations.
 * </p>
 *
 * @author Nandhakumar karthikeyan created on Feb 12, 2024
 */
@RestController
@RequestMapping(value = "/assessment")
@Validated
public class AssessmentController {

    @Autowired
    AssessmentService assessmentService;

    /**
     * Create Assessment For the patient
     *
     * @param assessmentDTO assessment Details
     * @return AssessmentResponse
     */
    @PostMapping("/create")
    public ResponseEntity<FhirResponseDTO> createAssessment(@RequestBody AssessmentDTO assessmentDTO) {
        return assessmentService.createAssessment(assessmentDTO);
    }
    
	/**
	 * <p>
	 * To save TB workflow.
	 * </p>
	 *
	 * @param assessmentDTO
	 * @return ResponseEntity
	 */
	@PostMapping("/tb/create")
	public ResponseEntity createTB(@RequestBody AssessmentDTO assessmentDTO) {
		return assessmentService.createTB(assessmentDTO);
	}

	/**
	 * Get Patient Referral Ticket by PatientId
	 * @param requestDTO patient Id
	 * @return List of Tickets
	 */
	@PostMapping("/referral-tickets")
	public List<ReferralTicketDTO> getReferralTicket(@RequestBody RequestDTO requestDTO) {
		 return assessmentService.getReferralTicketes(requestDTO.getPatientId(), requestDTO.getTicketId());
	}

}
