package com.mdtlabs.coreplatform.fhirmapper.medicalreview.controller;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewSummaryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewSummaryDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.UnderFiveIccmDTO;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.IccmMedicalReviewService;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.impl.GeneralMedicalReviewServiceImpl;
import com.mdtlabs.coreplatform.fhirmapper.message.SuccessResponse;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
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
    private GeneralMedicalReviewServiceImpl generalMedicalReviewService;

    @Autowired
    IccmMedicalReviewService iccmMedicalReviewService;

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
     * create medical Review.
     * 
     * @param requestDTO patient id and Details
     * @return MedicalReviewId
     */
    @PostMapping("/iccm-under-2months/create")
    public Map<String, String> createICCMUnder2months(@RequestBody UnderFiveIccmDTO iccmdto) {
        iccmdto.setAssessmentName(Constants.ICCM_UNDER_2M);
        return iccmMedicalReviewService.createMedicalReviewForUnder5years(iccmdto);
    }

    /**
     * Get medical Review Details
     *
     * @param requestDTO patient id and Details
     * @return MedicalReview Details
     */
    @PostMapping("/iccm-under-2months/details")
    public Map<String, Object> getIccmUnder2MSummary(@RequestBody MedicalReviewRequestDTO request) {
        request.setAssessmentName(Constants.ICCM_UNDER_2M);
        return iccmMedicalReviewService.getMedicaReviewDetailsForUnderFive(request);
    }

    /**
     * create medical Review.
     * 
     * @param requestDTO patient id and Details
     * @return MedicalReviewId
     */
    @PostMapping("/iccm-under-5years/create")
    public Map<String, String> createICCMUnder5Years(@RequestBody UnderFiveIccmDTO iccmdto) {
        iccmdto.setAssessmentName(Constants.ICCM_ABOBE_2M_5Y);
        return iccmMedicalReviewService.createMedicalReviewForUnder5years(iccmdto);
    }

    /**
     * Get medical Review Details
     *
     * @param requestDTO patient id and Details
     * @return MedicalReview Details
     */
    @PostMapping("/iccm-under-5years/details")
    public Map<String, Object> getIccmUnder2YSummary(@RequestBody MedicalReviewRequestDTO request) {
        request.setAssessmentName(Constants.ICCM_ABOBE_2M_5Y);
        return iccmMedicalReviewService.getMedicaReviewDetailsForUnderFive(request);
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
