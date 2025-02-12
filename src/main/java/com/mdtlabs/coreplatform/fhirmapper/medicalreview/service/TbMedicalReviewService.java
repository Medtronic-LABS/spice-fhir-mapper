package com.mdtlabs.coreplatform.fhirmapper.medicalreview.service;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.ObservationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.TBSummaryDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewTBDTO;

import java.util.List;
import java.util.Map;

/**
 * Service interface for managing general medical reviews.
 * <p>
 * Defines operations for creating and retrieving general medical reviews and summaries,
 * including specialized summaries for mother and neonate. This interface abstracts the
 * underlying data access and business logic for general medical review management.
 * </p>
 *
 * @author Denisha j created on Feb 05, 2025
 */
public interface TbMedicalReviewService {

    /**
     * get Patient Latest Height
     *
     * @param requestDTO Request Details
     * @return height
     */
    Map<String, Double> getPatientHeight(RequestDTO requestDTO);

    /**
     * Create BMI Observation
     *
     * @param observationDTO Request Details
     * @return ObservationDTO
     */
    ObservationDTO createBMIObservation(ObservationDTO observationDTO);

    /**
     * get Patient Latest BMI
     *
     * @param requestDTO Request Details
     * @return bmi
     */
    Map<String, Double> getPatientBMI(RequestDTO requestDTO);

    /**
     * get Patient Latest BMI History for 10 records
     *
     * @param requestDTO Request Details
     * @return List<ObservationDTO>
     */
    List<ObservationDTO> getPatientBMIHistory(RequestDTO requestDTO);

    /**
     * get Patient Latest patient type
     *
     * @param requestDTO Request Details
     * @return Map<String, String>
     */
    Map<String, String> getPatientType(RequestDTO requestDTO);

    /**
     * Gets Last encounter details.
     *
     * @param requestDTO
     * @return TBSummaryDetailsDTO
     */
    TBSummaryDetailsDTO getTBMedicalReviewSummaryDetails(RequestDTO requestDTO);

    /**
     * Creates a new general medical review.
     * <p>
     * This method accepts a {@link MedicalReviewTBDTO} object containing the details
     * of the medical review to be created. It returns a map containing the ID of the newly
     * created medical review.
     * </p>
     *
     * @param medicalReviewTBDTO the DTO containing the details of the general medical review to be created.
     * @return a map containing the ID of the created general medical review.
     */
    Map<String, String> createTBMedicalReview(MedicalReviewTBDTO medicalReviewTBDTO);

}
