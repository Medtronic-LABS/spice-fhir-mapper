package com.mdtlabs.coreplatform.fhirmapper.medicalreview.controller;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewPregnancySummaryDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ObservationDTO;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.MedicalReviewPregnancyANCService;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 * Controller class for managing medical reviews related to pregnancy ANC (Antenatal Care).
 * This controller is responsible for handling HTTP requests related to pregnancy ANC medical reviews.
 * </p>
 *
 * @author Nanthinee sugumar created on Mar 27, 2024
 */

@RestController
@RequestMapping(value = "/medical-review")
@Validated
public class MedicalReviewPregnancyANCController {

    @Autowired
    private MedicalReviewPregnancyANCService medicalReviewService;

    /**
     * Endpoint for saving weight observations.
     * This method handles HTTP POST requests to save weight observations.
     * It receives an observation DTO containing weight data in the request body.
     *
     * @param observationDTO The observation DTO containing weight data to be saved.
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */
    @PostMapping("/anc-pregnancy/create-weight-bp")
    public ResponseEntity<FhirResponseDTO> createWeightAndBp(@RequestBody ObservationDTO observationDTO) {
        return medicalReviewService.createValueObservation(observationDTO);
    }

    /**
     * Endpoint for saving medical review data.
     * This method handles HTTP POST requests to save medical review data.
     * It receives a medical review DTO containing the medical review data in the request body.
     *
     * @param requestDTO The medical review DTO containing the medical review data to be saved.
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */
    @PostMapping("/anc-pregnancy/create")
    public MedicalReviewDTO createGeneralMedicalReview(@RequestBody MedicalReviewDTO requestDTO) {
        return medicalReviewService.createMedicalReview(requestDTO);
    }

    /**
     * POST endpoint to retrieve pregnancy summary details for antenatal care.
     *
     * @param requestDTO The unique identifier for the medical review.
     * @return MedicalReviewPregnancySummaryDetailsDTO containing pregnancy summary details.
     */
    @PostMapping("/anc-pregnancy/details")
    public MedicalReviewPregnancySummaryDetailsDTO getMedicalReviewDetails(@RequestBody RequestDTO requestDTO) {
        return medicalReviewService.getPregnancyMedicalReviewDetails(requestDTO.getId());
    }
}
