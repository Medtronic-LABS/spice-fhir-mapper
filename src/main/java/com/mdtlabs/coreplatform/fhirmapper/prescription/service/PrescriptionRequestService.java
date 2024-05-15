package com.mdtlabs.coreplatform.fhirmapper.prescription.service;

import java.util.Date;
import java.util.List;
import java.util.Map;


import com.mdtlabs.coreplatform.commonservice.common.message.SuccessResponse;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewRequestDTO;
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
    PrescriptionRequestDTO getPrescriptionRequest(RequestDTO requestDTO);

    /**
     * returns Map of latest prescribed date
     * This method constructs a resource based on prescription
     *
     * @param requestDTO The request DTO containing the data for adding medication-request reference.
     * @return bundle which is the result of the operation.
     */
    Map<String,Date> getLatestPrescribedDate(RequestDTO requestDTO);

    /**
     * Method for creating and  updating Medication request
     * This method handles HTTP POST requests to Create MedicationRequest.
     *
     * @param prescriptionRequestDTO The list of prescription DTO containing Prescription details to be saved.
     */
    Map<String, String> createOrUpdateMedicationRequest(PrescriptionRequestDTO prescriptionRequestDTO);

    /**
     * Gets prescription history by prescriptionId.
     * 
     * @param request
     * @return List<PrescriptionDTO> list of PrescriptionDTO
     */
    List<PrescriptionDTO> getPrescriptionHistory(RequestDTO request);

    /**
     * Gets Patient's previous prescription history 
     * @param request
     * @return
     */
    PrescriptionHistoryDTO getPrescribedDates(MedicalReviewRequestDTO request);
}
