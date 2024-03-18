package com.mdtlabs.coreplatform.fhirmapper.patient.service.impl;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.Assessment.service.AssessmentService;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirMapper;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;

import ca.uhn.fhir.rest.gclient.IQuery;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Provenance;
import org.hl7.fhir.r4.model.Resource;
import org.hl7.fhir.r4.model.ServiceRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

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

    @Autowired
    private AssessmentService assessmentService;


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
                .count(request.getLimit())
                .offset(request.getSkip())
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

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Map<String, Object>> getPatientStatus(String patientId, String type) {
        Bundle bundle = getServiceRequestByPatientId(patientId, null);
        Map<String, Resource> resourceMap = new HashMap<>();

        if (bundle.getEntry().isEmpty()) {
            throw new Validation(1008);
        }

        //Create Resource Map
        bundle.getEntry().forEach(entry -> {
            String resourceType = String.valueOf(entry.getResource().getResourceType());
            resourceMap.put(StringUtil.concatString(resourceType, Constants.FORWARD_SLASH,
                    fhirUtils.getIdFromReference(StringUtil.concatString(Constants.FORWARD_SLASH, resourceType,
                            Constants.FHIR_PATIENT_ID_REGEX), entry.getResource().getId())), entry.getResource());
        });

        List<Map<String, Object>> patientStatusList = new ArrayList<>();
        bundle.getEntry().forEach(entry -> {
            if (Constants.FHIR_RESOURCE_SERVICE_REQUEST.equals(String.valueOf(entry.getResource().getResourceType()))) {
                ServiceRequest serviceRequest = (ServiceRequest) entry.getResource();
                Map<String, Object> map = new HashMap<>();

                map.put(Constants.ID, fhirUtils.getIdFromReference(StringUtil.concatString(Constants.FORWARD_SLASH,
                        Constants.FHIR_RESOURCE_SERVICE_REQUEST, Constants.FHIR_PATIENT_ID_REGEX), serviceRequest.getId()));
                map.put(Constants.STATUS, serviceRequest.getIdentifier().getFirst().getValue());

                //set Referred Site Name
                Encounter encounter = (Encounter) resourceMap.get(serviceRequest.getEncounter().getReference());
                String status = encounter.getIdentifier().isEmpty() ? null
                        : encounter.getIdentifier().getFirst().getValue();

                map.put(Constants.ASSESSMENT_TYPE, status);
                map.put(Constants.IS_EDITABLE, type.equals(status));
                patientStatusList.add(map);
            }
        });
        return patientStatusList;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ResponseEntity<FhirResponseDTO> updateStatusOfServiceRequest(RequestDTO requestDTO) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);

        Bundle responseBundle = getServiceRequestByPatientId(requestDTO.getPatientId(), requestDTO.getTicketId());
        responseBundle.getEntry().forEach(entry -> {
            if (Constants.FHIR_RESOURCE_SERVICE_REQUEST.equals(String.valueOf(entry.getResource().getResourceType()))) {
                ServiceRequest serviceRequest = (ServiceRequest) entry.getResource();
                String id = fhirUtils.getIdFromReference(
                        StringUtil.concatString(Constants.FORWARD_SLASH, Constants.FHIR_RESOURCE_SERVICE_REQUEST, Constants.FHIR_PATIENT_ID_REGEX),
                        serviceRequest.getId());
                serviceRequest.setIdentifier(List.of(new Identifier().setSystem(Constants.EXAMPLE_SYSTEM_URL)
                        .setValue(requestDTO.getPatientStatus())));
                fhirUtils.setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_SERVICE_REQUEST, Constants.FORWARD_SLASH, id),
                        StringUtil.concatString(Constants.FHIR_BASE_URL, id),
                        Bundle.HTTPVerb.PUT, serviceRequest, bundle, requestDTO.getProvenance());
            }
        });
        return restApiUtil.postBatchRequest(fhirServerUrl, restApiUtil.constructRequestEntity(bundle));
    }

    /**
     * Return ServiceRequest Based on patientId and req Id
     *
     * @param patientFhirId patient FHIR id
     * @return Bundle Object
     */
    private Bundle getServiceRequestByPatientId(String patientFhirId, String serviceRequestId) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        IQuery<?> query = client.search().forResource(ServiceRequest.class)
                .sort().descending(ServiceRequest.RES_ID)
                .include(ServiceRequest.INCLUDE_ENCOUNTER)
                .where(ServiceRequest.SUBJECT.hasId(StringUtil.concatString(Constants.FHIR_RESOURCE_PATIENT,
                        Constants.FORWARD_SLASH, patientFhirId)))
                .where(ServiceRequest.STATUS.exactly().identifier(Constants.ACTIVE));
        if (!Objects.isNull(serviceRequestId)) {
            query = query.where(ServiceRequest.RES_ID.exactly().identifier(
                    StringUtil.concatString(Constants.FHIR_RESOURCE_SERVICE_REQUEST, Constants.FORWARD_SLASH, serviceRequestId)));
        }

        return query.returnBundle(Bundle.class).execute();
    }
    
}
