package com.mdtlabs.coreplatform.fhirmapper.ncdmedicalreview.service;

import java.util.Map;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.NCDMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.NcdMedicalReviewResponse;

/**
 * <p>
 * This interface is a service to perform operation on NCD medical review
 * operations.
 * </p>
 *
 * @author Karthick M created on Sep 01, 2024
 */
public interface NcdMedicalReviewService {

    /**
     * Creates NCD medical review.
     * 
     * @param request
     * @return
     */
    Map<String, String> createNcdMedicalReview(NCDMedicalReviewDTO request);

    /**
     * Get medical review details.
     * 
     * @param request
     * @return
     */
    NcdMedicalReviewResponse ncdMedicalReviewSummary(MedicalReviewRequestDTO request);
}
