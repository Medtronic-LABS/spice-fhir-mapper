package com.mdtlabs.coreplatform.fhirmapper.patient.controller;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.message.SuccessCode;
import com.mdtlabs.coreplatform.fhirmapper.message.SuccessResponse;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.parameters.P;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * <p>
 * This class is a controller class to perform operation on Patient
 * operations.
 * </p>
 *
 * @author Nanthinee sugumar created on Feb 28, 2024
 */
@RestController
@RequestMapping(value = "/patient")
@Validated
public class PatientController {
    @Autowired
    private PatientService patientService;

    /**
     * Get a patientRequestDTO form FHIR DB.
     *
     * @param patientRequestDTO - patientRequestDTO dto
     * @return patientRequestDTO Entity
     */
    @PostMapping("/list")
    public SuccessResponse<PatientDTO> getPatient(@RequestBody PatientRequestDTO patientRequestDTO) {
        List<PatientDTO> patients = patientService.getPatientList(patientRequestDTO);
        return new SuccessResponse<>(SuccessCode.GOT_HOUSEHOLD, patients, patients.size(), HttpStatus.OK);
    }

    /**
     * Get a patientDTO form FHIR DB.
     *
     * @param patientDTO - patientDTO dto
     * @return patientDTO Entity
     */
    @PostMapping("/patientDetails")
    public SuccessResponse<PatientDTO> getPatientDetails(@RequestBody PatientDTO patientDTO) {
        PatientDTO patient = patientService.getPatientDetails(patientDTO);
        return new SuccessResponse<>(SuccessCode.GOT_PATIENT, patient, HttpStatus.OK);
    }

    /**
     * search a patientRequestDTO form FHIR DB.
     *
     * @param patientRequestDTO - patientRequestDTO dto
     * @return success response of patientDTO Entity
     */
    @PostMapping("/search")
    public SuccessResponse<PatientDTO> searchPatient(@RequestBody PatientRequestDTO patientRequestDTO) {
        return new SuccessResponse<>(SuccessCode.GOT_PATIENT, patientService.searchPatient(patientRequestDTO), patientService.searchPatient(patientRequestDTO).size(), HttpStatus.OK);
    }

}
