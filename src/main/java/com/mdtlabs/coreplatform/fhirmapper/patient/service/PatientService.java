package com.mdtlabs.coreplatform.fhirmapper.patient.service;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.message.SuccessResponse;

public interface PatientService {

    SuccessResponse<PatientDTO> getPatientList(PatientRequestDTO patientRequestDTO);

    /**
     * To get patient details
     *
     * @param patientRequestDTO A PatientDTO objects.
     * @return The method is returning a PatientRequestDTO object.
     */
    PatientRequestDTO searchPatient(PatientRequestDTO patientRequestDTO);
}
