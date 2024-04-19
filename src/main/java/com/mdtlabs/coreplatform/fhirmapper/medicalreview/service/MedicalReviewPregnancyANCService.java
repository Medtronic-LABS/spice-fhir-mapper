package com.mdtlabs.coreplatform.fhirmapper.medicalreview.service;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewPregnancySummaryDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ObservationDTO;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * <p>
 * Service interface for managing medical reviews related to pregnancy ANC (Antenatal Care).
 * This interface defines methods to handle medical review operations specific to pregnancy ANC.
 * </p>
 *
 * @author Nanthinee sugumar created on Mar 27, 2024
 */
public interface MedicalReviewPregnancyANCService {

    /**
     * Creates a new value observation in the FHIR database.
     * This method constructs an observation resource with the provided observation DTO
     * and saves it to the FHIR server using a bundle transaction.
     *
     * @param observationDTO The observation DTO containing details of the observation to be created.
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */
    public ResponseEntity<FhirResponseDTO> createValueObservation(@RequestBody ObservationDTO observationDTO);

    /**
     * Sets medical observations based on medical review data.
     * This method constructs observation resources for various medical review data
     * and saves them to the FHIR server using a bundle transaction.
     *
     * @param medicalReviewDTO The medical review DTO containing the data for setting observations.
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */
    public MedicalReviewDTO createMedicalReview(@RequestBody MedicalReviewDTO medicalReviewDTO);

    /**
     * Adds patient reference to the observation based on medical review data.
     * This method constructs an observation resource and adds patient reference if the patient is referred,
     * and adds performer reference for the related person.
     *
     * @param medicalReviewDTO The medical review DTO containing the data for adding patient reference.
     * @return ResponseEntity containing the response DTO indicating the result of the operation.
     */
    public ResponseEntity<FhirResponseDTO> addPatientReference(@RequestBody MedicalReviewDTO medicalReviewDTO);

    /**
     * Retrieves pregnancy summary details for a medical review based on the given identifier.
     * <p>
     * This method fetches and returns pregnancy summary details related to a specific medical review.
     * It takes an identifier as input to locate the desired medical review.
     *
     * @param id The unique identifier of the medical review.
     * @return MedicalReviewPregnancySummaryDetailsDTO containing pregnancy summary details.
     */
    public MedicalReviewPregnancySummaryDetailsDTO getMedicalReviewDetails(String id);

}
