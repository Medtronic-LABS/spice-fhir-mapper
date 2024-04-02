package com.mdtlabs.coreplatform.fhirmapper.patient.service.impl;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirMapper;
import com.mdtlabs.coreplatform.fhirmapper.household.service.HouseholdService;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;

import ca.uhn.fhir.rest.gclient.IQuery;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.Resource;
import org.hl7.fhir.r4.model.ServiceRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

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
    private FhirAssessmentMapper fhirAssessmentMapper;

    @Autowired
    private FhirUtils fhirUtils;

    @Autowired
    private RestApiUtil restApiUtil;

    @Autowired
    private HouseholdService householdService;

    /**
     * Search Patient
     *
     * @param patientRequestDTO patientRequestDTO
     * @return PatientRequest Object
     */
    @Override
    public Map<String, Object> getPatientList(PatientRequestDTO patientRequestDTO) {
        String url = String.format(Constants.PATIENT_LIST_PARAMS, FhirIdentifierConstants.VILLAGE_SYSTEM_URL,
                String.join(Constants.COMMA, patientRequestDTO.getVillageIds()), Constants.ACTIVE,
                patientRequestDTO.getLimit(), patientRequestDTO.getSkip());
        String urlForTotalCount = String.format(Constants.PATIENT_LIST_PARAMS_TOTAL_COUNT, FhirIdentifierConstants.VILLAGE_SYSTEM_URL,
                String.join(Constants.COMMA, patientRequestDTO.getVillageIds()), Constants.ACTIVE, Constants.ZERO);
        Map<String, Object> responseMap = new HashMap<>();
        Bundle bundle = getPatientListByUrl(url);
        Bundle bundleForTotalCount = getPatientListByUrl(urlForTotalCount);
        responseMap.put(Constants.TOTAL_COUNT, bundleForTotalCount.getTotal());
        List<PatientDTO> patientList = new ArrayList<>();
        bundle.getEntry().forEach(entry -> {
            PatientDTO patientDTO = new PatientDTO();
            Patient patient = (Patient) entry.getResource();
            patientList.add(fhirMapper.toPatients(patient, patientDTO));
        });
        responseMap.put(Constants.PATIENT_LIST, patientList);
        return responseMap;
    }

    /**
     * Get Patient by URL params
     *
     * @param url url details
     * @return Bundle
     */
    private Bundle getPatientListByUrl(String url) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        return client.search().byUrl(url).returnBundle(Bundle.class).execute();
    }

    /**
     * Get Patient details
     *
     * @param requestDTO patient Details
     * @return PatientRequest Object
     */
    @Override
    public PatientDetailsDTO getPatientDetails(RequestDTO requestDTO) {
        if (Objects.isNull(requestDTO.getId())) {
            throw new DataNotAcceptableException(1009);
        }

        PatientDetailsDTO patientDetailsDTO = new PatientDetailsDTO();
        Bundle bundle = getPatientDetailsByPatientId(requestDTO.getPatientId());
        HouseholdDTO householdDTO;
        if (Constants.ZERO == bundle.getTotal()) {
            householdDTO = householdService.getHouseholdByMemberPatientId(requestDTO.getPatientId(),
                    List.of(Constants.FHIR_RESOURCE_LOCATION, Constants.FHIR_RESOURCE_RELATED_PERSON));
            if (!Objects.isNull(householdDTO)
                    && !Objects.isNull(householdDTO.getHouseholdMembers())
                    && householdDTO.getHouseholdMembers().isEmpty()) {
                throw new Validation(1007);
            }
            HouseholdMemberDTO householdMemberDTO = householdDTO.getHouseholdMembers().getFirst();
            //Set patient Details
            patientDetailsDTO.setPatientId(householdMemberDTO.getPatientId());
            patientDetailsDTO.setName(householdMemberDTO.getName());
            patientDetailsDTO.setBirthDate(householdMemberDTO.getDateOfBirth());
            patientDetailsDTO.setPhoneNumber(householdMemberDTO.getPhoneNumber());
            patientDetailsDTO.setGender(householdMemberDTO.getGender());
            patientDetailsDTO.setMemberId(householdMemberDTO.getId());
        } else {
            PatientDTO patientDTO = new PatientDTO();
            householdDTO = householdService.getHouseholdByMemberPatientId(requestDTO.getPatientId(),
                    List.of(Constants.FHIR_RESOURCE_LOCATION));
            bundle.getEntry().forEach(entry -> {
                Patient patient = (Patient) entry.getResource();
                fhirMapper.toPatients(patient, patientDTO);
            });

            //Set patient Details
            patientDetailsDTO.setPatientId(patientDTO.getPatientId());
            patientDetailsDTO.setName(patientDTO.getName());
            patientDetailsDTO.setBirthDate(patientDTO.getBirthDate());
            patientDetailsDTO.setPhoneNumber(patientDTO.getPhoneNumber());
            patientDetailsDTO.setGender(patientDTO.getGender());
            if (patientDetailsDTO.getGender().equals(Constants.FEMALE.toUpperCase())) {
                patientDetailsDTO.setPregnancyDetails(getPatientPregnancyDetails(patientDTO.getId()));
            }
        }
        patientDetailsDTO.setHouseHoldId(householdDTO.getHouseholdNo());
        patientDetailsDTO.setVillage(householdDTO.getVillage());
        patientDetailsDTO.setLandmark(householdDTO.getLandmark());
        return patientDetailsDTO;
    }

    /**
     * get PatientPregnancyDetails
     *
     * @param id patient Id
     * @return PregnancyDetailsDTO
     */
    public PregnancyDetailsDTO getPatientPregnancyDetails(String id) {
        String url = String.format(Constants.GET_PATIENT_WITH_OBSERVATION_PARAMS,
                FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL,
                Constants.GENERAL_OBSERVATION, id);
        Bundle bundleObservation = getPatientListByUrl(url);
        Map<String, Observation> clinicalInfo = new HashMap<>();
        bundleObservation.getEntry().forEach(entry -> {
            Observation observation = (Observation) entry.getResource();
            clinicalInfo.put(observation.getCode().getText(), observation);
        });
        return fhirAssessmentMapper.setPatientBasicDetails(clinicalInfo);
    }

    /**
     * Get Patient details by Identifier patientId
     *
     * @param id patientId value
     * @return Bundle Object
     */
    public Bundle getPatientDetailsByPatientId(String id) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        return client.search().forResource(Patient.class)
                .where(Patient.IDENTIFIER.exactly().systemAndValues(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, id))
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
            String nameUrl = String.format(Constants.PATIENT_PARAMS_NAME, patientRequestDTO.getSearchText());
            String url = String.format(Constants.RELATED_PERSON_LIST_PARAMS, FhirIdentifierConstants.VILLAGE_SYSTEM_URL,
                    String.join(Constants.COMMA, patientRequestDTO.getVillageIds()),
                    patientRequestDTO.getLimit(), patientRequestDTO.getSkip());
            url = StringUtil.concatString(url, nameUrl);
            getMergedBundle(getPatientListByUrl(url), groupValue);
        } else if (CommonUtil.isAllNumeric(patientRequestDTO.getSearchText())) {
            String patientIdUrl = StringUtil.concatString(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, Constants.VERTICAL_BAR,
                    patientRequestDTO.getSearchText());
            String patientIdParam = StringUtil.concatString(String.format(Constants.RELATED_PERSON_LIST_PARAMS,
                            FhirIdentifierConstants.VILLAGE_SYSTEM_URL,
                            String.join(Constants.COMMA, patientRequestDTO.getVillageIds()),
                            patientRequestDTO.getLimit(), patientRequestDTO.getSkip()),
                    String.format(Constants.PATIENT_PARAMS_PATIENT_ID, patientIdUrl));
            String telecomParam = StringUtil.concatString(String.format(Constants.RELATED_PERSON_LIST_PARAMS,
                            FhirIdentifierConstants.VILLAGE_SYSTEM_URL,
                            String.join(Constants.COMMA, patientRequestDTO.getVillageIds()),
                            patientRequestDTO.getLimit(), patientRequestDTO.getSkip()),
                    String.format(Constants.PATIENT_PARAMS_TELECOM, patientRequestDTO.getSearchText()));
            getMergedBundle(getPatientListByUrl(patientIdParam), groupValue);
            getMergedBundle(getPatientListByUrl(telecomParam), groupValue);
        }
        List<PatientDTO> patient = new ArrayList<>();
        groupValue.getEntry().forEach(entry -> {
            PatientDTO patientDTO = new PatientDTO();
            RelatedPerson relatedPerson = (RelatedPerson) entry.getResource();
            fhirMapper.relatedPersontoPatients(relatedPerson, patientDTO);
            patient.add(patientDTO);
        });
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
                    fhirUtils.getIdFromHistoryUrl(entry.getResource().getId())), entry.getResource());
        });

        List<Map<String, Object>> patientStatusList = new ArrayList<>();
        bundle.getEntry().forEach(entry -> {
            if (Constants.FHIR_RESOURCE_SERVICE_REQUEST.equals(String.valueOf(entry.getResource().getResourceType()))) {
                ServiceRequest serviceRequest = (ServiceRequest) entry.getResource();
                Map<String, Object> map = new HashMap<>();

                map.put(Constants.ID, fhirUtils.getIdFromHistoryUrl(serviceRequest.getId()));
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
                String id = fhirUtils.getIdFromHistoryUrl(serviceRequest.getId());
                serviceRequest.setIdentifier(List.of(new Identifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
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

    /**
     * Create New patient in FHIR
     *
     * @param patientId  patientId Details
     * @param bundle     Bundle Object
     * @return String Patient Reference
     */
    public Map<String, String>  createPatient(String patientId, Bundle bundle, ProvenanceDTO provenance) {
        Map<String, String> patientDetail = new HashMap<>();
        HouseholdMemberDTO householdMemberDTO = householdService.getHouseholdMemberByPatientId(patientId);
        patientDetail.put(Constants.MEMBER_ID, householdMemberDTO.getId());
        validatePatient(householdMemberDTO);
        String url = StringUtil.concatString(Constants.FHIR_RESOURCE_PATIENT, Constants.FORWARD_SLASH);
        if (!Objects.isNull(householdMemberDTO.getPatientReference())) {
            url = StringUtil.concatString(url, householdMemberDTO.getPatientReference());
        } else {
            String uuid = fhirUtils.getUniqueId();
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
            url = StringUtil.concatString(url, Constants.FHIR_BASE_URL, uuid);
            Patient patient = fhirAssessmentMapper.setPatient(new Patient(),
                    householdMemberDTO,
                    provenance.getUserId());
            fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, patient, bundle, provenance);
        }
        patientDetail.put(Constants.FHIR_RESOURCE_PATIENT, url);
        return patientDetail;
    }

    /**
     * Get Patient and validate and set FHIRId.
     *
     * @param householdMemberDTO patient Details
     */
    private void validatePatient(HouseholdMemberDTO householdMemberDTO) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        Bundle bundle = client.search().forResource(Patient.class)
                .where(Patient.IDENTIFIER.exactly()
                        .systemAndValues(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, householdMemberDTO.getPatientId()))
                .returnBundle(Bundle.class).execute();
        if (!bundle.getEntry().isEmpty()) {
            bundle.getEntry().forEach(entry -> {
                Patient patient = (Patient) entry.getResource();
                householdMemberDTO.setPatientReference(fhirUtils.getIdFromHistoryUrl(patient.getId()));
            });
        }
    }
    
}
