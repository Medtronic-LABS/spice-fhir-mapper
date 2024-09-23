package com.mdtlabs.coreplatform.fhirmapper.prescription.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionHistoryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.prescription.service.PrescriptionRequestService;

/**
 * Controller for managing prescription requests.
 * <p>
 * This controller handles operations related to managing prescriptions, including
 * listing, updating, removing prescriptions, and retrieving prescription details and history.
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
     * Retrieves a list of prescriptions based on the provided criteria.
     * <p>
     * This endpoint accepts a {@link RequestDTO} containing search criteria and returns
     * a list of {@link PrescriptionDTO} that match the criteria.
     * </p>
     *
     * @param requestDTO The {@link RequestDTO} containing the search criteria.
     * @return A list of {@link PrescriptionDTO} matching the criteria.
     */
    @PostMapping("/list")
    public List<PrescriptionDTO> getPrescriptions(@RequestBody RequestDTO requestDTO) {
        return prescriptionRequestService.getPrescriptions(requestDTO);
    }


    /**
     * Creates or updates a prescription request.
     * <p>
     * This endpoint accepts a {@link PrescriptionRequestDTO} containing prescription details
     * and either creates a new prescription or updates an existing one based on the provided details.
     * </p>
     *
     * @param prescriptionRequestDTO The {@link PrescriptionRequestDTO} containing prescription details.
     * @return A {@link Map} indicating the result of the operation.
     */
    @PostMapping("/update")
    public Map<String, String> createOrUpdatePrescriptionRequest(@RequestBody PrescriptionRequestDTO prescriptionRequestDTO) {
        return prescriptionRequestService.createOrUpdateMedicationRequest(prescriptionRequestDTO);
    }

    /**
     * Removes a prescription based on the provided criteria.
     * <p>
     * This endpoint accepts a {@link PrescriptionRequestDTO} containing the ID of the prescription
     * to be removed and performs the removal operation.
     * </p>
     *
     * @param prescriptionRequestDTO The {@link PrescriptionRequestDTO} containing the ID of the prescription to be removed.
     */
    @PostMapping("/remove")
    public void removePrescription(@RequestBody PrescriptionRequestDTO prescriptionRequestDTO) {
        prescriptionRequestService.removePrescription(prescriptionRequestDTO);
    }

    /**
     * Retrieves prescribed details for a patient.
     * <p>
     * This endpoint accepts a {@link RequestDTO} containing the ID of the patient and returns
     * a {@link PrescriptionHistoryDTO} containing the prescribed details for the patient.
     * </p>
     *
     * @param requestDTO The {@link RequestDTO} containing the patient's ID.
     * @return A {@link PrescriptionHistoryDTO} containing the prescribed details for the patient.
     */
    @PostMapping("/prescribed-details")
    public PrescriptionHistoryDTO getPrescribedDetails(@RequestBody RequestDTO requestDTO) {
        return prescriptionRequestService.getPrescribedDetails(requestDTO);
    }

    /**
     * Retrieves the prescription history for a patient based on the prescription ID.
     * <p>
     * This endpoint accepts a {@link RequestDTO} containing the prescription ID and returns
     * a list of {@link PrescriptionDTO} representing the prescription history for the patient.
     * </p>
     *
     * @param requestDTO The {@link RequestDTO} containing the prescription ID.
     * @return A list of {@link PrescriptionDTO} representing the prescription history.
     */
    @PostMapping("/history-list")
    public List<PrescriptionDTO> getPrescriptionHistory(@RequestBody RequestDTO requestDTO) {
        return prescriptionRequestService.getPrescriptionHistory(requestDTO);
    }

    /**
     * Retrieves a list of fill-prescriptions based on the provided criteria.
     * <p>
     * This endpoint accepts a {@link RequestDTO} containing search criteria and returns
     * a list of {@link PrescriptionDTO} that match the criteria.
     * </p>
     *
     * @param requestDTO The {@link RequestDTO} containing the search criteria.
     * @return A list of {@link PrescriptionDTO} matching the criteria.
     */
    @PostMapping("/fill-prescription/list")
    public List<PrescriptionDTO> listFillPrescription(@RequestBody RequestDTO requestDTO) {
        return prescriptionRequestService.listFillPrescriptions(requestDTO);
    }
}
