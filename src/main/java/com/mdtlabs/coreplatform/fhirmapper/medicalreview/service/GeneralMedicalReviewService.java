package com.mdtlabs.coreplatform.fhirmapper.medicalreview.service;

import java.util.Map;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewSummaryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewSummaryDetailsDTO;

/**
 * <p>
 * This class is a service class to perform operation on GeneralMedicalReview
 * operations.
 * </p>
 *
 * @author Nandhakumar Karthikeyan created on Mar 20, 2024
 */
public interface GeneralMedicalReviewService {

    /**
     * Create General Medical Review
     *
     * @param generalMedicalReviewDTO Medical Review Details
     * @return GeneralMedicalReviewDTO
     */
    Map<String, String> createGeneralMedicalReview(GeneralMedicalReviewDTO generalMedicalReviewDTO);

    /**
     * Get Medical Review Summary
     *
     * @param id EncounterId
     * @return Summary Details
     */
    GeneralMedicalReviewSummaryDetailsDTO getGeneralMedicalReviewDetails(String id, String patientReference);

    /**
     * Create General Medical Review summary
     *
     * @param summaryDTO Medical Review Details
     * @return GeneralMedicalReviewDTO
     */
    GeneralMedicalReviewSummaryDTO saveSummaryDetails(GeneralMedicalReviewSummaryDTO summaryDTO);

}
