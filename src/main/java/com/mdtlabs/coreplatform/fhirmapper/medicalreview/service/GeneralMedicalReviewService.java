package com.mdtlabs.coreplatform.fhirmapper.medicalreview.service;

import java.util.Map;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewSummaryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewSummaryDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MotherAndNeonateSummaryDTO;

/**
 * Service interface for managing general medical reviews.
 * <p>
 * Defines operations for creating and retrieving general medical reviews and summaries,
 * including specialized summaries for mother and neonate. This interface abstracts the
 * underlying data access and business logic for general medical review management.
 * </p>
 *
 * @author Nandhakumar Karthikeyan created on Mar 20, 2024
 */
public interface GeneralMedicalReviewService {

    /**
     * Creates a new general medical review.
     * <p>
     * This method accepts a {@link GeneralMedicalReviewDTO} object containing the details
     * of the medical review to be created. It returns a map containing the ID of the newly
     * created medical review.
     * </p>
     *
     * @param generalMedicalReviewDTO the DTO containing the details of the general medical review to be created.
     * @return a map containing the ID of the created general medical review.
     */
    Map<String, String> createGeneralMedicalReview(GeneralMedicalReviewDTO generalMedicalReviewDTO);

    /**
     * Retrieves the details of a general medical review.
     * <p>
     * Given an encounter ID and a patient reference, this method fetches the detailed summary
     * of the specified general medical review. It returns a {@link GeneralMedicalReviewSummaryDetailsDTO}
     * object containing the summary details.
     * </p>
     *
     * @param id               the encounter ID of the general medical review.
     * @param patientReference the patient reference associated with the medical review.
     * @return a {@link GeneralMedicalReviewSummaryDetailsDTO} containing the summary details of the medical review.
     */
    GeneralMedicalReviewSummaryDetailsDTO getGeneralMedicalReviewDetails(String id, String patientReference);

    /**
     * Creates a summary for a general medical review.
     * <p>
     * This method accepts a {@link GeneralMedicalReviewSummaryDTO} object containing the summary
     * details to be saved. It returns a {@link GeneralMedicalReviewSummaryDTO} object containing
     * the details of the created summary.
     * </p>
     *
     * @param summaryDTO the DTO containing the summary details to be saved.
     * @return a {@link GeneralMedicalReviewSummaryDTO} containing the details of the created summary.
     */
    GeneralMedicalReviewSummaryDTO saveSummaryDetails(GeneralMedicalReviewSummaryDTO summaryDTO);

    /**
     * Creates a summary for both mother and neonate following a general medical review.
     * <p>
     * This method accepts a {@link MotherAndNeonateSummaryDTO} object containing the list of medical
     * summary details for both mother and neonate. It returns a {@link MotherAndNeonateSummaryDTO}
     * object containing the details of the created summaries.
     * </p>
     *
     * @param requestDTO the DTO containing the list of medical summary details for mother and neonate.
     * @return a {@link MotherAndNeonateSummaryDTO} containing the details of the created summaries.
     */
    MotherAndNeonateSummaryDTO saveMotherAndNeonateSummaryCreate(
            MotherAndNeonateSummaryDTO requestDTO);
}
