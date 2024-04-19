package com.mdtlabs.coreplatform.fhirmapper.medicalReview.controller;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewSummaryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewSummaryDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.medicalReview.service.GeneralMedicalReviewService;
import com.mdtlabs.coreplatform.fhirmapper.medicalReview.service.impl.GeneralMedicalReviewServiceImpl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 * This class is a controller class to perform operation on Patient
 * operations.
 * </p>
 *
 * @author Nandhakumar created on Apr 08, 2024
 */
@RestController
@RequestMapping(value = "/medical-review")
@Validated
public class MedicalReviewController {

    @Autowired
    private GeneralMedicalReviewService generalMedicalReviewService;


    /**
     * create medical Review
     * @param requestDTO patient id and Details
     * @return MedicalReviewId
     */
    @PostMapping("/iccm-general/create")
    public GeneralMedicalReviewDTO createGeneralMedicalReview(@RequestBody GeneralMedicalReviewDTO requestDTO) {
        return generalMedicalReviewService.createGeneralMedicalReview(requestDTO);
    }

    /**
     * Get medical Review Details
     *
     * @param requestDTO patient id and Details
     * @return MedicalReview Details
     */
    @PostMapping("/iccm-general/details")
    public GeneralMedicalReviewSummaryDetailsDTO getMedicalReviewDetails(@RequestBody RequestDTO requestDTO) {
        return generalMedicalReviewService.getGeneralMedicalReviewDetails(requestDTO.getId());
    }

    /**
     * Get medical Review Details
     *
     * @param requestDTO patient id and Details
     * @return MedicalReview Details
     */
    @PostMapping("/summary-create")
    public GeneralMedicalReviewSummaryDTO createSummaryDetails(@RequestBody GeneralMedicalReviewSummaryDTO requestDTO) {
        return generalMedicalReviewService.saveSummaryDetails(requestDTO);
    }

}
