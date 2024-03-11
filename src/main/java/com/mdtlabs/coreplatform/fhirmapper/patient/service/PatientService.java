package com.mdtlabs.coreplatform.fhirmapper.patient.service;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.message.SuccessResponse;

import java.util.List;

public interface PatientService {


    /**
     * To get patient details
     *
     * @param patientRequestDTO A PatientDTO objects.
     * @return The method is returning a PatientRequestDTO object.
     */
    List<PatientDTO> searchPatient(PatientRequestDTO patientRequestDTO);
}
