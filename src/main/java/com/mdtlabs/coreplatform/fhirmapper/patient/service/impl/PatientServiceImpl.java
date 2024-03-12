package com.mdtlabs.coreplatform.fhirmapper.patient.service.impl;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirMapper;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.ArrayList;
import java.util.List;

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
    public List<PatientDTO> getPatientList(PatientRequestDTO patientRequestDTO) {
        Bundle bundle = getPatientListByVillageName(patientRequestDTO);
        List<PatientDTO> patients = fhirMapper.mapFhirPatientResourceIntoPatients(bundle);
        return patients;
    }

    /**
     * Get Patient by VillageName
     *
     * @param request patientRequestDTO
     * @return Bundle
     */
    private Bundle getPatientListByVillageName(PatientRequestDTO request) {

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

    /**
     * Get Patient details
     *
     * @param patientDTO
     * @return PatientRequest Object
     */
    @Override
    public PatientDTO getPatientDetails(PatientDTO patientDTO) {
        Bundle bundle = getPatientDetailsByPatientId(patientDTO);
        List<PatientDTO> patient = fhirMapper.mapFhirPatientResourceIntoPatients(bundle);
        return !patient.isEmpty() ? patient.getFirst() : null;
    }

    /**
     * Get Patient details by Identifier patientId
     *
     * @param patientDTO patientId value
     * @return Bundle Object
     */
    public Bundle getPatientDetailsByPatientId(PatientDTO patientDTO) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        return client.search().forResource(Patient.class)
                .where(Patient.RES_ID.exactly().identifier(patientDTO.getPatientId())).include(Patient.INCLUDE_LINK)
                .returnBundle(Bundle.class)
                .execute();
    }

    /**
     * search Patient
     *
     * @param patientRequestDTO patientRequestDTO
     * @return List<PatientDTO>
     */
    public List<PatientDTO> searchPatient(PatientRequestDTO patientRequestDTO) {
        Bundle groupValue = new Bundle();
        if (CommonUtil.isAllAlphabetic(patientRequestDTO.getSearchText())) {
            getMergedBundle(getPatientByName(patientRequestDTO), groupValue);
        } else if (CommonUtil.isAllNumeric(patientRequestDTO.getSearchText())) {
            getMergedBundle(getPatientById(patientRequestDTO), groupValue);
            getMergedBundle(getPatientByPhoneNumber(patientRequestDTO), groupValue);
        }
        List<PatientDTO> patient = fhirMapper.mapFhirPatientResourceIntoPatients(groupValue);
        List<PatientDTO> filteredPatient = new ArrayList<>();
        patient.forEach(myPatient -> {
            if (!filteredPatient.contains(myPatient)) {
                filteredPatient.add(myPatient);
            }
        });

        return filteredPatient;
    }


    /**
     * Merge a bundle
     *
     * @param bundleValue bundle
     * @param mergedBundle bundle
     */
    public void getMergedBundle(Bundle bundleValue, Bundle mergedBundle) {
        bundleValue.getEntry().forEach(mergedBundle::addEntry);
    }

    /**
     * Get Patient by phoneNumber
     *
     * @param request patientRequestDTO
     * @return Bundle
     */
    private Bundle getPatientByPhoneNumber(PatientRequestDTO request) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());

        return client.search()
                .forResource(Patient.class)
                .where(Patient.TELECOM.exactly().systemAndValues(Constants.PHONE, request.getSearchText()))
                .returnBundle(Bundle.class)
                .sort().ascending(Patient.RES_ID)
                .offset(request.getCount() * request.getPage())
                .count(request.getCount())
                .execute();
    }

    /**
     * Get Patient by Identifier
     *
     * @param request patientRequestDTO
     * @return Bundle
     */
    private Bundle getPatientById(PatientRequestDTO request) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        return client.search()
                .forResource(Patient.class)
                .where(Patient.IDENTIFIER.exactly().systemAndValues(request.getIdSystem(), request.getSearchText()))
                .returnBundle(Bundle.class)
                .sort().ascending(Patient.RES_ID)
                .offset(request.getCount() * request.getPage())
                .count(request.getCount())
                .execute();
    }

    /**
     * Get Patient by name
     *
     * @param request patient
     * @return Bundle Object
     */
    public Bundle getPatientByName(@RequestBody PatientRequestDTO request) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        return client.search()
                .forResource(Patient.class)
                .where(Patient.NAME.matches().value(request.getSearchText()))
                .returnBundle(Bundle.class)
                .sort().ascending(Patient.RES_ID)
                .offset(request.getCount() * request.getPage())
                .count(request.getCount())
                .execute();
    }
    
}
