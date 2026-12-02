package com.mdtlabs.coreplatform.fhirmapper.screening.service.impl;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.AdminServiceApiResponse;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaKormiUserSummaryDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaShebikaDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.RoleDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SubVillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserFhirSummaryDTO;
import com.mdtlabs.coreplatform.fhirmapper.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.fhirmapper.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GlucoseLogDTO;
import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Group;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Location;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Organization;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.QuestionnaireResponse;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.ResourceType;
import org.hl7.fhir.r4.model.ServiceRequest;
import org.hl7.fhir.r4.model.StringType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.util.DateUtil;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.MessageConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.MetaCodeConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentHistoryItemDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.PatientStatusConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MentalHealthDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MentalHealthObservationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PractitionerDashboardCountDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyInfo;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DashboardDetails;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DiagnosisDashboardCount;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DashboardDetailsRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RmnchServiceCountDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ScreeningLog;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ScreeningLogRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SkDashboardServiceCountDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.VitalSignsDTO;
import com.mdtlabs.coreplatform.fhirmapper.patient.ActiveDiagnosisPatientSearch;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirBundlePoster;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.UserContextAsync;
import com.mdtlabs.coreplatform.fhirmapper.converter.BloodGlucoseConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.BloodPressureConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.CommonConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.EncounterConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.LocationConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PatientConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PregnancyConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.QuestionnaireResponseConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.RelatedPersonConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.SymptomConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.VitalSignsConverter;
import com.mdtlabs.coreplatform.fhirmapper.screening.service.ScreeningService;

import static java.util.Objects.isNull;

import java.util.Date;

/**
 * <p>
 *   Service implementation for handling screening related operations.
 * </p>
 *
 * @author Gokul
 * @version 1.0
 * @since 2024-08-12
 */
@Service
public class ScreeningServiceImpl implements ScreeningService {

    /**
     * UTC clock format produced by {@link DateUtil#getISOString(Calendar)}. The SK dashboard
     * re-reads those strings as UTC instants and then converts them to the caller's calendar day.
     */
    private static final DateTimeFormatter SK_DASHBOARD_UTC_FORMAT = DateTimeFormatter.ofPattern(
            com.mdtlabs.coreplatform.commonservice.common.Constants.FHIR_DATE_TIME_FORMAT);

    private final FhirUtils fhirUtils;
    private final RestApiUtil restApiUtil;
    private final FhirBundlePoster fhirBundlePoster;
    private final RelatedPersonConverter relatedPersonConverter;
    private final PatientConverter patientConverter;
    private final QuestionnaireResponseConverter questionnaireResponseConverter;
    private final BloodPressureConverter bloodPressureConverter;
    private final BloodGlucoseConverter bloodGlucoseConverter;
    private final PregnancyConverter pregnancyConverter;
    private final EncounterConverter encounterConverter;
    private final LocationConverter locationConverter;
    private final CommonConverter commonConverter;
    private final VitalSignsConverter vitalSignsConverter;
    private final SymptomConverter symptomConverter;
    private final PatientService patientService;
    private final AdminServiceApiInterface adminServiceApiInterface;
    private final UserServiceApiInterface userServiceApiInterface;

    @Autowired
    public ScreeningServiceImpl(FhirUtils fhirUtils, RestApiUtil restApiUtil,
                                RelatedPersonConverter relatedPersonConverter, PatientConverter patientConverter,
                                QuestionnaireResponseConverter questionnaireResponseConverter,
                                BloodPressureConverter bloodPressureConverter, BloodGlucoseConverter bloodGlucoseConverter,
                                PregnancyConverter pregnancyConverter, EncounterConverter encounterConverter,
                                LocationConverter locationConverter, CommonConverter commonConverter,
                                VitalSignsConverter vitalSignsConverter, SymptomConverter symptomConverter, FhirBundlePoster fhirBundlePoster,
                                PatientService patientService, AdminServiceApiInterface adminServiceApiInterface,
                                UserServiceApiInterface userServiceApiInterface) {
        this.fhirBundlePoster = fhirBundlePoster;
        this.fhirUtils = fhirUtils;
        this.restApiUtil = restApiUtil;
        this.relatedPersonConverter = relatedPersonConverter;
        this.patientConverter = patientConverter;
        this.questionnaireResponseConverter = questionnaireResponseConverter;
        this.bloodPressureConverter = bloodPressureConverter;
        this.bloodGlucoseConverter = bloodGlucoseConverter;
        this.pregnancyConverter = pregnancyConverter;
        this.encounterConverter = encounterConverter;
        this.locationConverter = locationConverter;
        this.commonConverter = commonConverter;
        this.vitalSignsConverter = vitalSignsConverter;
        this.symptomConverter = symptomConverter;
        this.patientService = patientService;
        this.adminServiceApiInterface = adminServiceApiInterface;
        this.userServiceApiInterface = userServiceApiInterface;
    }


    /**
     * {@inheritDoc}
     */
    public BioDataDTO processScreeningLog(ScreeningLogRequestDTO request) {
        fhirUtils.initiateCodesMap();
        Organization organization = new Organization();
        organization.setId(String.valueOf(request.getSiteId()));
        Patient patient = null;
        RelatedPerson relatedPerson = null;
        String identifier = request.getBioData().getIdentityValue();
        String relatedPersonSearch = String.format(Constants.RELATED_PERSON_QUERY,
                FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID + Constants.VERTICAL_BAR + identifier ,
                FhirIdentifierConstants.COUNTRY_ID_SYSTEM_URL + Constants.VERTICAL_BAR + request.getCountryId());
        // Intentionally cross-district (UHIS-2180 follow-up): this national-id/country lookup of an already-screened person
        // must see matches registered in ANY district, so this stays on the unscoped (_ALL) read.
        Bundle responseBundle = restApiUtil.getBatchRequest(relatedPersonSearch);

        for (Bundle.BundleEntryComponent entry : responseBundle.getEntry()) {
            if (entry.getResource() instanceof Patient patientResource) {
                patient = patientResource;
                Logger.logInfo(MessageConstants.EXIST_SCREENED_RELATED_PERSON_LOG);
            } else if (entry.getResource() instanceof RelatedPerson relatedPersonResource) {
                Logger.logInfo(MessageConstants.EXIST_SCREENED_PATIENT_LOG);
                relatedPerson = relatedPersonResource;
            }
        }
        return createScreeningLogInFhir(request, organization, patient, relatedPerson);
    }

    /**
     * <p>
     *  Create screening log details and saved in FHIR Server
     * </p>
     *
     * @param request        The screening log request DTO received in the request body.
     * @param organization   The screened organization details
     * @param patient        The screened patient details
     * @param relatedPerson  The screened related person details
     *
     * @return A String containing the created screening log fhir details.
     */
    private BioDataDTO createScreeningLogInFhir(ScreeningLogRequestDTO request,
                                                Organization organization, Patient patient,
                                                RelatedPerson relatedPerson ) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        String userCountryId = String.valueOf(UserContextHolder.getUserDto().getCountry().getId());
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId(request.getUserId().toString());
        provenanceDTO.setOrganizationId(request.getSiteId().toString());
        provenanceDTO.setModifiedDate(request.getScreeningDateTime());
        Location location = createLocation(request, organization);
        if (!isPatientEnrolled(patient)) {
            patient = createPatient(request, patient, organization);
            relatedPerson = createRelatedPerson(request, patient, relatedPerson);
        }
        Encounter encounter = createEncounter(patient, relatedPerson, location, organization, request);
        ServiceRequest serviceRequest = createReferralTicket(request, patient, relatedPerson, encounter);
        List<ServiceRequest> serviceRequests = updateOldReferralTicket(request, patient);
        Observation bpLogObservation = createBpLogObservation(request, encounter, organization);
        Observation glucoseLogObservation = createGlucoseLogObservation(request, encounter, organization);
        Observation heightObservation = createHeightObservation(request, encounter, organization);
        Observation weightObservation = createWeightObservation(request, encounter, organization);
        Observation bmiObservation = createBmiObservation(request, encounter, organization);
        Observation suicideScreener = createSuicideObservation(request, encounter, organization);
        Observation symptomObservation = createSymptomObservation(request.getGlucoseLog(), encounter, Constants.DIABETES);
        Observation substanceAbuse = createSubstanceAbuseObservation(request, encounter, organization);
        Observation regularSmoker = createRegularSmokerObservation(request, encounter, organization);
        Observation pregnancyObservation = createPregnancyObservation(request, encounter, organization, relatedPerson,
                patient, bundle);
        QuestionnaireResponse questionnaireResponse = createQuestionnaireResponse(request, organization,
                patient, relatedPerson, encounter);
        Observation mentalHealthObservation = createMentalHealthObservation(request, relatedPerson,
                questionnaireResponse, encounter, organization);
        QuestionnaireResponse HIVquestionnaireResponse = createHIVQuestionnaireResponse(request, organization,
                patient, relatedPerson, encounter);
        ResponseEntity<FhirResponseDTO> responseEntity;
        Map<String, List<String>> responseWithFhirIds;

