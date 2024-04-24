package com.mdtlabs.coreplatform.fhirmapper.prescription.service;

import java.util.Date;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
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
     * Adds list of prescriptionDTO in medicationRequest resource
     * This method constructs an resource based on prescription
     *
     * @param prescriptionRequestDTO The prescription review DTO containing the data for adding medication-request reference.
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */
    ResponseEntity<FhirResponseDTO> createMedicationRequest(PrescriptionRequestDTO prescriptionRequestDTO);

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
}
