package com.mdtlabs.coreplatform.fhirmapper.registration.service.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.hl7.fhir.r4.model.Attachment;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.Coverage;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Organization;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Period;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.Resource;
import org.hl7.fhir.r4.model.ResourceType;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.repository.OrganizationRepository;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.MessageConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.MetaCodeConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.PatientStatusConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioMetricsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EnrollmentResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.NcdPatientStatus;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ObservationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientHealthHistoryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientStatusDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientValidationResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.VitalSignsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirBundlePoster;
import com.mdtlabs.coreplatform.fhirmapper.converter.CommonConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.ConditionConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PatientConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PatientStatusConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PregnancyConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.VitalSignsConverter;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;
import com.mdtlabs.coreplatform.fhirmapper.registration.service.RegistrationService;

/**
 * <p>
 * This class is a service class to perform operation on Resgistration.
 * </p>
 *
 * @author Karthick M created on Aug 05, 2024
 */
@Service
public class RegistrationServiceImpl implements RegistrationService {


    private final RestApiUtil restApiUtil;
    private final FhirBundlePoster fhirBundlePoster;
    private final FhirUtils fhirUtils;
    private final CommonConverter commonConverter;
    private PatientConverter patientConverter;
    private final PregnancyConverter pregnancyConverter;
    private final VitalSignsConverter vitalSignsConverter;
    private final OrganizationRepository organizationRepository;
    private final JdbcTemplate jdbcTemplate;
    private AdminServiceApiInterface adminServiceApiInterface;
    private final PatientStatusConverter  patientStatusConverter;
    private final ConditionConverter conditionConverter;
    private final PatientService patientService;
    private final FhirAssessmentMapper fhirAssessmentMapper;

    private final String GET_PATIENT_BY_ID = "Patient?_id=%s";
    private static final String GET_PATIENT_BY_RELATED_PERSON = "Patient?link=RelatedPerson/%s";
    private static final String GET_PATIENT_BY_IDENTITY_TYPE_AND_VALUE = "Patient?identifier=%s|%s";
    private final String GET_MEMBER_BY_ID = "RelatedPerson?_id=%s";
    private final String GET_MEMBER_BY_IDENTITY_TYPE_AND_VALUE = "RelatedPerson?identifier=%s|%s";
    private final String GET_MEMBER_BY_BASIC_DETAILS = "RelatedPerson?identifier=%s|%s&name=%s&telecom=%s";

    // Village code is static reference data that does not change between calls for the same
    // village. Caching it here avoids one admin-service round-trip per record for the common
    // case where many records in a batch share the same village.
    private final Map<Long, String> villageCodeCache = new ConcurrentHashMap<>();

