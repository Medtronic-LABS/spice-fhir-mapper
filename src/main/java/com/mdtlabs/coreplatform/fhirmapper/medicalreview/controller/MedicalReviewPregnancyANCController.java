package com.mdtlabs.coreplatform.fhirmapper.medicalreview.controller;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewPregnancySummaryDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ObservationDTO;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.MedicalReviewPregnancyANCService;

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
@RequestMapping(value = "/pregnancy-anc")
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
    @PostMapping("/save-weight")
    public ResponseEntity<FhirResponseDTO> saveWeight(@RequestBody ObservationDTO observationDTO) {
        return medicalReviewService.createValueObservation(observationDTO);
    }

    /**
     * Endpoint for saving blood pressure observations.
     * This method handles HTTP POST requests to save blood pressure observations.
     * It receives an observation DTO containing blood pressure data in the request body.
     *
     * @param observationDTO The observation DTO containing blood pressure data to be saved.
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */
    @PostMapping("/save-bp")
    public ResponseEntity<FhirResponseDTO> saveBP(@RequestBody ObservationDTO observationDTO) {
        return medicalReviewService.createValueObservation(observationDTO);
    }

    /**
     * Endpoint for saving medical review data.
     * This method handles HTTP POST requests to save medical review data.
     * It receives a medical review DTO containing the medical review data in the request body.
     *
     * @param medicalReviewDTO The medical review DTO containing the medical review data to be saved.
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */
    @PostMapping("/save-medicalreview")
    public MedicalReviewDTO saveMedicalReview(@RequestBody MedicalReviewDTO medicalReviewDTO) {
        return medicalReviewService.createMedicalReview(medicalReviewDTO);
    }

    /**
     * Endpoint for getting patient status based on medical review data.
     * This method handles HTTP POST requests to get patient status based on medical review data.
     * It receives a medical review DTO containing the data in the request body.
     *
     * @param medicalReviewDTO The medical review DTO containing the data to determine patient status.
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */
    @PostMapping("/patient-status")
    public ResponseEntity<FhirResponseDTO> getPatientStatus(@RequestBody MedicalReviewDTO medicalReviewDTO) {
        return medicalReviewService.addPatientReference(medicalReviewDTO);
    }

    /**
     * POST endpoint to retrieve pregnancy summary details for antenatal care.
     *
     * @param id The unique identifier for the medical review.
     * @return MedicalReviewPregnancySummaryDetailsDTO containing pregnancy summary details.
     */
    @PostMapping("/pregnancy-anc-summary")
    public MedicalReviewPregnancySummaryDetailsDTO getMedicalReviewDetails(String id) {
        return medicalReviewService.getMedicalReviewDetails(id);
    }
}
