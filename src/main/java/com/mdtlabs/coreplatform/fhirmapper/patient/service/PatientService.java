package com.mdtlabs.coreplatform.fhirmapper.patient.service;

import java.util.List;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientRequestDTO;


public interface PatientService {


    /**
     * To get patient details
     *
     * @param patientRequestDTO A PatientDTO objects.
     * @return The method is returning a PatientRequestDTO object.
     */
    List<PatientDTO> getPatientList(PatientRequestDTO patientRequestDTO);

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
}