    public RegistrationServiceImpl(RestApiUtil restApiUtil, FhirUtils fhirUtils,
                                   CommonConverter commonConverter, PregnancyConverter pregnancyConverter,
                                   VitalSignsConverter vitalSignsConverter, PatientConverter patientConverter,
                                   OrganizationRepository organizationRepository, JdbcTemplate jdbcTemplate,
                                   AdminServiceApiInterface adminServiceApiInterface,
                                   PatientStatusConverter patientStatusConverter, ConditionConverter conditionConverter,
                                   PatientService patientService, FhirAssessmentMapper fhirAssessmentMapper, FhirBundlePoster fhirBundlePoster) {
        this.fhirBundlePoster = fhirBundlePoster;
        this.restApiUtil = restApiUtil;
        this.fhirUtils = fhirUtils;
        this.commonConverter = commonConverter;
        this.patientConverter = patientConverter;
        this.pregnancyConverter = pregnancyConverter;
        this.vitalSignsConverter = vitalSignsConverter;
        this.organizationRepository = organizationRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.adminServiceApiInterface = adminServiceApiInterface;
        this.patientStatusConverter = patientStatusConverter;
        this.conditionConverter = conditionConverter;
        this.patientService = patientService;
        this.fhirAssessmentMapper = fhirAssessmentMapper;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public EnrollmentResponseDTO registerPatientAndMember(EnrollmentRequestDTO request) {
        fhirUtils.initiateCodesMap();
        request.setDateOfEnrollment(resolveEnrollmentDate(request));
        request.setHealthFacilityFhirId(request.getProvenance().getOrganizationId());

        // A repeated duplicate-nudge "Proceed" (e.g. an offline retry after a lost response) returns
        // the enrollment the first call already created instead of registering yet another person.
        EnrollmentResponseDTO proceedReplay = findRepeatedProceedReplay(request);
        if (Objects.nonNull(proceedReplay)) {
            return proceedReplay;
        }

        // Resolve the same Member/Patient candidates createMember/createPatient would themselves
        // look up, but read-only and before any FHIR write, so a verified replay (see
        // isVerifiedEnrollmentReplay) can be short-circuited before createMember's PUT or
        // createPatient's PUT/POST ever touch the transaction bundle.
        RelatedPerson foundMember = findExistingMember(request);
        Patient foundPatient = findExistingPatient(request, foundMember);
        // UHIS-3696: a national ID / BRN is not proof of identity on its own. Records that were
        // matched only by it and belong to another person are not reused, so that person's
        // referred/screened Member and Patient are never overwritten with this request's bio data.
        RelatedPerson existingMember = memberToReuse(request, foundMember, foundPatient);
        Patient existingPatient = patientToReuse(request, existingMember, foundPatient);
        // A duplicate-nudge "proceed enrollment" call must still be allowed to rewrite the member's own
        // already enrolled Patient/RelatedPerson with this request's edits (see createPatient's
        // enrolled check, which lets duplicate-nudge through only for the member's own Patient and
        // rejects another person's with Validation(4000)) - so this short-circuit must not fire for
        // it, even when the resolved candidates would otherwise verify as a replay.
        EnrollmentResponseDTO replay = findVerifiedReplay(request, existingMember, existingPatient);
        if (Objects.nonNull(replay)) {
            return replay;
        }

        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        EnrollmentResponseDTO response = new EnrollmentResponseDTO();
        if (Objects.nonNull(request.getBioData()) && Objects.nonNull(request.getBioData().getVillage())) {
            request.setPatientUniqueId(generatePatientId(Integer.parseInt(request.getHealthFacility().getChiefdom().getCode()),
                    request.getBioData().getVillage().getId().intValue(),
                    request.getProvenance().getSpiceUserId()));
        }
        RelatedPerson member = createMember(request, bundle, existingMember);
        Patient patient = createPatient(request, member, bundle, existingPatient);
        Encounter encounter = new Encounter();
        encounter.setStatus(Encounter.EncounterStatus.FINISHED);
        List<Identifier> encounterIdentifiers = new ArrayList<>();
        encounterIdentifiers.add(new Identifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue(PatientStatusConstants.ENROLLMENT));
        if (Objects.nonNull(request.getBioData()) && Objects.nonNull(request.getBioData().getSubVillage())
                && Objects.nonNull(request.getBioData().getSubVillage().getId())) {
            encounterIdentifiers.add(new Identifier().setSystem(FhirIdentifierConstants.VILLAGE_SYSTEM_URL)
                    .setValue(String.valueOf(request.getBioData().getSubVillage().getId())));
        }
        encounter.setIdentifier(encounterIdentifiers);
        encounter.setPeriod(new Period()
                .setStartElement(new DateTimeType(request.getProvenance().getModifiedDate()))
                .setEndElement(new DateTimeType(request.getProvenance().getModifiedDate())));
        encounter.setServiceProvider(new Reference(
                StringUtil.concatString(String.valueOf(ResourceType.Organization), Constants.FORWARD_SLASH,
                        request.getProvenance().getOrganizationId())));
        linkPatientToRelatedPerson(member, request);
        linkPatientAndRelatedPersonToEncounter(encounter, request);
        if (Objects.nonNull(request.getBioMetrics()) && Objects.nonNull(request.getBioMetrics().getIsPregnant())) {
            fhirAssessmentMapper.setPregnancyStatus(request.getBioMetrics().getIsPregnant(), patient);
            fhirAssessmentMapper.setPregnancyStatus(request.getBioMetrics().getIsPregnant(), member);
            PregnancyDetailsDTO pregnancyDetailsDTO = new PregnancyDetailsDTO();
            pregnancyDetailsDTO.setProvenance(request.getProvenance());
            pregnancyDetailsDTO.setIsPregnant(request.getBioMetrics().getIsPregnant());
            if (!Boolean.TRUE.equals(pregnancyDetailsDTO.getIsPregnancyAnc())) {
                pregnancyDetailsDTO.setIsPregnancyRisk(Boolean.FALSE);
            }
            String url = String.format(Constants.FETCH_LATEST_OBSERVATION_QUERY, FhirConstants.PREGNANCY.toLowerCase(),
                    Observation.ObservationStatus.PRELIMINARY.name().toLowerCase(), request.getMemberId());
            Bundle pregnancyBundle = restApiUtil.getBatchRequest(url,
                    fhirBundlePoster.resolveDistrictCode(request.getProvenance().getOrganizationId()));
            Observation pregnancyObservation = null;
            if (pregnancyBundle.getEntry().isEmpty()) {
                pregnancyObservation = pregnancyConverter.createPregnancyObservation(pregnancyDetailsDTO);
            } else {
                Observation oldPregnancyObservation = (Observation) pregnancyBundle.getEntry().getFirst().getResource();
                pregnancyObservation = pregnancyConverter.updatePregnancyObservation(oldPregnancyObservation,
                        pregnancyDetailsDTO);
            }
            pregnancyObservation.addPerformer(new Reference(String.format(FhirConstants.ORGANIZATION_ID,
                    request.getProvenance().getOrganizationId())));
            pregnancyObservation.addPerformer(new Reference(StringUtil.concatString(
                    String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH, request.getMemberId())));
            pregnancyObservation.setSubject(new Reference(request.getPatientId()));
            commonConverter.setObservationDetailsInBundle(bundle, pregnancyObservation,
                    FhirConstants.PREGNANCY_IDENTIFIER_URL, request.getProvenance());
            Observation vitalSignsObservation = createVitalSignsObservation(bundle, request,
                    pregnancyDetailsDTO.getProvenance());
            setObservationDetails(bundle, vitalSignsObservation, request, FhirConstants.VITAL_SIGNS_IDENTIFIER_URL,
                    pregnancyDetailsDTO.getProvenance());
        }
        // UHIS-3826 (PRD UC-07): the enrollment keeps the form version it was captured on; the Patient keeps the first
        FhirAssessmentMapper.tagFormVersions(encounter, request.getFormVersions());
        FhirAssessmentMapper.tagFormVersions(patient, request.getFormVersions());
        commonConverter.setEncounterDetailsInBundle(bundle, encounter,
                FhirConstants.ENCOUNTER_IDENTIFIER_URL, request.getProvenance());

        Map<String, Condition> conditionMap = new HashMap<>();
        if (Boolean.TRUE.equals(request.getIsDuplicateNudge())) {
            conditionMap = getConditionsForPatient(request.getPatientReference());
        }
        createPatientStatusCondition(request, bundle, conditionMap);
        createPatientHealthHistoryCondition(request, bundle, conditionMap);
        createBioMetricObservations(request, bundle, encounter);
        ResponseEntity<FhirResponseDTO> responseEntity = fhirBundlePoster.post(bundle);

        request.setPatientReference(null); // Reset the patient reference to set the patient Id.
        constructResponse(patient, request, response);
        // Resolved ids go last: HAPI 9 leaves the bundle fullUrl (urn:uuid:..) as the new Patient's id,
        // and constructResponse would otherwise copy that placeholder into response.id.
        setPatientId(request, responseEntity, response);
        return response;
    }

    /**
     * Retrieves all condition resources associated with the specified patient and
     * maps them by identifier value.
     *
     * <p>If a condition contains multiple identifiers, each identifier value is
     * mapped to the same condition resource.</p>
     *
     * @param patientId unique patient identifier
     * @return a map where the key is the condition identifier value and the value
     *         is the corresponding FHIR condition resource
     */
    private Map<String, Condition> getConditionsForPatient(String patientId) {
        Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(
                String.format(FhirConstants.CONDITION_BY_PATIENT_ID, patientId));
        if (CollectionUtils.isEmpty(bundle.getEntry())) {
            return Collections.emptyMap();
        }
        return bundle.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(Condition.class::isInstance)
                .map(Condition.class::cast)
                .flatMap(condition -> condition.getIdentifier().stream()
                        .map(identifier -> Map.entry(identifier.getValue(), condition)))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (existing, replacement) -> existing));
    }

    /**
     * Creates biometric observations for an enrollment encounter and adds them to
     * the provided FHIR bundle.
     *
     * <p>The method generates observations for available biometric data including:
     * <ul>
     *   <li>Height</li>
     *   <li>Weight</li>
     *   <li>Body Mass Index (BMI)</li>
     *   <li>Regular smoker status</li>
     * </ul>
     * </p>
     *
     * <p>All observations are associated with the supplied encounter and patient
     * context before being added to the bundle for persistence.</p>
     *
     * @param request enrollment request containing biometric and patient details
     * @param bundle FHIR bundle to which the generated observations are added
     * @param encounter encounter associated with the biometric observations
     */
    private void createBioMetricObservations(EnrollmentRequestDTO request, Bundle bundle, Encounter encounter) {
        BioMetricsDTO bioMetricsDTO = request.getBioMetrics();
        if (Objects.nonNull(bioMetricsDTO)) {
            EncounterDetailsDTO encounterDetailsDTO = new EncounterDetailsDTO();
            encounterDetailsDTO.setProvenance(request.getProvenance());
            encounterDetailsDTO.setMemberId(request.getMemberId());
            encounterDetailsDTO.setPatientReference(request.getPatientReference());
            encounterDetailsDTO.setId(FhirConstants.ENCOUNTER_IDENTIFIER_URL);
            if ((Objects.nonNull(bioMetricsDTO.getHeight()) || Objects.nonNull(bioMetricsDTO.getWeight()))) {
                persistBmiObservation(bioMetricsDTO.getHeight(), bioMetricsDTO.getWeight(), bioMetricsDTO.getBmi(), encounterDetailsDTO, bundle);
            }

            if (Objects.nonNull(bioMetricsDTO.getHeight())) {
                fhirAssessmentMapper.createVitalObservation(bundle, encounterDetailsDTO, MetaCodeConstants.HEIGHT_KEY, bioMetricsDTO.getHeight(), request.getPatientReference());
            }
            if (Objects.nonNull(bioMetricsDTO.getWeight())) {
                fhirAssessmentMapper.createVitalObservation(bundle, encounterDetailsDTO, MetaCodeConstants.WEIGHT_KEY, bioMetricsDTO.getWeight(), request.getPatientReference());
            }
            if (Objects.nonNull(bioMetricsDTO.getBmi())) {
                fhirAssessmentMapper.createVitalObservation(bundle, encounterDetailsDTO, MetaCodeConstants.BMI_KEY, bioMetricsDTO.getBmi(), request.getPatientReference());
            }

            if (Objects.nonNull(bioMetricsDTO.getIsRegularSmoker())) {
                Observation observation = commonConverter.createRegularSmokerObservation(bioMetricsDTO.getIsRegularSmoker(),
                        request.getDateOfEnrollment());
                Organization organization = new Organization();
                organization.setId(request.getProvenance().getOrganizationId());
                commonConverter.setObservationEncounterAndOrganization(observation, organization, encounter);
                commonConverter.setObservationText(observation, FhirConstants.REGULAR_SMOKER);
                setObservationReference(observation, request.getPatientReference(), request.getMemberReference());
                commonConverter.setObservationDetailsInBundle(bundle, observation,
                        FhirConstants.REGULAR_SMOKER_IDENTIFIER_URL, request.getProvenance());
            }
        }
    }

    /**
     * Creates and persists a BMI observation by populating the required observation
     * details and adding the generated resource to the provided FHIR bundle.
     *
     * @param height               patient's height used for BMI calculation
     * @param weight               patient's weight used for BMI calculation
     * @param bmi                  calculated Body Mass Index value
     * @param encounterDetailsDTO  encounter details associated with the observation
     * @param bundle               FHIR bundle to which the BMI observation resource is added
     */
    private void persistBmiObservation(Double height, Double weight, Double bmi,
            EncounterDetailsDTO encounterDetailsDTO, Bundle bundle) {
        ObservationDTO observationDTO = new ObservationDTO();
        observationDTO.setHeight(height);
        observationDTO.setWeight(weight);
        observationDTO.setBmi(bmi);
        observationDTO.setEncounter(encounterDetailsDTO);
        patientService.createBMIObservation(observationDTO, bundle);
    }

    /**
     * Sets Observation reference details based on given patient
     * & related person details
     *
     * @param observation    The FHIR Observation entity.
     * @param patient        The FHIR Patient entity.
     * @param relatedPerson  The FHIR Related Person entity.
     *
     */
    private void setObservationReference(Observation observation, String patient,
            String relatedPerson) {
        if (Objects.nonNull(patient)) {
            observation.setSubject(new Reference(String.format(FhirConstants.PATIENT_ID, patient)));
            observation.addPerformer(new Reference(String.format(FhirConstants.PATIENT_ID, patient)));
        }
        if (Objects.nonNull(relatedPerson)) {
            observation.addPerformer(new Reference(String.format(FhirConstants.RELATED_PERSON_ID, relatedPerson)));
        }
    }

    private void createPatientHealthHistoryCondition(EnrollmentRequestDTO request, Bundle bundle,
            Map<String, Condition> conditionMap) {
        PatientHealthHistoryDTO patientHealthHistoryDTO = request.getPatientHealthHistory();
        if (Objects.nonNull(patientHealthHistoryDTO)) {
            String url;
            if (Objects.nonNull(patientHealthHistoryDTO.getHeartAttack())) {
                Condition heartAttackCondition =
                        conditionConverter.convertHealthHistoryToCondition(conditionMap.get(MetaCodeConstants.HEART_ATTACK),
                        MetaCodeConstants.HEART_ATTACK, patientHealthHistoryDTO.getHeartAttack(),
                        null, request.getDateOfEnrollment());
                url = StringUtil.concatString(FhirConstants.CONDITION_IDENTIFIER_URL, Constants.HYPHEN,
                        MetaCodeConstants.HEART_ATTACK);
                patientStatusConverter.setReference(heartAttackCondition, request.getPatientReference(),
                        null, request.getMemberReference());
                setConditionInBundle(bundle, url, heartAttackCondition, request);
            }

            if (Objects.nonNull(patientHealthHistoryDTO.getKidneyDisease())) {
                Condition kidneyDiseaseCondition =
                        conditionConverter.convertHealthHistoryToCondition(conditionMap.get(MetaCodeConstants.KIDNEY_DISEASE),
                        MetaCodeConstants.KIDNEY_DISEASE, patientHealthHistoryDTO.getKidneyDisease(),
                        null, request.getDateOfEnrollment());
                patientStatusConverter.setReference(kidneyDiseaseCondition, request.getPatientReference(),
                        null, request.getMemberReference());
                url = StringUtil.concatString(FhirConstants.CONDITION_IDENTIFIER_URL, Constants.HYPHEN,
                        MetaCodeConstants.KIDNEY_DISEASE);
                setConditionInBundle(bundle, url, kidneyDiseaseCondition, request);
            }

            if (Objects.nonNull(patientHealthHistoryDTO.getStroke())) {
                Condition strokeCondition =
                        conditionConverter.convertHealthHistoryToCondition(conditionMap.get(MetaCodeConstants.STROKE),
                        MetaCodeConstants.STROKE, patientHealthHistoryDTO.getStroke(),
                        null, request.getDateOfEnrollment());
                patientStatusConverter.setReference(strokeCondition, request.getPatientReference(),
                        null, request.getMemberReference());
                url = StringUtil.concatString(FhirConstants.CONDITION_IDENTIFIER_URL, Constants.HYPHEN,
                        MetaCodeConstants.STROKE);
                setConditionInBundle(bundle, url, strokeCondition, request);
            }

            if (Objects.nonNull(patientHealthHistoryDTO.getCopd())) {
                Condition copdCondition = conditionConverter.convertHealthHistoryToCondition(conditionMap.get(MetaCodeConstants.COPD),
                        MetaCodeConstants.COPD, patientHealthHistoryDTO.getCopd(),
                        null, request.getDateOfEnrollment());
                patientStatusConverter.setReference(copdCondition, request.getPatientReference(),
                        null, request.getMemberReference());
                url = StringUtil.concatString(FhirConstants.CONDITION_IDENTIFIER_URL, Constants.HYPHEN,
                        MetaCodeConstants.COPD);
                setConditionInBundle(bundle, url, copdCondition, request);
            }
        }
    }

    private void setConditionInBundle(Bundle bundle, String url, Condition condition, EnrollmentRequestDTO request) {
        String resourceUrl;
        String requestUrl;
        boolean isDuplicateNudge = Boolean.TRUE.equals(request.getIsDuplicateNudge());
        Bundle.HTTPVerb httpVerb = isDuplicateNudge ? Bundle.HTTPVerb.PUT : Bundle.HTTPVerb.POST;
        if (isDuplicateNudge) {
            resourceUrl = StringUtil.concatString(ResourceType.Condition.toString(), Constants.FORWARD_SLASH,
                    condition.getIdPart());
            requestUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, condition.getIdPart());
            fhirUtils.setBundle(resourceUrl, requestUrl, httpVerb, condition, bundle, request.getProvenance());
        } else {
            resourceUrl = StringUtil.concatString(ResourceType.Condition.toString(), Constants.FORWARD_SLASH, url);
            fhirUtils.setBundle(resourceUrl, url, httpVerb, condition, bundle);
        }
    }

    private void createPatientStatusCondition(EnrollmentRequestDTO request, Bundle bundle,
            Map<String, Condition> conditionMap) {
        NcdPatientStatus patientStatus = request.getPatientDiagnosisStatus();
        if (Objects.nonNull(patientStatus)) {
            PatientStatusDTO patientStatusDTO = new PatientStatusDTO();
            NcdPatientStatus ncdPatientStatus = new NcdPatientStatus();
            if (Boolean.TRUE.equals(patientStatus.getIsDiabetesDiagnosis())) {
                ncdPatientStatus.setDiabetesStatus(patientStatus.getDiabetesStatus());
                ncdPatientStatus.setDiabetesControlledType(patientStatus.getDiabetesDiagnosis());
                ncdPatientStatus.setDiabetesYearOfDiagnosis(patientStatus.getDiabetesYearOfDiagnosis());
                ncdPatientStatus.setDiabetesDiagnosis(Constants.DIABETES_LOWERCASE);
            } else {
                ncdPatientStatus.setDiabetesStatus(Constants.NA);
                ncdPatientStatus.setDiabetesDiagnosis(Constants.DIABETES_LOWERCASE);
            }
            if (Boolean.TRUE.equals(patientStatus.getIsHtnDiagnosis())) {
                ncdPatientStatus.setHypertensionStatus(patientStatus.getHypertensionStatus());
                ncdPatientStatus.setHypertensionYearOfDiagnosis(patientStatus.getHypertensionYearOfDiagnosis());
                ncdPatientStatus.setHypertensionDiagnosis(patientStatus.getHypertensionDiagnosis());
            } else {
                ncdPatientStatus.setHypertensionStatus(Constants.NA);
            }
            patientStatusDTO.setNcdPatientStatus(ncdPatientStatus);
            Condition diabetesCondition = patientStatusConverter.createDiabetesStatus(patientStatusDTO,
                    conditionMap.get(Constants.DIABETES));
            Condition hypertentionCondition = patientStatusConverter.createHypertensionStatus(patientStatusDTO,
                    conditionMap.get(Constants.HYPERTENSION));
            patientStatusConverter.setReference(diabetesCondition, request.getPatientReference(), null,
                    request.getMemberReference());
            patientStatusConverter.setReference(hypertentionCondition, request.getPatientReference(), null,
                    request.getMemberReference());

            setConditionInBundle(bundle, FhirConstants.PATIENT_STATUS_DIABETES_IDENTIFIER_URL, diabetesCondition, request);
            setConditionInBundle(bundle, FhirConstants.PATIENT_STATUS_HYPERTENSION_IDENTIFIER_URL, hypertentionCondition, request);
        }
    }

    /**
     * Generate Patient Id
     *
     * @param chiefdomCode   Chiefdom Code
     * @param villageId      VillageId
     * @param userId         User Id
     * @return Patient Id
     */
    private String generatePatientId(int chiefdomCode, int villageId, Long userId) {
        Long count = adminServiceApiInterface.getMemberSequenceByVillageId(CommonUtil.getAuthToken(),
                CommonUtil.getClient(), new SearchRequestDTO(Long.valueOf(villageId)));
        String villageCode = villageCodeCache.computeIfAbsent(Long.valueOf(villageId),
                id -> adminServiceApiInterface.getVillageDetailsByVillageId(CommonUtil.getAuthToken(),
                        CommonUtil.getClient(), new SearchRequestDTO(id)).getCode());
        return StringUtil.concatString(String.format(Constants.THREE_DIGIT_FORMAT_SPECIFIER, chiefdomCode),
                String.format(Constants.FOUR_DIGIT_FORMAT_SPECIFIER, Long.valueOf(villageCode)),
                String.valueOf(userId),
                String.format(Constants.FOUR_DIGIT_FORMAT_SPECIFIER, count));
    }

    /**
     * Process and create FHIR vital signs observation based on given
     * bundle details
     *
     * @param bundle        The FHIR bundle entity it contains patient vital observations.
     * @param request       EnrollmentRequestDTO instance.
     * @param provenanceDTO The ProvenanceDTO entity to store performers information
     * @return Converted FHIR Observation entity.
     */
    private Observation createVitalSignsObservation(Bundle bundle, EnrollmentRequestDTO request,
                                                    ProvenanceDTO provenanceDTO) {
        VitalSignsDTO vitalSignsDTO = new VitalSignsDTO();
        vitalSignsDTO.setRelatedPersonId(request.getMemberId());
        vitalSignsDTO.setProvenanceDTO(provenanceDTO);
        vitalSignsDTO.setPregnancyObservation(commonConverter.getObservationFromBundleByIdentifier(
                bundle, FhirConstants.PREGNANCY_IDENTIFIER_URL));
        Observation observation = vitalSignsConverter.createOrUpdateVitalSigns(vitalSignsDTO, bundle);
        commonConverter.setObservationText(observation, FhirConstants.VITAL_SIGNS);
        return observation;
    }

    /**
     * Set observation details in FHIR bundle resource
     *
     * @param bundle        The FHIR bundle resource
     * @param observation   The FHIR Observation entity
     * @param identifierUrl The Observation identifier url
     */
    private void setObservationDetails(Bundle bundle, Observation observation, EnrollmentRequestDTO request,
                                       String identifierUrl, ProvenanceDTO provenanceDTO) {
        if (Objects.nonNull(observation)) {
            commonConverter.setObservationDetailsInBundle(bundle, observation, identifierUrl, provenanceDTO);
            observation.addPerformer(new Reference(StringUtil.concatString(String.valueOf(
                    ResourceType.RelatedPerson), Constants.FORWARD_SLASH, request.getMemberId())));
            observation.setSubject(new Reference(request.getPatientId()));
            observation.addPerformer(new Reference(String.format(FhirConstants.ORGANIZATION_ID,
                    provenanceDTO.getOrganizationId())));
        }
    }

    /**
     * Links a patient to a related person
     *
     * @param relatedPerson
     * @param request
     */
    private void linkPatientToRelatedPerson(RelatedPerson relatedPerson, EnrollmentRequestDTO request) {
        relatedPerson.setPatient(new Reference(request.getPatientId()));
    }

    /**
     * Links a patient to a related person
     *
     * @param encounter
     * @param request
     */
    private void linkPatientAndRelatedPersonToEncounter(Encounter encounter, EnrollmentRequestDTO request) {
        encounter.setSubject(new Reference(request.getPatientId()));
        Encounter.EncounterParticipantComponent participantComponent = new Encounter.EncounterParticipantComponent();
        participantComponent.setIndividual(new Reference(String.format(FhirConstants.RELATED_PERSON_ID, request.getMemberId())));
        encounter.addParticipant(participantComponent);
        if (Objects.nonNull(request.getProvenance()) && Objects.nonNull(request.getProvenance().getUserId())) {
            Encounter.EncounterParticipantComponent practitionerComponent = new Encounter.EncounterParticipantComponent();
            practitionerComponent.setIndividual(new Reference(String.format(FhirConstants.PRACTITIONER_ID, request.getProvenance().getUserId())));
            encounter.addParticipant(practitionerComponent);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PatientValidationResponseDTO isPatientPresentInRelatedPerson(BioDataDTO request) {
        String url =String.format(GET_MEMBER_BY_IDENTITY_TYPE_AND_VALUE, FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID, request.getIdentityValue());
        // UHIS-3529: duplicate check is limited to the caller's district (no cross-partition _ALL search).
        Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(url);
        if (!bundle.getEntry().isEmpty()) {
            RelatedPerson relatedPerson = (RelatedPerson) bundle.getEntry().getFirst().getResource();
            if(relatedPerson.getIdentifier().stream().anyMatch(id -> Objects.equals(id.getValue(), Constants.ENROLLED))) {
                throw new Validation(4000);
            }
        }
        return null;
    }

    /**
     * {@inheritDoc}
     */
    public PatientValidationResponseDTO validatePatient(BioDataDTO request) {
        if (Objects.isNull(request.getIdentityValue())) {
            throw new DataNotAcceptableException(20100);
        }
        PatientValidationResponseDTO patientValidationResponse = new PatientValidationResponseDTO();
        // UHIS-3529: duplicate check is limited to the caller's district (no cross-partition _ALL search).
        Bundle basicDetailBundle = restApiUtil.getBatchRequestForCurrentUser(String.format(
                Constants.FHIR_RESOURCE_MEMBER + Constants.NAME_AND_TELECOM_PARAM + Constants.PATIENT_IDENTIFIER
                        + Constants.VERTICAL_BAR + Constants.STRING_FORMAT_SPECIFIER, request.getFirstName(),
                request.getLastName(), request.getPhoneNumber(), FhirIdentifierConstants.COUNTRY_ID_SYSTEM_URL,
                request.getCountry().getId()));

        RelatedPerson relatedPersonByNationalId = restApiUtil.getRelatedPerson(String.format(
                Constants.FHIR_RESOURCE_MEMBER + Constants.IDENTIFIER_PARAM + Constants.VERTICAL_BAR
                        + Constants.STRING_FORMAT_SPECIFIER + Constants.AND + Constants.IDENTIFIER_PARAM
                        + Constants.VERTICAL_BAR + Constants.STRING_FORMAT_SPECIFIER,
                FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID, request.getIdentityValue(),
                FhirIdentifierConstants.COUNTRY_ID_SYSTEM_URL, request.getCountry().getId()) + Constants.AND + Constants.PATIENT_ACTIVE_STATUS);

        Map<String, RelatedPerson> relatedPersonList = getRelatedPersons(request, basicDetailBundle);
        if (!relatedPersonList.isEmpty()) {
            if ((Objects.nonNull(relatedPersonByNationalId)) && !Objects.equals(relatedPersonByNationalId.getIdPart(),
                    request.getMemberReference())){
                relatedPersonList.put(relatedPersonByNationalId.getIdPart(), relatedPersonByNationalId);
            }
            if (getDuplicateRecordFromEncounter(relatedPersonList, patientValidationResponse)) {
                return null;
            }

        } else if (Objects.nonNull(relatedPersonByNationalId) && !Objects.equals(relatedPersonByNationalId.getIdPart(),
                request.getMemberReference())) {
            setValidatePatientResponse(relatedPersonByNationalId, patientValidationResponse);
        }
        return patientValidationResponse;
    }

    /**
     * <p>
     * To get duplicate record details from encounter resource.
     * </p>
     *
     * @param relatedPersonList         {@link Map} - Collection of Related person details
     * @param patientValidationResponse {@link PatientValidationResponseDTO} - Response object with duplicate record
     *                                  details
     * @return a {@link Boolean} type value
     */
    private boolean getDuplicateRecordFromEncounter(Map<String, RelatedPerson> relatedPersonList,
            PatientValidationResponseDTO patientValidationResponse) {
        if (Objects.nonNull(relatedPersonList) && !relatedPersonList.isEmpty()) {
            RelatedPerson duplicateRelatedPerson;
            String relatedPersonIds = relatedPersonList.keySet().stream()
                    .map(Constants.RELATED_PERSON::concat)
                    .collect(Collectors.joining(Constants.COMMA));
            // UHIS-3529: the matched members are from the caller's district, so their encounters are read from it too.
            Bundle encounterBundle = restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_ENCOUNTER_BY_MEMBER_ID,
                    FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL, FhirConstants.SCREENING, relatedPersonIds));
            if (Objects.nonNull(encounterBundle) && !encounterBundle.getEntry().isEmpty()) {
                String memberIdAsString = fhirUtils.getRelatedPersonIdFromEncounter(
                        fhirUtils.getOldestEncounter(encounterBundle));
                if (Objects.isNull(memberIdAsString)) {
                    return true;
                }
                duplicateRelatedPerson = relatedPersonList.getOrDefault(memberIdAsString, null);
                if (Objects.nonNull(duplicateRelatedPerson)) {
                    setValidatePatientResponse(duplicateRelatedPerson, patientValidationResponse);
                }
            } else {
                List<RelatedPerson> enrolledMembers = relatedPersonList.values().stream()
                        .filter(entry -> entry.getIdentifier().stream()
                            .anyMatch(identifier ->
                                    Objects.equals(identifier.getSystem(), FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
                                    && Objects.equals(identifier.getValue(), Constants.ENROLLED))).collect(Collectors.toList());
                if (!enrolledMembers.isEmpty()) {
                    setValidatePatientResponse(enrolledMembers.getFirst(), patientValidationResponse);
                }
            }
        }
        return false;
    }

    /**
     * <p>
     * Gets collection of Related persons from the given bundle.
     * </p>
     *
     * @param request {@link BioDataDTO} - Patient data to validate
     * @param basicDetailBundle {@link Bundle} - contains Related person entries.
     * @return A {@link Map} collection of converted Related person values.
     */
    private Map<String, RelatedPerson> getRelatedPersons(BioDataDTO request, Bundle basicDetailBundle) {
        return basicDetailBundle.getEntry().stream()
                .map(entry -> (RelatedPerson) entry.getResource()).filter( entry -> request.getFirstName().equalsIgnoreCase(entry.getName().getFirst().getGiven().getFirst().toString())
                &&  request.getLastName().equalsIgnoreCase(entry.getName().getFirst().getGiven().getLast().toString())
                && !Objects.equals(entry.getIdPart(), request.getMemberReference()))
                .collect(Collectors.toMap(Resource::getIdPart, relatedPerson -> relatedPerson));
    }

    /**
     * <p>
     * This method sets the patient validation response with duplicate record values.
     * </p>
     *
     * @param relatedPerson {@link RelatedPerson} - Duplicate Record
     * @param patientValidationResponse {@link PatientValidationResponseDTO} - Response object
     */
    private void setValidatePatientResponse(RelatedPerson relatedPerson,
            PatientValidationResponseDTO patientValidationResponse) {
        BioDataDTO patientDetail = new BioDataDTO();
        patientDetail.setMemberReference(relatedPerson.getIdPart());
        patientDetail.setFirstName(String.valueOf(relatedPerson.getName().getFirst().getGiven().getFirst()));
        patientDetail.setLastName(String.valueOf(relatedPerson.getName().getFirst().getGiven().getLast()));
        patientDetail.setPhoneNumber(relatedPerson.getTelecom().getFirst().getValue());
        patientDetail.setGender(String.valueOf(relatedPerson.getGender()));
        patientDetail.setIdentityValue(relatedPerson.getIdentifier().stream()
                .filter(identifier -> identifier.getSystem()
                        .equals(FhirIdentifierConstants.IDENTITY_TYPE_SYSTEM_URL)).map(Identifier::getValue)
                .findFirst().orElse(null));
        patientDetail.setIdentityValue(relatedPerson.getIdentifier().stream()
                .filter(identifier -> identifier.getSystem()
                        .equals(FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID)).map(Identifier::getValue)
                .findFirst().orElse(null));
        patientDetail.setPatientStatus(relatedPerson.getIdentifier().stream()
                .filter(identifier -> identifier.getSystem()
                        .equals(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)).map(Identifier::getValue)
                .findFirst().orElse(null));
        Map<String, Object> siteDetails = restApiUtil.getSiteDetails(
                relatedPerson.getPatient().getReference());
        Patient patient = (Patient) siteDetails.get(FhirConstants.PATIENT);
        String organizationId = relatedPerson.getIdentifier().stream()
                .filter(identifier -> identifier.getSystem()
                        .equals(FhirIdentifierConstants.ORGANIZATION_ID_SYSTEM_URL)).map(Identifier::getValue)
                .findFirst().orElse(null);
        Organization organization = null;
        // Intentionally cross-district (UHIS-2180 follow-up): Organization is master data, and fhir-server pins reads of
        // it to the DEFAULT partition regardless of the tenant segment (SharedTypeDefaultPartitionInterceptor), so
        // scoping this read to a district would change nothing.
        Bundle orgBundle = restApiUtil.getBatchRequest(String.format(Constants.ORGANIZATION_PARAMS, organizationId));
        if (!orgBundle.getEntry().isEmpty()) {
            for (Bundle.BundleEntryComponent entry : orgBundle.getEntry()) {
                if (entry.getResource().getResourceType().equals(ResourceType.Organization)) {
                    organization = (Organization) entry.getResource();
                }
            }
        }
        String siteName = Objects.nonNull(organization) ? organization.getName() : Constants.EMPTY_STRING;
        String siteFhirId = Objects.nonNull(organization) ? organization.getIdPart() : Constants.EMPTY_STRING;
        AtomicReference<String> programId = new AtomicReference<>(Constants.EMPTY_STRING);
        if (Objects.nonNull(patient) ){
            patient.getIdentifier().forEach(identifier-> {
                if (identifier.getSystem().equals(FhirIdentifierConstants.VIRTUAL_ID_SYSTEM_URL)) {
                    programId.set(identifier.getValue());
                }
            });
        }
        patientDetail.setProgramId(Objects.nonNull(programId.get()) ? String.valueOf(programId.get()) : null);
        patientDetail.setSiteName(siteName);
        patientDetail.setSiteFhirId(siteFhirId);
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setFhirId(patientDetail.getSiteFhirId());
        HealthFacilityRequestDTO healthFacilityDTO =
                adminServiceApiInterface.getHealthFacilityByFhirId(CommonUtil.getAuthToken(),
                        CommonUtil.getClient(), requestDTO);
        patientDetail.setDistrictId(healthFacilityDTO.getDistrict().getId().toString());
        patientDetail.setChiefdomId(healthFacilityDTO.getChiefdom().getId().toString());
        patientValidationResponse.setPatientDetails(patientDetail);
    }

    /**
     * Create a patient resource and updated is patient is present.
     *
     * @param request
     * @param member
     * @param transcationBundle
     * @param existingPatient the patient candidate resolved by {@link #findExistingPatient}, if any
     * @return Patient resource
     */
    private Patient createPatient(EnrollmentRequestDTO request, RelatedPerson member, Bundle transcationBundle,
                                  Patient existingPatient) {
        boolean isDuplicateNudge = Boolean.TRUE.equals(request.getIsDuplicateNudge());
        if (Objects.nonNull(existingPatient)) {
            // UHIS-3696: duplicate-nudge may re-write only the member's own enrolled Patient (linked to
            // it, or named by patientId) - never another person's registered patient.
            boolean ownPatient = isLinkedToMember(existingPatient, member)
                    || isRequestedPatient(request.getPatientId(), existingPatient);
            if (isEnrolled(existingPatient) && (!isDuplicateNudge || !ownPatient)) {
                // The verified-replay short-circuit in registerPatientAndMember already handles the
                // case where this Patient really is this same member's own prior enrollment (see
                // isVerifiedEnrollmentReplay) - so reaching here means this Patient was instead
                // resolved via a weaker signal (a stale/wrong client-supplied patientId, or a
                // national-ID collision with a different registration) and must be surfaced as a
                // genuine conflict rather than silently reused or overwritten with this request's data.
                // Thrown before updateVirtualId so a rejected/conflicting request never consumes a
                // virtual-id sequence value it will not end up using.
                throw new Validation(4000);
            }
        }
        if (!isDuplicateNudge) {
            updateVirtualId(request);
        }
        Patient patient;
        if (Objects.nonNull(existingPatient)) {
            patient = existingPatient;
            patientConverter.mapPatient(patient, member, request, Constants.PATIENT_CREATION_TYPE);
            createCoverage(request , patient.getIdPart(), transcationBundle);
            fhirUtils.setBundle(StringUtil.concatString(ResourceType.Patient.toString(), Constants.FORWARD_SLASH,
                            patient.getIdPart()),
                        StringUtil.concatString(Constants.FHIR_BASE_URL, patient.getIdPart()),
                        Bundle.HTTPVerb.PUT, patient, transcationBundle, request.getProvenance());
            request.setPatientId(String.format(FhirConstants.PATIENT_ID, patient.getIdPart()));
            request.setPatientReference(patient.getIdPart());
        } else {
            patient = new Patient();
            String uuid =  fhirUtils.getUniqueId();
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
            String url = StringUtil.concatString(String.valueOf(ResourceType.Patient), Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuid);
            patientConverter.mapPatient(patient, member, request, Constants.PATIENT_CREATION_TYPE);
            createCoverage(request, fullUrl, transcationBundle);
            fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, patient, transcationBundle, request.getProvenance());
            request.setPatientId(url);
            request.setPatientReference(fullUrl);
        }
        Set<String> seen = new HashSet<>();
        member.setIdentifier(Stream.concat(member.getIdentifier().stream(), patient.getIdentifier().stream())
                .filter(id -> seen.add(id.getSystem())).toList()
        );
        return patient;
    }

    /**
     * <p>
     * Read-only lookup mirroring {@link #createMember}'s own resolution cascade (by
     * request.getId(), or failing that by national identity) - performed up front, before any
     * FHIR write, so a verified enrollment replay (see {@link #isVerifiedEnrollmentReplay}) can
     * be detected and short-circuited before createMember's PUT ever touches the bundle.
     * </p>
     */
    private RelatedPerson findExistingMember(EnrollmentRequestDTO request) {
        Bundle bundle = null;
        if (Objects.isNull(request.getId()) && Objects.nonNull(request.getBioData())
                && StringUtil.isNotBlank(request.getBioData().getIdentityValue())) {
            // Skip the identity lookup entirely when there's no real ID value (e.g. ID Type = "Not Available") -
            // a trailing-pipe token search ("system|" with no value) is FHIR wildcard syntax for "any value under
            // this system", so building this query with a blank value matches an arbitrary already-enrolled member
            // instead of matching nothing (see findExistingPatient's identical guard for the sibling Patient lookup).
            bundle = restApiUtil.getBatchRequestForCurrentUser(String.format(GET_MEMBER_BY_IDENTITY_TYPE_AND_VALUE,
                    FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID, request.getBioData().getIdentityValue()).concat(Constants.PATIENT_ACTIVE_STATUS));
        } else if (Objects.nonNull(request.getId())) {
            bundle = restApiUtil.getBatchRequestForCurrentUser(String.format(GET_MEMBER_BY_ID, request.getId()).concat(Constants.PATIENT_ACTIVE_STATUS));
        }
        return (Objects.nonNull(bundle) && !bundle.getEntry().isEmpty())
                ? (RelatedPerson) bundle.getEntry().getFirst().getResource() : null;
    }

    /**
     * <p>
     * Read-only lookup mirroring {@link #createPatient}'s own resolution cascade (client-supplied
     * patientId, then the member's own Patient link, then national identity) - performed up
     * front, before any FHIR write, so a verified enrollment replay can be detected before
     * createPatient's PUT/POST ever touches the bundle. See {@link #isVerifiedEnrollmentReplay}.
     * </p>
     * <p>
     * Cascade through every available correlation key instead of trusting the first one exclusively -
     * request.getPatientId() is client-supplied and has been observed to be stale/wrong (e.g. echoing the
     * memberId instead of a real Patient id), which must not be taken as proof no Patient exists yet.
     * </p>
     */
    private Patient findExistingPatient(EnrollmentRequestDTO request, RelatedPerson existingMember) {
        Bundle bundle = null;
        if (Objects.nonNull(request.getPatientId())) {
            bundle = restApiUtil.getBatchRequestForCurrentUser(String.format(GET_PATIENT_BY_ID, request.getPatientId()).concat(Constants.PATIENT_ACTIVE_STATUS));
        }
        if ((Objects.isNull(bundle) || bundle.getEntry().isEmpty()) && Objects.nonNull(existingMember)
                && StringUtil.isNotBlank(existingMember.getIdPart())) {
            // member already exists in FHIR (fetched, not freshly built) - a Patient may already be linked to it
            // via Patient.link (see PatientConverter#mapPatient; RelatedPerson.patient is never populated here),
            // e.g. created earlier by a referral flow or a retried/duplicate register call.
            bundle = restApiUtil.getBatchRequestForCurrentUser(String.format(GET_PATIENT_BY_RELATED_PERSON, existingMember.getIdPart())
                    .concat(Constants.PATIENT_ACTIVE_STATUS));
        }
        if ((Objects.isNull(bundle) || bundle.getEntry().isEmpty()) && Objects.nonNull(request.getBioData())
                && StringUtil.isNotBlank(request.getBioData().getIdentityValue())) {
            bundle = restApiUtil.getBatchRequestForCurrentUser(String.format(GET_PATIENT_BY_IDENTITY_TYPE_AND_VALUE,
                            FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID, request.getBioData().getIdentityValue())
                    .concat(Constants.PATIENT_ACTIVE_STATUS));
        }
        return (Objects.nonNull(bundle) && !bundle.getEntry().isEmpty())
                ? (Patient) bundle.getEntry().getFirst().getResource() : null;
    }

    /**
     * The replay response when the resolved candidates verify as this same member's own completed
     * enrollment (see {@link #isVerifiedEnrollmentReplay}), otherwise {@code null}. Never for a
     * duplicate-nudge call, which is handled by {@link #findRepeatedProceedReplay}.
     */
    private EnrollmentResponseDTO findVerifiedReplay(EnrollmentRequestDTO request, RelatedPerson existingMember,
                                                    Patient existingPatient) {
        if (Boolean.TRUE.equals(request.getIsDuplicateNudge())
                || !isVerifiedEnrollmentReplay(existingPatient, existingMember)) {
            return null;
        }
        Logger.logInfo(StringUtil.concatString(
                "Patient already enrolled - treating as an idempotent replay for patientId: ",
                existingPatient.getIdPart()));
        return buildReplayResponse(existingPatient, existingMember);
    }

    /**
     * <p>
     * UHIS-3696: the replay response for a repeated duplicate-nudge "Proceed" of a fresh enrollment
     * (no {@code id}), otherwise {@code null}.
     * </p>
     * <p>
     * Proceed is only offered when the duplicate check found no registered patient with this
     * national ID / BRN (it returns a registered match first, which only allows Edit). So an
     * enrolled Patient with this identity, whose linked member has an ENROLLMENT encounter, is the
     * enrollment an earlier attempt of this same Proceed already created - for example an offline
     * retry after a lost response. Returning it keeps Proceed idempotent instead of registering yet
     * another member or failing with Validation(4000) after the patient was saved.
     * </p>
     * <p>
     * Every Patient with the identity is checked, so the answer does not depend on which of the
     * members sharing it a single lookup returns first. When the request and the member both carry
     * a {@code base-entity-id} and they differ, it is a different registration and is not replayed
     * (another person's enrolled Patient then ends in Validation(4000) in {@link #createPatient}).
     * </p>
     */
    private EnrollmentResponseDTO findRepeatedProceedReplay(EnrollmentRequestDTO request) {
        if (!Boolean.TRUE.equals(request.getIsDuplicateNudge()) || Objects.nonNull(request.getId())
                || !hasIdentityValue(request)) {
            return null;
        }
        Bundle patientBundle = restApiUtil.getBatchRequestForCurrentUser(String.format(GET_PATIENT_BY_IDENTITY_TYPE_AND_VALUE,
                        FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID, request.getBioData().getIdentityValue())
                .concat(Constants.PATIENT_ACTIVE_STATUS));
        if (Objects.isNull(patientBundle)) {
            return null;
        }
        for (Bundle.BundleEntryComponent entry : patientBundle.getEntry()) {
            if (entry.getResource() instanceof Patient patient && isEnrolled(patient)) {
                RelatedPerson member = findLinkedMember(patient);
                if (Objects.nonNull(member) && isSameRegistration(request, member)
                        && isVerifiedEnrollmentReplay(patient, member)) {
                    Logger.logInfo(StringUtil.concatString(
                            "Repeated duplicate-nudge Proceed - returning the enrollment already created for patientId: ",
                            patient.getIdPart()));
                    return buildReplayResponse(patient, member);
                }
            }
        }
        return null;
    }

    /**
     * The active Member the Patient's own {@code link} points at, or {@code null}.
     */
    private RelatedPerson findLinkedMember(Patient patient) {
        String memberId = patient.getLink().stream()
                .map(Patient.PatientLinkComponent::getOther)
                .filter(Objects::nonNull)
                .map(Reference::getReference)
                .filter(Objects::nonNull)
                .map(fhirUtils::getIdFromReference)
                .filter(StringUtil::isNotBlank)
                .findFirst()
                .orElse(null);
        if (Objects.isNull(memberId)) {
            return null;
        }
        Bundle memberBundle = restApiUtil.getBatchRequestForCurrentUser(
                String.format(GET_MEMBER_BY_ID, memberId).concat(Constants.PATIENT_ACTIVE_STATUS));
        return (Objects.nonNull(memberBundle) && !memberBundle.getEntry().isEmpty()
                && memberBundle.getEntry().getFirst().getResource() instanceof RelatedPerson member) ? member : null;
    }

    /**
     * False only when the request and the member both carry a {@code base-entity-id} and they differ.
     */
    private boolean isSameRegistration(EnrollmentRequestDTO request, RelatedPerson member) {
        String requested = request.getBaseEntityId();
        String stored = member.getIdentifier().stream()
                .filter(identifier -> FhirIdentifierConstants.BASE_ENTITY_ID_SYSTEM_URL.equals(identifier.getSystem()))
                .map(Identifier::getValue)
                .filter(StringUtil::isNotBlank)
                .findFirst()
                .orElse(null);
        return StringUtil.isBlank(requested) || StringUtil.isBlank(stored) || requested.equals(stored);
    }

    /**
     * The Member found by {@link #findExistingMember} when it may be reused, or {@code null} when it
     * belongs to another person (see {@link #isMemberOfAnotherPerson}) and a new Member is created.
     */
    private RelatedPerson memberToReuse(EnrollmentRequestDTO request, RelatedPerson foundMember, Patient foundPatient) {
        if (!isMemberOfAnotherPerson(request, foundMember, foundPatient)) {
            return foundMember;
        }
        Logger.logInfo(StringUtil.concatString(
                "Identity value matches another person's member - creating a new member instead of reusing memberId: ",
                foundMember.getIdPart()));
        return null;
    }

    /**
     * The Patient found by {@link #findExistingPatient} when it may be reused, or {@code null} when it
     * is a not-enrolled Patient of another person (see {@link #isUnenrolledPatientOfAnotherPerson})
     * and a new Patient is created.
     *
     * @param memberToReuse the Member that will be reused, or null when a new Member is created
     */
    private Patient patientToReuse(EnrollmentRequestDTO request, RelatedPerson memberToReuse, Patient foundPatient) {
        if (!isUnenrolledPatientOfAnotherPerson(request, memberToReuse, foundPatient)) {
            return foundPatient;
        }
        Logger.logInfo(StringUtil.concatString(
                "Identity value matches another person's not-enrolled patient - creating a new patient instead of reusing patientId: ",
                foundPatient.getIdPart()));
        return null;
    }

    /**
     * <p>
     * Whether the Member found by {@link #findExistingMember} belongs to another person. With no
     * {@code id}, that lookup can only have matched the national ID / BRN value (both are stored
     * under the national-id identifier), which alone does not prove the request is the same person.
     * </p>
     * <ul>
     *     <li>Duplicate-nudge "Proceed": the Nurse was shown this person as a duplicate and chose to
     *     register a new one, so it is always another person.</li>
     *     <li>Otherwise it is another person when not enrolled: no Patient, or a Patient that is not
     *     ENROLLED (e.g. referred or screened). An enrolled match is left to the replay check and the
     *     Validation(4000) conflict, so an offline retry of a completed registration stays idempotent.</li>
     * </ul>
     * Kept when the caller named the Patient explicitly ({@code patientId}).
     */
    private boolean isMemberOfAnotherPerson(EnrollmentRequestDTO request, RelatedPerson existingMember,
                                            Patient existingPatient) {
        if (Objects.isNull(existingMember) || Objects.nonNull(request.getId()) || !hasIdentityValue(request)) {
            return false;
        }
        if (Objects.nonNull(existingPatient) && isRequestedPatient(request.getPatientId(), existingPatient)) {
            return false;
        }
        return Boolean.TRUE.equals(request.getIsDuplicateNudge())
                || Objects.isNull(existingPatient)
                || !isEnrolled(existingPatient);
    }

    /**
     * <p>
     * Whether the Patient found by {@link #findExistingPatient} is a not-enrolled Patient of another
     * person: it is not linked to the Member being registered and the caller did not name it
     * ({@code patientId}), so it can only have been matched by the national ID / BRN value - for
     * example registering referred patient B ({@code id} = B) while referred patient A, who has a
     * Patient, carries the same national ID.
     * </p>
     * <p>
     * An enrolled Patient of another person is not dropped here: {@link #createPatient} rejects it
     * with Validation(4000), duplicate-nudge or not.
     * </p>
     *
     * @param existingMember the Member that will be reused, or null when a new Member is created
     */
    private boolean isUnenrolledPatientOfAnotherPerson(EnrollmentRequestDTO request, RelatedPerson existingMember,
                                                       Patient existingPatient) {
        return Objects.nonNull(existingPatient)
                && hasIdentityValue(request)
                && !isEnrolled(existingPatient)
                && !isRequestedPatient(request.getPatientId(), existingPatient)
                && !isLinkedToMember(existingPatient, existingMember);
    }

    private boolean hasIdentityValue(EnrollmentRequestDTO request) {
        return Objects.nonNull(request.getBioData()) && StringUtil.isNotBlank(request.getBioData().getIdentityValue());
    }

    /**
     * Whether the Patient's own {@code link} points at this Member (a Member that is not saved yet never matches).
     */
    private boolean isLinkedToMember(Patient patient, RelatedPerson member) {
        if (Objects.isNull(member) || StringUtil.isBlank(member.getIdPart())) {
            return false;
        }
        return patient.getLink().stream()
                .map(Patient.PatientLinkComponent::getOther)
                .filter(Objects::nonNull)
                .map(Reference::getReference)
                .filter(Objects::nonNull)
                .anyMatch(reference -> Objects.equals(member.getIdPart(), fhirUtils.getIdFromReference(reference)));
    }

    /**
     * Whether the client-supplied patientId (a bare id or a {@code Patient/<id>} reference) names this Patient.
     */
    private boolean isRequestedPatient(String requestPatientId, Patient patient) {
        if (StringUtil.isBlank(requestPatientId) || StringUtil.isBlank(patient.getIdPart())) {
            return false;
        }
        return Objects.equals(fhirUtils.getIdFromReference(requestPatientId), patient.getIdPart());
    }

    private boolean isEnrolled(Patient patient) {
        return patient.getIdentifier().stream()
                .anyMatch(id -> Objects.equals(id.getValue(), Constants.ENROLLED));
    }

    /**
     * <p>
     * Confirms a Patient found by {@link #findExistingPatient}'s lookup cascade really is this
     * exact member's own prior successful enrollment, rather than a match resolved via a weaker
     * signal - a stale/wrong client-supplied patientId, or a different registration that happens
     * to collide on national ID. Requires both: the Patient's own {@code link} points back at
     * this member, and an ENROLLMENT Encounter already exists for this member - proof this member
     * was actually enrolled before, not just coincidentally linked.
     * </p>
     */
    private boolean isVerifiedEnrollmentReplay(Patient existingPatient, RelatedPerson existingMember) {
        if (Objects.isNull(existingPatient) || Objects.isNull(existingMember) || StringUtil.isBlank(existingMember.getIdPart())) {
            return false;
        }
        if (!isEnrolled(existingPatient)) {
            return false;
        }
        boolean patientLinkedToMember = existingPatient.getLink().stream()
                .map(Patient.PatientLinkComponent::getOther)
                .filter(Objects::nonNull)
                .map(Reference::getReference)
                .anyMatch(reference -> Objects.equals(existingMember.getIdPart(), fhirUtils.getIdFromReference(reference)));
        if (!patientLinkedToMember) {
            return false;
        }
        String url = String.format(Constants.GET_ENCOUNTER_BY_MEMBER_ID, FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL,
                PatientStatusConstants.ENROLLMENT, StringUtil.concatString(Constants.RELATED_PERSON, existingMember.getIdPart()));
        Bundle encounterBundle = restApiUtil.getBatchRequestForCurrentUser(url);
        return Objects.nonNull(encounterBundle) && !encounterBundle.getEntry().isEmpty();
    }

    /**
     * <p>
     * Builds the enrollment response for a verified replay (see {@link #isVerifiedEnrollmentReplay})
     * directly from the already-enrolled Patient/RelatedPerson, without adding anything to a
     * transaction bundle or issuing any FHIR write.
     * </p>
     * <p>
     * Deliberately does NOT delegate to {@link #constructResponse}: that method echoes this
     * request's own dateOfEnrollment/patientDiagnosisStatus/patientHealthHistory/bmi back onto the
     * response, which is correct on the write path (they were just persisted) but wrong here - this
     * short-circuit persists nothing. A true retry's caller already has this data, but the same
     * short-circuit also covers an online second submission by an already-enrolled member carrying
     * genuinely new vitals/diagnosis; echoing those back would tell the caller they were saved when
     * they were silently dropped. So only fields actually backed by the persisted Patient/
     * RelatedPerson are set - the rest are left unset rather than fabricated.
     * </p>
     */
    private EnrollmentResponseDTO buildReplayResponse(Patient patient, RelatedPerson member) {
        EnrollmentResponseDTO response = new EnrollmentResponseDTO();
        patientConverter.convertToEnrollmentResponseDTO(patient, response);
        response.setPatientId(patient.getIdPart());
        response.setMemberId(member.getIdPart());
        response.setId(patient.getIdPart());
        response.setMemberReference(member.getIdPart());
        response.setPatientUniqueId(member.getIdentifier().stream()
                .filter(identifier -> identifier.getSystem().equals(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL))
                .findFirst().map(Identifier::getValue).orElse(null));
        return response;
    }

    /**
     * Create a Member resource or updating Member if it already present.
     *
     * @param request
     * @param transcationBundle
     * @param existingMember the member candidate resolved by {@link #findExistingMember}, if any
     * @return RelatedPerson resource
     */
    private RelatedPerson createMember(EnrollmentRequestDTO request, Bundle transcationBundle, RelatedPerson existingMember) {
        if (Objects.nonNull(existingMember)) {
            // The "already enrolled" guard for this member lives solely in createPatient now (see
            // its Validation(4000) conflict check) - it has stronger evidence (the Patient's own
            // link plus an ENROLLMENT Encounter) than this member's PATIENT_REGISTERED_SYSTEM_URL
            // flag alone, and registerPatientAndMember always resolves this same existingMember
            // before either createMember or createPatient run, so one policy now covers both.
            RelatedPerson member = existingMember;
            patientConverter.mapRelatedPerson(member, request, Constants.PATIENT_CREATION_TYPE);
            fhirUtils.setBundle(StringUtil.concatString(ResourceType.RelatedPerson.toString(), Constants.FORWARD_SLASH, member.getIdPart()),
                        StringUtil.concatString(Constants.FHIR_BASE_URL, member.getIdPart()),
                        Bundle.HTTPVerb.PUT, member, transcationBundle, request.getProvenance());
            request.setMemberId(member.getIdPart());
            request.setMemberReference(member.getIdPart());
            return member;
        } else {
            RelatedPerson member = new RelatedPerson();
            String uuid = fhirUtils.getUniqueId();
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
            String url = StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH, fullUrl);
            patientConverter.mapRelatedPerson(member, request, "FROM_CREATE_PATIENT");
            fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, member, transcationBundle, request.getProvenance());
            request.setMemberReference(fullUrl);
            request.setMemberId(fullUrl);
            return member;
        }
    }

    /**
     * Creates Coverage resource and maps the values form request.
     *
     * @param request
     * @param patientReference
     * @param bundle
     */
    private void createCoverage(EnrollmentRequestDTO request, String patientReference, Bundle bundle) {
        if (Objects.nonNull(request.getBioData()) && !Objects.isNull(request.getBioData().getInsuranceStatus())) {
            String uuid = fhirUtils.getUniqueId();
            String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
            String url = StringUtil.concatString(String.valueOf(ResourceType.Coverage), Constants.FORWARD_SLASH, fullUrl);
            Coverage coverage = new Coverage();
            coverage.setBeneficiary(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Patient), Constants.FORWARD_SLASH, patientReference)));
            if (Boolean.TRUE.equals(request.getBioData().getInsuranceStatus())) {
                coverage.setStatus(Coverage.CoverageStatus.ACTIVE);
                coverage.setSubscriberId(request.getBioData().getInsuranceId());
                if (Objects.nonNull(request.getBioData().getInsuranceType())) {
                    coverage.setType(request.getBioData().getInsuranceType().equalsIgnoreCase(MetaCodeConstants.OTHER) ?
                            fhirUtils.createCodeableConcept(MetaCodeConstants.OTHER + Constants.HIGHFIN + request.getBioData().getOtherInsurance()) :
                            fhirUtils.createCodeableConcept(request.getBioData().getInsuranceType()));
                }
            } else {
                coverage.setStatus(Coverage.CoverageStatus.CANCELLED);
            }
            fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, coverage, bundle, request.getProvenance());
        }
    }

    private Date resolveEnrollmentDate(EnrollmentRequestDTO request) {
        return Optional.ofNullable(request.getProvenance())
                .map(ProvenanceDTO::getModifiedDate)
                .orElse(request.getDateOfEnrollment());
    }

    /**
     * Constructs response from registration.
     *
     * @param patient
     * @param request
     * @return EnrollmentResponseDTO.
     */
    private EnrollmentResponseDTO constructResponse(Patient patient, EnrollmentRequestDTO request, EnrollmentResponseDTO response) {
        patientConverter.convertToEnrollmentResponseDTO(patient, response);
        response.setDateOfEnrollment(request.getDateOfEnrollment());
        response.setPatientDiagnosisStatus(request.getPatientDiagnosisStatus());
        response.setPatientHealthHistory(request.getPatientHealthHistory());
        response.setBmi(Objects.nonNull(request.getBioMetrics()) ? request.getBioMetrics().getBmi() : null);
        response.setPatientUniqueId(request.getPatientUniqueId());
        return response;
    }

    /**
     * <p>
     * Sets the patient ID and member ID of the registered patient.
     * </p>
     * @param response the response of the patient to be returned is given
     * @param request the patient request is given
     * @param responseEntity the saved response entity is given
     */
    private void setPatientId(EnrollmentRequestDTO request, ResponseEntity<FhirResponseDTO> responseEntity, EnrollmentResponseDTO response) {
        if (Objects.nonNull(responseEntity) && Objects.nonNull(responseEntity.getBody())) {
            Map<String, List<String>> fhirIdsFromResponse = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());

            String memberId = Objects.nonNull(request.getId()) ? request.getId() :
                    fhirIdsFromResponse.getOrDefault(String.valueOf(ResourceType.RelatedPerson), new ArrayList<>())
                            .stream().findFirst().orElse(null);
            String patientId = Objects.nonNull(request.getPatientReference()) ? request.getPatientReference() :
                    fhirIdsFromResponse.getOrDefault(String.valueOf(ResourceType.Patient), new ArrayList<>())
                            .stream().findFirst().orElse(null);
            // Only overwrite when resolved: an updated (PUT, 200) resource is not in the created-ids map,
            // and the converter already set its real id.
            if (Objects.nonNull(memberId)) {
                response.setMemberId(memberId);
                response.setMemberReference(memberId);
            }
            if (Objects.nonNull(patientId)) {
                // patientId is the business id (patient-id identifier) the converter set; only fall back to the
                // FHIR id when it is absent, or the follow-up patientDetails lookup by identifier finds nothing.
                if (Objects.isNull(response.getPatientId())) {
                    response.setPatientId(patientId);
                }
                response.setId(patientId);
            }
        }
    }

    /**
     * Updates patient virtual Id.
     *
     * @param enrolledPatient - enrolled patient data.
     * @return Long - virtual Id
     */
    private void updateVirtualId(EnrollmentRequestDTO request) {
        com.mdtlabs.coreplatform.commonservice.common.model.entity.Organization organization =
                organizationRepository.findByFormDataIdAndFormName(
                        Objects.nonNull(request.getBioData()) && Objects.nonNull(request.getBioData().getCountry())
                                ? request.getBioData().getCountry().getId()
                                : CommonUtil.getLoggedInUser().getCountry().getId(), Constants.FORM_NAME_COUNTRY);
        if (Objects.isNull(organization)) {
            throw new DataNotFoundException(20301);
        }
        // Direct SQL avoids JDBC DatabaseMetaData introspection (fails behind poolers / under pool pressure).
        Long virtualId;
        try {
            virtualId = jdbcTemplate.queryForObject(Constants.UPDATE_VIRTUAL_ID_SQL, Long.class, organization.getId());
        } catch (DataAccessException exception) {
            Logger.logError("Failed to generate virtual ID from DB function.", exception);
            throw new Validation(1205);
        }
        if (Objects.isNull(virtualId) || Constants.MINUS_ONE == virtualId) {
            throw new Validation(1205);
        }
        request.setVirtualId(virtualId.toString());
    }

    /**
     * {@inheritDoc}
     */
    public boolean updateMemberSignature(RequestDTO requestDTO) {
        ResponseEntity<FhirResponseDTO> response = null;
        if (Objects.nonNull(requestDTO.getMemberId())) {
            Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
            Bundle responseBundle = restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.RELATED_PERSON_QUERY_ID, requestDTO.getMemberId()));

            for (Bundle.BundleEntryComponent entry : responseBundle.getEntry()) {
                if (entry.getResource() instanceof RelatedPerson relatedPersonResource) {
                    Logger.logInfo(MessageConstants.EXIST_SCREENED_PATIENT_LOG);
                    Attachment attachment = new Attachment().setUrl(requestDTO.getSignatureUrl());
                    if (relatedPersonResource.hasPhoto()) {
                        relatedPersonResource.getPhoto().add(attachment);
                    } else {
                        relatedPersonResource.addPhoto(attachment);
                    }
                    commonConverter.setRelatedPersonDetailsInBundle(bundle, relatedPersonResource,
                            null, requestDTO.getProvenance());
                }
            }
            response = fhirBundlePoster.post(bundle);
        }
        return Objects.nonNull(response);
    }
}
