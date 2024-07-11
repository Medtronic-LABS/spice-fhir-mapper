package com.mdtlabs.coreplatform.fhirmapper.medicalreview.controller;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BirthHistoryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewSummaryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewSummaryDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.IccmResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewHistoryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewPregnancyDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewPregnancySummaryDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MotherAndNeonateSummaryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MotherNeonateDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ObservationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PncMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.UnderFiveIccmDTO;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.HistoryService;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.IccmMedicalReviewService;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.LabourService;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.MedicalReviewPregnancyANCService;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.MedicalReviewPregnancyPNCService;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.impl.GeneralMedicalReviewServiceImpl;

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
    private MedicalReviewPregnancyPNCService medicalPncReviewService;

    @Autowired
    private MedicalReviewPregnancyANCService medicalReviewANCService;

    @Autowired
    private IccmMedicalReviewService iccmMedicalReviewService;

    @Autowired
    private LabourService labourService;

    @Autowired
    private HistoryService historyService;

    /**
     * create medical Review
     *
     * @param requestDTO patient id and Details
     * @return MedicalReviewId
     */
    @PostMapping("/iccm-general/create")
    public Map<String, String> createGeneralMedicalReview(@RequestBody GeneralMedicalReviewDTO requestDTO) {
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
        return generalMedicalReviewService.getGeneralMedicalReviewDetails(requestDTO.getId(), requestDTO.getPatientReference());
    }

    /**
     * create medical Review.
     *
     * @param iccmdto patient id and Details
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
     * @param request patient id and Details
     * @return MedicalReview Details
     */
    @PostMapping("/iccm-under-2months/details")
    public IccmResponseDTO getIccmUnder2MSummary(@RequestBody MedicalReviewRequestDTO request) {
        request.setAssessmentName(Constants.ICCM_UNDER_2M);
        return iccmMedicalReviewService.getMedicalReviewDetailsForUnderFive(request);
    }

    /**
     * create medical Review.
     *
     * @param iccmdto patient id and Details
     * @return MedicalReviewId
     */
    @PostMapping("/iccm-under-5years/create")
    public Map<String, String> createICCMUnder5Years(@RequestBody UnderFiveIccmDTO iccmdto) {
        iccmdto.setAssessmentName(Constants.ICCM_ABOVE_2M_5Y);
        return iccmMedicalReviewService.createMedicalReviewForUnder5years(iccmdto);
    }

    /**
     * Get medical Review Details
     *
     * @param request patient id and Details
     * @return MedicalReview Details
     */
    @PostMapping("/iccm-under-5years/details")
    public IccmResponseDTO getIccmUnder2YSummary(@RequestBody MedicalReviewRequestDTO request) {
        request.setAssessmentName(Constants.ICCM_ABOVE_2M_5Y);
        return iccmMedicalReviewService.getMedicalReviewDetailsForUnderFive(request);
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

    /**
     * create Medical Review ICCM general Summary for mother and Neonate.
     *
     * @param token auth Token
     * @param client auth Client
     * @param requestDTO List of Medical Review Details
     * @return List of MedicalReviewSummaryDTO
     *
     */
    @PostMapping("/medical-review/mother-neonate/summary-create")
    public MotherAndNeonateSummaryDTO createMotherAndNeonateMedicalReviewSummary(
            @RequestHeader("Authorization") String token, @RequestHeader("client") String client,
            @RequestBody MotherAndNeonateSummaryDTO requestDTO) {
        return generalMedicalReviewService.saveMotherAndNeonateSummaryCreate(requestDTO);
    }


    /**
     * Get History of Medical Review
     *
     * @param medicalReviewRequestDTO patient id and Details
     * @return MedicalReview Details
     */
    @PostMapping("/history")
    public MedicalReviewHistoryDTO getMedicalReviewHistory(@RequestBody MedicalReviewRequestDTO medicalReviewRequestDTO) {
        return historyService.getHistory(medicalReviewRequestDTO);
    }

    /**
     * Get PNC History of Medical Review of Child
     *
     * @param medicalReviewRequestDTO patient id and Details
     * @return MedicalReview Details
     */
    @PostMapping("/pnc-history")
    public MedicalReviewHistoryDTO getMedicalReviewPncHistory(@RequestBody MedicalReviewRequestDTO medicalReviewRequestDTO) {
        return historyService.getPncHistory(medicalReviewRequestDTO);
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
    public Map<String, String> createGeneralMedicalReview(@RequestBody MedicalReviewPregnancyDTO requestDTO) {
        return medicalReviewANCService.createMedicalReview(requestDTO);
    }

    /**
     * POST endpoint to retrieve pregnancy summary details for antenatal care.
     *
     * @param requestDTO The unique identifier for the medical review.
     * @return MedicalReviewPregnancySummaryDetailsDTO containing pregnancy summary details.
     */
    @PostMapping("/anc-pregnancy/details")
    public MedicalReviewPregnancySummaryDetailsDTO getPregnancyMedicalReviewDetails(@RequestBody RequestDTO requestDTO) {
        if (requestDTO.isPreviousHistory()) {
            return medicalReviewANCService.getLatestEncounter(requestDTO);
        }
        return medicalReviewANCService.getPregnancyMedicalReviewDetails(requestDTO.getId(), requestDTO.getPatientReference());
    }

    /**
     * Get medical Review Details
     *
     * @param requestDTO patient id and Details
     * @return MedicalReview Details
     */
    @PostMapping("/pnc/create")
    public Map<String, String> createPnc(@RequestBody PncMedicalReviewDTO requestDTO) {
        return medicalPncReviewService.savePncMedicalReview(requestDTO);
    }

    /**
     * Get medical Review Details
     *
     * @param requestDTO patient id and Details
     * @return MedicalReview Details
     */
    @PostMapping("/pnc/details")
    public PncMedicalReviewDTO getPncDetails(@RequestBody RequestDTO requestDTO) {
        return medicalPncReviewService.getPNCMedicalReviewDetails(requestDTO.getId(),
                requestDTO.getChildId());
    }

    /**
     * Handles POST requests to create a new record for a mother and neonate.
     *
     * @param requestDTO The DTO containing data about the mother and neonate.
     * @return A DTO representing the newly created record.
     */
    @PostMapping("/labour-mother-neonate/create")
    public Map<String, String> createLabourMotherAndNeonateMedicalReview(@RequestBody MotherNeonateDTO requestDTO) {
        return labourService.createLabourMotherAndNeonateMedicalReview(requestDTO);
    }


    @PostMapping("/labour-mother-neonate/details")
    MotherNeonateDTO getLabourMotherAndNeonateDetails(@RequestBody RequestDTO requestDTO){
        return labourService.getLabourMotherAndNeonateDetails(requestDTO);
    }

    /**
     * Get medical Review Details
     *
     * @param requestDTO patient id and Details
     * @return MedicalReview Details
     */
    @PostMapping("/bp/create")
    public ObservationDTO createBp(@RequestBody ObservationDTO requestDTO) {
        requestDTO.setType(Constants.BP);
        return medicalReviewANCService.createValueObservation(requestDTO);
    }

    /**
     * Get medical Review Details
     *
     * @param requestDTO patient id and Details
     * @return MedicalReview Details
     */
    @PostMapping("/weight/create")
    public ObservationDTO createWeight(@RequestBody ObservationDTO requestDTO) {
        requestDTO.setType(Constants.WEIGHT);
        return medicalReviewANCService.createValueObservation(requestDTO);
    }

    /**
     * Get medical Review Details
     *
     * @param requestDTO patient id and Details
     * @return MedicalReview Details
     */
    @PostMapping("/weight")
    public Map<String, Double> getWeight(@RequestBody RequestDTO requestDTO) {
        requestDTO.setType(Constants.WEIGHT);
        return medicalReviewANCService.getPatientWeight(requestDTO);
    }

    /**
     * Get medical Review Details
     *
     * @param requestDTO patient id and Details
     * @return MedicalReview Details
     */
    @PostMapping("/bp")
    public Map<String, Double> getBp(@RequestBody RequestDTO requestDTO) {
        requestDTO.setType(Constants.BP);
        return medicalReviewANCService.getPatientBp(requestDTO);
    }

    /**
     * Get Birth-History Details
     *
     * @param requestDTO encounter id
     * @return BirthHistoryDTO Details
     */
    @PostMapping("/birth-history")
    public BirthHistoryDTO getBirthHistory(@RequestBody RequestDTO requestDTO) {
        return labourService.getBirthHistory(requestDTO.getMemberId());
    }
}
