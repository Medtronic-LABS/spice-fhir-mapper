package com.mdtlabs.coreplatform.fhirmapper.patient.service.impl;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirMapper;
import com.mdtlabs.coreplatform.fhirmapper.message.SuccessCode;
import com.mdtlabs.coreplatform.fhirmapper.message.SuccessResponse;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Patient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.mdtlabs.coreplatform.fhirmapper.common.Constants.FHIR_RESOURCE_PATIENT;

/**
 * <p>
 * This class is a service class to perform operation on Patient
 * operations.
 * </p>
 *
 * @author Nanthinee sugumar created on Feb 28, 2024
 */
@Service
public class PatientServiceImpl implements PatientService {

    @Value("${app.fhir-server-url}")
    private String fhirServerUrl;

    @Autowired
    private FhirMapper fhirMapper;

    @Autowired
    private FhirUtils fhirUtils;

    @Autowired
    private RestApiUtil restApiUtil;


    /**
     * Search Patient
     *
     * @param patientRequestDTO patientRequestDTO
     * @return PatientRequest Object
     */
    @Override
    public List<PatientDTO> searchPatient(PatientRequestDTO patientRequestDTO) {
        Bundle bundle = getPatientByNameAndPhoneNumber(patientRequestDTO);
        List<PatientDTO> patients = fhirMapper.mapFhirPatientResourceIntoPatients(bundle);
        return patients;
    }

    /**
     * Get Patient by name, phoneNumber and patientId
     *
     * @param request patient
     * @return Bundle Object
     */
    public Bundle getPatientByNameAndPhoneNumber(@RequestBody PatientRequestDTO request) {

        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        return client.search()
                .forResource(Patient.class)
                .where(Patient.ADDRESS_CITY.matches().value(String.join(", ", request.getVillageNames())))
                .count(request.getCount())
                .offset(request.getCount() * request.getPage())
                .count(request.getPage())
                .returnBundle(Bundle.class)
                .execute();

    }
}
