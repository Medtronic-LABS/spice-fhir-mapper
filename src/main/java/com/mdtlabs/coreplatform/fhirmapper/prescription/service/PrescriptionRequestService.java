package com.mdtlabs.coreplatform.fhirmapper.prescription.service;

import java.util.List;
import java.util.Map;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionHistoryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;

/**
 * Implementation of the MedicationRequestService interface.
 * This class provides methods to handle medical request-related operations.
 *
 * @author Yogeshwaran Mohan created on Apr 17, 2024
 */
public interface PrescriptionRequestService {
    /**
     * returns list of prescriptionDTO in medicationRequest resource
     * This method constructs an resource based on prescription
     *
     * @param requestDTO The request review DTO containing the data for adding medication-request reference.
     * @return List<PrescriptionRequestDTO> which is the result of the operation.
     */
    List<PrescriptionDTO> getPrescriptions(RequestDTO requestDTO);

    /**
     * Method for creating and  updating Medication request
     * This method handles HTTP POST requests to Create MedicationRequest.
     *
     * @param prescriptionRequestDTO The list of prescription DTO containing Prescription details to be saved.
     */
    Map<String, String> createOrUpdateMedicationRequest(PrescriptionRequestDTO prescriptionRequestDTO);

    /**
     * Remove prescription by id
     *
     * @param prescriptionRequestDTO - PrescriptionRequestDTO
     */
    void removePrescription(PrescriptionRequestDTO prescriptionRequestDTO);

    /**
     * Get prescription history by prescriptionId.
     *
     * @param request
     * @return List<PrescriptionDTO> list of PrescriptionDTO
     */
    List<PrescriptionDTO> getPrescriptionHistory(RequestDTO request);

    /**
     * Get prescriptions by encounter
     *
     * @param encounterId
     * @param patientReference
     * @return List of PrescriptionDTO
     */
    List<PrescriptionDTO> getPrescriptionsByEncounter(String encounterId, String patientReference);

    /**
     * Get Patient's prescription data
     *
     * @param request
     * @return PrescriptionHistoryDTO
     */
    PrescriptionHistoryDTO getPrescribedDetails(RequestDTO request);

    /**
     * returns list of fill prescriptionDTO in medicationRequest resource
     * This method constructs a resource based on prescription
     *
     * @param requestDTO The request review DTO containing the data for adding medication-request reference.
     * @return List<PrescriptionDTO> which is the result of the operation.
     */
    List<PrescriptionDTO> listFillPrescriptions(RequestDTO requestDTO);
}
