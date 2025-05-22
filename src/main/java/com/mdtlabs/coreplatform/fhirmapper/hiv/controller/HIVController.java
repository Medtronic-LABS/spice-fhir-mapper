package com.mdtlabs.coreplatform.fhirmapper.hiv.controller;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HIVMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HIVMedicalReviewSummaryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HIVScreeningDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HIVScreeningSummaryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ObservationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.OpportunisticInfectionsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ViralLoadDTO;
import com.mdtlabs.coreplatform.fhirmapper.hiv.service.HIVService;

/**
 * Controller for managing HIV-related operations.
 * <p>
 * Provides REST endpoints for creating and retrieving HIV screenings and medical reviews.
 * It interacts with the {@link HIVService} to perform these operations.
 * </p>
 *
 * @author Jayarathinam P
 * Created on May 06, 2025.
 */
@RestController
@RequestMapping(value = "/hiv")
public class HIVController {

    private final HIVService hivService;

    public HIVController(HIVService hivService) {
        this.hivService = hivService;
    }


    /**
     * Creates a new HIV screening.
     * <p>
     * Accepts a {@link HIVScreeningDTO} object as input and returns the created screening details.
     * </p>
     *
     * @param hivScreeningDTO The HIV screening details.
     * @return ResponseEntity containing the created {@link HIVScreeningDTO}.
     */
    @PostMapping("/screening/create")
    public Map<String, String> createScreening(@RequestBody HIVScreeningDTO hivScreeningDTO) {
        return hivService.createScreening(hivScreeningDTO);
    }

    /**
     * Retrieves the details of a specific HIV screening.
     * <p>
     * Accepts a {@link RequestDTO} object and returns the details of the specified HIV screening.
     * </p>
     *
     * @param requestDTO The request details as a {@link RequestDTO} object.
     * @return The details of the specified HIV screening as a {@link HIVScreeningSummaryDTO} object.
     */
    @PostMapping("/screening/detail")
    public HIVScreeningSummaryDTO screeningDetail(@RequestBody RequestDTO requestDTO) {
        return hivService.screeningDetail(requestDTO);
    }

    /**
     * Retrieves the details of CD4 tests.
     * <p>
     * Accepts a {@link RequestDTO} object and returns the details of the specified CD4 tests.
     * </p>
     *
     * @param requestDTO The request details as a {@link RequestDTO} object.
     * @return The details of the specified CD4 tests as a list of {@link ObservationDTO} objects.
     */
    @PostMapping("/cd4-details")
    public List<ObservationDTO> getCD4Details(@RequestBody RequestDTO requestDTO) {
        return hivService.getCD4Details(requestDTO);
    }

    /**
     * Retrieves the details of opportunistic infections.
     * <p>
     * Accepts a {@link RequestDTO} object and returns the details of the specified opportunistic infections.
     * </p>
     *
     * @param requestDTO The request details as a {@link RequestDTO} object.
     * @return The details of the specified opportunistic infections as a {@link OpportunisticInfectionsDTO} object.
     */
    @PostMapping("/opportunistic-infection-details")
    public OpportunisticInfectionsDTO getOpportunisticInfections(@RequestBody RequestDTO requestDTO) {
        return hivService.getOpportunisticInfections(requestDTO);
    }

    /**
     * Creates a new HIV medical review.
     * <p>
     * Accepts a {@link HIVMedicalReviewDTO} object as input and returns the created medical review details.
     * </p>
     *
     * @param hivMedicalReviewDTO The HIV medical review details.
     * @return ResponseEntity containing the created {@link HIVMedicalReviewDTO}.
     */
    @PostMapping("/medical-review/create")
    public Map<String, String> createHIVMedicalReview(@RequestBody HIVMedicalReviewDTO hivMedicalReviewDTO){
        return hivService.createHIVMedicalReview(hivMedicalReviewDTO);
    }

    /**
     * Retrieves the details of a specific HIV medical review.
     * <p>
     * Accepts a {@link RequestDTO} object containing the medical review ID and returns the medical review details.
     * </p>
     *
     * @param requestDTO The request containing the medical review ID.
     * @return ResponseEntity containing the {@link HIVMedicalReviewSummaryDTO}.
     */
    @PostMapping("/medical-review/details")
    public HIVMedicalReviewSummaryDTO getMedicalReviewDetails(@RequestBody RequestDTO requestDTO) {
        return hivService.getMedicalReviewDetails(requestDTO.getId(), requestDTO.getPatientReference());
    }

    /**
     * Retrieves the details of viral load tests.
     * <p>
     * Accepts a {@link RequestDTO} object and returns the details of the specified viral load tests.
     * </p>
     *
     * @param requestDTO The request details as a {@link RequestDTO} object.
     * @return The details of the specified viral load tests as a list of {@link ViralLoadDTO} objects.
     */
    @PostMapping("/viral-load/list")
    public List<ViralLoadDTO> getViralLoads(@RequestBody RequestDTO requestDTO) {
        return hivService.getViralLoads(requestDTO);
    }

    /**
     * Checks if a viral load test is recommended.
     * <p>
     * Accepts a {@link RequestDTO} object and returns a boolean indicating if a viral load test is recommended.
     * </p>
     *
     * @param requestDTO The request details as a {@link RequestDTO} object.
     * @return A boolean indicating if a viral load test is recommended.
     */
    @PostMapping("/viral-load/recommendation")
    public Map<String,Boolean> isViralLoadTestRecommended(@RequestBody RequestDTO requestDTO) {
        return hivService.isViralLoadTestRecommended(requestDTO);
    }
}
