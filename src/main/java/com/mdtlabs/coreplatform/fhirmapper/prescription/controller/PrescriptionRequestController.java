package com.mdtlabs.coreplatform.fhirmapper.prescription.controller;

import java.io.IOException;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.message.SuccessResponse;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionHistoryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.prescription.service.PrescriptionRequestService;


/**
 * <p>
 * Controller class for managing medication request.
 * This controller is responsible for handling HTTP requests related to medication request.
 * </p>
 *
 * @author Yogeshwaran Mohan created on Apr 17, 2024
 */
@RestController
@RequestMapping(value = "/prescription-request")
@Validated
public class PrescriptionRequestController {

    @Autowired
    PrescriptionRequestService prescriptionRequestService;

    /**
     * Endpoint for creating Medication request
     * This method handles HTTP POST requests to Create MedicationRequest.
     *
     * @param requestDTO The list of prescription DTO containing Prescription details to be saved.
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */
    @PostMapping("/list")
    public PrescriptionRequestDTO getPrescriptionRequest(@RequestBody RequestDTO requestDTO) {
        return prescriptionRequestService.getPrescriptionRequest(requestDTO);
    }

    /**
     * Endpoint for getting  latest date from Medication request
     * This method handles HTTP POST requests to Create MedicationRequest.
     *
     * @param requestDTO The list of prescription DTO containing Prescription details to be saved.
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */
    @PostMapping("/get-LatestPrescribedDate")
    public Map<String, Date> getLatestPrescribedDate(@RequestBody RequestDTO requestDTO) {
        return prescriptionRequestService.getLatestPrescribedDate(requestDTO);
    }


    /**
     * Endpoint for updating Medication request
     * This method handles HTTP POST requests to Create MedicationRequest.
     *
     * @param prescriptionRequestDTO The list of prescription DTO containing Prescription details to be saved.
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */
    @PostMapping("/update")
    public Map<String, String> createOrUpdatePrescriptionRequest(@RequestBody PrescriptionRequestDTO prescriptionRequestDTO) {
        return prescriptionRequestService.createOrUpdateMedicationRequest(prescriptionRequestDTO);
    }

    /**
     * Gets prescription history.
     * 
     * @param requestDTO
     * @return PrescriptionRequestDTO 
     */
    @PostMapping("/history-details")
    public PrescriptionHistoryDTO getPrescriptionHistory(@RequestBody MedicalReviewRequestDTO requestDTO) {
        return prescriptionRequestService.getPrescribedDates(requestDTO);
    }   
    
    /**
     * Gets prescription history list.
     * 
     * @param requestDTO
     * @return List<PrescriptionDTO>
     */
    @PostMapping("/history-list")
    public List<PrescriptionDTO> getPrescriptionHistoryList(@RequestBody RequestDTO requestDTO) {
        return prescriptionRequestService.getPrescriptionHistory(requestDTO);
    }  


}