        commonConverter.setPatientDetailsInBundle(bundle, patient,
                FhirConstants.PATIENT_IDENTIFIER_URL, provenanceDTO, request.getCountryId(), userCountryId);
        commonConverter.setLocationDetailsInBundle(bundle, location,
                FhirConstants.LOCATION_IDENTIFIER_URL, provenanceDTO);
        commonConverter.setRelatedPersonDetailsInBundle(bundle, relatedPerson,
                FhirConstants.RELATED_PERSON_IDENTIFIER_URL, provenanceDTO, request.getCountryId(), userCountryId);
        commonConverter.setEncounterDetailsInBundle(bundle, encounter,
                FhirConstants.ENCOUNTER_IDENTIFIER_URL, provenanceDTO);
        commonConverter.setQuestionnarieDetailsInBundle(bundle, questionnaireResponse,
                FhirConstants.PHQ4_QUESTIONNAIRERESPONSE_IDENTIFIER_URL, provenanceDTO, Boolean.FALSE);
        commonConverter.setHIVQuestionnarieDetailsInBundle(bundle, HIVquestionnaireResponse,
                FhirConstants.HIV_QUESTIONNAIRERESPONSE_IDENTIFIER_URL, provenanceDTO);
        setObservationDetails(bundle, patient, relatedPerson, bpLogObservation,
                FhirConstants.BLOOD_PRESSURE_IDENTIFIER_URL, provenanceDTO);
        setObservationDetails(bundle, patient, relatedPerson, glucoseLogObservation,
                FhirConstants.BLOOD_SUGAR_IDENTIFIER_URL, provenanceDTO);
        setObservationDetails(bundle, patient, relatedPerson, symptomObservation,
                FhirConstants.SYMPTOM_IDENTIFIER_URL, provenanceDTO);
        setObservationDetails(bundle, patient, relatedPerson, pregnancyObservation,
                FhirConstants.PREGNANCY_IDENTIFIER_URL, provenanceDTO);
        setObservationDetails(bundle, patient, relatedPerson, heightObservation,
                FhirConstants.HEIGHT_IDENTIFIER_URL, provenanceDTO);
        setObservationDetails(bundle, patient, relatedPerson, weightObservation,
                FhirConstants.WEIGHT_IDENTIFIER_URL, provenanceDTO);
        setObservationDetails(bundle, patient, relatedPerson, bmiObservation,
                FhirConstants.BMI_IDENTIFIER_URL, provenanceDTO);
        setObservationDetails(bundle, patient, relatedPerson, suicideScreener,
                FhirConstants.SUICIDE_SCREENER_IDENTIFIER_URL, provenanceDTO);
        setObservationDetails(bundle, patient, relatedPerson, substanceAbuse,
                FhirConstants.SUBSTANCE_ABUSE_IDENTIFIER_URL, provenanceDTO);
        setObservationDetails(bundle, patient, relatedPerson, regularSmoker,
                FhirConstants.REGULAR_SMOKER_IDENTIFIER_URL, provenanceDTO);
        setObservationDetails(bundle, patient, null, mentalHealthObservation,
                FhirConstants.MENTAL_HEALTH_OBSERVATION_IDENTIFIER_URL, provenanceDTO);
        setServiceRequestDetails(bundle, serviceRequest,
                FhirConstants.REFERRAL_TICKER_IDENTIFIER_URL, provenanceDTO);
        setOldServiceRequestDetails(bundle, serviceRequests);
        Observation vitalSignsObservation = createVitalSignsObservation(request, bundle, relatedPerson, provenanceDTO);
        setObservationDetails(bundle, patient, null, vitalSignsObservation,
                FhirConstants.VITAL_SIGNS_IDENTIFIER_URL, provenanceDTO);
        responseEntity = fhirBundlePoster.post(bundle);
        if (Objects.nonNull(responseEntity) && Objects.nonNull(responseEntity.getBody())) {
            responseWithFhirIds =  fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
            request.getBioData().setMemberReference(Objects.nonNull(responseWithFhirIds.get(FhirConstants.RELATED_PERSON)) ? responseWithFhirIds.get(FhirConstants.RELATED_PERSON).getFirst() : null);
            request.getBioData().setPatientReference(Objects.nonNull(responseWithFhirIds.get(FhirConstants.PATIENT)) ? responseWithFhirIds.get(FhirConstants.PATIENT).getFirst() : null);
            request.getBioData().setEncounterReference(Objects.nonNull(responseWithFhirIds.get(FhirConstants.ENCOUNTER)) ? responseWithFhirIds.get(FhirConstants.ENCOUNTER).getFirst() : null);
        }
        if (Objects.nonNull(patient)) {
            List<Identifier> patientIdentifiers = patient.getIdentifier().stream().filter(
                    identifier -> identifier.getSystem().contains(FhirConstants.PATIENT_STATUS)).toList();
            if (!patientIdentifiers.isEmpty()) {
                request.getBioData().setPatientStatus(patientIdentifiers.stream().findFirst().get().getValue());
            }
        }
        List<Identifier> relatedPersonIdentifiers = relatedPerson.getIdentifier().stream().filter(
                identifier -> identifier.getSystem().contains(FhirConstants.PATIENT_STATUS)).toList();
        if (!relatedPersonIdentifiers.isEmpty()) {
            request.getBioData().setRelatedPersonStatus(
                    relatedPersonIdentifiers.stream().findFirst().get().getValue());
        }
        return request.getBioData();
    }

    /**
     * Checks if the given patient is enrolled.
     *
     * @param patient The FHIR Patient entity to check.
     * @return true if the patient is enrolled, false otherwise.
     */
    private boolean isPatientEnrolled(Patient patient) {
        if (Objects.nonNull(patient)) {
            return patient.getIdentifier().stream().anyMatch(identifier -> identifier.getSystem()
                    .equals(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL) && identifier.getValue()
                    .equals(FhirConstants.ENROLLED));
        }
        return false;
    }

    /**
     * Creates a symptom observation based on the given glucose log data transfer object and encounter.
     *
     * @param glucoseLogDTO the data transfer object containing glucose log details
     * @param encounter     the encounter associated with the observation
     * @return an Observation object representing the symptom observation created
     */
    private Observation createSymptomObservation(GlucoseLogDTO glucoseLogDTO, Encounter encounter, String type) {
        Observation observation =  null;
        if (Objects.nonNull(glucoseLogDTO.getDiabetes())) {
            observation = symptomConverter.createSymptomObservation(glucoseLogDTO, glucoseLogDTO.getBgTakenOn(), type);
            commonConverter.setObservationEncounterAndOrganization(observation, null, encounter);
            commonConverter.setObservationText(observation, FhirConstants.SYMPTOM);
        }
        return  observation;
    }

    /**
         * Process and create FHIR Location entity based on given
         * screening log details
         *
         * @param requestDTO    The screening log details
         * @param organization  The FHIR organization entity
         *
         * @return Converted FHIR Location entity.
         */
    private Location createLocation(ScreeningLogRequestDTO requestDTO, Organization organization) {
        Location location = null;
        if (Objects.nonNull(requestDTO.getBioData().getLandmark())) {
            location = locationConverter.createLocation(requestDTO.getBioData().getLandmark(),
                    requestDTO.getLongitude(), requestDTO.getLatitude());
            commonConverter.setLocationOrganization(location, organization);
        }
        return location;
    }

    /**
     * Process and create FHIR Patient entity based on given
     * screening log details
     *
     * @param requestDTO    The screening log details
     * @param patient      The FHIR Patient entity
     * @param organization  The FHIR Organization entity
     *
     * @return Converted FHIR Patient entity.
     */
    private Patient createPatient(ScreeningLogRequestDTO requestDTO, Patient patient,
                                  Organization organization) {
        if (Boolean.TRUE.equals(requestDTO.getIsReferAssessment())
                || (Objects.nonNull(patient) && Objects.nonNull(patient.getIdPart()))) {
            patient = patientConverter.createPatient(patient, requestDTO.getBioData(),
                    requestDTO.getBioMetrics(), requestDTO.getBioMetrics().getDateOfBirth());
            boolean identifierExists = patient.getIdentifier().stream()
                    .anyMatch(identifier -> FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL
                            .equals(identifier.getSystem()));
            if (!identifierExists) {
                patient.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
                        .setValue(FhirConstants.SCREENED);
            }
            commonConverter.setPatientOrganization(patient, organization);
        }
        if (Objects.nonNull(requestDTO.getIsReferAssessment()) && Objects.nonNull(patient)) {
            patient.getIdentifier().forEach(identifier -> {
                if (identifier.getSystem().equals(FhirIdentifierConstants.PATIENT_REFERRAL_STATUS_SYSTEM_URL)) {
                    identifier.setValue(Boolean.TRUE.equals(requestDTO.getIsReferAssessment()) ? Constants.YES : Constants.NO);
                }
            });
        }
        return patient;
    }

    /**
     * Process and create FHIR Service request entity based on given
     * screening log details
     *
     * @param requestDTO      The screening log details
     * @param patient         The FHIR Patient entity
     * @param relatedPerson   The FHIR Related person entity
     * @param encounter       The FHIR Encounter entity
     *
     * @return Converted FHIR Patient entity.
     */
    private ServiceRequest createReferralTicket(ScreeningLogRequestDTO requestDTO, Patient patient,
                                                RelatedPerson relatedPerson, Encounter encounter) {
        ServiceRequest serviceRequest = null;
        if (Boolean.TRUE.equals(requestDTO.getIsReferAssessment())
                && Objects.nonNull(requestDTO.getReferredReasons())
                && !requestDTO.getReferredReasons().isEmpty()) {
            String reason = String.join(Constants.COMMA, requestDTO.getReferredReasons());
            serviceRequest = commonConverter.createServiceRequest(requestDTO.getSiteId().toString(),
                    requestDTO.getUserId().toString(), reason, requestDTO.getScreeningDateTime());
            if (Objects.nonNull(serviceRequest)) {
                commonConverter.setServiceRequestReference(serviceRequest, patient, relatedPerson, encounter);
            }
        }
        return serviceRequest;
    }

    /**
     * Update FHIR Service request entity based on given
     * screening log details
     *
     * @param requestDTO      The screening log details
     * @param patient         The FHIR Patient entity
     *
     * @return Converted FHIR Patient entity.
     */
    private List<ServiceRequest> updateOldReferralTicket(ScreeningLogRequestDTO requestDTO, Patient patient) {
        List<ServiceRequest> serviceRequests = new ArrayList<>();
        if (Boolean.TRUE.equals(requestDTO.getIsReferAssessment())
                && Objects.nonNull(requestDTO.getReferredReasons())
                && !requestDTO.getReferredReasons().isEmpty()) {
            if (Objects.nonNull(patient) && Objects.nonNull(patient.getIdPart())) {
                Bundle bundle = restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.SERVICE_REQUEST_BY_PATIENT_ID_QUERY,
                        Constants.PATIENT_PREFIX + patient.getIdPart()));
                Bundle serviceRequestBundle = new Bundle();
                for (Bundle.BundleEntryComponent component : bundle.getEntry()) {
                    ServiceRequest oldServiceRequest = (ServiceRequest) component.getResource();
                    oldServiceRequest.setStatus(ServiceRequest.ServiceRequestStatus.COMPLETED);
                    serviceRequests.add(oldServiceRequest);
                }
            }
        }
        return serviceRequests;
    }

    /**
     * Process and create FHIR Related Person entity based on given
     * screening log details
     *
     * @param requestDTO    The screening log details
     * @param patient       The FHIR Patient entity
     * @param relatedPerson The FHIR Related Person entity
     *
     * @return Converted FHIR Patient entity.
     */
    private RelatedPerson createRelatedPerson(ScreeningLogRequestDTO requestDTO, Patient patient,
                                              RelatedPerson relatedPerson) {
        relatedPerson = relatedPersonConverter.createRelatedPerson(relatedPerson,
                requestDTO.getBioData(), requestDTO.getBioMetrics(),
                requestDTO.getBioMetrics().getDateOfBirth(),
                requestDTO.getSiteId().toString(), requestDTO.getCountryId(),
                Boolean.TRUE.equals(requestDTO.getIsReferAssessment()) ? Constants.YES : Constants.NO);
        if (Objects.nonNull(patient) && Objects.nonNull(patient.getIdPart()) ) {
            relatedPerson.setPatient(new Reference(
                    String.format(FhirConstants.PATIENT_ID, patient.getIdPart())));
        } else if (Objects.nonNull(patient)) {
            relatedPerson.setPatient(new Reference(FhirConstants.PATIENT_IDENTIFIER_URL));
        }
        if (Objects.nonNull(patient) && patient.getLink().isEmpty()) {
            commonConverter.setPatientLinkComponentReference(patient, relatedPerson);
        }
        return relatedPerson;
    }

    /**
     * Process and create FHIR Encounter entity based on given
     * screening log details
     *
     * @param patient       The FHIR Patient entity
     * @param relatedPerson The FHIR Related Person entity
     * @param location      The FHIR Location entity
     * @param organization  The FHIR Organization entity
     * @param requestDTO    The screening log details
     *
     * @return Converted FHIR Encounter entity.
     */
    private Encounter createEncounter(Patient patient, RelatedPerson relatedPerson,
                                      Location location, Organization organization,
                                      ScreeningLogRequestDTO requestDTO) {
        Encounter encounter =  encounterConverter.createEncounter(patient, relatedPerson, location,
                requestDTO.getCategory(), requestDTO.getScreeningDateTime());
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL)
                .setValue(FhirConstants.SCREENING);
        encounterConverter.setEncounterClassHistory(encounter, requestDTO.getType());

        if (requestDTO.getType().equalsIgnoreCase(MetaCodeConstants.OTHER)
                && Objects.nonNull(requestDTO.getOtherType())) {
            CodeableConcept codeableConcept = fhirUtils.setCodes(MetaCodeConstants.OTHER_KEY);
            codeableConcept.setText(requestDTO.getOtherType());
            encounter.setType(List.of(codeableConcept));
        }
        commonConverter.setEncounterOrganization(encounter, organization);
        return encounter;
    }

    /**
     * Process and create FHIR vital signs observation based on given
     * bundle details
     *
     * @param request         The ScreeningLogRequestDTO entity it contains screened details
     * @param bundle          The FHIR bundle entity it contains patient vital observations.
     * @param relatedPerson   The FHIR RelatedPerson entity.
     * @param provenanceDTO   The ProvenanceDTO entity to store performers information
     *
     * @return Converted FHIR Observation entity.
     */
    private Observation createVitalSignsObservation(ScreeningLogRequestDTO request, Bundle bundle,
                                                    RelatedPerson relatedPerson,
                                                    ProvenanceDTO provenanceDTO) {
        VitalSignsDTO vitalSignsDTO = new VitalSignsDTO();
        vitalSignsDTO.setRelatedPersonId(relatedPerson.getIdPart());
        vitalSignsDTO.setProvenanceDTO(provenanceDTO);
        vitalSignsDTO.setBpObservation(commonConverter
                .getObservationFromBundleByIdentifier(bundle, FhirConstants.BLOOD_PRESSURE_IDENTIFIER_URL));
        vitalSignsDTO.setBgObservation(commonConverter
                .getObservationFromBundleByIdentifier(bundle, FhirConstants.BLOOD_SUGAR_IDENTIFIER_URL));
        vitalSignsDTO.setHeightObservation(commonConverter
                .getObservationFromBundleByIdentifier(bundle, FhirConstants.HEIGHT_IDENTIFIER_URL));
        vitalSignsDTO.setWeightObservation(commonConverter
                .getObservationFromBundleByIdentifier(bundle, FhirConstants.WEIGHT_IDENTIFIER_URL));
        vitalSignsDTO.setBmiObservation(commonConverter
                .getObservationFromBundleByIdentifier(bundle, FhirConstants.BMI_IDENTIFIER_URL));
        vitalSignsDTO.setRegularSmokerObservation(commonConverter
                .getObservationFromBundleByIdentifier(bundle, FhirConstants.REGULAR_SMOKER_IDENTIFIER_URL));
        vitalSignsDTO.setSubstanceAbuseObservation(commonConverter
                .getObservationFromBundleByIdentifier(bundle, FhirConstants.SUBSTANCE_ABUSE_IDENTIFIER_URL));
        vitalSignsDTO.setSuicideObservation(commonConverter
                .getObservationFromBundleByIdentifier(bundle, FhirConstants.SUICIDE_SCREENER_IDENTIFIER_URL));
        vitalSignsDTO.setPregnancyObservation(commonConverter
                .getObservationFromBundleByIdentifier(bundle, FhirConstants.PREGNANCY_IDENTIFIER_URL));
        vitalSignsDTO.setMentalHealthObservation(commonConverter
                .getObservationFromBundleByIdentifier(bundle, FhirConstants.MENTAL_HEALTH_OBSERVATION_IDENTIFIER_URL));
        vitalSignsDTO.setRedRiskObservation(commonConverter
                .getObservationFromBundleByIdentifier(bundle, FhirConstants.RED_RISK_OBSERVATION_IDENTIFIER_URL));
        if (Objects.nonNull(request.getBioData().getLandmark())) {
            vitalSignsDTO.setScreenedLandmark(request.getBioData().getLandmark());
        }
        Observation observation = vitalSignsConverter
                    .createOrUpdateVitalSigns(vitalSignsDTO, bundle);
        commonConverter.setObservationText(observation, FhirConstants.VITAL_SIGNS);
        return observation;
    }

    /**
     * Process and create FHIR bp log observation based on given
     * screening log details
     *
     * @param requestDTO    The screening log details
     * @param encounter     The FHIR Encounter entity
     * @param organization  The FHIR Organization entity
     *
     * @return Converted FHIR Observation entity.
     */
    private Observation createBpLogObservation(ScreeningLogRequestDTO requestDTO,
                                               Encounter encounter, Organization organization) {
        Map<String, String> cvdRiskDetails = new HashMap<>();
        Observation observation =  null;
        if (Objects.nonNull(requestDTO.getBpLog())) {
            requestDTO.getBpLog().setType(Constants.ASSESSMENT_TYPE_SCREENING);
            if (Objects.nonNull(requestDTO.getCvdRiskScore())) {
                cvdRiskDetails.put(FhirConstants.CVD_RISK_SCORE,
                        String.valueOf(requestDTO.getCvdRiskScore()));
            }
            if (Objects.nonNull(requestDTO.getCvdRiskLevel())) {
                cvdRiskDetails.put(FhirConstants.CVD_RISK_LEVEL,
                        requestDTO.getCvdRiskLevel());
            }
            if (Objects.nonNull(requestDTO.getCvdRiskScoreDisplay())) {
                cvdRiskDetails.put(FhirConstants.CVD_RISK_SCORE_DISPLAY,
                        requestDTO.getCvdRiskScoreDisplay());
            }
            observation = bloodPressureConverter
                    .createBloodPressureObservation(requestDTO.getBpLog(), requestDTO.getScreeningDateTime(),
                            cvdRiskDetails);
            commonConverter.setObservationEncounterAndOrganization(observation, organization, encounter);
            commonConverter.setObservationText(observation, FhirConstants.BLOOD_PRESSURE);
        }
        return  observation;
    }

    /**
     * Process and create FHIR glucose log observation based on given
     * screening log details
     *
     * @param requestDTO    The screening log details
     * @param encounter     The FHIR Encounter entity
     * @param organization  The FHIR Organization entity
     *
     * @return Converted FHIR Observation entity.
     */
    private Observation createGlucoseLogObservation(ScreeningLogRequestDTO requestDTO,
                                                    Encounter encounter, Organization organization) {
        Observation observation = null;
        if (Objects.nonNull(requestDTO.getGlucoseLog())) {
            observation = bloodGlucoseConverter
                    .createBloodGlucoseObservation(requestDTO.getGlucoseLog());
            commonConverter.setObservationEncounterAndOrganization(observation, organization, encounter);
            commonConverter.setObservationText(observation, FhirConstants.BLOOD_GLUCOSE);
        }
        return  observation;
    }

    /**
     * Process and create FHIR bp log observation based on given
     * screening log details
     *
     * @param requestDTO    The screening log details
     * @param encounter     The FHIR Encounter entity
     * @param organization  The FHIR Organization entity
     * @param relatedPerson The FHIR related person entity
     *
     * @return Converted FHIR Observation entity.
     */
    private Observation createPregnancyObservation(ScreeningLogRequestDTO requestDTO,
                                                   Encounter encounter, Organization organization,
                                                   RelatedPerson relatedPerson, Patient patient, Bundle bundle) {
        Observation observation =  null;
        PregnancyDetailsDTO pregnancyDetailsDTO = requestDTO.getPregnancyAnc();
        if (Objects.nonNull(pregnancyDetailsDTO)) {
            ProvenanceDTO provenanceDTO = new ProvenanceDTO();
            provenanceDTO.setUserId(requestDTO.getUserId().toString());
            provenanceDTO.setModifiedDate(requestDTO.getScreeningDateTime());
            provenanceDTO.setOrganizationId(requestDTO.getSiteId().toString());
            pregnancyDetailsDTO.setProvenance(provenanceDTO);
            if (Objects.nonNull(pregnancyDetailsDTO.getLastMenstrualPeriod())) {
                Date estimatedDeliveryDate = DateUtil.addDate(pregnancyDetailsDTO.getLastMenstrualPeriod(), 280);
                pregnancyDetailsDTO.setEstimatedDeliveryDate(estimatedDeliveryDate);
            }
            if (Objects.nonNull(pregnancyDetailsDTO.getPregnancySymptoms())
                    && !pregnancyDetailsDTO.getPregnancySymptoms().isEmpty()) {
                if (pregnancyDetailsDTO.getPregnancySymptoms().size() == 1
                        && pregnancyDetailsDTO.getPregnancySymptoms().getFirst().getName().equals(Constants.NO_SYMPTOMS)) {
                    pregnancyDetailsDTO.setIsPregnancyRisk(Boolean.FALSE);
                } else {
                    pregnancyDetailsDTO.setIsPregnancyRisk(Boolean.TRUE);
                    createRedRiskObservation(relatedPerson, patient, bundle, provenanceDTO);
                }
            }
            if (Objects.equals(Boolean.TRUE, pregnancyDetailsDTO.getIsPregnant()) && (Objects.nonNull(requestDTO.getBioMetrics())
                    && (requestDTO.getBioMetrics().getAge() < 18 || requestDTO.getBioMetrics().getAge() > 35))) {
                pregnancyDetailsDTO.setIsPregnancyRisk(Boolean.TRUE);
            }
            String url = String.format(Constants.FETCH_LATEST_OBSERVATION_QUERY, FhirConstants.PREGNANCY.toLowerCase(),
                    Observation.ObservationStatus.PRELIMINARY.name().toLowerCase(), relatedPerson.getIdPart());
            Bundle pregnancyBundle = restApiUtil.getBatchRequestForCurrentUser(url);
            if (pregnancyBundle.getEntry().isEmpty()) {
                observation = pregnancyConverter.createPregnancyObservation(pregnancyDetailsDTO);
            } else {
                Observation pregnancyObservation = (Observation) pregnancyBundle.getEntry().getFirst().getResource();
                observation = pregnancyConverter.updatePregnancyObservation(pregnancyObservation, pregnancyDetailsDTO);
            }
            commonConverter.setObservationEncounterAndOrganization(observation, organization, encounter);
        }
        return  observation;
    }

    /**
     * <p>
     * Create patient red risk observation based on given
     * assessment details
     * </p>
     *
     * @param relatedPerson The Fhir RelatedPerson entity
     */
    private void createRedRiskObservation(RelatedPerson relatedPerson, Patient patient, Bundle bundle,
                                          ProvenanceDTO provenanceDTO) {
        Observation redRiskObservation = commonConverter.createRiskLevelObservation(Constants.HIGH,
                null, null);
        setPatientRiskDetailsInBundle(redRiskObservation, patient, relatedPerson, provenanceDTO, bundle);
        commonConverter.updateRiskLevel(Constants.HIGH , patient);
        commonConverter.updateRiskLevel(Constants.HIGH, relatedPerson);

    }


    /**
     * <p>
     * Sets patient mental health and red risk details in bundle
     * </p>
     *
     * @param redRiskObservation          The FHIR Observation entity
     * @param patient                     The FHIR Patient entity.
     * @param relatedPerson               The FHIR RelatedPerson entity.
     * @param provenanceDTO               The ProvenanceDTO entity to store performers information
     * @param bundle                      The FHIR bundle entity it contains patient vital observations
     */
    private void setPatientRiskDetailsInBundle(Observation redRiskObservation,
                                               Patient patient, RelatedPerson relatedPerson,
                                               ProvenanceDTO provenanceDTO, Bundle bundle) {
        if (Objects.nonNull(redRiskObservation)) {
            commonConverter.setObservationReference(redRiskObservation, patient, relatedPerson);
            commonConverter.setObservationDetailsInBundle(bundle, redRiskObservation,
                    FhirConstants.RED_RISK_OBSERVATION_IDENTIFIER_URL, provenanceDTO);
        }
    }

    /**
     * Process and create FHIR height observation based on given
     * screening log details
     *
     * @param requestDTO    The screening log details
     * @param encounter     The FHIR Encounter entity
     * @param organization  The FHIR Organization entity
     *
     * @return Converted FHIR Observation entity.
     */
    private Observation createHeightObservation(ScreeningLogRequestDTO requestDTO,
                                                Encounter encounter, Organization organization) {
        Observation observation = null;
        if (Objects.nonNull(requestDTO.getBioMetrics().getHeight())) {
            observation = commonConverter
                    .createBasicObservation(requestDTO.getBioMetrics(),
                            requestDTO.getScreeningDateTime(), FhirConstants.HEIGHT);
            commonConverter.setObservationEncounterAndOrganization(observation, organization, encounter);
            commonConverter.setObservationText(observation, FhirConstants.HEIGHT);
        }
        return  observation;
    }

    /**
     * Process and create FHIR weight observation based on given
     * screening log details
     *
     * @param requestDTO    The screening log details
     * @param encounter     The FHIR Encounter entity
     * @param organization  The FHIR Organization entity
     *
     * @return Converted FHIR Observation entity.
     */
    private Observation createWeightObservation(ScreeningLogRequestDTO requestDTO,
                                                Encounter encounter, Organization organization) {
        Observation observation = null;
        if (Objects.nonNull(requestDTO.getBioMetrics().getWeight())) {
            observation = commonConverter
                    .createBasicObservation(requestDTO.getBioMetrics(),
                            requestDTO.getScreeningDateTime(), FhirConstants.WEIGHT);
            commonConverter.setObservationEncounterAndOrganization(observation, organization, encounter);
            commonConverter.setObservationText(observation, FhirConstants.WEIGHT);
        }
        return  observation;
    }

    /**
     * Process and create FHIR BMI observation based on given
     * screening log details
     *
     * @param requestDTO    The screening log details
     * @param encounter     The FHIR Encounter entity
     * @param organization  The FHIR Organization entity
     *
     * @return Converted FHIR Observation entity.
     */
    private Observation createBmiObservation(ScreeningLogRequestDTO requestDTO,
                                             Encounter encounter, Organization organization) {
        Observation observation = null;
        if (Objects.nonNull(requestDTO.getBioMetrics().getBmi())) {
            observation = commonConverter
                    .createBasicObservation(requestDTO.getBioMetrics(),
                            requestDTO.getScreeningDateTime(), FhirConstants.BMI);
            commonConverter.setObservationEncounterAndOrganization(observation, organization, encounter);
            commonConverter.setObservationText(observation, FhirConstants.BMI);
        }
        return  observation;
    }

    /**
     * Process and create FHIR regular smoker observation based on given
     * screening log details
     *
     * @param requestDTO    The screening log details
     * @param encounter     The FHIR Encounter entity
     * @param organization  The FHIR Organization entity
     *
     * @return Converted FHIR Observation entity.
     */
    private Observation createRegularSmokerObservation(ScreeningLogRequestDTO requestDTO,
                                                       Encounter encounter, Organization organization) {
        Observation observation = null;
        observation = commonConverter.createRegularSmokerObservation(requestDTO.getBioMetrics().getIsRegularSmoker(), requestDTO.getScreeningDateTime());
        commonConverter.setObservationEncounterAndOrganization(observation, organization, encounter);
        commonConverter.setObservationText(observation, FhirConstants.REGULAR_SMOKER);
        return observation;
    }

    /**
     * Process and create FHIR substance abuse observation based on given
     * screening log details
     *
     * @param requestDTO    The screening log details
     * @param encounter     The FHIR Encounter entity
     * @param organization  The FHIR Organization entity
     *
     * @return Converted FHIR Observation entity.
     */
    private Observation createSubstanceAbuseObservation(ScreeningLogRequestDTO requestDTO,
                                                        Encounter encounter, Organization organization) {
        Observation observation = null;
        if (Objects.nonNull(requestDTO.getSubstanceAbuse()) && !requestDTO.getSubstanceAbuse().isEmpty()) {
            observation = commonConverter.createSubstanceAbuseObservation(requestDTO.getSubstanceAbuse(),
                    requestDTO.getCageAid(),
                    requestDTO.getScreeningDateTime());
            commonConverter.setObservationEncounterAndOrganization(observation, organization, encounter);
            commonConverter.setObservationText(observation, MetaCodeConstants.SUBSTANCE_ABUSE);
            if (Objects.nonNull(requestDTO.getCageAid())) {
                observation.setValue(new StringType(String.valueOf(requestDTO.getCageAid())));
            }
        }
        return  observation;
    }

    /**
     * Process and create FHIR suicide screener observation based on given
     * screening log details
     *
     * @param requestDTO    The screening log details
     * @param encounter     The FHIR Encounter entity
     * @param organization  The FHIR Organization entity
     *
     * @return Converted FHIR Observation entity.
     */
    private Observation createSuicideObservation(ScreeningLogRequestDTO requestDTO,
                                                 Encounter encounter,
                                                 Organization organization) {
        Observation observation = null;
        if (!StringUtils.isBlank(requestDTO.getSuicidalIdeation())
                && Objects.nonNull(requestDTO.getSuicideScreener())
                && !requestDTO.getSuicideScreener().isEmpty()) {
            observation = commonConverter.createSuicideScreenerObservation(requestDTO.getSuicideScreener(),
                    requestDTO.getScreeningDateTime());
            observation.getValueCodeableConcept().addCoding()
                    .setSystem(FhirIdentifierConstants.FHIR_YES_NO_CODE)
                    .setCode((Constants.YES.equalsIgnoreCase(requestDTO.getSuicidalIdeation()) ? Constants.YES_CODE : Constants.NO_CODE))
                    .setDisplay(Constants.YES.equalsIgnoreCase(requestDTO.getSuicidalIdeation()) ? Constants.YES : Constants.NO);
            commonConverter.setObservationEncounterAndOrganization(observation, organization, encounter);
            commonConverter.setObservationText(observation, MetaCodeConstants.SUICIDAL_SCREENER);
        }
        return  observation;
    }

    /**
     * <p>
     * Create patient mental health observation based on given
     * screening log details
     * </p>
     *
     * @param requestDTO              The screening log details
     * @param relatedPerson           The Fhir RelatedPerson entity
     * @param questionnaireResponse   The Fhir QuestionnaireResponse entity
     *
     * @return Converted FHIR Observation entity.
     */
    private Observation createMentalHealthObservation(ScreeningLogRequestDTO requestDTO,
                                                      RelatedPerson relatedPerson,
                                                      QuestionnaireResponse questionnaireResponse, Encounter encounter, Organization organization) {
        MentalHealthObservationDTO mentalHealthObservationDTO = new MentalHealthObservationDTO();
        Map<String, String> riskDetails = new HashMap<>();
        Map<String, QuestionnaireResponse> questionnaireResponses = new HashMap<>();
        Observation observation = null;

        if (Objects.nonNull(requestDTO.getPhq4())) {
            riskDetails.put(FhirConstants.PHQ4_RISK_LEVEL,
                    requestDTO.getPhq4().getRiskLevel());
            riskDetails.put(FhirConstants.PHQ4_SCORE,
                    String.valueOf(requestDTO.getPhq4().getScore()));
            if (!Objects.isNull(requestDTO.getPhq4().getMentalHealthDetails())) {
                for (MentalHealthDetailsDTO mentalHealthDetails : requestDTO.getPhq4().getMentalHealthDetails()) {
                    if (Constants.ONE == mentalHealthDetails.getDisplayOrder()
                            || Constants.TWO == mentalHealthDetails.getDisplayOrder()) {
                        requestDTO.getPhq4().setFirstScore(requestDTO.getPhq4().getFirstScore() + mentalHealthDetails.getScore());
                    } else if (Constants.THREE == mentalHealthDetails.getDisplayOrder()
                            || Constants.FOUR == mentalHealthDetails.getDisplayOrder()) {
                        requestDTO.getPhq4().setSecondScore(requestDTO.getPhq4().getSecondScore() + mentalHealthDetails.getScore());
                    }
                }
            }
            riskDetails.put(FhirConstants.PHQ4_FIRST_SCORE,
                    String.valueOf(requestDTO.getPhq4().getFirstScore()));
            riskDetails.put(FhirConstants.PHQ4_SECOND_SCORE,
                    String.valueOf(requestDTO.getPhq4().getSecondScore()));
        }
        if (Objects.nonNull(requestDTO.getPhq4()) && !riskDetails.isEmpty()) {
            questionnaireResponses.put(Constants.PHQ4, questionnaireResponse);
            mentalHealthObservationDTO.setMentalRiskDetails(riskDetails);
            mentalHealthObservationDTO.setRelatedPersonId(relatedPerson.getIdPart());
            mentalHealthObservationDTO.setQuestionnaireResponses(questionnaireResponses);
            observation = questionnaireResponseConverter.processMentalHealthDetails(mentalHealthObservationDTO, encounter, organization);
        }
        return  observation;
    }

    /**
     * Process and create FHIR questionnaire response based on given
     * screening log details
     *
     * @param requestDTO      The screening log details
     * @param organization    The FHIR Organization entity
     * @param patient         The FHIR Patient entity
     * @param relatedPerson   The FHIR Related Person entity
     * @param encounter       The FHIR Encounter entity
     *
     * @return Converted FHIR Questionnaire Response entity.
     */
    private QuestionnaireResponse createQuestionnaireResponse(ScreeningLogRequestDTO requestDTO,
                                                              Organization organization, Patient patient,
                                                              RelatedPerson relatedPerson,
                                                              Encounter encounter) {
        QuestionnaireResponse questionnaireResponse = null;
        if (Objects.nonNull(requestDTO.getPhq4())) {
            questionnaireResponse = questionnaireResponseConverter
                    .createMentalHealthQuestionnaireResponse(requestDTO.getPhq4(), requestDTO.getScreeningDateTime(), Constants.PHQ4);
            questionnaireResponseConverter.setReference(questionnaireResponse, patient, relatedPerson);
            commonConverter.setQuestionnaireResponseReference(questionnaireResponse, organization, encounter);
        }
        return  questionnaireResponse;
    }

    /**
     * Creates a new QuestionnaireResponse for an HIV screening, using information from various FHIR resources
     * such as Organization, Patient, RelatedPerson, and Encounter. This method helps build a comprehensive
     * response specific to an HIV screening scenario.
     *
     * @param requestDTO a ScreeningLogRequestDTO containing the screening details and any related metadata.
     *        This object holds data required to populate the QuestionnaireResponse for the HIV screening.
     * @param organization the Organization responsible for conducting the screening.
     *        This represents the facility or healthcare organization linked to the HIV questionnaire.
     * @param patient the Patient object representing the individual being screened for HIV.
     *        This is the primary subject of the questionnaire response.
     * @param relatedPerson a RelatedPerson who may be involved in the patient's care (e.g., caregiver, family member).
     *        This provides context or additional relationship data for the HIV questionnaire response.
     * @param encounter an Encounter object indicating the specific visit or event during which the HIV screening took place.
     *        This helps associate the questionnaire with a particular clinical encounter.
     * @return a populated QuestionnaireResponse tailored to the HIV screening context, which can then be added to a FHIR Bundle or used in further processing.
     */
    private QuestionnaireResponse createHIVQuestionnaireResponse(ScreeningLogRequestDTO requestDTO,
                                                              Organization organization, Patient patient,
                                                              RelatedPerson relatedPerson,
                                                              Encounter encounter) {
        QuestionnaireResponse questionnaireResponse = new QuestionnaireResponse();
        boolean isQuestionnaireResponse = false;
        if (Objects.nonNull(requestDTO.getGeneralHealth())) {
            isQuestionnaireResponse = true;
            questionnaireResponse = questionnaireResponseConverter
                    .createHIVQuestionnaireResponse(requestDTO.getGeneralHealth(), questionnaireResponse);
        }
        if (Objects.nonNull(requestDTO.getTbSymptoms())) {
            isQuestionnaireResponse = true;
            questionnaireResponse = questionnaireResponseConverter
                    .createHIVQuestionnaireResponse(requestDTO.getTbSymptoms(), questionnaireResponse);
        }
        if (Objects.nonNull(requestDTO.getStdScreening())) {
            isQuestionnaireResponse = true;
            questionnaireResponse = questionnaireResponseConverter
                    .createHIVQuestionnaireResponse(requestDTO.getStdScreening(), questionnaireResponse);
        }
        if (Objects.nonNull(requestDTO.getHivRiskBehaviours())) {
            isQuestionnaireResponse = true;
            questionnaireResponse = questionnaireResponseConverter
                    .createHIVQuestionnaireResponse(requestDTO.getHivRiskBehaviours(), questionnaireResponse);
        }
        if (Objects.nonNull(requestDTO.getHivHistory())) {
            isQuestionnaireResponse = true;
            questionnaireResponse = questionnaireResponseConverter
                    .createHIVQuestionnaireResponse(requestDTO.getHivHistory(), questionnaireResponse);
        }
        if (Objects.nonNull(requestDTO.getRisksOfHIVInfection())) {
            isQuestionnaireResponse = true;
            questionnaireResponse = questionnaireResponseConverter
                    .createHIVQuestionnaireResponse(requestDTO.getRisksOfHIVInfection(), questionnaireResponse);
        }
        if (isQuestionnaireResponse) {
            questionnaireResponse = questionnaireResponseConverter.createBasicQuestionnaireResponse(questionnaireResponse, requestDTO.getScreeningDateTime(), Constants.HIV);
            questionnaireResponseConverter.setReference(questionnaireResponse, patient, relatedPerson);
            commonConverter.setQuestionnaireResponseReference(questionnaireResponse, organization, encounter);
        }
        return isQuestionnaireResponse ? questionnaireResponse : null;
    }

    /**
     * Set observation details in FHIR bundle resource
     *
     * @param bundle          The FHIR bundle resource
     * @param patient         The FHIR Patient entity
     * @param relatedPerson   The FHIR Related Person entity
     * @param observation     The FHIR Observation entity
     * @param identifierUrl   The Observation identifier url
     * @param provenanceDTO  The ProvenanceDTO entity to store performers information
     *
     */
    private void setObservationDetails(Bundle bundle, Patient patient,
                                       RelatedPerson relatedPerson,
                                       Observation observation,
                                       String identifierUrl, ProvenanceDTO provenanceDTO) {
        if (Objects.nonNull(observation)) {
            commonConverter.setObservationReference(observation, patient, relatedPerson);
            commonConverter.setObservationDetailsInBundle(bundle, observation, identifierUrl, provenanceDTO);
        }
    }

    /**
     * Set Service request details in FHIR bundle resource
     *
     * @param bundle          The FHIR bundle resource
     * @param serviceRequest  The FHIR Service Request entity
     * @param identifierUrl   The Service request identifier url
     * @param provenanceDTO   The ProvenanceDTO entity to store performers information
     *
     */
    private void setServiceRequestDetails(Bundle bundle,
                                       ServiceRequest serviceRequest,
                                       String identifierUrl, ProvenanceDTO provenanceDTO) {
        if (Objects.nonNull(serviceRequest)) {
            commonConverter.setServiceRequestInBundle(bundle, serviceRequest, identifierUrl,
                    provenanceDTO);
        }
    }

    /**
     * Set old service request details in FHIR bundle resource
     *
     * @param bundle          The FHIR bundle resource
     * @param serviceRequests  List of FHIR Service Request entity
     *
     */
    private void setOldServiceRequestDetails(Bundle bundle, List<ServiceRequest> serviceRequests) {
        if (!serviceRequests.isEmpty()) {
            for (ServiceRequest serviceRequest : serviceRequests) {
                commonConverter.setServiceRequestInBundle(bundle, serviceRequest, serviceRequest.getIdPart(), null);
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    public ScreeningLog getScreeningLog(ScreeningLogRequestDTO requestDTO) {
        ScreeningLog screeningLog = new ScreeningLog();
        AtomicReference<Observation> riskObservation = new AtomicReference<>();
        String url = String.format(Constants.GET_MEMBER_ID, requestDTO.getFhirId());
        Bundle relatedPersonBundle = restApiUtil.getBatchRequestForCurrentUser(url);
        RelatedPerson relatedPerson = (RelatedPerson) relatedPersonBundle.getEntry().getFirst().getResource();
        String observationUrl = String.format(Constants.SCREENING_SEARCH_PARAM,
                StringUtil.concatString(MetaCodeConstants.RISK_LEVEL, Constants.COMMA, MetaCodeConstants.PREGNANCY_KEY),
                StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH,
                        relatedPerson.getIdPart()));
        Bundle observationBundle = restApiUtil.getBatchRequestForCurrentUser(observationUrl);
        observationBundle.getEntry().forEach(entry -> {
            Observation observation = (Observation) entry.getResource();
            if (observation.getCode().getText().equals(MetaCodeConstants.PREGNANCY_KEY) &&
                    Observation.ObservationStatus.PRELIMINARY.equals(observation.getStatus())) {
                screeningLog.setIsPregnant(true);
            }
            if (observation.getCode().getText().equals(MetaCodeConstants.RISK_LEVEL)) {
                riskObservation.set(observation);
            }
        });
        if (!Objects.isNull(riskObservation.get())) {
            screeningLog.setRiskLevel(riskObservation.get().getValueStringType().getValue());
            riskObservation.get().getComponent().forEach(component -> {
                if (component.getCode().getText().equals(FhirConstants.RISK_LEVEL)) {
                    screeningLog.setRiskLevel(component.getValue().toString());
                }
                if (component.getCode().getText().equals(FhirConstants.RISK_MESSAGE)) {
                    screeningLog.setRiskMessage(component.getValue().toString());
                }
            });
        }

        relatedPerson.getIdentifier().stream()
                .filter(identifier -> FhirConstants.STATUS.equals(identifier.getSystem()))
                .findFirst()
                .ifPresent(identifier -> screeningLog.setPatientStatus(identifier.getValue()));
        return  screeningLog;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DashboardDetails getPatientCountOfUsers(DashboardDetailsRequestDTO requestDTO) {
        if (isNull(requestDTO.getUserId())) {
            throw new BadRequestException(1016);
        }
        Map<String, String> dateRange = getDateFilter(requestDTO);
        String userRef = Constants.USER_PRACTIONER.concat(requestDTO.getUserId());
        List<Long> diagnosisScope = diagnosisVillageScope(requestDTO.getVillageIds());
        if (Objects.nonNull(requestDTO.getVillageIds()) && diagnosisScope.isEmpty()) {
            Logger.logWarn("Hypertension, diabetes, and both dashboard counts are zero because the chiefdom "
                    + "village scope is empty");
        }
        return fetchDashboardCountsInParallel(userRef, dateRange, diagnosisScope);
    }

    /**
     * Fans the enrollment, medical-review and diagnosis counts onto separate threads so their FHIR
     * round-trips overlap. A failure in any query fails the request.
     *
     * @param userRef        practitioner reference of the user
     * @param dateRange      start and end date for the encounter counts and the registration window
     * @param diagnosisScope chiefdom village ids for the diagnosis counts; empty keeps them at zero
     * @return combined dashboard counts
     */
    private DashboardDetails fetchDashboardCountsInParallel(String userRef, Map<String, String> dateRange,
            List<Long> diagnosisScope) {
        CompletableFuture<Long> registeredF = UserContextAsync.supplyAsync(
                () -> getEncounterTypeCount(userRef, dateRange, PatientStatusConstants.ENROLLMENT));
        CompletableFuture<Long> medicalReviewF = UserContextAsync.supplyAsync(
                () -> getNcdMedicalReviewCount(userRef, dateRange));
        DiagnosisCountFutures diagnosis = startDiagnosisCounts(diagnosisScope, dateRange);
        DashboardDetails dashboardDetails = new DashboardDetails();
        try {
            CompletableFuture.allOf(registeredF, medicalReviewF, diagnosis.hypertensionInclusive(),
                    diagnosis.diabetesInclusive(), diagnosis.bothInclusive()).join();
            dashboardDetails.setRegistered(registeredF.get());
            dashboardDetails.setMedicalReview(medicalReviewF.get());
            DiagnosisDashboardCount diagnosisCount = toDiagnosisCount(diagnosis);
            dashboardDetails.setHypertensionOnly(diagnosisCount.getHypertensionOnly());
            dashboardDetails.setDiabetesOnly(diagnosisCount.getDiabetesOnly());
            dashboardDetails.setHypertensionAndDiabetes(diagnosisCount.getHypertensionAndDiabetes());
        } catch (CompletionException | InterruptedException | ExecutionException e) {
            throw resolveParallelFetchFailure(e, "fetch dashboard counts in parallel");
        }
        return dashboardDetails;
    }

    /**
     * The three inclusive Patient counts behind the diagnosis KPIs: Hypertension chip, Diabetes chip,
     * and Both chip, each a unique-patient count.
     */
    private record DiagnosisCountFutures(CompletableFuture<Long> hypertensionInclusive,
            CompletableFuture<Long> diabetesInclusive, CompletableFuture<Long> bothInclusive) {
    }

    /**
     * Starts the three diagnosis Patient counts. An empty scope returns completed zero futures and
     * sends no FHIR request, so the identifier filter can never be dropped.
     *
     * @param villageIds chiefdom village ids; empty means zero
     * @param dateRange  registration window, or null for no date filter
     */
    private DiagnosisCountFutures startDiagnosisCounts(List<Long> villageIds, Map<String, String> dateRange) {
        if (villageIds.isEmpty()) {
            CompletableFuture<Long> zero = CompletableFuture.completedFuture(0L);
            return new DiagnosisCountFutures(zero, zero, zero);
        }
        return new DiagnosisCountFutures(
                UserContextAsync.supplyAsync(
                        () -> countPatientsForDiagnosis(villageIds, dateRange, Constants.HYPERTENSION_LOWERCASE)),
                UserContextAsync.supplyAsync(
                        () -> countPatientsForDiagnosis(villageIds, dateRange, Constants.DIABETES_LOWERCASE)),
                UserContextAsync.supplyAsync(
                        () -> countPatientsForDiagnosis(villageIds, dateRange, Constants.BOTH_LOWERCASE)));
    }

    /**
     * Turns the inclusive chip counts into the exclusive split: Hypertension Only = H - B,
     * Diabetes Only = D - B, Both = B, never below zero.
     */
    private DiagnosisDashboardCount toDiagnosisCount(DiagnosisCountFutures diagnosis)
            throws InterruptedException, ExecutionException {
        long bothInclusive = diagnosis.bothInclusive().get();
        DiagnosisDashboardCount counts = new DiagnosisDashboardCount();
        counts.setHypertensionOnly(Math.max(0L, diagnosis.hypertensionInclusive().get() - bothInclusive));
        counts.setDiabetesOnly(Math.max(0L, diagnosis.diabetesInclusive().get() - bothInclusive));
        counts.setHypertensionAndDiabetes(bothInclusive);
        return counts;
    }

    /**
     * Drops null ids. An empty result means the diagnosis searches must not run.
     */
    private List<Long> diagnosisVillageScope(List<Long> villageIds) {
        if (Objects.isNull(villageIds) || villageIds.isEmpty()) {
            return List.of();
        }
        return villageIds.stream().filter(Objects::nonNull).toList();
    }

    /**
     * Unique-patient count for one community diagnosis chip. An empty village scope returns zero
     * and does not call FHIR. When a date range is supplied the count is limited to patients whose
     * registration completed in that range (Patient {@code enrollment-at}); the diagnosis date is
     * never used. A search failure is logged and rethrown so the dashboard does not return a
     * partial exclusive split.
     */
    private long countPatientsForDiagnosis(List<Long> villageIds, Map<String, String> dateRange,
            String healthCondition) {
        if (villageIds.isEmpty()) {
            return 0L;
        }
        String startDate = Objects.isNull(dateRange) ? null : dateRange.get(Constants.START_DATE);
        String endDate = Objects.isNull(dateRange) ? null : dateRange.get(Constants.END_DATE);
        String url = ActiveDiagnosisPatientSearch.diagnosisPatientCountUrl(villageIds, healthCondition,
                startDate, endDate);
        Logger.logInfo("The url to fetch " + healthCondition + " patient count is: " + url);
        try {
            return restApiUtil.getBatchRequestForCurrentUser(url).getTotal();
        } catch (RuntimeException exception) {
            Logger.logError("Failed to fetch " + healthCondition + " patient count", exception);
            throw exception;
        }
    }

    /**
     * <p>
     *  Method to get the RMNCH services count for a user within a date range, computed live from
     *  the FHIR store by fanning out one Encounter count query per RMNCH assessment type
     *  ({@link Constants#RMNCH_ASSESSMENTS}) so the FHIR round-trips overlap. Used to validate the
     *  RMNCH services count shown on the SK App Dashboard without depending on the Report DB ETL
     *  pipeline.
     * </p>
     */
    @Override
    public RmnchServiceCountDTO getRmnchServiceCount(DashboardDetailsRequestDTO requestDTO) {
        if (isNull(requestDTO.getUserId())) {
            throw new BadRequestException(1016);
        }
        Map<String, String> dateRange = getDateFilter(requestDTO);
        String userRef = Constants.USER_PRACTIONER.concat(requestDTO.getUserId());
        return fetchRmnchServiceCount(requestDTO.getUserId(), userRef, dateRange);
    }

    /**
     * <p>
     *  Fans one Encounter count query per RMNCH assessment type out onto separate threads so
     *  their FHIR round-trips overlap, then joins on all before summing them into a total.
     * </p>
     * @param userId - Id of the user, echoed back in the response.
     * @param userRef - Practitioner reference of the user.
     * @param dateRange - Map contains start and end date.
     * @return - Returns the RMNCH services count, overall and by assessment type.
     */
    private RmnchServiceCountDTO fetchRmnchServiceCount(String userId, String userRef, Map<String, String> dateRange) {
        Map<String, CompletableFuture<Long>> countFuturesByType = new LinkedHashMap<>();
        for (String assessmentType : Constants.RMNCH_ASSESSMENTS) {
            countFuturesByType.put(assessmentType, UserContextAsync.supplyAsync(
                    () -> getEncounterTypeCount(userRef, dateRange, assessmentType)));
        }
        RmnchServiceCountDTO response = new RmnchServiceCountDTO();
        response.setUserId(userId);
        response.setStartDate(dateRange.get(Constants.START_DATE));
        response.setEndDate(dateRange.get(Constants.END_DATE));
        try {
            CompletableFuture.allOf(countFuturesByType.values().toArray(new CompletableFuture[0])).join();
            Map<String, Long> countByType = new LinkedHashMap<>();
            long total = 0;
            for (Map.Entry<String, CompletableFuture<Long>> entry : countFuturesByType.entrySet()) {
                long count = entry.getValue().get();
                countByType.put(entry.getKey(), count);
                total += count;
            }
            response.setCountByAssessmentType(countByType);
            response.setRmnchServiceCount(total);
        } catch (CompletionException | InterruptedException | ExecutionException e) {
            throw resolveParallelFetchFailure(e, "fetch RMNCH services count in parallel");
        }
        return response;
    }

    /**
     * <p>
     *  Unwraps a failure surfaced from {@link CompletableFuture#allOf} / {@code get()} back into
     *  the underlying cause so callers see the original {@link RuntimeException} or {@link Error}
     *  instead of a wrapping {@link CompletionException} or {@link ExecutionException}.
     * </p>
     * @param e - Exception surfaced from the parallel fetch.
     * @param context - Short description of the operation, used in the fallback message.
     * @return - Never returns; always throws.
     */
    private RuntimeException resolveParallelFetchFailure(Exception e, String context) {
        if (e instanceof InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new CompletionException("Interrupted while " + context, ie);
        }
        Throwable cause = e.getCause() != null ? e.getCause() : e;
        if (cause instanceof Error err) {
            throw err;
        }
        if (cause instanceof RuntimeException re) {
            throw re;
        }
        throw new CompletionException("Failed to " + context, cause);
    }

    /**
     * <p>
     *  Method to fetch the count of Encounters of a given type created by a user within a date range,
     *  without fetching the Encounter resources themselves.
     * </p>
     * @param userRef - Practitioner reference of the user.
     * @param dateRange - Map contains start and end date.
     * @param encounterType - Encounter type identifier value to count.
     * @return - Returns the matching Encounter count.
     */
    private long getEncounterTypeCount(String userRef, Map<String, String> dateRange, String encounterType) {
        String url = String.format(Constants.ENCOUNTER_TYPE_COUNT,
                FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL, encounterType,
                userRef,
                dateRange.get(Constants.START_DATE), dateRange.get(Constants.END_DATE));
        Logger.logInfo("The url to fetch " + encounterType + " count is: " + url);
        return restApiUtil.getBatchRequestForCurrentUser(url).getTotal();
    }

    /**
     * <p>
     *  Method to fetch the count of ncdmedicalreview Encounters created by a user within a date range,
     *  excluding each patient's first-ever NCD medical review (ncd-is-initial-review=false), so the
     *  dashboard's medicalReview count reflects follow-up reviews only.
     * </p>
     * @param userRef - Practitioner reference of the user.
     * @param dateRange - Map contains start and end date.
     * @return - Returns the matching Encounter count.
     */
    private long getNcdMedicalReviewCount(String userRef, Map<String, String> dateRange) {
        String url = String.format(Constants.NCD_MEDICAL_REVIEW_COUNT,
                FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL, Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE,
                FhirIdentifierConstants.NCD_IS_INITIAL_REVIEW_SYSTEM_URL,
                userRef,
                dateRange.get(Constants.START_DATE), dateRange.get(Constants.END_DATE));
        Logger.logInfo("The url to fetch ncdmedicalreview count is: " + url);
        return restApiUtil.getBatchRequestForCurrentUser(url).getTotal();
    }

    /**
     * <p>
     *  Method to calculate date filter for followup based on date range.
     * </p>
     * @param requestDTO - Contains data about a patient request.
     * @return - Returns map contains start and end date.
     */
    private Map<String, String> getDateFilter(DashboardDetailsRequestDTO requestDTO) {
        Map<String, String> dateFilter = new HashMap<>();
        String userTimezone =
                Objects.isNull(UserContextHolder.getUserDto().getTimezone()) ? Constants.BD_TIMEZONE_OFFSET
                        : UserContextHolder.getUserDto().getTimezone().getOffset();
        if (!Objects.isNull(requestDTO.getSortField())) {
            if (Constants.TODAY.equals(requestDTO.getSortField())) {
                dateFilter.put(Constants.START_DATE, DateUtil.getUserTimezoneTime(userTimezone, Constants.ZERO, Boolean.FALSE));
                dateFilter.put(Constants.END_DATE, DateUtil.getUserTimezoneTime(userTimezone, Constants.ZERO, Boolean.TRUE));
            } else if (Constants.YESTERDAY.equals(requestDTO.getSortField())) {
                dateFilter.put(Constants.START_DATE, DateUtil.getUserTimezoneTime(userTimezone, Constants.ONE, Boolean.FALSE));
                dateFilter.put(Constants.END_DATE, DateUtil.getUserTimezoneTime(userTimezone, Constants.ONE,  Boolean.TRUE));
            } else if (Constants.THIS_WEEK.equals(requestDTO.getSortField())) {
                String startDate = DateUtil.getStartDayOfWeekByUserTimeZone(userTimezone);
                String endDate = DateUtil.ConvertDateToString(
                        DateUtil.addDateWithTimezone(DateUtil.formatDate(startDate), Constants.INT_SEVEN, userTimezone));
                dateFilter.put(Constants.START_DATE, startDate);
                dateFilter.put(Constants.END_DATE, endDate);
            } else if (Constants.THIS_MONTH.equals(requestDTO.getSortField())) {
                dateFilter.put(Constants.START_DATE, DateUtil.getStartDayOfMonthByUserTimeZone(userTimezone));
                dateFilter.put(Constants.END_DATE, DateUtil.getUserTimezoneTime(userTimezone, Constants.ZERO,  Boolean.TRUE));
            }
        } else if (!Objects.isNull(requestDTO.getCustomDate())
                && !Objects.isNull(requestDTO.getCustomDate().get(Constants.START_DATE))
                && !Objects.isNull(requestDTO.getCustomDate().get(Constants.END_DATE))) {
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(requestDTO.getCustomDate().get(Constants.START_DATE));
            dateFilter.put(Constants.START_DATE, DateUtil.getISOString(calendar));
            calendar.setTime(requestDTO.getCustomDate().get(Constants.END_DATE));
            dateFilter.put(Constants.END_DATE, DateUtil.getISOString(calendar));
        } else {
            throw new BadRequestException(1015);
        }
        return dateFilter;
    }

    /**
     * <p>
     * Timezone offset used to turn visit instants into calendar days, matching the mobile SQL's
     * {@code datetime(visitDate, 'localtime')}. Falls back to Bangladesh when the caller has none.
     * </p>
     */
    private static String resolveCallerTimezoneOffset() {
        UserContextDTO caller = UserContextHolder.getUserDto();
        if (Objects.isNull(caller) || Objects.isNull(caller.getTimezone())
                || StringUtils.isBlank(caller.getTimezone().getOffset())) {
            return Constants.BD_TIMEZONE_OFFSET;
        }
        return caller.getTimezone().getOffset();
    }

    /**
     * <p>
     * Method to get every metric shown on the SK App Dashboard for a user within a date range,
     * optionally scoped to a single SS (Shasthya Shebika), computed live from the FHIR store.
     * Mirrors the mobile app's local {@code getDashboardCounts}/{@code getMaternalDashboardCounts}
     * Room queries so results are expected to match the on-device dashboard for the same
     * user/date-range/SS selection.
     * </p>
     * <p>
     * Intentional exception (UHIS-3636): {@code pncWithin72Hours}/{@code pncAfter72Hours} compare
     * delivery and visit as calendar days (delivery day + 3), matching the SK report and the
     * mHealth app. The Room query (since UHIS-3675) treats a visit timed before the delivery on the
     * same UTC date as 0 hours, but otherwise still compares exact hours (0 to 72h) on UTC times.
     * Until the mobile app ships the same calendar-day rule (UHIS-3701), these two counts can
     * differ from the on-device dashboard (see {@link #applyPncHourCounts}).
     * </p>
     * <p>
     * Per-user scoping mirrors the mobile SQL exactly rather than being SK-wide: {@code
     * (practitionerId IS NULL OR practitionerId IS :userId)} is applied to {@code recordsInRange}
     * below (see {@link #fetchSkAssessmentRecords}), and the {@code linkedToCareCount} subquery's
     * stricter {@code n.practitionerId IS :userId} check (no "OR NULL") is applied separately when
     * evaluating {@code enrollments} against each member's NCD history (see {@link
     * #computeEncounterBasedCounts}). This is intentional, not an SK-wide total: on the mobile side
     * every row a device holds was synced for the signed-in user, so this reproduces that per-user
     * view server-side for the same {@code userId}.
     * </p>
     */
    @Override
    public SkDashboardServiceCountDTO getSkDashboardServiceCount(DashboardDetailsRequestDTO requestDTO) {
        if (isNull(requestDTO.getUserId())) {
            throw new BadRequestException(1016);
        }
        Map<String, String> dateRange = getDateFilter(requestDTO);
        String userId = requestDTO.getUserId();
        Long ssId = requestDTO.getSsId();
        // The app keeps a row when date(datetime(visitDate, 'localtime')) falls on an inclusive
        // calendar day of the requested range. A custom range names those days by the UTC date
        // prefix of each bound (the mobile dashboard's take(10)); a preset range's bounds are
        // already the caller's local-day instants. FHIR date=ge/le is an instant comparison, so
        // the search is widened by one day and then reduced to those local days.
        String callerOffset = resolveCallerTimezoneOffset();
        LocalDateWindow requestedDays = Objects.isNull(requestDTO.getSortField())
                ? LocalDateWindow.fromSelectedCalendarDates(dateRange, callerOffset)
                : LocalDateWindow.fromUtcRange(dateRange, callerOffset);

        SkDashboardServiceCountDTO response = new SkDashboardServiceCountDTO();
        response.setUserId(userId);
        response.setSsId(ssId);
        response.setStartDate(dateRange.get(Constants.START_DATE));
        response.setEndDate(dateRange.get(Constants.END_DATE));

        List<Long> subVillageIds = resolveSkDashboardSubVillageIds(userId, ssId);
        // Raw, unfiltered-by-practitioner fetch: the mobile SQL's linkedToCareCount subquery scopes
        // its own `e` (enrollment) rows only by date range + sub-village, never by practitioner, so
        // `enrollments` below must NOT go through the practitioner filter that `recordsInRange` does.
        List<SkAssessmentRecord> allRecordsInRange = fetchSkAssessmentRecords(subVillageIds,
                requestedDays.widenedSearchRange()).stream()
                .filter(assessmentRecord -> requestedDays.contains(assessmentRecord.visitDate()))
                .toList();
        List<SkAssessmentRecord> recordsInRange = allRecordsInRange.stream()
                .filter(assessmentRecord -> Objects.isNull(assessmentRecord.practitionerId())
                        || userId.equals(assessmentRecord.practitionerId()))
                .toList();
        List<SkAssessmentRecord> enrollments = allRecordsInRange.stream()
                .filter(assessmentRecord -> Constants.ENROLLMENT.equals(assessmentRecord.serviceType()))
                .toList();
        Map<String, List<SkAssessmentRecord>> ncdHistoryByMember = fetchNcdHistoryByMember(subVillageIds);

        computeEncounterBasedCounts(recordsInRange, enrollments, ncdHistoryByMember, userId, response);
        response.setHouseHoldsRegistered(fetchSkHouseholdRegisteredCount(subVillageIds, requestedDays));
        computePregnancyBasedCounts(recordsInRange, response, requestedDays.zoneOffset());
        return response;
    }

    /**
     * <p>
     * Returns exactly the cards rendered for a PO dashboard, computed the same way the mobile app's
     * local {@code MemberAssessmentHistoryDao.getDashboardCounts} does: the same {@code
     * (practitionerId IS NULL OR practitionerId IS :userId)} row-level filter and NCD/linked-to-care
     * rules in {@link #computeEncounterBasedCounts}. An SK/SS selection narrows the scope to that SK's
     * (or SS's) sub-villages; with no selection it is the PO's own Encounters plus their team's
     * enrollments. See {@link #computePractitionerDashboardCounts} for the exact fetch strategy.
     * </p>
     * <p>
     * The scope is derived from what a PO/FO device actually holds (see {@link
     * #computePractitionerDashboardCounts}), not from the PO's team villages. It has been derived from
     * the mobile source but <b>not yet reconciled numerically</b> against a PO device, nor against the
     * Report DB / ETL numbers mentioned in {@link #getSkDashboardServiceCount}'s javadoc, for any of the
     * no-SK / SK / SK+SS filter combinations.
     * </p>
     */
    @Override
    public PractitionerDashboardCountDTO getPoDashboardCount(DashboardDetailsRequestDTO requestDTO) {
        if (isNull(requestDTO.getPoId())) {
            throw new BadRequestException(1016);
        }
        if (Objects.nonNull(requestDTO.getSsId()) && isNull(requestDTO.getSkId())) {
            throw new BadRequestException(1018);
        }

        return toPractitionerDashboardCount(computePractitionerDashboardCounts(requestDTO.getPoId(), requestDTO));
    }

    /**
     * <p>
     * Returns exactly the cards rendered for an FO dashboard. Works the same as {@link
     * #getPoDashboardCount}: both delegate to {@link #computePractitionerDashboardCounts}, keyed by
     * {@code foId} instead of {@code poId}.
     * </p>
     */
    @Override
    public PractitionerDashboardCountDTO getFoDashboardCount(DashboardDetailsRequestDTO requestDTO) {
        if (isNull(requestDTO.getFoId())) {
            throw new BadRequestException(1016);
        }
        if (Objects.nonNull(requestDTO.getSsId()) && isNull(requestDTO.getSkId())) {
            throw new BadRequestException(1018);
        }

        return toPractitionerDashboardCount(computePractitionerDashboardCounts(requestDTO.getFoId(), requestDTO));
    }

    /**
     * <p>
     * Shared PO/FO dashboard routine: the practitioner ({@code practitionerId}, a PO or FO FHIR
     * Practitioner id) is always the row-level scope ({@code practitionerId IS NULL OR = practitionerId}).
     * Keep PO and FO on this one routine so their semantics cannot drift apart.
     * </p>
     * <p>
     * <b>What a PO/FO device holds.</b> Mobile ({@code OfflineSyncRepository.fetchSyncedData}, taken when
     * {@code CommonUtils.isFoPoOrChcp()}) fills its {@code memberassessmenthistory} table with (1) every
     * Encounter whose participant is {@code Practitioner/<own FHIR id>}, wherever it was performed, plus
     * (2) <i>all</i> Encounters, of any practitioner and any date, of the members it synced (the
     * households/members in the user's own sub-villages, resolved by {@code StaticDataServiceImpl}) and of
     * the members found in (1). It does <b>not</b> pull every Encounter tagged with a team village. The
     * dashboard SQL ({@code MemberAssessmentHistoryDao.getDashboardCounts}) then keeps rows with {@code
     * practitionerId IS NULL OR = :userId}, and an SK/SS selection narrows by the <i>member's</i>
     * sub-village (the SK's SS-linked sub-villages), not by any Encounter tag; with no selection there is
     * no geographic filter at all. The team villages therefore only decide which members' history is on
     * the device, and the practitioner filter then leaves the PO's own Encounters plus any Encounter with
     * no Practitioner participant.
     * </p>
     * <p>
     * This routine reproduces that without pulling the all-time history of every team member. Every fetch
     * is date-bounded and skips assessment-history enrichment (see {@link
     * PatientService#buildLightweightAssessmentHistory}); only members that need their full NCD history for
     * the first-contact / linked-to-care checks have it fetched:
     * </p>
     * <ul>
     *   <li><b>SK (optionally SS) selected:</b> in-range Encounters of that SK's/SS's sub-villages.</li>
     *   <li><b>No selection:</b> the practitioner's own in-range Encounters, filtered server-side with
     *       {@code participant=Practitioner/<id>} (wherever they were performed), plus the in-range
     *       {@code enrollment} Encounters of the practitioner's whole team (see {@link
     *       #resolvePoWideSubVillageIds}) for {@code linkedToCare}, which is not practitioner-scoped.</li>
     * </ul>
     * <p>
     * <b>Known differences from a device.</b> (a) Encounters with no Practitioner participant on a synced
     * member are on the device and counted there, but are not counted on the no-selection path here (new
     * Encounters always get a Practitioner participant — {@code FhirAssessmentMapper} — so this is
     * legacy/anomalous data only; they are counted on the SK/SS path, which filters client-side). (b) The
     * SK/SS path scopes by the Encounter's {@code village-id} tag where the device scopes by the member's
     * current sub-village; they differ only for members whose sub-village changed after an Encounter.
     * </p>
     */
    private SkDashboardServiceCountDTO computePractitionerDashboardCounts(String practitionerId,
                                                                          DashboardDetailsRequestDTO requestDTO) {
        authorizePractitionerDashboardAccess(practitionerId, requestDTO.getSkId());
        Map<String, String> dateRange = getDateFilter(requestDTO);
        List<SkAssessmentRecord> allRecordsInRange;
        List<SkAssessmentRecord> enrollments;
        if (Objects.nonNull(requestDTO.getSkId())) {
            List<Long> subVillageIds = resolvePoDashboardSubVillageIds(requestDTO.getSkId(), requestDTO.getSsId());
            allRecordsInRange = awaitDashboardRecords(fetchDashboardRecordsAsync(
                    villageBatchUrls(subVillageIds, villageIdentifiers -> String.format(
                            Constants.ENCOUNTER_BY_VILLAGE_AND_DATE_QUERY, villageIdentifiers,
                            dateRange.get(Constants.START_DATE), dateRange.get(Constants.END_DATE),
                            Constants.SK_DASHBOARD_COUNT_PAGE_SIZE))));
            enrollments = allRecordsInRange.stream()
                    .filter(assessmentRecord -> Constants.ENROLLMENT.equals(assessmentRecord.serviceType()))
                    .toList();
        } else {
            // The practitioner's own Encounters are independent of the team scope, so they are fetched
            // while the team's sub-villages are still being resolved. Batches are launched from this
            // thread (never from inside another async task) so joining on them cannot starve the pool.
            CompletableFuture<List<SkAssessmentRecord>> personalF = fetchDashboardRecordsAsync(List.of(
                    String.format(Constants.ENCOUNTER_BY_PRACTITIONER_AND_DATE_QUERY,
                            practitionerId, dateRange.get(Constants.START_DATE), dateRange.get(Constants.END_DATE),
                            Constants.SK_DASHBOARD_COUNT_PAGE_SIZE)));
            List<Long> teamSubVillageIds = resolvePoWideSubVillageIds(practitionerId);
            CompletableFuture<List<SkAssessmentRecord>> enrollmentsF = fetchDashboardRecordsAsync(
                    villageBatchUrls(teamSubVillageIds, villageIdentifiers -> String.format(
                            Constants.ENCOUNTER_BY_VILLAGE_TYPE_AND_DATE_QUERY, villageIdentifiers,
                            FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL + Constants.VERTICAL_BAR
                                    + Constants.ENROLLMENT,
                            dateRange.get(Constants.START_DATE), dateRange.get(Constants.END_DATE),
                            Constants.SK_DASHBOARD_COUNT_PAGE_SIZE)));
            allRecordsInRange = awaitDashboardRecords(personalF);
            enrollments = awaitDashboardRecords(enrollmentsF);
        }
        List<SkAssessmentRecord> recordsInRange = allRecordsInRange.stream()
                .filter(assessmentRecord -> Objects.isNull(assessmentRecord.practitionerId()) || practitionerId.equals(assessmentRecord.practitionerId()))
                .toList();
        Map<String, List<SkAssessmentRecord>> ncdHistoryByMember =
                fetchNcdHistoryForDashboardMembers(recordsInRange, enrollments);
        SkDashboardServiceCountDTO source = new SkDashboardServiceCountDTO();
        computeEncounterBasedCounts(recordsInRange, enrollments, ncdHistoryByMember, practitionerId, source, true);
        return source;
    }

    /**
     * <p>
     * Splits {@code subVillageIds} into batches of {@link Constants#DASHBOARD_VILLAGE_BATCH_SIZE} and
     * builds one Encounter search URL per batch via {@code urlForVillageIdentifiers}. A PO's team can
     * span hundreds of sub-villages, and each {@code village-id} identifier is 45+ characters, so a
     * single GET carrying all of them risks a 414 / HAPI URL limit.
     * </p>
     */
    private static List<String> villageBatchUrls(List<Long> subVillageIds,
                                                 UnaryOperator<String> urlForVillageIdentifiers) {
        List<String> urls = new ArrayList<>();
        for (int i = 0; i < subVillageIds.size(); i += Constants.DASHBOARD_VILLAGE_BATCH_SIZE) {
            urls.add(urlForVillageIdentifiers.apply(buildVillageIdentifiers(subVillageIds.subList(i,
                    Math.min(i + Constants.DASHBOARD_VILLAGE_BATCH_SIZE, subVillageIds.size())))));
        }
        return urls;
    }

    /**
     * <p>
     * Runs one {@link #fetchDashboardRecords} per URL concurrently and completes with the combined
     * records, de-duplicated by encounter id (first occurrence wins). Never blocks: the merge runs when
     * the last fetch finishes, so it is safe to call from any thread.
     * </p>
     */
    private CompletableFuture<List<SkAssessmentRecord>> fetchDashboardRecordsAsync(List<String> urls) {
        List<CompletableFuture<List<SkAssessmentRecord>>> fetches = urls.stream()
                .map(url -> UserContextAsync.supplyAsync(() -> fetchDashboardRecords(url)))
                .toList();
        return CompletableFuture.allOf(fetches.toArray(new CompletableFuture[0])).thenApply(ignored -> {
            Map<String, SkAssessmentRecord> byEncounterId = new LinkedHashMap<>();
            fetches.forEach(fetch -> fetch.join()
                    .forEach(assessmentRecord -> byEncounterId.putIfAbsent(assessmentRecord.encounterId(), assessmentRecord)));
            return new ArrayList<>(byEncounterId.values());
        });
    }

    private List<SkAssessmentRecord> awaitDashboardRecords(CompletableFuture<List<SkAssessmentRecord>> fetch) {
        try {
            return fetch.join();
        } catch (CompletionException e) {
            throw resolveParallelFetchFailure(e, "fetch PO/FO dashboard records in parallel");
        }
    }

    /**
     * <p>
     * Loads the all-time NCD-type history ({@code ncd} plus {@code cataract}) of only those members that
     * need it: members with an in-range NCD-type record (to bucket it as first contact vs follow-up) and
     * members enrolled in range (for {@code linkedToCare}). Batches of {@link
     * Constants#DASHBOARD_MEMBER_HISTORY_BATCH_SIZE} members are fetched concurrently. The in-range NCD
     * records are merged in by encounter id, so they are present even if the history fetch came up short.
     * </p>
     */
    private Map<String, List<SkAssessmentRecord>> fetchNcdHistoryForDashboardMembers(
            List<SkAssessmentRecord> recordsInRange, List<SkAssessmentRecord> enrollments) {
        Set<String> memberIds = new LinkedHashSet<>();
        recordsInRange.stream().filter(ScreeningServiceImpl::isNcdTypeRecord)
                .map(ScreeningServiceImpl::dashboardMemberKey)
                .filter(StringUtils::isNotBlank)
                .forEach(memberIds::add);
        enrollments.stream()
                .map(ScreeningServiceImpl::dashboardMemberKey)
                .filter(StringUtils::isNotBlank)
                .forEach(memberIds::add);
        List<String> memberIdList = new ArrayList<>(memberIds);
        String typeIdentifiers = FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL + Constants.VERTICAL_BAR
                + Constants.NCD_LOWERCASE + Constants.COMMA
                + FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL + Constants.VERTICAL_BAR
                + Constants.CATARACT_LOWERCASE;
        List<String> urls = new ArrayList<>();
        for (int i = 0; i < memberIdList.size(); i += Constants.DASHBOARD_MEMBER_HISTORY_BATCH_SIZE) {
            String participantRefs = memberIdList
                    .subList(i, Math.min(i + Constants.DASHBOARD_MEMBER_HISTORY_BATCH_SIZE, memberIdList.size()))
                    .stream()
                    .map(memberId -> ResourceType.RelatedPerson + Constants.FORWARD_SLASH + memberId)
                    .collect(Collectors.joining(Constants.COMMA));
            urls.add(String.format(Constants.ENCOUNTER_BY_MEMBERS_AND_TYPES_QUERY, participantRefs, typeIdentifiers,
                    Constants.SK_DASHBOARD_COUNT_PAGE_SIZE));
        }
        Map<String, SkAssessmentRecord> historyByEncounterId = new LinkedHashMap<>();
        awaitDashboardRecords(fetchDashboardRecordsAsync(urls))
                .forEach(assessmentRecord -> historyByEncounterId.putIfAbsent(assessmentRecord.encounterId(), assessmentRecord));
        recordsInRange.forEach(assessmentRecord -> historyByEncounterId.putIfAbsent(assessmentRecord.encounterId(), assessmentRecord));
        return buildNcdHistoryByMember(new ArrayList<>(historyByEncounterId.values()));
    }

    private PractitionerDashboardCountDTO toPractitionerDashboardCount(SkDashboardServiceCountDTO source) {
        PractitionerDashboardCountDTO response = new PractitionerDashboardCountDTO();
        response.setNcdScreening(source.getNcdScreening());
        response.setNcdReferred(source.getNcdReferred());
        response.setNcdFollowUpAssessment(source.getNcdFollowUpAssessment());
        response.setTotalNcdServices(source.getTotalNcdServices());
        response.setLinkedToCare(source.getLinkedToCare());
        response.setTotalEyeScreening(source.getEyeCareCount());
        response.setGlassesSold(source.getGlassesSold());
        response.setCataractScreening(source.getCataractCount());
        response.setNcdServicesInCataractCamp(source.getNcdServicesInCataractCampCount());
        response.setPatientsReferredForOperation(source.getPatientsReferredForOperationCount());
        return response;
    }

    private List<Long> resolvePoDashboardSubVillageIds(Long skId, Long ssId) {
        List<ShasthyaShebikaDTO> shasthyaShebikas = adminServiceApiInterface.getShasthyaShebikasByShasthyaKormiId(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), skId);
        if (Objects.isNull(shasthyaShebikas)) {
            throw new BadRequestException(1018);
        }
        if (Objects.nonNull(ssId) && shasthyaShebikas.stream().noneMatch(ss -> ssId.equals(ss.getId()))) {
            throw new BadRequestException(1018);
        }
        return shasthyaShebikas.stream()
                .filter(ss -> Objects.isNull(ssId) || ssId.equals(ss.getId()))
                .map(ShasthyaShebikaDTO::getSubVillages)
                .filter(Objects::nonNull)
                .flatMap(List::stream)
                .map(SubVillageDTO::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    /**
     * <p>
     * Resolves the full village scope for a PO dashboard with no SK/SS selected, mirroring exactly
     * how {@code StaticDataServiceImpl} (the {@code /static-data/user-data} sync the mobile app itself
     * relies on to populate its local team scope) resolves a PO's team:
     * </p>
     * <ol>
     *   <li>Resolve {@code poId} (a FHIR Practitioner id) to user-service's internal id.</li>
     *   <li>Load the PO's own assigned villages (user-service {@code user_village} mapping).</li>
     *   <li>Find every SK whose own assigned villages intersect those villages (user-service's
     *       {@code /user/shasthya-kormi-by-village-ids}) — a PO's "team" is a village-membership
     *       intersection, not a reporting-line table.</li>
     *   <li>Batch-fetch those SKs' SS records from admin-service, then keep only the sub-villages
     *       that fall within the PO's own villages — the same final scope-prune
     *       {@code filterShebikasByOrganizerScope}/{@code isSubVillageInOrganizerScope} apply.</li>
     * </ol>
     * <p>
     * This intentionally does NOT expand to every sub-village under the PO's villages (that would
     * include sub-villages with no SS actually assigned) — only sub-villages an SS on the PO's team
     * is assigned to.
     * </p>
     */
    private List<Long> resolvePoWideSubVillageIds(String poId) {
        PoTeam team = resolvePoTeam(poId);
        if (team.kormiIds().isEmpty()) {
            return List.of();
        }
        AdminServiceApiResponse<Map<Long, List<ShasthyaShebikaDTO>>> shebikaResponse = adminServiceApiInterface
                .getShasthyaShebikasByShasthyaKormiIds(CommonUtil.getAuthToken(), CommonUtil.getClient(),
                        team.kormiIds());
        Map<Long, List<ShasthyaShebikaDTO>> shebikasByKormiId = Objects.nonNull(shebikaResponse)
                ? shebikaResponse.getData() : null;
        if (Objects.isNull(shebikasByKormiId) || shebikasByKormiId.isEmpty()) {
            return List.of();
        }
        Set<Long> villageIdScope = new HashSet<>(team.villageIds());
        return shebikasByKormiId.values().stream()
                .filter(Objects::nonNull)
                .flatMap(List::stream)
                .filter(Objects::nonNull)
                .map(ShasthyaShebikaDTO::getSubVillages)
                .filter(Objects::nonNull)
                .flatMap(List::stream)
                .filter(subVillage -> Objects.nonNull(subVillage.getVillageId())
                        && villageIdScope.contains(subVillage.getVillageId()))
                .map(SubVillageDTO::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    /**
     * <p>
     * A PO's/FO's team as {@code StaticDataServiceImpl} resolves it: the villages assigned to the
     * practitioner and every Shasthya Kormi (SK) whose own villages intersect them. {@code kormiIds} are
     * user-service's internal SK user ids, the same id space as {@link DashboardDetailsRequestDTO#getSkId}.
     * </p>
     */
    private PoTeam resolvePoTeam(String poId) {
        Long poInternalId = resolveSkInternalUserId(poId);
        if (Objects.isNull(poInternalId)) {
            return PoTeam.EMPTY;
        }
        ResponseEntity<List<Long>> villageResponse = userServiceApiInterface.getUserVillageIds(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), poInternalId);
        List<Long> villageIds = Objects.nonNull(villageResponse) ? villageResponse.getBody() : null;
        if (Objects.isNull(villageIds) || villageIds.isEmpty()) {
            return PoTeam.EMPTY;
        }
        ResponseEntity<List<ShasthyaKormiUserSummaryDTO>> kormiResponse = userServiceApiInterface
                .getShasthyaKormiUsersByVillageIds(CommonUtil.getAuthToken(), CommonUtil.getClient(), villageIds);
        List<ShasthyaKormiUserSummaryDTO> kormis = Objects.nonNull(kormiResponse) ? kormiResponse.getBody() : null;
        List<Long> kormiIds = Objects.isNull(kormis) ? List.of() : kormis.stream()
                .map(ShasthyaKormiUserSummaryDTO::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        return new PoTeam(villageIds, kormiIds);
    }

    private record PoTeam(List<Long> villageIds, List<Long> kormiIds) {
        private static final PoTeam EMPTY = new PoTeam(List.of(), List.of());
    }

    /**
     * <p>
     * PO and FO are in {@code MOBILE_APP_ROLES}, so the gateway's per-API role check is bypassed for
     * them, and {@code poId}/{@code foId}/{@code skId} are taken from the request body. Without this
     * check any mobile user could read any PO's, or any SK's, counts. A caller may therefore only
     * request their own dashboard ({@code practitionerId} equal to their FHIR id) and, when an SK is
     * selected, only an SK in their own team (see {@link #resolvePoTeam}). Super users, job users and
     * {@code WEB_BYPASS_ROLES} (area/divisional manager, HO, super admin) are exempt, which is also what
     * keeps validation tooling run under such an account working. Anything else is a 403.
     * </p>
     */
    private void authorizePractitionerDashboardAccess(String practitionerId, Long skId) {
        UserContextDTO caller = UserContextHolder.getUserDto();
        if (isDashboardAdminCaller(caller)) {
            return;
        }
        if (Objects.isNull(caller) || StringUtils.isBlank(caller.getFhirId())
                || !practitionerId.trim().equals(caller.getFhirId().trim())) {
            throw new ForbiddenException(Constants.DASHBOARD_ACCESS_FORBIDDEN_CODE);
        }
        if (Objects.nonNull(skId) && !resolvePoTeam(practitionerId).kormiIds().contains(skId)) {
            throw new ForbiddenException(Constants.DASHBOARD_ACCESS_FORBIDDEN_CODE);
        }
    }

    private static boolean isDashboardAdminCaller(UserContextDTO caller) {
        if (Objects.isNull(caller)) {
            return false;
        }
        return Boolean.TRUE.equals(caller.getIsSuperUser()) || Boolean.TRUE.equals(caller.getIsJobUser())
                || (Objects.nonNull(caller.getRoles()) && caller.getRoles().stream()
                        .map(RoleDTO::getName)
                        .filter(Objects::nonNull)
                        .anyMatch(roleName -> com.mdtlabs.coreplatform.commonservice.common.Constants.WEB_BYPASS_ROLES
                                .stream().anyMatch(adminRole -> adminRole.equalsIgnoreCase(roleName))));
    }

    /**
     * <p>
     * Resolves the sub-village ids in scope for the SK dashboard request: every sub-village assigned
     * to {@code ssId} when given, otherwise every sub-village assigned to any SS under the SK
     * ({@code userId}). Calls admin-service's {@code /shasthya-shebika/by-shasthya-kormi-id/{id}},
     * keyed by admin-service's own (internal) Shasthya Kormi user id — not the FHIR Practitioner id
     * carried in {@code userId} — so {@code userId} is first resolved via {@link #resolveSkInternalUserId}.
     * </p>
     */
    private List<Long> resolveSkDashboardSubVillageIds(String userId, Long ssId) {
        Long shasthyaKormiId = resolveSkInternalUserId(userId);
        if (Objects.isNull(shasthyaKormiId)) {
            return List.of();
        }
        List<ShasthyaShebikaDTO> shasthyaShebikas = adminServiceApiInterface.getShasthyaShebikasByShasthyaKormiId(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), shasthyaKormiId);
        if (Objects.isNull(shasthyaShebikas)) {
            return List.of();
        }
        return shasthyaShebikas.stream()
                .filter(ss -> Objects.isNull(ssId) || ssId.equals(ss.getId()))
                .map(ShasthyaShebikaDTO::getSubVillages)
                .filter(Objects::nonNull)
                .flatMap(List::stream)
                .map(SubVillageDTO::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    /**
     * <p>
     * Resolves {@code userId} (the FHIR Practitioner id carried in the request, e.g. from
     * {@code Practitioner/502713}) to user-service's internal Shasthya Kormi user id (e.g.
     * {@code 167}), which is the id space {@code shasthya_shebika.shasthya_kormi_id} and every
     * Encounter's {@code village-id} scoping is ultimately resolved against. Calls user-service
     * directly rather than trusting the current session's own id: the caller viewing a SK's
     * dashboard is not always that SK themselves (e.g. a supervisor/tester account with a bypass
     * role), so {@code userId} and the authenticated caller can legitimately differ.
     * </p>
     */
    private Long resolveSkInternalUserId(String userId) {
        ResponseEntity<List<UserFhirSummaryDTO>> response = userServiceApiInterface.getUsersByFhirIds(
                CommonUtil.getAuthToken(), CommonUtil.getClient(), List.of(userId));
        List<UserFhirSummaryDTO> users = Objects.nonNull(response) ? response.getBody() : null;
        if (Objects.isNull(users) || users.isEmpty() || Objects.isNull(users.get(0).getId())) {
            Logger.logInfo("[SK dashboard] Unable to resolve the internal Shasthya Kormi id for userId "
                    + userId + " via user-service.");
            return null;
        }
        return users.get(0).getId();
    }

    /**
     * <p>
     * Fetches every page of the given Encounter search and converts it into {@link SkAssessmentRecord}s
     * via {@link PatientService#buildLightweightAssessmentHistory} — the member-assessment-history
     * item-building and member resolution, without that pipeline's per-page enrichment (observations,
     * conditions, facility names, follow-up dates, immunizations), none of which the dashboard uses.
     * The callers' queries are date-bounded (or member-bounded) server-side.
     * </p>
     */
    private List<SkAssessmentRecord> fetchDashboardRecords(String url) {
        Logger.logInfo("The url to fetch PO/FO dashboard assessment history is: " + url);
        Bundle bundle = restApiUtil.getAllPagesForCurrentUser(url);
        return patientService.buildLightweightAssessmentHistory(bundle).stream()
                .map(this::toSkAssessmentRecord)
                .filter(Objects::nonNull)
                .toList();
    }

    /**
     * Maps a member-assessment-history item into the dashboard's lightweight {@link
     * SkAssessmentRecord}, discarding any item missing a member, service type, or visit date —
     * mirroring the discard rule the old raw-FHIR parser applied to Encounters missing a subject,
     * type, or visit date. {@code referred} is taken directly from {@code referralStatus} (set by
     * {@code PatientServiceImpl#applyReferralAndFollowUp} only when a referral {@code ServiceRequest}
     * is {@code ACTIVE}), not re-derived from raw FHIR here.
     */
    private SkAssessmentRecord toSkAssessmentRecord(AssessmentHistoryItemDTO item) {
        if (StringUtils.isBlank(item.getHouseholdMemberId()) || StringUtils.isBlank(item.getServiceProvided())
                || Objects.isNull(item.getVisitDate()) || StringUtils.isBlank(item.getEncounterId())) {
            return null;
        }
        return new SkAssessmentRecord(item.getEncounterId(), item.getHouseholdMemberId(),
                item.getServiceProvided().toLowerCase(Locale.ROOT), item.getVisitDate(),
                Objects.nonNull(item.getCustomStatus()) ? item.getCustomStatus() : List.of(),
                StringUtils.isNotBlank(item.getReferralStatus()), item.getPractitionerId(),
                item.getHouseholdMemberId(), episodeIdOf(item));
    }

    private static String episodeIdOf(AssessmentHistoryItemDTO item) {
        if (Objects.isNull(item.getObservations())) {
            return null;
        }
        String episodeId = item.getObservations().get(Constants.PREGNANCY_EPISODE_ID);
        return StringUtils.isBlank(episodeId) ? null : episodeId;
    }

    /**
     * <p>
     * Fetches every Encounter (any type, revincluding its ServiceRequest so referral status can be
     * derived) within the requested date range for the given sub-villages, walking every FHIR page.
     * Scoped by each Encounter's own {@code village-id} identifier tag (see
     * {@link Constants#ENCOUNTER_BY_VILLAGE_AND_DATE_QUERY}) rather than by member-level SK/SS
     * identifiers, which are only sparsely populated.
     * </p>
     * <p>
     * Returns the raw, unfiltered-by-practitioner set: callers apply the mobile SQL's own row-level
     * scoping — {@code WHERE (practitionerId IS NULL OR practitionerId IS :userId)} in {@code
     * MemberAssessmentHistoryDao.getDashboardCounts} — themselves where it applies, since not every
     * column derived from this fetch is practitioner-scoped in the mobile SQL (the {@code
     * linkedToCareCount} subquery's own {@code e}/enrollment rows are not; see {@code
     * getSkDashboardServiceCount}).
     * </p>
     */
    private List<SkAssessmentRecord> fetchSkAssessmentRecords(List<Long> subVillageIds, Map<String, String> dateRange) {
        if (subVillageIds.isEmpty()) {
            return List.of();
        }
        String url = String.format(Constants.ENCOUNTER_BY_VILLAGE_AND_DATE_QUERY,
                buildVillageIdentifiers(subVillageIds),
                dateRange.get(Constants.START_DATE), dateRange.get(Constants.END_DATE),
                Constants.SK_DASHBOARD_COUNT_PAGE_SIZE);
        Logger.logInfo("The url to fetch SK dashboard assessment history is: " + url);
        Bundle bundle = restApiUtil.getAllPagesForCurrentUser(url);
        return mapBundleToAssessmentRecords(bundle);
    }

    /**
     * <p>
     * Fetches a member's full (unbounded, not restricted to the requested date range) NCD-type
     * history — real {@code ncd} encounters plus {@code cataract} encounters tagged
     * {@code NCD_SERVICE_IN_CATARACT_CAMP} — so "is this their first-ever NCD contact" and "linked to
     * care" can be evaluated the same way the mobile app's local, unbounded history table does, rather
     * than only against whatever falls inside the requested date range.
     * </p>
     *
     * @return Map of memberId to that member's NCD-type records, sorted oldest first.
     */
    private Map<String, List<SkAssessmentRecord>> fetchNcdHistoryByMember(List<Long> subVillageIds) {
        if (subVillageIds.isEmpty()) {
            return Map.of();
        }
        String url = String.format(Constants.ENCOUNTER_BY_VILLAGE_ALL_PAGES_QUERY,
                buildVillageIdentifiers(subVillageIds), Constants.SK_DASHBOARD_COUNT_PAGE_SIZE);
        Logger.logInfo("The url to fetch SK dashboard NCD history is: " + url);
        Bundle bundle = restApiUtil.getAllPagesForCurrentUser(url);
        return buildNcdHistoryByMember(mapBundleToAssessmentRecords(bundle));
    }

    private static Map<String, List<SkAssessmentRecord>> buildNcdHistoryByMember(List<SkAssessmentRecord> records) {
        Map<String, List<SkAssessmentRecord>> byMember = new HashMap<>();
        for (SkAssessmentRecord assessmentRecord : records) {
            if (isNcdTypeRecord(assessmentRecord)) {
                String memberKey = dashboardMemberKey(assessmentRecord);
                // A row with no household member cannot match any other row, like a null local memberId on the device.
                if (Objects.isNull(memberKey)) {
                    memberKey = Constants.DASHBOARD_UNLINKED_MEMBER_KEY_PREFIX + assessmentRecord.encounterId();
                }
                byMember.computeIfAbsent(memberKey, key -> new ArrayList<>()).add(assessmentRecord);
            }
        }
        byMember.values().forEach(list -> list.sort(NCD_HISTORY_ORDER));
        return byMember;
    }

    /**
     * <p>
     * Orders NCD-type records the same way the mobile SQL breaks ties between same-day contacts: by
     * {@code visitDate} ascending, then by {@code id} ascending (insertion order) — see the {@code
     * p.visitDate < h.visitDate OR (p.visitDate = h.visitDate AND p.id < h.id)} tie-break in {@code
     * ncdScreeningFirstServiceCount}/{@code ncdFollowUpAssessmentCount}. FHIR Encounter ids in this
     * system are server-assigned, monotonically increasing numeric strings (see e.g. {@code
     * PatientServiceImpl}'s own {@code Long.parseLong(...getIdPart())} usages), so they stand in for
     * the Room table's autoincrement {@code id} column as a stable secondary sort key.
     * </p>
     */
    private static final Comparator<SkAssessmentRecord> NCD_HISTORY_ORDER =
            Comparator.comparing(SkAssessmentRecord::visitDate)
                    .thenComparingLong(assessmentRecord -> Long.parseLong(assessmentRecord.encounterId()));

    private static String buildVillageIdentifiers(List<Long> subVillageIds) {
        return subVillageIds.stream()
                .map(subVillageId -> FhirIdentifierConstants.VILLAGE_SYSTEM_URL + Constants.VERTICAL_BAR + subVillageId)
                .collect(Collectors.joining(Constants.COMMA));
    }

    /**
     * <p>
     * Counts households (FHIR {@code Group} resources) registered within the requested date range
     * for the given sub-villages, mirroring the mobile app's {@code
     * HouseholdDAO.getHouseholdRegisteredCount} — which counts the local {@code Household} table's
     * own {@code created_at}/{@code sub_village_id}, independent of any {@code 'enrollment'}
     * Encounter and with no practitioner scoping.
     * </p>
     * <p>
     * Fetches every Group for the sub-villages (see {@link Constants#GROUP_BY_VILLAGE_QUERY} for why
     * this is unfiltered by date server-side) and filters client-side by each Group's own {@code
     * created-at} identifier — the same value {@code FhirMapper.setGroup}/{@code getHousehold} write
     * and read for {@code HouseholdDTO.createdAt}, an epoch-millis {@code Long} mirroring the mobile
     * {@code Household.created_at} column. A Group with no parseable {@code created-at} predates that
     * tagging and is excluded, matching the conservative behavior of a SQL {@code WHERE} clause that
     * can't be satisfied by a NULL column. The kept rows are those whose created-at falls on an
     * inclusive local calendar day of {@code requestedDays}, the same predicate as
     * {@code date(datetime(created_at / 1000, 'unixepoch', 'localtime'))}.
     * </p>
     */
    private long fetchSkHouseholdRegisteredCount(List<Long> subVillageIds, LocalDateWindow requestedDays) {
        if (subVillageIds.isEmpty()) {
            return 0;
        }
        String url = String.format(Constants.GROUP_BY_VILLAGE_QUERY,
                buildVillageIdentifiers(subVillageIds), Constants.SK_DASHBOARD_COUNT_PAGE_SIZE);
        Logger.logInfo("The url to fetch SK dashboard household registration count is: " + url);
        Bundle bundle = restApiUtil.getAllPagesForCurrentUser(url);
        if (Objects.isNull(bundle) || !bundle.hasEntry()) {
            return 0;
        }
        return bundle.getEntry().stream()
                .filter(Bundle.BundleEntryComponent::hasResource)
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(Group.class::isInstance)
                .map(Group.class::cast)
                .map(ScreeningServiceImpl::extractGroupCreatedAt)
                .filter(requestedDays::contains)
                .count();
    }

    private static Date extractGroupCreatedAt(Group group) {
        return group.getIdentifier().stream()
                .filter(id -> FhirIdentifierConstants.CREATED_AT_SYSTEM_URL.equals(id.getSystem()))
                .map(Identifier::getValue)
                .filter(StringUtils::isNotBlank)
                .findFirst()
                .map(value -> {
                    try {
                        return new Date(Long.parseLong(value));
                    } catch (NumberFormatException _) {
                        return null;
                    }
                })
                .orElse(null);
    }

    private static boolean isNcdTypeRecord(SkAssessmentRecord assessmentRecord) {
        return Constants.NCD_LOWERCASE.equals(assessmentRecord.serviceType())
                || (Constants.CATARACT_LOWERCASE.equals(assessmentRecord.serviceType())
                        && hasTag(assessmentRecord.customStatus(), Constants.NCD_SERVICE_IN_CATARACT_CAMP_TAG));
    }

    /**
     * <p>
     * Maps a Bundle of Encounter (+ revincluded ServiceRequest) resources into lightweight
     * {@link SkAssessmentRecord}s, discarding any Encounter missing a subject, type, or visit date.
     * </p>
     */
    private List<SkAssessmentRecord> mapBundleToAssessmentRecords(Bundle bundle) {
        if (Objects.isNull(bundle) || !bundle.hasEntry()) {
            return List.of();
        }
        List<Encounter> encounters = new ArrayList<>();
        Map<String, List<ServiceRequest>> serviceRequestsByEncounterId = new HashMap<>();
        partitionBundleEntries(bundle, encounters, serviceRequestsByEncounterId);
        return encounters.stream()
                .map(encounter -> toAssessmentRecord(encounter, serviceRequestsByEncounterId))
                .filter(Objects::nonNull)
                .toList();
    }

    /**
     * <p>
     * Splits a bundle's entries into the Encounters and the ServiceRequests that reference them,
     * keyed by encounter id, for {@link #mapBundleToAssessmentRecords} to join back together.
     * </p>
     */
    private void partitionBundleEntries(Bundle bundle, List<Encounter> encounters,
                                        Map<String, List<ServiceRequest>> serviceRequestsByEncounterId) {
        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            if (!entry.hasResource()) {
                continue;
            }
            if (entry.getResource() instanceof Encounter encounter) {
                encounters.add(encounter);
            } else if (entry.getResource() instanceof ServiceRequest serviceRequest
                    && serviceRequest.hasEncounter() && serviceRequest.getEncounter().hasReference()) {
                String encounterId = fhirUtils.getIdFromReference(serviceRequest.getEncounter().getReference());
                serviceRequestsByEncounterId.computeIfAbsent(encounterId, key -> new ArrayList<>()).add(serviceRequest);
            }
        }
    }

    /**
     * <p>
     * Converts one Encounter (+ its revincluded ServiceRequests) into a {@link SkAssessmentRecord},
     * or {@code null} if it's missing a subject, type, or visit date.
     * </p>
     */
    private SkAssessmentRecord toAssessmentRecord(Encounter encounter,
                                                  Map<String, List<ServiceRequest>> serviceRequestsByEncounterId) {
        String subjectId = extractSkEncounterSubjectId(encounter);
        String serviceType = extractSkEncounterType(encounter);
        Date visitDate = encounter.hasPeriod() && encounter.getPeriod().hasStart()
                ? encounter.getPeriod().getStart() : null;
        if (Objects.isNull(subjectId) || Objects.isNull(serviceType) || Objects.isNull(visitDate)) {
            return null;
        }
        List<String> customStatus = extractSkEncounterCustomStatus(encounter);
        boolean referred = isSkEncounterReferred(
                serviceRequestsByEncounterId.getOrDefault(encounter.getIdElement().getIdPart(), List.of()));
        String practitionerId = extractSkEncounterPractitionerId(encounter);
        return new SkAssessmentRecord(encounter.getIdElement().getIdPart(), subjectId,
                serviceType.toLowerCase(Locale.ROOT), visitDate, customStatus, referred, practitionerId,
                householdMemberId(encounter, subjectId), extractPregnancyEpisodeId(encounter));
    }

    /**
     * Household member the device stores as {@code memberFhirId} (the member-assessment-history
     * {@code householdMemberId}, which is the RelatedPerson participant). A RelatedPerson participant
     * wins; a RelatedPerson subject is the older shape. A Patient or Group subject with no RelatedPerson
     * is not a household member, because {@code Encounter.subject} falls back to the household Group
     * and is not one-to-one with members.
     */
    private String householdMemberId(Encounter encounter, String subjectId) {
        String relatedPersonId = extractRelatedPersonId(encounter);
        if (StringUtils.isNotBlank(relatedPersonId)) {
            return relatedPersonId;
        }
        return isRelatedPersonSubject(encounter) ? subjectId : null;
    }

    private static boolean isRelatedPersonSubject(Encounter encounter) {
        return encounter.hasSubject() && encounter.getSubject().hasReference()
                && encounter.getSubject().getReference().contains(String.valueOf(ResourceType.RelatedPerson));
    }

    /**
     * Canonical dashboard member key: the household member (RelatedPerson) id, the same id the device
     * matches on. Null when the encounter names no household member.
     */
    private static String dashboardMemberKey(SkAssessmentRecord assessmentRecord) {
        return StringUtils.isBlank(assessmentRecord.relatedPersonId()) ? null : assessmentRecord.relatedPersonId();
    }

    /**
     * <p>
     * Mirrors {@code PatientServiceImpl.extractPractitionerId}: finds the Encounter participant whose
     * {@code individual} reference points at a Practitioner (as opposed to the RelatedPerson
     * participant representing the member), returning its FHIR id. Used to replicate the mobile SQL's
     * {@code practitionerId} column for the {@code (practitionerId IS NULL OR practitionerId IS
     * :userId)} scoping check.
     * </p>
     */
    private String extractSkEncounterPractitionerId(Encounter encounter) {
        if (!encounter.hasParticipant()) {
            return null;
        }
        return encounter.getParticipant().stream()
                .filter(participant -> Objects.nonNull(participant.getIndividual())
                        && Objects.nonNull(participant.getIndividual().getReference())
                        && participant.getIndividual().getReference().contains(String.valueOf(ResourceType.Practitioner)))
                .map(participant -> fhirUtils.getIdFromReference(participant.getIndividual().getReference()))
                .findFirst()
                .orElse(null);
    }

    /**
     * The household member. Pregnancy vitals are stored against this RelatedPerson. On community
     * assessments the encounter subject is the Patient, so the subject id is not the member id.
     */
    private String extractRelatedPersonId(Encounter encounter) {
        if (!encounter.hasParticipant()) {
            return null;
        }
        return encounter.getParticipant().stream()
                .filter(participant -> Objects.nonNull(participant.getIndividual())
                        && Objects.nonNull(participant.getIndividual().getReference())
                        && participant.getIndividual().getReference().contains(
                                String.valueOf(ResourceType.RelatedPerson)))
                .map(participant -> fhirUtils.getIdFromReference(participant.getIndividual().getReference()))
                .filter(StringUtils::isNotBlank)
                .findFirst()
                .orElse(null);
    }

    private String extractSkEncounterSubjectId(Encounter encounter) {
        if (!encounter.hasSubject() || !encounter.getSubject().hasReference()) {
            return null;
        }
        return fhirUtils.getIdFromReference(encounter.getSubject().getReference());
    }

    private static String extractSkEncounterType(Encounter encounter) {
        return encounter.getIdentifier().stream()
                .filter(id -> FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL.equals(id.getSystem()))
                .map(Identifier::getValue)
                .findFirst()
                .orElse(null);
    }

    private static List<String> extractSkEncounterCustomStatus(Encounter encounter) {
        if (!encounter.hasExtension()) {
            return List.of();
        }
        return encounter.getExtension().stream()
                .filter(ext -> FhirIdentifierConstants.ASSESSMENT_CUSTOM_STATUS_EXTENSION_URL.equals(ext.getUrl()))
                .filter(ext -> ext.getValue() instanceof StringType)
                .map(ext -> ((StringType) ext.getValue()).getValue())
                .filter(StringUtils::isNotBlank)
                .toList();
    }

    private static boolean isSkEncounterReferred(List<ServiceRequest> serviceRequests) {
        return serviceRequests.stream()
                .anyMatch(sr -> sr.hasStatus() && ServiceRequest.ServiceRequestStatus.ACTIVE.equals(sr.getStatus()));
    }

    private static boolean hasTag(List<String> customStatus, String tag) {
        return Objects.nonNull(customStatus) && customStatus.stream().anyMatch(status -> status.contains(tag));
    }

    /**
     * <p>
     * Replicates the mobile dashboard's {@code getDashboardCounts} SQL over the fetched
     * {@link SkAssessmentRecord}s: one pass tallying every simple per-type count, plus the
     * NCD first-vs-follow-up split (against the member's full NCD history, not just the requested
     * date range) and the "linked to care" per-member check. {@code recordsInRange} is already
     * scoped by {@code (practitionerId IS NULL OR practitionerId IS :userId)}; {@code enrollments}
     * deliberately is not (see {@link #getSkDashboardServiceCount}). Does not set {@code
     * houseHoldsRegistered} — the mobile SQL hardcodes that column to {@code 0} in this query and
     * derives the real value elsewhere ({@code HouseholdDAO.getHouseholdRegisteredCount}, counting
     * the {@code Household} table's own {@code created_at}), so the caller sets it separately via
     * {@link #fetchSkHouseholdRegisteredCount}.
     * </p>
     * <p>
     * {@code ncdReferred} mirrors the device SQL's {@code ncdFollowUpReferralCount}: each household
     * member's earliest qualifying referral across all NCD-type history ({@code ncd}, or {@code
     * cataract} tagged {@code NCD_SERVICE_IN_CATARACT_CAMP}), counted only when that visit is one of
     * {@code recordsInRange}. An earlier referral outside the range suppresses every later one (see
     * {@link #countFirstQualifyingNcdReferrals}). A referral is an {@code ACTIVE} ServiceRequest
     * ({@link #isSkEncounterReferred}), which is exactly when the history sync writes {@code
     * referralStatus = "Referred"}; the SQL's {@code LIKE 'Referred To%'} branch only matches legacy
     * device rows the FHIR store cannot produce. A follow-up ticket written as {@code ONHOLD} or
     * {@code UNKNOWN} is not a referral, and two active tickets on one encounter still count once.
     * </p>
     */
    private void computeEncounterBasedCounts(List<SkAssessmentRecord> recordsInRange,
                                             List<SkAssessmentRecord> enrollments,
                                             Map<String, List<SkAssessmentRecord>> ncdHistoryByMember,
                                             String userId,
                                             SkDashboardServiceCountDTO response) {
        computeEncounterBasedCounts(recordsInRange, enrollments, ncdHistoryByMember, userId, response, true);
    }

    /**
     * <p>
     * Same as the five-argument overload, with {@code ncdOnlyFirstContact} choosing how the NCD
     * first-contact / follow-up split treats cataract-camp NCD services. {@code true} restricts that
     * split to {@code ncd} records only, matching {@code ncdScreeningFirstServiceCount} and
     * {@code ncdFollowUpAssessmentCount}. Cataract-camp rows stay in {@code totalNcdServices},
     * {@code ncdReferred}, and {@code ncdServicesInCataractCampCount}. The SK and PO/FO dashboards
     * both use that split. UHIS-2425 kept camp rows inside the SK history; the device SQL and the
     * SK dashboard cards do not, so the SK path no longer does either.
     * </p>
     */
    private void computeEncounterBasedCounts(List<SkAssessmentRecord> recordsInRange,
                                             List<SkAssessmentRecord> enrollments,
                                             Map<String, List<SkAssessmentRecord>> ncdHistoryByMember,
                                             String userId,
                                             SkDashboardServiceCountDTO response,
                                             boolean ncdOnlyFirstContact) {
        tallyServiceTypeCounts(recordsInRange, response);
        applyPncHourCounts(recordsInRange, response);
        tallyNcdScreeningCounts(recordsInRange, ncdHistoryByMember, response, ncdOnlyFirstContact);
        response.setNcdReferred(countFirstQualifyingNcdReferrals(ncdHistoryByMember, recordsInRange));
        response.setLinkedToCare(countLinkedToCare(enrollments, ncdHistoryByMember, userId));
    }

    /**
     * <p>
     * Tallies every simple per-service-type count plus the total NCD count from a single pass over
     * {@code recordsInRange}, mirroring the per-type {@code CASE WHEN}s in the mobile SQL's
     * {@code getDashboardCounts}. NCD referred is not tallied here; it is the first qualifying
     * referral per member.
     * </p>
     */
    private void tallyServiceTypeCounts(List<SkAssessmentRecord> recordsInRange, SkDashboardServiceCountDTO response) {
        ServiceTypeTally tally = new ServiceTypeTally();
        for (SkAssessmentRecord assessmentRecord : recordsInRange) {
            tally.accumulate(assessmentRecord, isNcdTypeRecord(assessmentRecord));
        }
        tally.applyTo(response);
    }

    /**
     * <p>
     * Mutable per-service-type counters accumulated by {@link #tallyServiceTypeCounts}, one field
     * per SK dashboard metric so the tallying loop itself stays a single, shallow pass with no
     * local-variable pile-up.
     * </p>
     */
    private static final class ServiceTypeTally {
        private long pregnancyRegistration;
        private long ancServices;
        private long pregnancyOutcome;
        private long highRiskPregnantWomen;
        private long under2ChildrenCounselled;
        private long familyPlanningCounselled;
        private long eyeCareCount;
        private long cataractCount;
        private long glassesSold;
        private long otherServices;
        private long totalNcdServices;
        private long ncdServicesInCataractCamp;
        private long patientsReferredForOperation;

        private void accumulate(SkAssessmentRecord assessmentRecord, boolean isNcdType) {
            if (hasTag(assessmentRecord.customStatus(), Constants.GLASSES_SOLD_TAG)) {
                glassesSold++;
            }
            accumulateServiceType(assessmentRecord);
            if (isNcdType) {
                totalNcdServices++;
            }
        }

        private void accumulateServiceType(SkAssessmentRecord assessmentRecord) {
            switch (assessmentRecord.serviceType()) {
                case Constants.PWPROFILE_LOWERCASE -> pregnancyRegistration++;
                case Constants.ANC_LOWERCASE -> accumulateAnc(assessmentRecord);
                case Constants.PREGNANCYOUTCOME_LOWERCASE -> pregnancyOutcome++;
                case Constants.CHILDHOOD_VISIT_LOWERCASE -> under2ChildrenCounselled++;
                case Constants.FAMILY_PLANNING_LOWERCASE, Constants.FAMILY_PLANNING_COMPACT_LOWERCASE ->
                        familyPlanningCounselled++;
                case Constants.EYE_CARE_LOWERCASE -> eyeCareCount++;
                case Constants.CATARACT_LOWERCASE -> accumulateCataract(assessmentRecord);
                case Constants.OTHER_SERVICES_LOWERCASE -> otherServices++;
                default -> { /* not one of the SK dashboard's counted service types */ }
            }
        }

        private void accumulateAnc(SkAssessmentRecord assessmentRecord) {
            ancServices++;
            if (hasTag(assessmentRecord.customStatus(), Constants.HIGH_RISK_PW_TAG)) {
                highRiskPregnantWomen++;
            }
        }

        private void accumulateCataract(SkAssessmentRecord assessmentRecord) {
            cataractCount++;
            if (hasTag(assessmentRecord.customStatus(), Constants.NCD_SERVICE_IN_CATARACT_CAMP_TAG)) {
                ncdServicesInCataractCamp++;
            }
            if (hasTag(assessmentRecord.customStatus(), Constants.REFERRED_FOR_OPERATION_TAG)) {
                patientsReferredForOperation++;
            }
        }

        private void applyTo(SkDashboardServiceCountDTO response) {
            response.setPregnancyRegistration(pregnancyRegistration);
            response.setAncServices(ancServices);
            response.setPregnancyOutcome(pregnancyOutcome);
            response.setHighriskPregnantWomen(highRiskPregnantWomen);
            response.setUnder2childrenCounselled(under2ChildrenCounselled);
            response.setFamilyPlanningCounselled(familyPlanningCounselled);
            response.setEyeCareCount(eyeCareCount);
            response.setCataractCount(cataractCount);
            response.setGlassesSold(glassesSold);
            response.setOtherServices(otherServices);
            response.setTotalNcdServices(totalNcdServices);
            response.setNcdServicesInCataractCampCount(ncdServicesInCataractCamp);
            response.setPatientsReferredForOperationCount(patientsReferredForOperation);
        }
    }

    /**
     * <p>
     * Splits in-range {@code pnc_mother} visits into {@code pncWithin72Hours} and
     * {@code pncAfter72Hours}. Each visit is counted once. Delivery and visit are compared as
     * calendar days in the caller's timezone, not as exact times, matching the SK report and the
     * mHealth app (UHIS-3636): a visit is within when it falls on the delivery day or up to
     * {@link Constants#PNC_WITHIN_WINDOW_DAYS} days after it. Delivery is the date on the latest
     * pregnancy-outcome visit for the PNC visit's own episode when that day is on or before the
     * visit day; otherwise it is the latest such date for the member on or before the visit day. A
     * visit with no usable delivery counts as after. Neonate PNC stays excluded, matching the
     * previous single {@code pncServices} count.
     * </p>
     */
    private void applyPncHourCounts(List<SkAssessmentRecord> recordsInRange, SkDashboardServiceCountDTO response) {
        List<SkAssessmentRecord> pncVisits = recordsInRange.stream()
                .filter(ScreeningServiceImpl::isMotherPncVisit)
                .toList();
        if (pncVisits.isEmpty()) {
            return;
        }
        ZoneOffset zoneOffset = ZoneOffset.of(resolveCallerTimezoneOffset());
        Set<String> memberIds = new LinkedHashSet<>();
        pncVisits.forEach(pncVisit -> memberIds.add(pregnancyMemberId(pncVisit)));
        Map<String, List<EpisodeDelivery>> deliveriesByMember = fetchEpisodeDeliveries(memberIds);
        long within72Hours = 0;
        long after72Hours = 0;
        for (SkAssessmentRecord pncVisit : pncVisits) {
            if (isPncWithin72Hours(pncVisit, deliveriesByMember.getOrDefault(pregnancyMemberId(pncVisit), List.of()),
                    zoneOffset)) {
                within72Hours++;
            } else {
                after72Hours++;
            }
        }
        response.setPncWithin72Hours(within72Hours);
        response.setPncAfter72Hours(after72Hours);
    }

    /** Mother PNC visit under either slug the device dashboard accepts ({@code pnc_mother}, {@code pncmother}). */
    private static boolean isMotherPncVisit(SkAssessmentRecord assessmentRecord) {
        return Constants.PNC_MOTHER_LOWERCASE.equals(assessmentRecord.serviceType())
                || Constants.PNC_MOTHER_COMPACT_LOWERCASE.equals(assessmentRecord.serviceType());
    }

    /**
     * <p>
     * Latest pregnancy-outcome visit per member and episode, including outcomes outside the
     * dashboard dates. An outcome with no episode id is ignored, matching the Room history filter.
     * </p>
     */
    private Map<String, List<EpisodeDelivery>> fetchEpisodeDeliveries(Set<String> memberIds) {
        if (memberIds.isEmpty()) {
            return Map.of();
        }
        String typeIdentifiers = FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL + Constants.VERTICAL_BAR
                + Constants.PREGNANCYOUTCOME + Constants.COMMA
                + FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL + Constants.VERTICAL_BAR
                + Constants.PREGNANCYOUTCOME_LOWERCASE;
        List<String> memberIdList = new ArrayList<>(memberIds);
        Map<String, OutcomeVisit> visitsByEncounterId = new LinkedHashMap<>();
        for (int offset = 0; offset < memberIdList.size(); offset += Constants.DASHBOARD_MEMBER_HISTORY_BATCH_SIZE) {
            String memberRefs = memberIdList
                    .subList(offset, Math.min(offset + Constants.DASHBOARD_MEMBER_HISTORY_BATCH_SIZE, memberIdList.size()))
                    .stream()
                    .map(memberId -> ResourceType.RelatedPerson + Constants.FORWARD_SLASH + memberId)
                    .collect(Collectors.joining(Constants.COMMA));
            mergeOutcomeVisits(restApiUtil.getAllPagesForCurrentUser(String.format(
                    Constants.ENCOUNTER_BY_MEMBERS_AND_TYPES_QUERY, memberRefs, typeIdentifiers,
                    Constants.SK_DASHBOARD_COUNT_PAGE_SIZE)), visitsByEncounterId);
            mergeOutcomeVisits(restApiUtil.getAllPagesForCurrentUser(String.format(
                    Constants.ENCOUNTER_BY_MEMBER_SUBJECTS_AND_TYPES_QUERY, memberRefs, typeIdentifiers,
                    Constants.SK_DASHBOARD_COUNT_PAGE_SIZE)), visitsByEncounterId);
        }
        Map<String, Date> deliveryByEncounter = fetchDeliveryDates(visitsByEncounterId.keySet());
        return latestDeliveryByMember(visitsByEncounterId.values(), deliveryByEncounter);
    }

    private void mergeOutcomeVisits(Bundle bundle, Map<String, OutcomeVisit> visitsByEncounterId) {
        if (Objects.isNull(bundle) || !bundle.hasEntry()) {
            return;
        }
        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            if (!(entry.getResource() instanceof Encounter encounter)) {
                continue;
            }
            OutcomeVisit visit = toOutcomeVisit(encounter);
            if (Objects.nonNull(visit)) {
                visitsByEncounterId.putIfAbsent(visit.encounterId(), visit);
            }
        }
    }

    private OutcomeVisit toOutcomeVisit(Encounter encounter) {
        String serviceType = extractSkEncounterType(encounter);
        Date visitDate = encounter.hasPeriod() && encounter.getPeriod().hasStart()
                ? encounter.getPeriod().getStart() : null;
        String episodeId = extractPregnancyEpisodeId(encounter);
        String memberId = registrationMemberId(encounter);
        if (Objects.isNull(serviceType)
                || !Constants.PREGNANCYOUTCOME_LOWERCASE.equals(serviceType.toLowerCase(Locale.ROOT))
                || Objects.isNull(visitDate) || StringUtils.isBlank(episodeId) || StringUtils.isBlank(memberId)) {
            return null;
        }
        return new OutcomeVisit(encounter.getIdElement().getIdPart(), memberId, episodeId, visitDate);
    }

    private Map<String, Date> fetchDeliveryDates(Set<String> encounterIds) {
        if (encounterIds.isEmpty()) {
            return Map.of();
        }
        List<String> encounterIdList = new ArrayList<>(encounterIds);
        Map<String, Date> deliveryByEncounter = new HashMap<>();
        for (int offset = 0; offset < encounterIdList.size(); offset += Constants.DASHBOARD_MEMBER_HISTORY_BATCH_SIZE) {
            List<String> chunk = encounterIdList.subList(offset,
                    Math.min(offset + Constants.DASHBOARD_MEMBER_HISTORY_BATCH_SIZE, encounterIdList.size()));
            String encounterRefs = chunk.stream()
                    .map(encounterId -> ResourceType.Encounter + Constants.FORWARD_SLASH + encounterId)
                    .collect(Collectors.joining(Constants.COMMA));
            mergeDeliveryDates(restApiUtil.getAllPagesForCurrentUser(
                    String.format(Constants.GET_OBSERVATION_BY_ENCOUNTER_REFS, encounterRefs)), deliveryByEncounter);
        }
        return deliveryByEncounter;
    }

    private void mergeDeliveryDates(Bundle bundle, Map<String, Date> deliveryByEncounter) {
        if (Objects.isNull(bundle) || !bundle.hasEntry()) {
            return;
        }
        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            recordDeliveryDate(entry, deliveryByEncounter);
        }
    }

    private void recordDeliveryDate(Bundle.BundleEntryComponent entry, Map<String, Date> deliveryByEncounter) {
        if (!(entry.getResource() instanceof Observation observation) || !isDateOfDeliveryObservation(observation)) {
            return;
        }
        Date deliveryDate = observation.hasValueDateTimeType() ? observation.getValueDateTimeType().getValue() : null;
        String encounterId = encounterIdOf(observation);
        if (Objects.isNull(deliveryDate) || StringUtils.isBlank(encounterId)) {
            return;
        }
        deliveryByEncounter.putIfAbsent(encounterId, deliveryDate);
    }

    private static boolean isDateOfDeliveryObservation(Observation observation) {
        if (observation.hasStatus() && Observation.ObservationStatus.CANCELLED.equals(observation.getStatus())) {
            return false;
        }
        return observation.hasCode() && observation.getCode().hasText()
                && Constants.DATE_OF_DELIVERY.equals(observation.getCode().getText());
    }

    private static Map<String, List<EpisodeDelivery>> latestDeliveryByMember(Iterable<OutcomeVisit> visits,
                                                                             Map<String, Date> deliveryByEncounter) {
        Map<String, OutcomeVisit> latestByEpisode = new HashMap<>();
        for (OutcomeVisit visit : visits) {
            String key = visit.memberId() + Constants.VERTICAL_BAR + visit.episodeId();
            OutcomeVisit current = latestByEpisode.get(key);
            if (Objects.isNull(current) || isLaterOutcome(visit, current)) {
                latestByEpisode.put(key, visit);
            }
        }
        Map<String, List<EpisodeDelivery>> deliveriesByMember = new HashMap<>();
        for (OutcomeVisit visit : latestByEpisode.values()) {
            deliveriesByMember.computeIfAbsent(visit.memberId(), key -> new ArrayList<>())
                    .add(new EpisodeDelivery(visit.episodeId(), visit.visitDate(),
                            deliveryByEncounter.get(visit.encounterId())));
        }
        return deliveriesByMember;
    }

    private static boolean isLaterOutcome(OutcomeVisit candidate, OutcomeVisit current) {
        int byVisit = candidate.visitDate().compareTo(current.visitDate());
        if (byVisit != 0) {
            return byVisit > 0;
        }
        return candidate.encounterId().compareTo(current.encounterId()) > 0;
    }

    /**
     * Within when the visit day is the delivery day or up to {@link Constants#PNC_WITHIN_WINDOW_DAYS}
     * days after it, both taken as calendar days in {@code zoneOffset}. A migrated visit stored at
     * 00:00 on the delivery day is therefore within, as in the SK report and the mHealth app.
     * Delivery dates are often date-only (00:00 UTC); for a caller with a negative UTC offset that
     * instant falls on the previous local day, so the delivery day would shift to D-1. Bangladesh
     * (+06:00) callers are unaffected.
     */
    private static boolean isPncWithin72Hours(SkAssessmentRecord pncVisit, List<EpisodeDelivery> deliveries,
                                              ZoneOffset zoneOffset) {
        Date deliveryDate = selectDeliveryDate(pncVisit, deliveries, zoneOffset);
        if (Objects.isNull(deliveryDate) || Objects.isNull(pncVisit.visitDate())) {
            return false;
        }
        LocalDate deliveryDay = toLocalDate(deliveryDate, zoneOffset);
        LocalDate visitDay = toLocalDate(pncVisit.visitDate(), zoneOffset);
        return !visitDay.isBefore(deliveryDay)
                && !visitDay.isAfter(deliveryDay.plusDays(Constants.PNC_WITHIN_WINDOW_DAYS));
    }

    /**
     * Own-episode delivery when its day is on or before the visit day. Otherwise the latest delivery
     * date for the member whose day is still on or before the visit day.
     */
    private static Date selectDeliveryDate(SkAssessmentRecord pncVisit, List<EpisodeDelivery> deliveries,
                                           ZoneOffset zoneOffset) {
        if (StringUtils.isNotBlank(pncVisit.pregnancyEpisodeId())) {
            for (EpisodeDelivery delivery : deliveries) {
                if (pncVisit.pregnancyEpisodeId().equals(delivery.episodeId())
                        && isOnOrBeforeDay(delivery.deliveryDate(), pncVisit.visitDate(), zoneOffset)) {
                    return delivery.deliveryDate();
                }
            }
        }
        Date latestOnOrBeforeVisit = null;
        for (EpisodeDelivery delivery : deliveries) {
            if (isOnOrBeforeDay(delivery.deliveryDate(), pncVisit.visitDate(), zoneOffset)
                    && (Objects.isNull(latestOnOrBeforeVisit) || delivery.deliveryDate().after(latestOnOrBeforeVisit))) {
                latestOnOrBeforeVisit = delivery.deliveryDate();
            }
        }
        return latestOnOrBeforeVisit;
    }

    private static boolean isOnOrBeforeDay(Date deliveryDate, Date visitDate, ZoneOffset zoneOffset) {
        return Objects.nonNull(deliveryDate) && Objects.nonNull(visitDate)
                && !toLocalDate(deliveryDate, zoneOffset).isAfter(toLocalDate(visitDate, zoneOffset));
    }

    /**
     * <p>
     * Splits {@code recordsInRange}'s NCD-type encounters into first-ever-contact ({@code
     * ncdScreening}) vs. follow-up ({@code ncdFollowUpAssessment}) counts, using each member's full
     * (unbounded) NCD history from {@code ncdHistoryByMember} to decide which occurrence a given
     * in-range encounter is.
     * </p>
     */
    private void tallyNcdScreeningCounts(List<SkAssessmentRecord> recordsInRange,
                                         Map<String, List<SkAssessmentRecord>> ncdHistoryByMember,
                                         SkDashboardServiceCountDTO response,
                                         boolean ncdOnlyFirstContact) {
        Set<String> encounterIdsInRange = recordsInRange.stream()
                .map(SkAssessmentRecord::encounterId)
                .collect(Collectors.toSet());

        long ncdScreening = 0;
        long ncdFollowUpAssessment = 0;
        for (List<SkAssessmentRecord> allNcdTypeHistory : ncdHistoryByMember.values()) {
            List<SkAssessmentRecord> memberNcdHistory = ncdOnlyFirstContact
                    ? allNcdTypeHistory.stream()
                            .filter(assessmentRecord -> Constants.NCD_LOWERCASE.equals(assessmentRecord.serviceType()))
                            .toList()
                    : allNcdTypeHistory;
            for (int i = 0; i < memberNcdHistory.size(); i++) {
                if (!encounterIdsInRange.contains(memberNcdHistory.get(i).encounterId())) {
                    continue;
                }
                if (i == 0) {
                    ncdScreening++;
                } else {
                    ncdFollowUpAssessment++;
                }
            }
        }
        response.setNcdScreening(ncdScreening);
        response.setNcdFollowUpAssessment(ncdFollowUpAssessment);
    }

    /**
     * <p>
     * Mirrors the device SQL's {@code ncdFollowUpReferralCount}: the earliest referred NCD-type visit
     * per household member, counted only when that visit is one of {@code recordsInRange} (in range
     * and practitioner-scoped). Each member's history is already ordered by visit date, then numeric
     * encounter id, so a referral before the range suppresses later referrals inside it, and
     * further referrals of the same member never add to the count. A row with no household member
     * is skipped, matching the SQL's {@code memberId IS NOT NULL OR memberFhirId <> ''} guard.
     * </p>
     */
    private static long countFirstQualifyingNcdReferrals(Map<String, List<SkAssessmentRecord>> ncdHistoryByMember,
                                                         List<SkAssessmentRecord> recordsInRange) {
        Set<String> encounterIdsInRange = recordsInRange.stream()
                .map(SkAssessmentRecord::encounterId)
                .collect(Collectors.toSet());
        long count = 0;
        for (List<SkAssessmentRecord> history : ncdHistoryByMember.values()) {
            SkAssessmentRecord firstReferral = history.stream()
                    .filter(assessmentRecord -> Objects.nonNull(dashboardMemberKey(assessmentRecord))
                            && assessmentRecord.referred())
                    .findFirst()
                    .orElse(null);
            if (Objects.nonNull(firstReferral) && encounterIdsInRange.contains(firstReferral.encounterId())) {
                count++;
            }
        }
        return count;
    }

    /**
     * <p>
     * Mirrors the SQL's {@code linkedToCareCount} subquery: for each enrolled member (counted at
     * most once), finds the single latest NCD-type record on/before the enrollment date across ALL
     * practitioners, then requires that specific record's practitioner to be {@code userId} — with
     * no "OR NULL" fallback, unlike {@code recordsInRange}'s own practitioner scoping.
     * </p>
     */
    private long countLinkedToCare(List<SkAssessmentRecord> enrollments,
                                   Map<String, List<SkAssessmentRecord>> ncdHistoryByMember,
                                   String userId) {
        long linkedToCare = 0;
        Set<String> alreadyLinkedMembers = new HashSet<>();
        for (SkAssessmentRecord enrollment : enrollments) {
            String memberKey = dashboardMemberKey(enrollment);
            if (Objects.isNull(memberKey) || alreadyLinkedMembers.contains(memberKey)) {
                continue;
            }
            List<SkAssessmentRecord> memberNcdHistory = ncdHistoryByMember.getOrDefault(memberKey, List.of());
            SkAssessmentRecord latestNcdOnOrBeforeEnrollment = memberNcdHistory.stream()
                    .filter(ncd -> !ncd.visitDate().after(enrollment.visitDate()))
                    .reduce((earlier, later) -> later)
                    .orElse(null);
            boolean linkedByUser = Objects.nonNull(latestNcdOnOrBeforeEnrollment)
                    && userId.equals(latestNcdOnOrBeforeEnrollment.practitionerId());
            if (linkedByUser) {
                linkedToCare++;
                alreadyLinkedMembers.add(memberKey);
            }
        }
        return linkedToCare;
    }

    /**
     * <p>
     * Replicates the mobile dashboard's {@code getMaternalDashboardCounts} SQL. {@code
     * threeOrMoreAncServices} is {@code COUNT(DISTINCT memberFhirId)} of in-range ANC encounters whose
     * {@code ancVisitNumber} observation is exactly 3. {@code pwRegisteredWithIn3AndReceivedAnc}
     * is one per open pregnancy that has an in-range ANC visit on a local calendar day from the
     * last menstrual period through four calendar months later. The pregnancy is loaded for the
     * RelatedPerson participant, which is who the vitals name as performer. The 3/3+ count is keyed
     * on the same household member (RelatedPerson), matching the device's {@code memberFhirId}.
     * </p>
     */
    private void computePregnancyBasedCounts(List<SkAssessmentRecord> recordsInRange,
                                             SkDashboardServiceCountDTO response,
                                             ZoneOffset zoneOffset) {
        Set<String> memberIds = new HashSet<>();
        List<SkAssessmentRecord> ancRecords = new ArrayList<>();
        Map<String, List<SkAssessmentRecord>> ancByMember = new HashMap<>();
        for (SkAssessmentRecord assessmentRecord : recordsInRange) {
            String pregnancyMemberId = pregnancyMemberId(assessmentRecord);
            memberIds.add(pregnancyMemberId);
            if (Constants.ANC_LOWERCASE.equals(assessmentRecord.serviceType())) {
                ancRecords.add(assessmentRecord);
                ancByMember.computeIfAbsent(pregnancyMemberId, key -> new ArrayList<>()).add(assessmentRecord);
            }
        }
        response.setThreeOrMoreAncServices(countDistinctMembersOnThirdAncVisit(ancRecords));
        if (memberIds.isEmpty()) {
            return;
        }
        Map<String, PregnancyInfo> primaryPregnancyByMember =
                patientService.getPrimaryPregnancyInfoFromPatientVitals(new ArrayList<>(memberIds));
        if (Objects.isNull(primaryPregnancyByMember)) {
            return;
        }
        long registeredAndReceivedAnc = 0;
        for (Map.Entry<String, PregnancyInfo> entry : primaryPregnancyByMember.entrySet()) {
            if (isOpenPregnancyWithAncInFirstFourMonths(entry.getValue(),
                    ancByMember.getOrDefault(entry.getKey(), List.of()), zoneOffset)) {
                registeredAndReceivedAnc++;
            }
        }
        response.setPwRegisteredWithIn3AndReceivedAnc(registeredAndReceivedAnc);
    }

    /**
     * RelatedPerson participant when the profile names one. Otherwise a RelatedPerson subject,
     * which older fixtures record directly as the member. A Patient or Group subject is not the
     * member the pregnancy vitals are stored against.
     */
    private String registrationMemberId(Encounter encounter) {
        String relatedPersonId = extractRelatedPersonId(encounter);
        if (StringUtils.isNotBlank(relatedPersonId)) {
            return relatedPersonId;
        }
        if (!encounter.hasSubject() || !encounter.getSubject().hasReference()
                || !encounter.getSubject().getReference().contains(String.valueOf(ResourceType.RelatedPerson))) {
            return null;
        }
        return extractSkEncounterSubjectId(encounter);
    }

    private static String extractPregnancyEpisodeId(Encounter encounter) {
        return encounter.getIdentifier().stream()
                .filter(identifier -> FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL.equals(identifier.getSystem()))
                .map(Identifier::getValue)
                .filter(StringUtils::isNotBlank)
                .findFirst()
                .orElse(null);
    }

    /**
     * RelatedPerson participant when the encounter has one. Otherwise the subject id, which the
     * older fixtures record directly as the member.
     */
    private static String pregnancyMemberId(SkAssessmentRecord assessmentRecord) {
        return StringUtils.isNotBlank(assessmentRecord.relatedPersonId())
                ? assessmentRecord.relatedPersonId() : assessmentRecord.memberId();
    }

    /**
     * <p>
     * Counts distinct members who have an in-range ANC encounter numbered exactly 3. The visit number
     * is read from that encounter's {@code ancVisitNumber} observation, not from the pregnancy's latest
     * {@code ancVisitNo}. A closed pregnancy still counts. A 4th visit does not. Two visit-3 encounters
     * for the same household member (RelatedPerson) count once, even under different Patient subjects;
     * an encounter with no household member is not counted. Observations are loaded with a dedicated search because
     * revinclude truncates.
     * </p>
     */
    private long countDistinctMembersOnThirdAncVisit(List<SkAssessmentRecord> ancRecords) {
        if (ancRecords.isEmpty()) {
            return 0;
        }
        Map<String, Integer> visitNumberByEncounter = fetchAncVisitNumbers(ancRecords);
        Set<String> membersOnThirdVisit = new HashSet<>();
        for (SkAssessmentRecord ancRecord : ancRecords) {
            Integer visitNumber = visitNumberByEncounter.get(ancRecord.encounterId());
            String memberKey = dashboardMemberKey(ancRecord);
            if (Objects.nonNull(visitNumber) && visitNumber.intValue() == Constants.INT_THREE
                    && Objects.nonNull(memberKey)) {
                membersOnThirdVisit.add(memberKey);
            }
        }
        return membersOnThirdVisit.size();
    }

    /**
     * <p>
     * Loads {@code ancVisitNumber} for the given ANC encounters, in batches small enough for the
     * observation search URL. A cancelled observation is ignored. When one encounter has several
     * visit-number observations, a value of 3 wins so a later non-3 cannot hide the counted visit.
     * </p>
     */
    private Map<String, Integer> fetchAncVisitNumbers(List<SkAssessmentRecord> ancRecords) {
        List<String> encounterIds = ancRecords.stream()
                .map(SkAssessmentRecord::encounterId)
                .distinct()
                .toList();
        Map<String, Integer> visitNumberByEncounter = new HashMap<>();
        for (int offset = 0; offset < encounterIds.size(); offset += Constants.DASHBOARD_MEMBER_HISTORY_BATCH_SIZE) {
            List<String> chunk = encounterIds.subList(offset,
                    Math.min(offset + Constants.DASHBOARD_MEMBER_HISTORY_BATCH_SIZE, encounterIds.size()));
            String encounterRefs = chunk.stream()
                    .map(encounterId -> ResourceType.Encounter + Constants.FORWARD_SLASH + encounterId)
                    .collect(Collectors.joining(Constants.COMMA));
            Bundle bundle = restApiUtil.getAllPagesForCurrentUser(
                    String.format(Constants.GET_OBSERVATION_BY_ENCOUNTER_REFS, encounterRefs));
            mergeAncVisitNumbers(bundle, visitNumberByEncounter);
        }
        return visitNumberByEncounter;
    }

    private void mergeAncVisitNumbers(Bundle bundle, Map<String, Integer> visitNumberByEncounter) {
        if (Objects.isNull(bundle) || !bundle.hasEntry()) {
            return;
        }
        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            recordAncVisitNumber(entry, visitNumberByEncounter);
        }
    }

    private void recordAncVisitNumber(Bundle.BundleEntryComponent entry, Map<String, Integer> visitNumberByEncounter) {
        if (!(entry.getResource() instanceof Observation observation) || !isAncVisitNumberObservation(observation)) {
            return;
        }
        Integer visitNumber = readObservationInteger(observation);
        String encounterId = encounterIdOf(observation);
        if (Objects.isNull(visitNumber) || StringUtils.isBlank(encounterId)) {
            return;
        }
        if (visitNumber.intValue() == Constants.INT_THREE) {
            visitNumberByEncounter.put(encounterId, visitNumber);
        } else {
            visitNumberByEncounter.putIfAbsent(encounterId, visitNumber);
        }
    }

    private static boolean isAncVisitNumberObservation(Observation observation) {
        if (observation.hasStatus() && Observation.ObservationStatus.CANCELLED.equals(observation.getStatus())) {
            return false;
        }
        return observation.hasCode() && observation.getCode().hasText()
                && Constants.ANC_VISIT_NUMBER.equals(observation.getCode().getText());
    }

    private String encounterIdOf(Observation observation) {
        if (!observation.hasEncounter() || !observation.getEncounter().hasReference()) {
            return null;
        }
        return fhirUtils.getIdFromReference(observation.getEncounter().getReference());
    }

    private static Integer readObservationInteger(Observation observation) {
        if (observation.hasValueIntegerType() && Objects.nonNull(observation.getValueIntegerType().getValue())) {
            return observation.getValueIntegerType().getValue();
        }
        if (!observation.hasValueStringType() || StringUtils.isBlank(observation.getValueStringType().getValue())) {
            return null;
        }
        try {
            return Integer.valueOf(observation.getValueStringType().getValue().trim());
        } catch (NumberFormatException _) {
            return null;
        }
    }

    /**
     * <p>
     * Open pregnancy with an in-range ANC visit whose local calendar day is on or after the last
     * menstrual period and on or before that day plus four calendar months. Open means no delivery
     * date, and an estimated delivery date that is absent or strictly after the local calendar day
     * 45 days ago. Comparisons are calendar days in {@code zoneOffset}, so a visit later on the
     * window's last day still counts.
     * </p>
     */
    private static boolean isOpenPregnancyWithAncInFirstFourMonths(PregnancyInfo pregnancyInfo,
                                                                   List<SkAssessmentRecord> memberAncRecords,
                                                                   ZoneOffset zoneOffset) {
        if (Objects.isNull(pregnancyInfo) || Objects.isNull(pregnancyInfo.getLastMenstrualPeriod())
                || !isOpenPregnancy(pregnancyInfo, zoneOffset)) {
            return false;
        }
        LocalDate lmpDay = toLocalDate(pregnancyInfo.getLastMenstrualPeriod(), zoneOffset);
        LocalDate windowEnd = lmpDay.plusMonths(Constants.INT_FOUR);
        return memberAncRecords.stream()
                .anyMatch(anc -> isVisitOnLocalDays(anc.visitDate(), lmpDay, windowEnd, zoneOffset));
    }

    private static boolean isOpenPregnancy(PregnancyInfo pregnancyInfo, ZoneOffset zoneOffset) {
        if (Objects.nonNull(pregnancyInfo.getDateOfDelivery())) {
            return false;
        }
        if (Objects.isNull(pregnancyInfo.getEstimatedDeliveryDate())) {
            return true;
        }
        LocalDate staleCutoff = LocalDate.now(zoneOffset).minusDays(Constants.INT_FORTY_FIVE);
        return toLocalDate(pregnancyInfo.getEstimatedDeliveryDate(), zoneOffset).isAfter(staleCutoff);
    }

    private static boolean isVisitOnLocalDays(Date visitDate, LocalDate startDay, LocalDate endDay,
                                              ZoneOffset zoneOffset) {
        if (Objects.isNull(visitDate)) {
            return false;
        }
        LocalDate visitDay = toLocalDate(visitDate, zoneOffset);
        return !visitDay.isBefore(startDay) && !visitDay.isAfter(endDay);
    }

    private static LocalDate toLocalDate(Date instant, ZoneOffset zoneOffset) {
        return instant.toInstant().atOffset(zoneOffset).toLocalDate();
    }

    private static Instant parseUtcInstant(String utcIso) {
        return LocalDateTime.parse(utcIso, SK_DASHBOARD_UTC_FORMAT).toInstant(ZoneOffset.UTC);
    }

    private static String formatUtcInstant(Instant instant) {
        return SK_DASHBOARD_UTC_FORMAT.format(LocalDateTime.ofInstant(instant, ZoneOffset.UTC));
    }

    /**
     * Inclusive calendar days of a dashboard range, plus the one-day-wider FHIR search strings that
     * make sure a visit on those days is fetched before the local-day filter. Visit instants are
     * converted with {@code zoneOffset}, the same conversion as {@code datetime(visitDate, 'localtime')}.
     */
    private record LocalDateWindow(LocalDate startDay, LocalDate endDay, ZoneOffset zoneOffset,
                                   Instant rangeStart, Instant rangeEnd) {

        /**
         * Preset ranges ({@code today}, {@code yesterday}, {@code this week}, {@code this month}).
         * Their bounds are already the caller's local-day instants, so the inclusive days are those
         * instants' dates in {@code offset}.
         */
        private static LocalDateWindow fromUtcRange(Map<String, String> utcRange, String offset) {
            ZoneOffset zone = ZoneOffset.of(offset);
            Instant start = parseUtcInstant(utcRange.get(Constants.START_DATE));
            Instant end = parseUtcInstant(utcRange.get(Constants.END_DATE));
            return new LocalDateWindow(start.atOffset(zone).toLocalDate(), end.atOffset(zone).toLocalDate(),
                    zone, start, end);
        }

        /**
         * Custom ranges. The client sends each selected day as a UTC timestamp, and the mobile
         * dashboard keeps that string's date prefix ({@code take(10)}). Those UTC dates are the
         * inclusive days. Using the end-of-day UTC instant's date in a positive offset would roll
         * the end day forward and count the whole of the next local day.
         */
        private static LocalDateWindow fromSelectedCalendarDates(Map<String, String> utcRange, String offset) {
            ZoneOffset zone = ZoneOffset.of(offset);
            Instant start = parseUtcInstant(utcRange.get(Constants.START_DATE));
            Instant end = parseUtcInstant(utcRange.get(Constants.END_DATE));
            return new LocalDateWindow(start.atOffset(ZoneOffset.UTC).toLocalDate(),
                    end.atOffset(ZoneOffset.UTC).toLocalDate(), zone, start, end);
        }

        private boolean contains(Date instant) {
            return isVisitOnLocalDays(instant, startDay, endDay, zoneOffset);
        }

        private Map<String, String> widenedSearchRange() {
            Map<String, String> widened = new HashMap<>();
            widened.put(Constants.START_DATE, formatUtcInstant(rangeStart.minus(1, ChronoUnit.DAYS)));
            widened.put(Constants.END_DATE, formatUtcInstant(rangeEnd.plus(1, ChronoUnit.DAYS)));
            return widened;
        }
    }

    /**
     * Lightweight, in-memory analogue of the mobile app's {@code MemberAssessmentHistoryEntity} row,
     * used only to compute SK App Dashboard counts without pulling in the full
     * {@code AssessmentHistoryItemDTO} pipeline.
     */
    private record SkAssessmentRecord(String encounterId, String memberId, String serviceType, Date visitDate,
                                      List<String> customStatus, boolean referred, String practitionerId,
                                      String relatedPersonId, String pregnancyEpisodeId) {
    }

    /** A pregnancy-outcome encounter, before its delivery-date observation is joined. */
    private record OutcomeVisit(String encounterId, String memberId, String episodeId, Date visitDate) {
    }

    /** The latest pregnancy-outcome visit for one episode, with that visit's delivery date. */
    private record EpisodeDelivery(String episodeId, Date visitDate, Date deliveryDate) {
    }
}
