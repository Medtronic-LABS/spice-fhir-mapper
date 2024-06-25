package com.mdtlabs.coreplatform.fhirmapper.prescription.controller;

import java.util.Date;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
     * Endpoint for listing prescriptions
     * This method handles HTTP POST requests to Create MedicationRequest.
     *
     * @param requestDTO The list of prescription DTO containing Prescription details to be saved.
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */
    @PostMapping("/list")
    public List<PrescriptionDTO> getPrescriptions(@RequestBody RequestDTO requestDTO) {
        return prescriptionRequestService.getPrescriptions(requestDTO);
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
     * Remove prescription by id
     *
     * @param prescriptionRequestDTO - PrescriptionRequestDTO
     */
    @PostMapping("/remove")
    public void removePrescription(@RequestBody PrescriptionRequestDTO prescriptionRequestDTO) {
        prescriptionRequestService.removePrescription(prescriptionRequestDTO);
    }

    /**
     * Get Patient's prescription data
     * 
     * @param requestDTO
     * @return PrescriptionRequestDTO 
     */
    @PostMapping("/prescribed-details")
    public PrescriptionHistoryDTO getPrescribedDetails(@RequestBody RequestDTO requestDTO) {
        return prescriptionRequestService.getPrescribedDetails(requestDTO);
    }

    /**
     * Get prescription history by prescriptionId.
     *
     * @param requestDTO
     * @return PrescriptionHistoryDTO
     */
    @PostMapping("/history-list")
    public List<PrescriptionDTO> getPrescriptionHistory(@RequestBody RequestDTO requestDTO) {
        return prescriptionRequestService.getPrescriptionHistory(requestDTO);
    }

}
