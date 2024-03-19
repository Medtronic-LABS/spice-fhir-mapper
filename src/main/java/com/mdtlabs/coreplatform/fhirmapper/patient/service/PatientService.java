package com.mdtlabs.coreplatform.fhirmapper.patient.service;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;


public interface PatientService {


    /**
     * To get patient details
     *
     * @param patientRequestDTO A PatientDTO objects.
     * @return The method is returning a PatientRequestDTO object.
     */
    Map<String, Object> getPatientList(PatientRequestDTO patientRequestDTO);

    /**
     * To search patient details
     *
     * @param patientRequestDTO A PatientRequestDTO objects.
     * @return The method is returning a List of PatientDTO object.
    */
    List<PatientDTO> searchPatient(PatientRequestDTO patientRequestDTO);

    /**
     * To get patient details
     *
     * @param patientDTO A PatientDTO objects.
     * @return The method is returning a PatientDTO object.
     */
    PatientDTO getPatientDetails(PatientDTO patientDTO);

    /**
     * Get Patient status by PatientId
     * @param patientId patient Id
     * @return List of Status
     */
    public List<Map<String, Object>> getPatientStatus(String patientId, String type);

    /**
     * Update Patient Status by PatientId
     * @param requestDTO patient id and Details
     * @return FHIR response object
     */
    public ResponseEntity<FhirResponseDTO> updateStatusOfServiceRequest(RequestDTO requestDTO);

}
