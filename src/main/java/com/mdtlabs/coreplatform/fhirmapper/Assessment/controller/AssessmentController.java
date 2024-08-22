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
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralTicketDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;

/**
 * Controller for handling assessment-related operations.
 * <p>
 * This controller provides endpoints for creating assessments and managing TB workflows.
 * It leverages the {@link AssessmentService} for the business logic associated with each operation.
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
     * Endpoint for creating a new assessment for a patient.
     * <p>
     * Accepts assessment details in the form of {@link AssessmentDTO} and delegates to
     * {@link AssessmentService#createAssessment(AssessmentDTO)} for processing.
     * </p>
     *
     * @param assessmentDTO The assessment details.
     * @return The created {@link AssessmentDTO} with populated identifiers and status.
     */
    @PostMapping("/create")
    public AssessmentDTO createAssessment(@RequestBody AssessmentDTO assessmentDTO) {
        return assessmentService.createAssessment(assessmentDTO);
    }

    /**
     * Endpoint for saving TB workflow information.
     * <p>
     * Accepts TB assessment details and delegates to {@link AssessmentService#createTB(AssessmentDTO)}
     * for creation and management of TB-specific workflows.
     * </p>
     *
     * @param assessmentDTO The TB assessment details.
     * @return A {@link ResponseEntity} indicating the outcome of the operation.
     */
    @PostMapping("/tb/create")
    public ResponseEntity createTB(@RequestBody AssessmentDTO assessmentDTO) {
        return assessmentService.createTB(assessmentDTO);
    }

	/**
	 * <p>
	 * This is a Java function that creates an assessment and returns a success response with the
	 * created assessment information.
	 * </p>
	 *
	 * @param assessmentDTO {@link AssessmentDTO} assessment dto is given
	 * @return {@link AssessmentDTO} AssessmentDto Entity is returned
	 */
	@PostMapping("/ncd/create")
	public AssessmentDTO createNcdAssessment(@RequestBody AssessmentDTO assessmentDTO) {
		return assessmentService.createNcdAssessment(assessmentDTO);
	}

}
