package com.mdtlabs.coreplatform.fhirmapper.patient.service.impl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.gclient.IQuery;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.r4.model.Annotation;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Bundle.BundleType;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Provenance;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.Resource;
import org.hl7.fhir.r4.model.ResourceType;
import org.hl7.fhir.r4.model.ServiceRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.ServicesException;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.MetaDataDTO;
import com.mdtlabs.coreplatform.commonservice.common.util.DateUtil;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.apiinterface.CqlApiInterface;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DiagnosisDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DiagnosisDTO.DiseaseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientFilterDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyInfo;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralTicketDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirMapper;
import com.mdtlabs.coreplatform.fhirmapper.household.service.HouseholdService;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;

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

    @Autowired
    private RedisTemplate<String, Map<String, List<MetaDataDTO>>> redisTemplate;

    @Autowired
    private CqlApiInterface cqlApiInterface;

    @Value("${app.smart-anc}")
    private Boolean isSmartAnc;

    /**
     * Search Patient
     *
     * @param patientRequestDTO patientRequestDTO
     * @return PatientRequest Object
     */
    @Override
    public Map<String, Object> getPatientList(PatientRequestDTO patientRequestDTO) {
        String url = String.format(Constants.PATIENT_LIST_PARAMS, patientRequestDTO.getLimit(),
                patientRequestDTO.getSkip(), Constants.MEDICAL_REVIEW);
        List<String> villageIdentifiers = patientRequestDTO.getVillageIds().stream().map(village ->
                StringUtil.concatString(FhirIdentifierConstants.VILLAGE_SYSTEM_URL, Constants.VERTICAL_BAR, String.valueOf(village))).toList();
        url = StringUtil.concatString(url, String.format(Constants.PATIENT_SUBJECT_IDENTIFIER, String.join(Constants.COMMA, villageIdentifiers)));
        List<String> existsIds = new ArrayList<>();
        if (!Objects.isNull(patientRequestDTO.getReferencePatientId())) {
            Bundle serviceRequestBundle = getServiceRequestByPatientId(patientRequestDTO.getReferencePatientId(), null,
                    Boolean.FALSE, null);
            serviceRequestBundle.getEntry().forEach(entry -> {
                existsIds.add(entry.getResource().getIdPart());
            });
            url = StringUtil.concatString(url, String.format(Constants.PATIENT_REFERENCE_FILTER_PARAM,
                    String.join(Constants.COMMA, existsIds)));
        }
        String filterUrl = constructUrlWithFilter(patientRequestDTO);
        if (!Constants.EMPTY_STRING.equals(filterUrl)) {
            url = StringUtil.concatString(url, filterUrl);
        } else {
            String basicFilter = String.format(Constants.PATIENT_STATUS_FILTER_PARAM, Constants.ACTIVE);
            url = StringUtil.concatString(url, basicFilter);
        }
        Bundle bundle = new Bundle();
        Map<String, Object> responseMap = new HashMap<>();
        patientSearchWithFilter(url, patientRequestDTO, bundle);
        List<PatientDTO> patientList = new ArrayList<>();
        bundle.getEntry().forEach(entry -> {
            if (ResourceType.Patient.equals(entry.getResource().getResourceType())) {
                PatientDTO patientDTO = new PatientDTO();
                Patient patient = (Patient) entry.getResource();
                patientList.add(fhirMapper.toPatient(patient, patientDTO));
            }
        });
        responseMap.put(Constants.PATIENT_LIST, patientList);
        responseMap.put(Constants.REFERENCE_PATIENT_ID, patientList.isEmpty() ? null : patientList.getLast().getId());
        return responseMap;
    }

    /**
     * GET Patient In FHIR based on searchText and status
     * @param url Server Url
     * @param patientRequestDTO request Details
     * @param bundle Bundle Object
     */
    private void patientSearchWithFilter(String url, PatientRequestDTO patientRequestDTO, Bundle bundle) {
        if (!Objects.isNull(patientRequestDTO.getSearchText())) {
            if (CommonUtil.isAllAlphabetic(patientRequestDTO.getSearchText())) {
                url = StringUtil.concatString(url,
                        String.format(Constants.PATIENT_NAME_SEARCH_PARAM, patientRequestDTO.getSearchText()));
                getMergedBundle(getPatientListByUrl(url), bundle);
            } else if (CommonUtil.isAllNumeric(patientRequestDTO.getSearchText())) {
                String phoneUrl = url;
                url = StringUtil.concatString(url,
                        String.format(Constants.PATIENT_PHONE_SEARCH_PARAM, patientRequestDTO.getSearchText()));
                phoneUrl = StringUtil.concatString(phoneUrl, String.format(Constants.PATIENT_IDENTIFIER_SEARCH_PARAM,
                        patientRequestDTO.getSearchText()));
                getMergedBundle(getPatientListByUrl(url), bundle);
                getMergedBundle(getPatientListByUrl(phoneUrl), bundle);
            }
        } else {
            getMergedBundle(getPatientListByUrl(url), bundle);
        }
    }

    /**
     * Add Filter to patientList Query
     * @param patientRequestDTO RequestDetails
     * @return Url to search
     */
    private String constructUrlWithFilter(PatientRequestDTO patientRequestDTO) {
        String url = Constants.EMPTY_STRING;
        if (!Objects.isNull(patientRequestDTO.getFilter())) {
            PatientFilterDTO filterDTO = patientRequestDTO.getFilter();
            if (!Objects.isNull(filterDTO.getPatientStatus()) && !filterDTO.getPatientStatus().isEmpty()) {
                url = StringUtil.concatString(url, String.format(Constants.PATIENT_STATUS_FILTER_PARAM,
                        String.join(Constants.COMMA, filterDTO.getPatientStatus())));
            }
            if (!Objects.isNull(filterDTO.getVisitDate()) && !filterDTO.getVisitDate().isEmpty()) {
                String startDate;
                String endDate;
                if (Constants.ONE == filterDTO.getVisitDate().size()) {
                    startDate = fhirUtils.getFhirDateString(filterDTO.getVisitDate().getFirst());
                    endDate = fhirUtils.getFhirDateString(filterDTO.getVisitDate().getFirst());
                } else {
                    startDate = fhirUtils.getFhirDateString(Constants.TODAY);
                    endDate = fhirUtils.getFhirDateString(Constants.TOMORROW);
                }
                url = StringUtil.concatString(url,
                        String.format(Constants.PATIENT_VISIT_DATE_FILTER, startDate, endDate));
            }
        }
        return url;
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
        PatientDetailsDTO patientDetailsDTO = new PatientDetailsDTO();
        Bundle bundle = getPatientDetailsByPatientId(requestDTO.getPatientId());
        HouseholdDTO householdDTO = householdService.getHouseholdByMemberPatientId(requestDTO.getPatientId(),
                List.of(String.valueOf(ResourceType.Location), String.valueOf(ResourceType.RelatedPerson)));
        if (Objects.isNull(householdDTO) || Objects.isNull(householdDTO.getHouseholdMembers()) ||
                householdDTO.getHouseholdMembers().isEmpty()) {
            throw new DataNotFoundException(1007);
        }
        HouseholdMemberDTO householdMemberDTO = householdDTO.getHouseholdMembers().getFirst();
        if (Constants.ZERO == bundle.getTotal()) {
            //Set patient Details
            patientDetailsDTO.setPatientId(householdMemberDTO.getPatientId());
            patientDetailsDTO.setName(householdMemberDTO.getName());
            patientDetailsDTO.setBirthDate(householdMemberDTO.getDateOfBirth());
            patientDetailsDTO.setPhoneNumber(householdMemberDTO.getPhoneNumber());
            patientDetailsDTO.setGender(householdMemberDTO.getGender().toLowerCase());
            patientDetailsDTO.setMemberId(householdMemberDTO.getId());
            patientDetailsDTO.setIsPregnant(householdMemberDTO.getIsPregnant());
            patientDetailsDTO.setVillageId(householdMemberDTO.getVillageId());
        } else {
            PatientDTO patientDTO = new PatientDTO();
            bundle.getEntry().forEach(entry -> {
                Patient patient = (Patient) entry.getResource();
                fhirMapper.toPatient(patient, patientDTO);
            });
            //Set patient Details
            patientDetailsDTO.setPatientId(patientDTO.getPatientId());
            patientDetailsDTO.setName(patientDTO.getName());
            patientDetailsDTO.setBirthDate(patientDTO.getBirthDate());
            patientDetailsDTO.setPhoneNumber(patientDTO.getPhoneNumber());
            patientDetailsDTO.setGender(patientDTO.getGender().toLowerCase());
            patientDetailsDTO.setId(patientDTO.getId());
            patientDetailsDTO.setMemberId(householdMemberDTO.getId());
            patientDetailsDTO.setIsPregnant(householdMemberDTO.getIsPregnant());
            patientDetailsDTO.setVillageId(householdMemberDTO.getVillageId());
        }
        patientDetailsDTO.setRelationship(householdMemberDTO.getHouseholdHeadRelationship());
        patientDetailsDTO.setHouseHoldId(householdDTO.getId());
        patientDetailsDTO.setHouseHoldNumber(householdDTO.getHouseholdNo());
        patientDetailsDTO.setVillage(householdDTO.getVillage());
        patientDetailsDTO.setLandmark(householdDTO.getLandmark());
        if (patientDetailsDTO.getGender().equalsIgnoreCase(Constants.FEMALE)) {
            patientDetailsDTO.setPregnancyDetails(getPatientPregnancyDetails(patientDetailsDTO.getId(),
                    patientDetailsDTO.getMemberId(), patientDetailsDTO.getPatientId()));
            HouseholdMemberDTO childValues = householdService.getChildMemberByMotherId(requestDTO.getPatientId());
            if (!Objects.isNull(childValues)) {
                patientDetailsDTO.setChildPatientId(childValues.getPatientId());
            }
        }
        return patientDetailsDTO;
    }

    /**
     * get PatientPregnancyDetails
     *
     * @param id patient Id
     * @return PregnancyDetailsDTO
     */
    public PregnancyDetailsDTO getPatientPregnancyDetails(String id, String memberId, String patientId) {
        PregnancyDetailsDTO pregnancyDetailsDTO = new PregnancyDetailsDTO();
        if (Boolean.TRUE.equals(isSmartAnc) && Objects.nonNull(patientId)) {
            try {
                Map<String, Object> results = cqlApiInterface.getAncResultByPatientId(patientId,
                        CommonUtil.getAuthToken(), CommonUtil.getClient()).getBody();
                pregnancyDetailsDTO.setSmartAncContactDetails(Objects.isNull(results) || results.isEmpty()
                        ? null : new ObjectMapper().writeValueAsString(results));
            } catch (JsonProcessingException e) {
                throw new ServicesException(1005);
            }
        }
        Map<String, PregnancyInfo> pregnancyInfo = getPregnancyInfoFromPatientVitals(List.of(memberId));
        if (!Objects.isNull(pregnancyInfo.get(memberId))) {
            pregnancyDetailsDTO.setLastMenstrualPeriod(pregnancyInfo.get(memberId).getLastMenstrualPeriod());
            pregnancyDetailsDTO.setEstimatedDeliveryDate(pregnancyInfo.get(memberId).getEstimatedDeliveryDate());
        }
        setVisitCount(Constants.PREGNANCY_ANC_MEDICAL_REVIEW, id, pregnancyDetailsDTO);
        setVisitCount(Constants.PNC_MOTHER_MEDICAL_REVIEW, id, pregnancyDetailsDTO);
        setVisitCount(Constants.PNC_CHILD_MEDICAL_REVIEW, id, pregnancyDetailsDTO);
        return pregnancyDetailsDTO;
    }

    /**
     * Set Visit Number Based on assessment type
     *
     * @param assessmentType      AssessmentType
     * @param id                  Id Value
     * @param pregnancyDetailsDTO PregnancyDetails
     */
    private void setVisitCount(String assessmentType, String id, PregnancyDetailsDTO pregnancyDetailsDTO) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        Bundle bundle = client.search().forResource(Encounter.class).where(Encounter.IDENTIFIER.exactly()
                        .systemAndValues(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL, assessmentType))
                .where(Encounter.SUBJECT.hasId(id)).sort().descending(Encounter.RES_ID).returnBundle(Bundle.class)
                .count(Constants.ONE).execute();
        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            Encounter encounter = (Encounter) entry.getResource();
            Long visitNumber = getVisitNumber(encounter);
            if (Constants.PREGNANCY_ANC_MEDICAL_REVIEW.equalsIgnoreCase(assessmentType)) {
                pregnancyDetailsDTO.setAncVisitMedicalReview(visitNumber);
            } else if (Constants.PNC_CHILD_MEDICAL_REVIEW.equalsIgnoreCase(assessmentType)) {
                pregnancyDetailsDTO.setChildHoodVisitMedicalReview(visitNumber);
            } else if (Constants.PNC_MOTHER_MEDICAL_REVIEW.equalsIgnoreCase(assessmentType)) {
                pregnancyDetailsDTO.setPncVisitMedicalReview(visitNumber);
            }
        }
    }

    /**
     * Get VisitNumber From Encounter
     * @param encounter Encounter Details
     * @return VisitNumber
     */
    private Long getVisitNumber(Encounter encounter) {
        Long visitNumber = null;
        for (Identifier identifier: encounter.getIdentifier()) {
            if (FhirIdentifierConstants.VISIT_NUMBER_SYSTEM_URL.equals(identifier.getSystem())) {
                visitNumber =  Long.parseLong(identifier.getValue());
                break;
            }
        }
        return visitNumber;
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
    public Map<String, Object> searchPatient(PatientRequestDTO patientRequestDTO) {
        Bundle groupValue = new Bundle();
        List<String> villageIdentifiers = patientRequestDTO.getVillageIds().stream().map(village ->
                StringUtil.concatString(FhirIdentifierConstants.VILLAGE_SYSTEM_URL, Constants.VERTICAL_BAR, String.valueOf(village))).toList();
        String villageUrl = String.format(Constants.IDENTIFIER_QUERY, String.join(Constants.COMMA, villageIdentifiers));
        if (CommonUtil.isAllAlphabetic(patientRequestDTO.getSearchText())) {
            String nameUrl = String.format(Constants.PATIENT_PARAMS_NAME, patientRequestDTO.getSearchText());
            String url = String.format(Constants.RELATED_PERSON_LIST_PARAMS,
                    patientRequestDTO.getLimit(), patientRequestDTO.getSkip());
            url = StringUtil.concatString(url, nameUrl, villageUrl);
            getMergedBundle(getPatientListByUrl(url), groupValue);
        } else if (CommonUtil.isAllNumeric(patientRequestDTO.getSearchText())) {
            String patientIdParam = StringUtil.concatString(String.format(Constants.RELATED_PERSON_LIST_PARAMS,
                            patientRequestDTO.getLimit(), patientRequestDTO.getSkip()),
                    String.format(Constants.PATIENT_PARAMS_PATIENT_ID, patientRequestDTO.getSearchText()), villageUrl);
            String telecomParam = StringUtil.concatString(String.format(Constants.RELATED_PERSON_LIST_PARAMS,
                            patientRequestDTO.getLimit(), patientRequestDTO.getSkip()),
                    String.format(Constants.PATIENT_PARAMS_TELECOM, patientRequestDTO.getSearchText()), villageUrl);
            getMergedBundle(getPatientListByUrl(patientIdParam), groupValue);
            getMergedBundle(getPatientListByUrl(telecomParam), groupValue);
        }
        List<PatientDTO> patient = new ArrayList<>();
        groupValue.getEntry().forEach(entry -> {
            PatientDTO patientDTO = new PatientDTO();
            RelatedPerson relatedPerson = (RelatedPerson) entry.getResource();
            fhirMapper.relatedPersonToPatient(relatedPerson, patientDTO);
            patient.add(patientDTO);
        });
        List<PatientDTO> filteredPatient = new ArrayList<>();
        patient.forEach(myPatient -> {
            if (!filteredPatient.contains(myPatient)) {
                filteredPatient.add(myPatient);
            }
        });
        Map<String, Object> responseMap = new HashMap<>();
        responseMap.put(Constants.PATIENT_LIST, filteredPatient);
        responseMap.put(Constants.REFERENCE_PATIENT_ID, filteredPatient.isEmpty() ? null : filteredPatient.getLast().getMemberId());
        return responseMap;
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
    public Map<String, Object> getPatientStatus(RequestDTO requestDTO) {
        Bundle bundle = getServiceRequestByPatientId(null, requestDTO.getTicketType(),
                requestDTO.getType(), null, requestDTO.getMemberId());
        Map<String, Object> responseMap = new HashMap<>();
        String existingStatus = Constants.EMPTY_STRING;
        ServiceRequest serviceRequest = null;
        if (bundle.getTotal() > Constants.ZERO) {
            serviceRequest = (ServiceRequest) bundle.getEntry().getFirst().getResource();
            String id = serviceRequest.getIdPart();
            responseMap.put(Constants.ID, id);
            for (Identifier identifier : serviceRequest.getIdentifier()) {
                if (!responseMap.containsKey(Constants.STATUS) &&
                        identifier.getSystem().equals(FhirIdentifierConstants.PATIENT_CURRENT_STATUS_SYSTEM_URL)) {
                    existingStatus = identifier.getValue();
                    responseMap.put(Constants.STATUS, identifier.getValue());
                    break;
                }
            }
        }
        if (Constants.FEMALE.equalsIgnoreCase(requestDTO.getGender()) && Boolean.TRUE.equals(requestDTO.getIsPregnant())) {
            Map<String, PregnancyInfo> pregnancyInfoMap = getPregnancyInfoFromPatientVitals(
                    List.of(requestDTO.getMemberId()));
            PregnancyInfo pregnancyInfo = pregnancyInfoMap.get(requestDTO.getMemberId());
            String status = getPregnancyDetails(pregnancyInfo, existingStatus, requestDTO.getIsPregnant());
            updateServiceRequest(serviceRequest, status, existingStatus, requestDTO.getProvenance());
            responseMap.put(Constants.STATUS, status);
        }
        return responseMap;
    }

    /**
     * Update ServiceRequest values
     * @param serviceRequest ServiceRequest
     * @param status status
     * @param currentStatus currentStatus
     * @param requestDTO RequestDto values
     */
    private void updateServiceRequest(ServiceRequest serviceRequest, String status, String currentStatus,
                                      ProvenanceDTO requestDTO) {
        if (!status.equalsIgnoreCase(currentStatus) && !Objects.isNull(serviceRequest)) {
            Bundle bundleForSave = new Bundle().setType(BundleType.TRANSACTION);
            for (Identifier identifier : serviceRequest.getIdentifier()) {
                if (identifier.getSystem().equals(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)) {
                    identifier.setValue(status);
                    break;
                }
            }
            fhirUtils.setBundle(
                    StringUtil.concatString(String.valueOf(ResourceType.ServiceRequest), Constants.FORWARD_SLASH, serviceRequest.getIdPart()),
                    StringUtil.concatString(String.valueOf(ResourceType.ServiceRequest), Constants.FORWARD_SLASH, serviceRequest.getIdPart()),
                    Bundle.HTTPVerb.PUT, serviceRequest, bundleForSave, requestDTO);
            restApiUtil.postBatchRequest(fhirServerUrl, restApiUtil.constructRequestEntity(bundleForSave));
        }
    }

    /**
     * Update Patient status Based on PregnancyDetails
     *
     * @param pregnancyInfo deliveryDate
     * @param status    Current Status
     * @return Status
     */
    private String getPregnancyDetails(PregnancyInfo pregnancyInfo , String status, Boolean isPregnant) {
        String iccmStatus = getIccmStatus(status);
        Date dateValue = Objects.isNull(pregnancyInfo) ? null : pregnancyInfo.getDateOfDelivery();
        if (Boolean.TRUE.equals(isPregnant)) {
            long weeks = DateUtil.daysSincePastInWeeks(dateValue);
            if (Objects.isNull(dateValue) && !status.contains(Constants.PREGNANCY)) {
                status = setIccmStatus(iccmStatus, Constants.PREGNANCY);
            } else if (!Objects.isNull(dateValue) && weeks < Constants.SEVEN && !status.contains(Constants.POSTPADAM)) {
                status = setIccmStatus(iccmStatus, Constants.POSTPADAM);
            } else if (!Objects.isNull(dateValue) && weeks > Constants.SEVEN &&
                    DateUtil.daysSincePastInMonths(dateValue) < Constants.SIXTEEN &&
                    !status.contains(Constants.LACTATING)) {
                status = setIccmStatus(iccmStatus, Constants.LACTATING);
            }
        } else {
            status = iccmStatus;
        }
        return status;
    }

    /**
     * Concat Both Iccmstatus and regular status
     * @param iccmStatus IccmStatus
     * @param status Regular status
     * @return status
     */
    private String setIccmStatus(String iccmStatus, String status) {
        return !Objects.isNull(iccmStatus) && !iccmStatus.isEmpty() ?
                StringUtil.concatString(iccmStatus, Constants.COMMA, status) : status;
    }

    /**
     * Get ICCM status from current status
     * @param status status
     * @return currentIccm status
     */
    private String getIccmStatus(String status) {
        String[] currentStatus = status.split(Constants.COMMA);
        String iccmStatus = Constants.EMPTY_STRING;
        for (String statusValue : currentStatus) {
            if (!Constants.PREGNANCY_STATUS.contains(statusValue)) {
                iccmStatus = statusValue;
                break;
            }
        }
        return iccmStatus;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ResponseEntity<FhirResponseDTO> updateStatusOfServiceRequest(RequestDTO requestDTO) {
        Bundle bundle = new Bundle().setType(BundleType.TRANSACTION);
        Bundle responseBundle = getServiceRequestByPatientId(requestDTO.getPatientId(), requestDTO.getTicketType(),
                requestDTO.getType(), Constants.COMPLETED_SMALLER_CASE, null);
        responseBundle.getEntry().forEach(entry -> {
            if (String.valueOf(ResourceType.ServiceRequest).equals(String.valueOf(entry.getResource().getResourceType()))) {
                ServiceRequest serviceRequest = (ServiceRequest) entry.getResource();
                String id = fhirUtils.getIdFromHistoryUrl(serviceRequest.getId());
                serviceRequest.getIdentifier().forEach(identifier ->  {
                    if (FhirIdentifierConstants.PATIENT_CURRENT_STATUS_SYSTEM_URL.equals(identifier.getSystem())) {
                        identifier.setValue(requestDTO.getPatientStatus());
                    }
                });

                if (Constants.RECOVERED.equals(requestDTO.getPatientStatus())) {
                    serviceRequest.setStatus(ServiceRequest.ServiceRequestStatus.COMPLETED);
                    serviceRequest.setPriority(ServiceRequest.ServiceRequestPriority.ROUTINE);
                }

                fhirUtils.setBundle(StringUtil.concatString(String.valueOf(ResourceType.ServiceRequest), Constants.FORWARD_SLASH, id),
                        StringUtil.concatString(Constants.FHIR_BASE_URL, id),
                        Bundle.HTTPVerb.PUT, serviceRequest, bundle, requestDTO.getProvenance());
            }
        });
        return bundle.getEntry().isEmpty() ? null : restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));
    }

    /**
     * Create New patient in FHIR
     *
     * @param patientId  patientId Details
     * @param bundle     Bundle Object
     * @return String Patient Reference
     */
    public Map<String, String> createPatient(String patientId, Bundle bundle, ProvenanceDTO provenance) {
        Map<String, String> patientDetail = new HashMap<>();
        HouseholdMemberDTO householdMemberDTO = householdService.getHouseholdMemberByPatientId(patientId);
        patientDetail.put(Constants.MEMBER_ID, householdMemberDTO.getId());
        validatePatient(householdMemberDTO);
        String url = StringUtil.concatString(String.valueOf(ResourceType.Patient), Constants.FORWARD_SLASH);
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
        patientDetail.put(String.valueOf(ResourceType.Patient), url);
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

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ReferralTicketDTO> getReferralTicketes(String patientId, String serviceRequestId, String type,
                                                       String assessmentType) {
        List<ReferralTicketDTO> referralTicketDTOS = new ArrayList<>();
        Bundle bundle = getServiceRequestByPatientId(patientId, serviceRequestId, Boolean.TRUE, type);
        Map<String, Resource> resourceMap = new HashMap<>();
        Map<String, Date> providencdeResourceMap = new HashMap<>();
        List<Map<String, Object>> referredDates = new ArrayList<>();
        //Create Resource Map
        bundle.getEntry().forEach(entry -> {
            if (ResourceType.Provenance.equals(entry.getResource().getResourceType())) {
                Provenance provenance = (Provenance) entry.getResource();
                if (!provenance.getAgent().getFirst().isEmpty() &&
                        !provenance.getAgent().getFirst().getRole().isEmpty() &&
                        Constants.POST.equals(provenance.getAgent().getFirst().getRole().getFirst().getText())) {
                    providencdeResourceMap.put(provenance.getTarget().getFirst().getReferenceElement().getIdPart(),
                            provenance.getRecorded());
                }
            } else {
                String resourceType = String.valueOf(entry.getResource().getResourceType());
                resourceMap.put(StringUtil.concatString(resourceType, Constants.FORWARD_SLASH,
                        fhirUtils.getIdFromHistoryUrl(entry.getResource().getId())), entry.getResource());
            }
        });

        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            ReferralTicketDTO referralTicketDTO = new ReferralTicketDTO();
            if (String.valueOf(ResourceType.ServiceRequest).equals(String.valueOf(entry.getResource().getResourceType()))) {
                ServiceRequest serviceRequest = (ServiceRequest) entry.getResource();
                String id = fhirUtils.getIdFromHistoryUrl(serviceRequest.getId());
                Map<String, Object> referredDate = new HashMap<>();
                referredDate.put(Constants.ID, id);
                Date initialReferredDate = providencdeResourceMap.get(serviceRequest.getIdPart());
                referredDate.put(Constants.DATE, initialReferredDate);
                referredDates.add(referredDate);
                if (referralTicketDTOS.isEmpty()) {
                    referralTicketDTO = fhirAssessmentMapper.setReferralTicket(serviceRequest, referralTicketDTO,
                            resourceMap);
                    referralTicketDTO.setReferredDate(initialReferredDate);
                    referralTicketDTO.setDateOfOnset(serviceRequest.getAuthoredOn());
                    referralTicketDTOS.add(referralTicketDTO);
                }
            }
        }
        if (!referralTicketDTOS.isEmpty()) {
            referralTicketDTOS.getFirst().setReferredDates(referredDates);
        }
        return referralTicketDTOS;
    }

    /**
     * Create Referral Ticket For Patient
     * @param referralTicketDTO referralTicket Details
     */
    @Override
    public ReferralDetailsDTO createReferralTicket(ReferralDetailsDTO referralTicketDTO, Bundle bundle,
                                                   boolean createRecord, boolean updatePrevious) {
        String uuidServiceRequest = fhirUtils.getUniqueId();
        HouseholdMemberDTO householdMemberDTO =
                householdService.getHouseholdMemberById(referralTicketDTO.getMemberId());
        if (Constants.FEMALE.equalsIgnoreCase(householdMemberDTO.getGender()) && Boolean.TRUE.equals(householdMemberDTO.getIsPregnant())) {
            Map<String, PregnancyInfo> pregnancyInfoMap = getPregnancyInfoFromPatientVitals(
                    List.of(householdMemberDTO.getId()));
            PregnancyInfo pregnancyInfo = pregnancyInfoMap.get(householdMemberDTO.getId());
            String status = getPregnancyDetails(pregnancyInfo, referralTicketDTO.getPatientStatus(), householdMemberDTO.getIsPregnant());
            referralTicketDTO.setPatientStatus(status);
        }
        String id = StringUtil.concatString(String.valueOf(ResourceType.ServiceRequest), Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL, uuidServiceRequest);
        ServiceRequest serviceRequest = fhirAssessmentMapper.createReferralTicket(referralTicketDTO,
                referralTicketDTO.getType(), referralTicketDTO.getCategory());
        if (updatePrevious) {
            updatePreviousServiceRequest(referralTicketDTO, serviceRequest);
        }
        fhirUtils.setBundle(id, StringUtil.concatString(Constants.FHIR_BASE_URL, uuidServiceRequest),
                Bundle.HTTPVerb.POST, serviceRequest, bundle, referralTicketDTO.getProvenance());
        if (createRecord) {
            restApiUtil.postBatchRequest(fhirServerUrl, restApiUtil.constructRequestEntity(bundle));
        }
        return referralTicketDTO;
    }

    /**
     * Create Referral Ticket For Patient
     *
     * @param referralTicketDTO referralTicket Details
     */
    public ReferralDetailsDTO createReferralTicketForMedicalReview(ReferralDetailsDTO referralTicketDTO, Bundle bundle,
                                                     boolean createRecord, boolean updatePrevious) {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPatientStatus(Constants.RECOVERED);
        requestDTO.setPatientId(referralTicketDTO.getPatientReference());
        requestDTO.setType(Constants.MEDICAL_REVIEW);
        requestDTO.setTicketType(referralTicketDTO.getCategory());
        requestDTO.setProvenance(referralTicketDTO.getProvenance());
        updateStatusOfServiceRequest(requestDTO);
        return createReferralTicket(referralTicketDTO, bundle, createRecord, updatePrevious);
    }


    /**
     * Update Previous ServiceRequest status and authored on
     * @param referralDetailsDTO ticket Details
     * @param bundle Bundle Object
     * @param currentServiceRequest new ServiceRequest
     */
    private ResponseEntity updatePreviousServiceRequest(ReferralDetailsDTO referralDetailsDTO,
                                              ServiceRequest currentServiceRequest) {
        Bundle bundle = new Bundle().setType(BundleType.TRANSACTION);
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        Bundle bundleEncounter = client.search().forResource(ServiceRequest.class)
                .where(ServiceRequest.IDENTIFIER.exactly()
                        .systemAndValues(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL,
                                referralDetailsDTO.getCategory()))
                .where(ServiceRequest.PRIORITY.exactly().identifier(Constants.URGENT))
                .where(ServiceRequest.REQUISITION.exactly()
                        .systemAndValues(FhirIdentifierConstants.TICKET_TYPE_SYSTEM_URL, referralDetailsDTO.getType()))
                .where(ServiceRequest.SUBJECT.hasId(referralDetailsDTO.getPatientReference()))
                .returnBundle(Bundle.class).execute();
        bundleEncounter.getEntry().forEach(entry -> {
            ServiceRequest serviceRequest = (ServiceRequest) entry.getResource();
            currentServiceRequest.setAuthoredOn(
                    !Objects.isNull(serviceRequest.getAuthoredOn()) ? serviceRequest.getAuthoredOn() :
                            referralDetailsDTO.getProvenance().getCreatedAt());
            serviceRequest.setPriority(ServiceRequest.ServiceRequestPriority.ROUTINE);
            String id = serviceRequest.getIdPart();
            String url = StringUtil.concatString(String.valueOf(ResourceType.ServiceRequest), Constants.FORWARD_SLASH,
                    id);
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, id);
            fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.PUT, serviceRequest, bundle,
                    referralDetailsDTO.getProvenance());
        });
        return bundle.getEntry().isEmpty() ? null :
                restApiUtil.postBatchRequest(fhirServerUrl, restApiUtil.constructRequestEntity(bundle));
    }

    /**
     * Return ServiceRequest Based on patientId and req Id
     *
     * @param patientFhirId    patient FHIR id
     * @param serviceRequestId Service request Id
     * @return Bundle Object
     */
    private Bundle getServiceRequestByPatientId(String patientFhirId, String serviceRequestId,
                                                Boolean includeResources, String type) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        IQuery<?> query = client.search().forResource(ServiceRequest.class)
                .sort().descending(ServiceRequest.RES_ID)
                .where(ServiceRequest.SUBJECT.hasId(StringUtil.concatString(String.valueOf(ResourceType.Patient),
                        Constants.FORWARD_SLASH, patientFhirId)));

        if (Boolean.TRUE.equals(includeResources)) {
            query = query.include(ServiceRequest.INCLUDE_PERFORMER)
                    .include(ServiceRequest.INCLUDE_ENCOUNTER).include(ServiceRequest.INCLUDE_SUBJECT)
                    .revInclude(Provenance.INCLUDE_TARGET);
        }

        if (!Objects.isNull(patientFhirId)) {
            query = query.where(ServiceRequest.SUBJECT.hasId(
                    StringUtil.concatString(String.valueOf(ResourceType.Patient), Constants.FORWARD_SLASH, patientFhirId)));
        }

        if (!Objects.isNull(serviceRequestId)) {
            query = query.where(ServiceRequest.RES_ID.exactly().identifier(
                    StringUtil.concatString(String.valueOf(ResourceType.ServiceRequest), Constants.FORWARD_SLASH, serviceRequestId)));
        }

        if (!Objects.isNull(type)) {
            query = query.where(ServiceRequest.REQUISITION.exactly().systemAndValues(FhirIdentifierConstants.TICKET_TYPE_SYSTEM_URL, type));
        }

        return query.returnBundle(Bundle.class).execute();
    }

    /**
     * Return ServiceRequest Based on patientId and req Id
     *
     * @param patientFhirId    patient FHIR id
     * @return Bundle Object
     */
    private Bundle getServiceRequestByPatientId(String patientFhirId, String category, String type, String status,
                                                String memberId) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        String url = !Objects.isNull(patientFhirId) ? String.format(Constants.SERVICE_REQUEST_QUERY,
                StringUtil.concatString(String.valueOf(ResourceType.Patient), Constants.FORWARD_SLASH, patientFhirId)) :
                String.format(Constants.SERVICE_REQUEST_QUERY_PERFORMER,
                        StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH,
                                memberId));

        if (!Objects.isNull(status)) {
            url = String.format(StringUtil.concatString(url, Constants.SERVICE_REQUEST_STATUS_NOT_COMPLETE_QUERY));
        }

        if (!Objects.isNull(category)) {
            url = StringUtil.concatString(url, String.format(Constants.SERVICE_REQUEST_STATUS_ENCOUNTER_TYPE_QUERY,
                    FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL, category));
        }

        if (!Objects.isNull(type)) {
            url = StringUtil.concatString(url, String.format(Constants.SERVICE_REQUEST_STATUS_REQUISITION_QUERY,
                    FhirIdentifierConstants.TICKET_TYPE_SYSTEM_URL, type));
        }
        return client.search().byUrl(url).returnBundle(Bundle.class).execute();
    }

    /**
     * Get patient Date of onset value from Encounter
     * @param identifier type of the assessment
     * @param patientId patientId
     * @return date
     */
    private Date getPatientDateOfOnset(List<String> identifier, String patientId) {
        Date dateOfOnSet = null;
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        Bundle bundleEncounter = client.search().forResource(Encounter.class)
                .where(Encounter.IDENTIFIER.exactly().systemAndValues(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL, identifier))
                .where(Encounter.STATUS.exactly().identifier(Constants.IN_PROGRESS))
                .where(Encounter.SUBJECT.hasId(patientId))
                .sort().ascending(Encounter.RES_ID)
                .returnBundle(Bundle.class).execute();
        if (!bundleEncounter.getEntry().isEmpty()) {
            Encounter encounter = (Encounter) bundleEncounter.getEntry().getFirst().getResource();
            dateOfOnSet = encounter.getPeriod().getEnd();
        }
        return dateOfOnSet;
    }

    /*
     * {@inheritDoc}
     */
    public void createDiagnosis(DiagnosisDTO diagnosis) {
        fhirUtils.initiateCodesMap();
        if(Objects.isNull(diagnosis.getPatientId())) {
            throw new SpiceValidation(2002);
        }

        Bundle bundle = new Bundle().setType(BundleType.TRANSACTION);
        String patientId;
        Map<String, Condition> patientConditions = new HashMap<>();
        if (Objects.isNull(diagnosis.getPatientReference()) && !Objects.isNull(diagnosis.getPatientId())) {
            Map<String, String> patient = createPatient(diagnosis.getPatientId(), bundle, diagnosis.getProvenance());
            patientId = patient.get(String.valueOf(ResourceType.Patient));
        } else {
            patientId = StringUtil.concatString(String.valueOf(ResourceType.Patient),
                    Constants.FORWARD_SLASH, diagnosis.getPatientReference());
            patientConditions = getPatientConditions(diagnosis.getPatientReference(), diagnosis.getType());
        }
        List<String> dieasesList = new ArrayList<>();
        for (DiseaseDTO diseaseCondition : diagnosis.getDiseases()) {
            String diseaseName = StringUtils.isEmpty(diseaseCondition.getDiseaseCondition()) ? diseaseCondition.getDiseaseCategory()
                                    : diseaseCondition.getDiseaseCondition();
            if (!patientConditions.containsKey(diseaseName)) {
                Condition condition = new Condition();
                condition.addIdentifier().setSystem(FhirIdentifierConstants.CONDITION_SYSTEM_URL).setValue("diagnosis");
                condition.addIdentifier().setSystem(FhirIdentifierConstants.CONDITION_DIEASETYPE_URL).setValue(diagnosis.getType());
                condition.setCategory(List.of(fhirUtils.createCodeableConcept(diseaseCondition.getDiseaseCategory())));
                condition.setCode(fhirUtils.createCodeableConcept(diseaseName));
                CodeableConcept codeableConcept = new CodeableConcept();
                Coding coding = new Coding(Constants.CONDITION_CLINCAL_STATUS_SYSTEM, Constants.CLINCAL_STATUS_CODE_ACTIVE, Constants.CLINCAL_STATUS_DISPLAY_ACTIVE);
                codeableConcept.setCoding(List.of(coding));
                condition.setClinicalStatus(codeableConcept);
                condition.setRecordedDate(new Date());
                condition.setSubject(new Reference(patientId));
                if (!Objects.isNull(diseaseCondition.getNotes())) {
                    Annotation annotation = new Annotation();
                    annotation.setText(diseaseCondition.getNotes());
                    condition.setNote(List.of(annotation));
                }
    
                String uuid = fhirUtils.getUniqueId();
                String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
                String url = StringUtil.concatString(String.valueOf(ResourceType.Condition), Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuid);
                fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, condition, bundle, diagnosis.getProvenance());
            } 
            dieasesList.add(diseaseName);
        }

        for (Map.Entry<String, Condition> entry : patientConditions.entrySet()) {
            if (!dieasesList.contains(entry.getKey())) {
                updateDiagnosisStatus(entry.getValue(), diagnosis, bundle);
            }  
        }
        restApiUtil.postBatchRequest(fhirUtils.getFhirBaseUrl(), restApiUtil.constructRequestEntity(bundle));
    }
   
    /*
     * {@inheritDoc}
     */
    public List<DiseaseDTO> getPatientDiagnosis(RequestDTO request, Boolean isMedicalReviewSummary) {
        if (Objects.isNull(request.getPatientReference())) {
            return new ArrayList<>();
        }
        fhirUtils.initiateCodesMap();
        IGenericClient client = fhirUtils.getClient(fhirUtils.getFhirBaseUrl(),
                UserContextHolder.getUserDto().getClient(), CommonUtil.getAuthToken());
        Bundle bundle = client.search()
                .byUrl(String.format(Constants.CONDITION_QUERY, request.getPatientReference(), request.getType()))
                .returnBundle(Bundle.class).execute();
        List<DiseaseDTO> diseases = new ArrayList<>();
        if (!Objects.isNull(bundle.getEntry()) && !bundle.getEntry().isEmpty()) {
            bundle.getEntry().forEach(resource -> {
                DiseaseDTO disease = new DiseaseDTO();
                Condition condition = (Condition) resource.getResource();
                disease.setDiseaseCategory(isMedicalReviewSummary
                        ? fhirUtils.getText(condition.getCategory().getFirst().getText())
                        : condition.getCategory().getFirst().getText());
                disease.setDiseaseCondition(isMedicalReviewSummary
                        ? fhirUtils.getText(condition.getCode().getText()) : condition.getCode().getText());
                disease.setType(request.getType());
                diseases.add(disease);
            });
        }
        return diseases;
    }

    /**
     * Gets patient conditions.
     * 
     * @param patientId
     * @return Map<String, Condition>
     */
    private Map<String, Condition> getPatientConditions(String patientId, String type) {
        IGenericClient client = fhirUtils.getClient(fhirUtils.getFhirBaseUrl(), UserContextHolder.getUserDto().getClient(), CommonUtil.getAuthToken());
        Bundle bundle = client.search().byUrl(String.format(Constants.CONDITION_QUERY, patientId, type)).returnBundle(Bundle.class).execute();

        Map<String, Condition> patientConditions = new HashMap<>();
        if(!Objects.isNull(bundle.getEntry()) && !bundle.getEntry().isEmpty()) {
            bundle.getEntry().forEach(resource -> {
                Condition condition = (Condition) resource.getResource(); 
                patientConditions.put(condition.getCode().getText(), condition);
            });
        }
        return patientConditions;
    }

    /**
     * {@inheritDoc}
     */
    public void setPatientReferenceInEncounterDetails(EncounterDetailsDTO encounterDetails, Bundle bundle) {
        if (Objects.isNull(encounterDetails.getPatientReference()) || Objects.isNull(encounterDetails.getMemberId())) {
            Map<String, String> patientRefDetails = createPatient(encounterDetails.getPatientId(),
                    bundle, encounterDetails.getProvenance());
            encounterDetails.setMemberId(patientRefDetails.get(Constants.MEMBER_ID));
            encounterDetails.setPatientReference(patientRefDetails.get(String.valueOf(ResourceType.Patient)));
        } else {
            encounterDetails.setPatientReference(StringUtil.concatString(String.valueOf(ResourceType.Patient),
                    Constants.FORWARD_SLASH,
                    encounterDetails.getPatientReference()));
        }
    }

    /**
     * {@inheritDoc}
     */
    public String createOrUpdateMedicalReviewEncounter(String encounterId, EncounterDetailsDTO encounterDetailsDTO,
                                                       String encounterType, String partOfEncounter, Bundle bundle) {
        String encounterReference;
        if (StringUtils.isEmpty(encounterId)) {
            encounterReference = fhirAssessmentMapper.createEncounter(encounterDetailsDTO, bundle,
                    encounterType, partOfEncounter);
        } else {
            fhirAssessmentMapper.updateEncounter(encounterDetailsDTO, bundle,
                    encounterType, partOfEncounter);
            encounterReference = StringUtil.concatString(Constants.FHIR_RESOURCE_ENCOUNTER,
                    Constants.FORWARD_SLASH, encounterId);
        }
        encounterDetailsDTO.setId(encounterReference);
        return encounterReference;
    }

    /**
     * Updates diagnosis status.
     * 
     * @param condition
     * @param diagnosis
     * @param bundle
     */
    private void updateDiagnosisStatus(Condition condition, DiagnosisDTO diagnosis, Bundle bundle) {
        CodeableConcept codeableConcept = new CodeableConcept();
        Coding coding = new Coding(Constants.CONDITION_CLINCAL_STATUS_SYSTEM, Constants.CLINCAL_STATUS_CODE_INACTIVE, Constants.CLINCAL_STATUS_DISPLAY_INACTIVE);
        codeableConcept.setCoding(List.of(coding));
        condition.setClinicalStatus(codeableConcept);

        String id = fhirUtils.getIdFromHistoryUrl(condition.getId());
        fhirUtils.setBundle(StringUtil.concatString(String.valueOf(ResourceType.Condition), Constants.FORWARD_SLASH, id),
                StringUtil.concatString(Constants.FHIR_BASE_URL, id),
                Bundle.HTTPVerb.PUT, condition, bundle, diagnosis.getProvenance());
    }

    /**
     * {@inheritDoc}
     */
    public List<PregnancyInfo> getPregnancyInfoByVillages(RequestDTO request) {
        List<PregnancyInfo> pregnancyInfoList = new ArrayList<>();
        List<String> memberIds = new ArrayList<>();
        Bundle bundle = householdService.getHouseholdMemberByVillages(request.getVillageIds(),
                null, request.getSkip(), request.getLimit());
        bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(resource -> resource instanceof RelatedPerson)
                .map(resource -> (RelatedPerson) resource)
                .forEach(relatedPerson -> {
                    memberIds.add(fhirUtils.getIdFromHistoryUrl(relatedPerson.getId()));
                });
        if (!memberIds.isEmpty()) {
            Map<String, PregnancyInfo> pregnancyInfoMap = getPregnancyInfoFromPatientVitals(memberIds);
            pregnancyInfoMap.entrySet().forEach(pregnancyInfoEntry -> {
                PregnancyInfo pregnancyInfo = pregnancyInfoEntry.getValue();
                pregnancyInfo.setHouseholdMemberId(pregnancyInfoEntry.getKey());
                pregnancyInfoList.add(pregnancyInfo);
            });
        }
        return pregnancyInfoList;
    }

    /**
     * Get pregnancy information from patient vital observations
     *
     * @param memberIds List of member Ids
     * @return Pregnancy Info map
     */
    private Map<String, PregnancyInfo> getPregnancyInfoFromPatientVitals(List<String> memberIds) {
        Map<String, PregnancyInfo> pregnancyInfoMap = new HashMap<>();
        Bundle observationBundle = getPatientVitalObservations(memberIds);
        observationBundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(resource -> resource instanceof Observation)
                .map(resource -> (Observation) resource)
                .forEach(observation -> {
                    String observationCode = observation.getCode().getText();
                    String memberId = fhirUtils.getIdFromReference(observation.getPerformer().getFirst().getReference());
                    if (!pregnancyInfoMap.containsKey(memberId)) {
                        pregnancyInfoMap.put(memberId, new PregnancyInfo());
                    }
                    PregnancyInfo pregnancyInfo = pregnancyInfoMap.get(memberId);
                    switch (observationCode) {
                        case Constants.ANC_VISIT_NUMBER:
                            pregnancyInfo.setAncVisitNo(observation.getValueIntegerType().getValue());
                            break;
                        case Constants.LAST_MENSTRUAL_PERIOD:
                            pregnancyInfo.setLastMenstrualPeriod(observation.getValueDateTimeType().getValue());
                            break;
                        case Constants.ESTIMATED_DELIVERY_DATE:
                            pregnancyInfo.setEstimatedDeliveryDate(observation.getValueDateTimeType().getValue());
                            break;
                        case Constants.PNC_VISIT_NUMBER:
                            pregnancyInfo.setPncVisitNo(observation.getValueIntegerType().getValue());
                            break;
                        case Constants.DATE_OF_DELIVERY:
                            pregnancyInfo.setDateOfDelivery(observation.getValueDateTimeType().getValue());
                            break;
                        case Constants.NO_OF_NEONATES:
                            pregnancyInfo.setNoOfNeonates(observation.getValueIntegerType().getValue());
                            break;
                        case Constants.CHILDHOOD_VISIT_NUMBER:
                            pregnancyInfo.setChildVisitNo(observation.getValueIntegerType().getValue());
                            break;
                        default:
                            break;
                    }
                });
        return pregnancyInfoMap;
    }

    /**
     * Get patient vital observations by member Ids
     *
     * @param memberIds Member Ids
     * @return - Bundle Object
     */
    private Bundle getPatientVitalObservations(List<String> memberIds) {
        memberIds = memberIds.stream().map(memberId ->
                StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH, memberId)).toList();
        String url = String.format(Constants.PATIENT_VITAL_OBSERVATION_LIST_PARAMS, FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL,
                Constants.PATIENT_VITAL_INFORMATION, String.join(Constants.COMMA, memberIds));
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        return client.search().byUrl(url)
                .returnBundle(Bundle.class).execute();
    }

    /**
     * {@inheritDoc}
     */
    public Patient getPatientById(String patientId) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        return (Patient) client.search()
                .forResource(Patient.class)
                .where(Patient.IDENTIFIER.exactly()
                        .systemAndValues(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, patientId))
                .returnBundle(Bundle.class)
                .execute()
                .getEntryFirstRep()
                .getResource();
    }

    /**
     * {@inheritDoc}
     */
    public void updatePregnancyStatus(Bundle bundle, Boolean pregnancyStatus, ProvenanceDTO provenanceDTO,
                                       String patientId) {
        Patient patient = null;
        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            if (entry.getResource() instanceof Patient) {
                patient = (Patient) entry.getResource();
                fhirAssessmentMapper.setPregnancyStatus(pregnancyStatus, patient);
            }
        }
        if (Objects.isNull(patient)) {
            patient = getPatientById(patientId);
            if( Objects.nonNull(patient)) {
                Patient patientWithPregnancy = (Patient) fhirAssessmentMapper.setPregnancyStatus(pregnancyStatus,
                        patient);
                fhirUtils.setBundleUsingId(patientWithPregnancy.getIdPart(),
                        Constants.EMPTY_SPACE,
                        Bundle.HTTPVerb.PUT,
                        patientWithPregnancy,
                        bundle,
                        provenanceDTO);
            }
        }
        RelatedPerson relatedPerson = (RelatedPerson) fhirAssessmentMapper.setPregnancyStatus(
                pregnancyStatus,
                householdService.getRelatedPersonByPatientId(patientId));
        fhirUtils.setBundleUsingId(relatedPerson.getIdPart(),
                Constants.EMPTY_SPACE,
                Bundle.HTTPVerb.PUT,
                relatedPerson,
                bundle,
                provenanceDTO);
    }


    /**
     * Get active service request bundle by member id
     *
     * @param requestDTO Request Object
     * @return Bundle Object
     */
    private Bundle getActiveServiceRequestByMemberId(RequestDTO requestDTO) {
        IGenericClient client = fhirUtils.getClient(fhirServerUrl, CommonUtil.getClient(), CommonUtil.getAuthToken());
        IQuery<?> query = client.search().forResource(ServiceRequest.class)
                .where(ServiceRequest.PERFORMER.hasId(StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson),
                        Constants.FORWARD_SLASH, requestDTO.getMemberId())))
                .where(ServiceRequest.STATUS.exactly().codes(List.of(Constants.ACTIVE, Constants.DRAFT, Constants.ON_HOLD)));
        if (Objects.nonNull(requestDTO.getTicketType())) {
            query = query.where(ServiceRequest.REQUISITION.exactly().
                    systemAndValues(FhirIdentifierConstants.TICKET_TYPE_SYSTEM_URL, requestDTO.getTicketType()));
        }
        if (Objects.nonNull(requestDTO.getCategory())) {
            query = query.where(ServiceRequest.IDENTIFIER.exactly()
                    .systemAndValues(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL,
                            requestDTO.getCategory()));
        }
        return query.returnBundle(Bundle.class).execute();
    }

    /**
     * {@inheritDoc}
     */
    public void updateReferralTicketByMemberId(RequestDTO requestDTO) {
        Bundle bundle = new Bundle().setType(BundleType.TRANSACTION);
        Bundle serviceRequestBundle = getActiveServiceRequestByMemberId(requestDTO);
        serviceRequestBundle.getEntry().stream().forEach(entry -> {
            ServiceRequest serviceRequest = (ServiceRequest) entry.getResource();
            String id = fhirUtils.getIdFromHistoryUrl(serviceRequest.getId());
            String instructions = serviceRequest.getPatientInstruction();
            if (Objects.nonNull(requestDTO.getReason())) {
                List<String> reasons = Arrays.stream(requestDTO.getReason().split(Constants.COMMA)).map(String::trim).sorted().toList();
                if (Objects.nonNull(instructions) && !reasons.equals(Arrays.stream(instructions.split(Constants.COMMA))
                        .map(String::trim).sorted().toList())) {
                    return;
                }
            }
            serviceRequest.getIdentifier().stream().filter(identifier ->
                            FhirIdentifierConstants.PATIENT_CURRENT_STATUS_SYSTEM_URL.equals(identifier.getSystem()))
                    .forEach(identifier -> identifier.setValue(requestDTO.getPatientStatus()));
            if (Constants.RECOVERED.equals(requestDTO.getPatientStatus()) || Boolean.TRUE.equals(requestDTO.getCloseReferralTicket())) {
                serviceRequest.setStatus(ServiceRequest.ServiceRequestStatus.COMPLETED);
            }
            fhirUtils.setBundle(StringUtil.concatString(String.valueOf(ResourceType.ServiceRequest), Constants.FORWARD_SLASH, id),
                    StringUtil.concatString(Constants.FHIR_BASE_URL, id),
                    Bundle.HTTPVerb.PUT, serviceRequest, bundle, requestDTO.getProvenance());
            restApiUtil.postBatchRequest(fhirServerUrl, restApiUtil.constructRequestEntity(bundle));
        });
    }
}
