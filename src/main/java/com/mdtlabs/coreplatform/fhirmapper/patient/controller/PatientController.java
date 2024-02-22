package com.mdtlabs.coreplatform.fhirmapper.patient.controller;

import ca.uhn.fhir.context.FhirContext;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.message.SuccessResponse;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 * This class is a controller class to perform operation on Patient
 * operations.
 * </p>
 *
 * @author Nanthinee sugumar created on Feb 28, 2024
 */
@RestController
public class PatientController {
    @Autowired
    private PatientService patientService;

    @Autowired
    private FhirContext fhirContext;


    /**
     * Get a patient form FHIR DB.
     *
     * @param patientRequestDTO - patientRequestDTO dto
     * @return patientRequestDTO Entity
     */
    @PostMapping
    public SuccessResponse<PatientDTO> getPatients(@RequestBody PatientRequestDTO patientRequestDTO) {
        return patientService.getPatientList(patientRequestDTO);
    }

    /**
     * Get a patientRequestDTO form FHIR DB.
     *
     * @param patientRequestDTO - patientRequestDTO dto
     * @return patientRequestDTO Entity
     */
    @PostMapping("/searchPatient")
    public PatientRequestDTO getPatient(@RequestBody PatientRequestDTO patientRequestDTO) {
        return patientService.searchPatient(patientRequestDTO);
    }
}
