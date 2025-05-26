package com.mdtlabs.coreplatform.fhirmapper.hiv.service.impl;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.hl7.fhir.r4.model.Annotation;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.DiagnosticReport;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.ResourceType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DiagnosisDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HIVMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HIVMedicalReviewSummaryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HIVScreeningDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HIVScreeningSummaryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HIVStatusDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.LabTestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ObservationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.OpportunisticInfectionsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ViralLoadDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.hiv.service.HIVService;
import com.mdtlabs.coreplatform.fhirmapper.labtest.service.InvestigationService;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;
import com.mdtlabs.coreplatform.fhirmapper.prescription.service.PrescriptionRequestService;

/**
 * <p>
 * This class implements the {@link HIVService} interface and provides methods for handling HIV-related operations.
 * It includes methods for creating and retrieving HIV screenings, medical reviews, CD4 details, and opportunistic infections.
 * </p>
 *
 * @author Jayarathinam P
 * Created on May 06, 2025.
 */
@Service
public class HIVServiceImpl implements HIVService {

    private final FhirUtils fhirUtils;

    private final RestApiUtil restApiUtil;

    private final PatientService patientService;

    private final FhirAssessmentMapper fhirAssessmentMapper;

    private final PrescriptionRequestService prescriptionService;

    private final InvestigationService investigationService;

    @Value("${app.fhir-server-url}")
    private String fhirServerUrl;

    @Value("${app.viral-test-interval}")
    private int viralTestInterval;

    public HIVServiceImpl(FhirUtils fhirUtils, RestApiUtil restApiUtil, PatientService patientService,
                          FhirAssessmentMapper fhirAssessmentMapper, PrescriptionRequestService prescriptionService, InvestigationService investigationService) {
        this.fhirUtils = fhirUtils;
        this.restApiUtil = restApiUtil;
        this.patientService = patientService;
        this.fhirAssessmentMapper = fhirAssessmentMapper;
        this.prescriptionService = prescriptionService;
        this.investigationService = investigationService;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> createScreening(HIVScreeningDTO hivScreeningDTO) {
        fhirUtils.initiateCodesMap();
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);

        String encounterType = Constants.HIV_MEDICAL_SCREENING;
        String entryPoint = Constants.HIV_ENTRY_POINT;
        if (hivScreeningDTO.getScreeningType().equalsIgnoreCase(Constants.EMTCT_HIV_MEDICAL_SCREENING)) {
            encounterType =  Constants.EMTCT_HIV_MEDICAL_SCREENING;
            entryPoint = Constants.EMTCT_HIV_ENTRY_POINT;
        }
        //Create Patient
        patientService.setPatientReferenceInEncounterDetails(hivScreeningDTO.getEncounter(), bundle);
        String encounterId = patientService.createOrUpdateMedicalReviewEncounter(hivScreeningDTO.getId(),
                hivScreeningDTO.getEncounter(), encounterType, null, bundle);
        hivScreeningDTO.setId(encounterId);

        String urlSign = StringUtil.concatString(String.valueOf(ResourceType.Observation), Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL);
        Observation observation = fhirAssessmentMapper.setObservation(hivScreeningDTO.getEncounter(),
                Constants.HIV_SCREENING_DETAILS, Constants.HIV_SCREENING_DETAILS);

        hivEligibilityCriteria(hivScreeningDTO, bundle, observation);
        hivTestCreation(hivScreeningDTO, bundle, observation, entryPoint);

        boolean isHivPositive = (Constants.REACTIVE.equalsIgnoreCase(hivScreeningDTO.getHbsAGTest()) &&
                Constants.REACTIVE.equalsIgnoreCase(hivScreeningDTO.getA1TestResult()) &&
                Constants.REACTIVE.equalsIgnoreCase(hivScreeningDTO.getA2TestResult())) ||
                (Constants.REACTIVE.equalsIgnoreCase(hivScreeningDTO.getA1TestResult()) &&
                        Constants.REACTIVE.equalsIgnoreCase(hivScreeningDTO.getA2TestResult()) &&
                        Constants.REACTIVE.equalsIgnoreCase(hivScreeningDTO.getA3TestResult()));

        fhirAssessmentMapper.createVitalObservation(bundle,
                hivScreeningDTO.getEncounter(),
                Constants.IS_HIV_TESTED_POSITIVE,
                isHivPositive,
                hivScreeningDTO.getEncounter().getPatientReference());

        fhirAssessmentMapper.createObservationComponent(isHivPositive,
                Constants.IS_HIV_TESTED_POSITIVE,
                observation.getComponent());
        
        fhirAssessmentMapper.createVitalObservation(bundle, hivScreeningDTO.getEncounter(), Constants.WEIGHT,
                hivScreeningDTO.getWeight(), hivScreeningDTO.getEncounter().getPatientReference());
        fhirAssessmentMapper.createVitalObservation(bundle, hivScreeningDTO.getEncounter(), Constants.HEIGHT,
                hivScreeningDTO.getHeight(), hivScreeningDTO.getEncounter().getPatientReference());
        fhirAssessmentMapper.createVitalObservation(bundle, hivScreeningDTO.getEncounter(), Constants.BMI,
                hivScreeningDTO.getBmi(), hivScreeningDTO.getEncounter().getPatientReference());
        fhirAssessmentMapper.createVitalObservation(bundle, hivScreeningDTO.getEncounter(), Constants.SP_CVD_RISK,
                hivScreeningDTO.getCvdRisk(), hivScreeningDTO.getEncounter().getPatientReference());

        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getHeight(),
                Constants.HEIGHT, observation.getComponent(), Constants.CM);
        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getWeight(),
                Constants.WEIGHT, observation.getComponent(), Constants.KG);
        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getBmi(),
                Constants.BMI, observation.getComponent(), Constants.KGM2);
        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getCvdRisk(),
                Constants.SP_CVD_RISK, observation.getComponent());

        if (!Objects.isNull(hivScreeningDTO.getClinicalNotes())) {
            Observation observationNotes = fhirAssessmentMapper.createNotes(Constants.CLINICAL_NOTES,
                    hivScreeningDTO.getClinicalNotes(), hivScreeningDTO.getEncounter());
            fhirAssessmentMapper.addObservationToBundle(observationNotes, bundle,
                    hivScreeningDTO.getEncounter().getProvenance());
        }

        fhirUtils.setBundle(urlSign, StringUtil.concatString(Constants.FHIR_BASE_URL), Bundle.HTTPVerb.POST,
                observation, bundle, hivScreeningDTO.getEncounter().getProvenance());
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }

        Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        Map<String, String> responseMap = new HashMap<>();
        responseMap.put(Constants.KEY_ENCOUNTER_ID, Objects.nonNull(response.get(String.valueOf(ResourceType.Encounter)))
                && !response.get(String.valueOf(ResourceType.Encounter)).isEmpty()
                ? response.get(String.valueOf(ResourceType.Encounter)).getFirst()
                : fhirUtils.getIdFromReference(hivScreeningDTO.getId()));
        responseMap.put(Constants.KEY_PATIENT_REFERENCE,
                Objects.nonNull(response.get(Constants.FHIR_RESOURCE_PATIENT)) &&
                        !response.get(Constants.FHIR_RESOURCE_PATIENT).isEmpty() ?
                        response.get(Constants.FHIR_RESOURCE_PATIENT).getFirst() :
                        fhirUtils.getIdFromReference(hivScreeningDTO.getEncounter().getPatientReference()));
        return responseMap;

    }

    /**
     * This method is used to create HIV eligibility criteria observations.
     *
     * @param hivScreeningDTO The HIV screening details.
     * @param bundle          The FHIR bundle to which the observations will be added.
     * @param observation     The observation object to which the components will be added.
     */
    private void hivEligibilityCriteria(HIVScreeningDTO hivScreeningDTO, Bundle bundle, Observation observation) {
        Observation hivHistory = fhirAssessmentMapper.createSignsObservation(hivScreeningDTO.getHistoryList(),
                hivScreeningDTO.getEncounter(), Constants.HIV_HISTORY, null);
        if (Objects.nonNull(hivHistory)) {
            fhirAssessmentMapper.addObservationToBundle(hivHistory, bundle, hivScreeningDTO.getEncounter().getProvenance());
        }
        Observation hivPopulationType = fhirAssessmentMapper.createSignsObservation(hivScreeningDTO.getPopulationTypeList(),
                hivScreeningDTO.getEncounter(), Constants.HIV_POPULATION_TYPE, null);
        if (Objects.nonNull(hivPopulationType)) {
            fhirAssessmentMapper.addObservationToBundle(hivPopulationType, bundle, hivScreeningDTO.getEncounter().getProvenance());
            fhirAssessmentMapper.createVitalObservation(bundle, hivScreeningDTO.getEncounter(), Constants.HIV_POPULATION_TYPE,
                    StringUtil.getCommaSeparatedValues(hivScreeningDTO.getPopulationTypeList()), hivScreeningDTO.getEncounter().getPatientReference());
        }

        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getOtherPopulationType(), Constants.OTHER_POPULATION_TYPE,
                observation.getComponent());
        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getIsHIVTestedBefore(), Constants.IS_HIV_TESTED_BEFORE,
                observation.getComponent());
        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getHivTestDuration(), Constants.HIV_TEST_DURATION,
                observation.getComponent());
        fhirAssessmentMapper.createVitalObservation(bundle, hivScreeningDTO.getEncounter(), Constants.EXPECTED_DATE_OF_DELIVERY,
                hivScreeningDTO.getExpectedDateOfDelivery(), hivScreeningDTO.getEncounter().getPatientReference());
        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getExpectedDateOfDelivery(),
                Constants.EXPECTED_DATE_OF_DELIVERY, observation.getComponent());
        fhirAssessmentMapper.createVitalObservation(bundle, hivScreeningDTO.getEncounter(), Constants.LAST_MENSTRUAL_PERIOD,
                hivScreeningDTO.getLastMenstrualPeriod(), hivScreeningDTO.getEncounter().getPatientReference());
        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getLastMenstrualPeriod(),
                Constants.LAST_MENSTRUAL_PERIOD, observation.getComponent());
        if (Objects.nonNull(hivScreeningDTO.getGestationalInWeeks())) {
            fhirAssessmentMapper.createVitalObservation(bundle, hivScreeningDTO.getEncounter(), Constants.GESTATIONAL_IN_WEEKS,
                    hivScreeningDTO.getGestationalInWeeks(), hivScreeningDTO.getEncounter().getPatientReference());
            fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getGestationalInWeeks(),
                    Constants.GESTATIONAL_IN_WEEKS, observation.getComponent());
        }
    }

    /**
     * This method is used to create HIV test observations.
     *
     * @param hivScreeningDTO The HIV screening details.
     * @param bundle          The FHIR bundle to which the observations will be added.
     * @param observation     The observation object to which the components will be added.
     */
    private void hivTestCreation(HIVScreeningDTO hivScreeningDTO, Bundle bundle, Observation observation, String entryPoint) {
        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getA1TestResult(), Constants.HIV_A1_TEST_RESULT,
                observation.getComponent());
        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getA2TestResult(), Constants.HIV_A2_TEST_RESULT,
                observation.getComponent());
        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getA3TestResult(), Constants.HIV_A3_TEST_RESULT,
                observation.getComponent());
        fhirAssessmentMapper.createVitalObservation(bundle, hivScreeningDTO.getEncounter(), entryPoint,
                hivScreeningDTO.getEntryPoint(), hivScreeningDTO.getEncounter().getPatientReference());
        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getEntryPoint(),
                entryPoint, observation.getComponent());
        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getHivSyphilisDuoTest(),
                Constants.HIV_SYPHILLIS_DUO_TEST, observation.getComponent());
        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getHbsAGTest(),
                Constants.HBSAG_TEST, observation.getComponent());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public HIVScreeningSummaryDTO screeningDetail(RequestDTO requestDTO) {
        fhirUtils.initiateCodesMap();
        Bundle bundle = fhirAssessmentMapper.getEncounterDetails(requestDTO.getEncounterId(), Boolean.TRUE);
        HIVScreeningSummaryDTO hivScreeningSummaryDTO = new HIVScreeningSummaryDTO();
        hivScreeningSummaryDTO.setEligibilities(new HashMap<>());
        hivScreeningSummaryDTO.setId(fhirUtils.getIdFromHistoryUrl(requestDTO.getEncounterId()));
        bundle.getEntry().forEach(entry -> {
            ResourceType resourceType = entry.getResource().getResourceType();
            if (ResourceType.Observation.equals(resourceType)) {
                Observation observation = (Observation) entry.getResource();
                observation.getIdentifier().forEach(identifier -> {
                            if (FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL.equals(identifier.getSystem())) {
                                switch (identifier.getValue()) {
                                    case Constants.HIV_SCREENING_DETAILS:
                                        setScreeningDetailsFromObservationComponent(observation, hivScreeningSummaryDTO);
                                        break;
                                    case Constants.HIV_HISTORY:
                                        hivScreeningSummaryDTO.getEligibilities().put(Constants.SYMPTOMS, getSignsFromObservation(observation));
                                        break;
                                    case Constants.HIV_POPULATION_TYPE:
                                        hivScreeningSummaryDTO.getEligibilities().put(Constants.HIV_POPULATION_TYPE, getSignsFromObservation(observation));
                                        break;
                                    case Constants.CLINICAL_NOTES:
                                        hivScreeningSummaryDTO.setClinicalNotes(observation.getValueCodeableConcept().getText());
                                        break;
                                    default:
                                        break;
                                }
                            }
                        }
                );
            } else if (ResourceType.Patient.equals(resourceType)) {
                Patient patient = (Patient) entry.getResource();
                hivScreeningSummaryDTO.setSummaryStatus(patientService.getSummaryStatus(patient, null, Boolean.TRUE, Boolean.FALSE));
            }
        });
        requestDTO.setType(Constants.HIV_REVIEW);
        hivScreeningSummaryDTO.setDiagnosis(patientService.getPatientDiagnosis(requestDTO, Boolean.FALSE, Boolean.TRUE));
        hivScreeningSummaryDTO.setPrescriptions(prescriptionService.getPrescriptionsByEncounter(requestDTO.getEncounterId(), requestDTO.getPatientReference()));
        hivScreeningSummaryDTO.setInvestigations(investigationService.getInvestigationsByEncounter(requestDTO.getEncounterId(), requestDTO.getPatientReference()));
        return hivScreeningSummaryDTO;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ObservationDTO> getCD4Details(RequestDTO requestDTO) {
        String identiferValue = (Objects.nonNull(requestDTO.getIsCD4()) && Boolean.TRUE.equals(requestDTO.getIsCD4())) ?
                Constants.CD4 : Constants.CD4_PERCENTAGE;
        String url = String.format(Constants.PATIENT_CD4_HISTORY,
                StringUtil.concatString(FhirIdentifierConstants.LAB_TEST_KEY_NAME_URL, Constants.VERTICAL_BAR,identiferValue), requestDTO.getPatientReference());
        Bundle bundle = restApiUtil.getBatchRequest(url);
        List<ObservationDTO> response = new ArrayList<>();
        for (Bundle.BundleEntryComponent bundleComponent : bundle.getEntry()) {
            ObservationDTO observationDTO = new ObservationDTO();
            Observation observation = (Observation) bundleComponent.getResource();
            observationDTO.setDateValue(observation.getIssued());
            Quantity valueQuantity = observation.getValueQuantity();
            if ((Objects.nonNull(requestDTO.getIsCD4()) && Boolean.TRUE.equals(requestDTO.getIsCD4()))) {
                observationDTO.setCd4(valueQuantity.getValue().doubleValue());
            } else {
                observationDTO.setCd4Percentage(valueQuantity.getValue().doubleValue());
            }
            response.add(observationDTO);
        }
        return response;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public OpportunisticInfectionsDTO getOpportunisticInfections(RequestDTO requestDTO) {
        OpportunisticInfectionsDTO opportunisticInfectionsDTO = new OpportunisticInfectionsDTO();
        Bundle opprtunisticInfectionObservation = fhirAssessmentMapper.getPatientBasicDetails(requestDTO.getMemberId(),
                Constants.OPPORTUNISTIC_INFECTION_LIST);
        opprtunisticInfectionObservation.getEntry().stream()
                .map(Bundle.BundleEntryComponent::getResource)
                .filter(resource -> resource instanceof Observation)
                .map(resource -> (Observation) resource)
                .forEach(observation -> {
                    switch (observation.getCode().getText()) {
                        case Constants.TB_PREVENTIVE_TREATMENT:
                            opportunisticInfectionsDTO.setTbPreventiveDateRange
                                    (getOpportunisticInfectionsDateRange(observation));
                            break;
                        case Constants.COTRIMOXAZOLE:
                            opportunisticInfectionsDTO.setCotrimoxazoleDateRange
                                    (getOpportunisticInfectionsDateRange(observation));
                            break;
                        case Constants.TB_TREATMENT:
                            opportunisticInfectionsDTO.setTbTreatmentDateRange
                                    (getOpportunisticInfectionsDateRange(observation));
                            break;
                        case Constants.CRYPTOCOCCAL_MENINGITIS:
                            opportunisticInfectionsDTO.setCryptococcalMeningitisDateRange
                                    (getOpportunisticInfectionsDateRange(observation));
                            break;
                    }
                });
        return opportunisticInfectionsDTO;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> createHIVMedicalReview(HIVMedicalReviewDTO hivMedicalReviewDTO) {
        fhirUtils.initiateCodesMap();
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        String encounterType = Constants.HIV_MEDICAL_REVIEW;
        if (hivMedicalReviewDTO.getMedicalReviewType().equalsIgnoreCase(Constants.EMTCT_HIV_MEDICAL_REVIEW)) {
            encounterType =  Constants.EMTCT_HIV_MEDICAL_REVIEW;
            hivMedicalReviewDTO.getEncounter().setType(encounterType);
        }
        hivMedicalReviewDTO.getEncounter().setDiagnosisType(encounterType);
        //Create Patient
        patientService.setPatientReferenceInEncounterDetails(hivMedicalReviewDTO.getEncounter(), bundle);
        String encounterId = patientService.createOrUpdateMedicalReviewEncounter(hivMedicalReviewDTO.getId(),
                hivMedicalReviewDTO.getEncounter(), encounterType, null, bundle);
        hivMedicalReviewDTO.setId(encounterId);
        String urlSign = StringUtil.concatString(String.valueOf(ResourceType.Observation), Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL);
        Observation observation = fhirAssessmentMapper.setObservation(hivMedicalReviewDTO.getEncounter(), Constants.HIV_MEDICAL_REVIEW, Constants.HIV_MEDICAL_REVIEW);
        // Core Observations
        createVitalObservations(bundle, hivMedicalReviewDTO, observation);
        // Additional Signs and Exams
        addPresentingComplaints(hivMedicalReviewDTO, bundle);
        addSystemicExaminations(hivMedicalReviewDTO, bundle);
        addObstetricExaminations(hivMedicalReviewDTO, bundle);
        addComorbidities(hivMedicalReviewDTO, bundle);
        recordHivStatusObservation(hivMedicalReviewDTO, observation);
        recordOpportunisticInfectionObservation(hivMedicalReviewDTO, bundle);

        fhirUtils.setBundle(urlSign, StringUtil.concatString(Constants.FHIR_BASE_URL), Bundle.HTTPVerb.POST,
                observation, bundle, hivMedicalReviewDTO.getEncounter().getProvenance());
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirServerUrl,
                restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        Map<String, List<String>> response = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        Map<String, String> responseMap = new HashMap<>();
        responseMap.put(Constants.KEY_ENCOUNTER_ID, Objects.nonNull(response.get(String.valueOf(ResourceType.Encounter)))
                && !response.get(String.valueOf(ResourceType.Encounter)).isEmpty()
                ? response.get(String.valueOf(ResourceType.Encounter)).getFirst()
                : fhirUtils.getIdFromReference(hivMedicalReviewDTO.getId()));
        responseMap.put(Constants.KEY_PATIENT_REFERENCE,
                Objects.nonNull(response.get(Constants.FHIR_RESOURCE_PATIENT)) &&
                        !response.get(Constants.FHIR_RESOURCE_PATIENT).isEmpty() ?
                        response.get(Constants.FHIR_RESOURCE_PATIENT).getFirst() :
                        fhirUtils.getIdFromReference(hivMedicalReviewDTO.getEncounter().getPatientReference()));
        return responseMap;
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public HIVMedicalReviewSummaryDTO getMedicalReviewDetails(String id, String patientReference) {
        fhirUtils.initiateCodesMap();
        Bundle bundle = fhirAssessmentMapper.getEncounterDetails(id, Boolean.TRUE);
        List<DiagnosisDTO.DiseaseDTO> diseases = new ArrayList<>();
        HIVMedicalReviewSummaryDTO hivMedicalReviewSummaryDTO = new HIVMedicalReviewSummaryDTO();
        hivMedicalReviewSummaryDTO.setId(fhirUtils.getIdFromHistoryUrl(id));
        bundle.getEntry().forEach(entry -> {
            ResourceType resourceType = entry.getResource().getResourceType();
            if (ResourceType.Encounter.equals(resourceType)) {
                Encounter encounter = (Encounter) entry.getResource();
                encounter.getIdentifier().forEach(identifier -> {
                    if (FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL.equals(identifier.getSystem()) && !Objects.isNull(identifier.getValue())) {
                        hivMedicalReviewSummaryDTO.setPatientStatus(Constants.PATIENT_STATUS_DISPLAY_NAMES.get(identifier.getValue().toLowerCase()));
                    }
                });
            } else if (ResourceType.Observation.equals(resourceType)) {
                Observation observation = (Observation) entry.getResource();
                observation.getIdentifier().forEach(identifier -> {
                    if (FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL.equals(identifier.getSystem())) {
                        fetchVitalObservations(identifier, observation, hivMedicalReviewSummaryDTO);
                    }
                    if (FhirIdentifierConstants.VITALS_TYPE_SYSTEM_URL.equals(identifier.getSystem()) &&
                            identifier.getValue().equals(Constants.ANC_VISIT_NUMBER)) {
                        hivMedicalReviewSummaryDTO.setAncVisitNumber(observation.getValueIntegerType().getValue());
                    }
                });
            } else if (ResourceType.Patient.equals(resourceType)) {
                Patient patient = (Patient) entry.getResource();
                hivMedicalReviewSummaryDTO.setSummaryStatus(patientService.getSummaryStatus(patient,null, Boolean.TRUE, Boolean.FALSE));
            }
        });

        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPatientReference(patientReference);
        requestDTO.setType(Constants.HIV_REVIEW);
        hivMedicalReviewSummaryDTO.setDiagnosis(patientService.getPatientDiagnosis(requestDTO, Boolean.FALSE, Boolean.TRUE));
        hivMedicalReviewSummaryDTO.setPrescriptions(prescriptionService.getPrescriptionsByEncounter(id, patientReference));
        hivMedicalReviewSummaryDTO.setInvestigations(investigationService.getInvestigationsByEncounter(id, patientReference));
        return hivMedicalReviewSummaryDTO;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<ViralLoadDTO> getViralLoads(RequestDTO requestDTO) {
        Date lastMenstrualPeriod = getLastMenstrualPeriod(requestDTO.getMemberReference());
        List<LabTestDTO> labTestDTOList = investigationService.getInvestigationByNames(requestDTO,
                List.of(Constants.VIRAL_LOAD));
        List<ViralLoadDTO> viralLoads = new ArrayList<>();
        int count = Constants.ZERO;
        for (LabTestDTO labTestDTO: labTestDTOList) {
            if (lastMenstrualPeriod.before(labTestDTO.getTestedOn()) && (count < Constants.FIVE)) {
                ViralLoadDTO viralLoad = new ViralLoadDTO();
                viralLoad.setResult(labTestDTO.getLabTestResults().getFirst().getValue());
                viralLoad.setCollectionDate(labTestDTO.getTestedOn());
                viralLoad.setGestationAtCollection(calculateGestationalAgeInWeeks(lastMenstrualPeriod,
                        viralLoad.getCollectionDate()));
                viralLoads.add(viralLoad);
                count++;
            }
        }
        return viralLoads;
    }

    /**
     * <p>
     * This method calculates the gestational age in weeks based on the last menstrual period and collection date.
     * </p>
     *
     * @param lastMenstrualPeriod The date of the last menstrual period
     * @param collectionDate The date of the collection
     * @return The gestational age in weeks as a string
     */
    private String calculateGestationalAgeInWeeks(Date lastMenstrualPeriod, Date collectionDate) {
        long gestationalAgeInms = collectionDate.getTime() - lastMenstrualPeriod.getTime();
        long gestationalAgeInWeeks = gestationalAgeInms / Constants.MILLISECOND_TO_WEEKS;
        return gestationalAgeInWeeks == Constants.ONE ?
                StringUtil.concatString(String.valueOf(gestationalAgeInWeeks), Constants.EMPTY_SPACE,Constants.WEEK) :
                StringUtil.concatString(String.valueOf(gestationalAgeInWeeks), Constants.EMPTY_SPACE,Constants.WEEKS) ;
    }

    /**
     * <p>
     * This method is used to get the last menstrual period date.
     * </p>
     *
     * @param memberReference The member reference
     * @return The last menstrual period date
     */
    private Date getLastMenstrualPeriod(String memberReference) {
        String url = String.format(Constants.PATIENT_VITAL_OBSERVATION_LIST_PARAMS, FhirIdentifierConstants.VITALS_TYPE_SYSTEM_URL,
                Constants.LAST_MENSTRUAL_PERIOD, StringUtil.concatString(ResourceType.RelatedPerson.toString(),
                        Constants.FORWARD_SLASH, memberReference));
        Bundle bundle = restApiUtil.getBatchRequest(url);
        Observation observation = (Observation) bundle.getEntry().getFirst().getResource();
        return observation.getValueDateTimeType().getValue();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, Boolean> isViralLoadTestRecommended(RequestDTO requestDTO) {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.MONTH, -viralTestInterval);
        Date sixMonthsAgo = calendar.getTime();
        String fromDateString = new SimpleDateFormat(Constants.FHIR_SEARCH_DATE_FORMAT).format(sixMonthsAgo);
        String encounterUrl = String.format(Constants.LATEST_DIAGNOSTIC_REPORT, FhirIdentifierConstants.LAB_TEST_KEY_NAME_URL,
                Constants.VIRAL_LOAD, requestDTO.getPatientReference(), String.join(Constants.COMMA,
                        List.of(Constants.FINAL_STATUS, Constants.REGISTERED_STATUS)), fromDateString);
        Bundle investigationBundle = restApiUtil.getBatchRequest(encounterUrl);
        Map<String, Boolean> response = new HashMap<>();
        boolean isViralLoadTestRecommended;
        if (Objects.isNull(investigationBundle) || investigationBundle.getEntry().isEmpty()) {
            isViralLoadTestRecommended = true;
        } else {
            isViralLoadTestRecommended = investigationBundle.getEntry().stream()
                    .noneMatch(resource -> resource.getResource() instanceof DiagnosticReport);
        }
        response.put(Constants.IS_VIRAL_LOAD_TEST_RECOMMENDED, isViralLoadTestRecommended);
        return response;
    }

    /**
     * <p>
     *     * This method is used to set the screening details from the observation component.
     * </p>
     *
     * @param identifier - The identifier of the observation
     * @param observation -    The observation object
     * @param hivMedicalReviewSummaryDTO - The HIVMedicalReviewSummaryDTO object to set the details
     */
    private void fetchVitalObservations(Identifier identifier, Observation observation, HIVMedicalReviewSummaryDTO hivMedicalReviewSummaryDTO) {
        switch (identifier.getValue()) {
            case Constants.PRESENTING_COMPLAINTS:
                hivMedicalReviewSummaryDTO.setPresentingComplaints(getSignsFromObservation(observation));
                hivMedicalReviewSummaryDTO.setPresentingComplaintsNotes(
                        !(observation.getNote().isEmpty()) ? observation.getNote().getFirst().getText() :
                                null);
                break;
            case Constants.SYSTEMIC_EXAMINATIONS:
                hivMedicalReviewSummaryDTO.setSystemicExaminations(getSystemicExaminationsFromObservation(observation));
                break;
            case Constants.OBSTETRIC_EXAMINATION:
                hivMedicalReviewSummaryDTO.setObstetricExaminations(getSystemicExaminationsFromObservation(observation));
                hivMedicalReviewSummaryDTO.setObstetricExaminationNotes(
                        !(observation.getNote().isEmpty()) ? observation.getNote().getFirst().getText() :
                                null);
                break;
            case Constants.COMORBIDITIES_COINFECTIONS:
                hivMedicalReviewSummaryDTO.setComorbiditiesCoinfections(getSignsFromObservation(observation));
                hivMedicalReviewSummaryDTO.setComorbiditiesCoinfectionsNotes(!(observation.getNote().isEmpty()) ?
                        observation.getNote().getFirst().getText() : null);
                break;
            case Constants.CLINICAL_NOTES:
                hivMedicalReviewSummaryDTO.setClinicalNotes(observation.getValueCodeableConcept().getText());
                break;
            default:
                break;
        }
    }

    /**
     * This method is used to save vital observation of HIV.
     *
     * @param bundle The Bundle object containing the observation details
     * @param hivMedicalReviewDTO The HIVMedicalReviewDTO object containing the medical review details
     * @param observation The Observation object
     */
    private void createVitalObservations(Bundle bundle, HIVMedicalReviewDTO hivMedicalReviewDTO, Observation observation) {
        fhirAssessmentMapper.createVitalObservation(bundle, hivMedicalReviewDTO.getEncounter(), Constants.HIV_FLOW_TYPE,
                hivMedicalReviewDTO.getEncounter().getType(), hivMedicalReviewDTO.getEncounter().getPatientReference()); // IMR or CMR

        fhirAssessmentMapper.createVitalObservation(bundle, hivMedicalReviewDTO.getEncounter(), Constants.ART_CODE,
                hivMedicalReviewDTO.getArtCode(), hivMedicalReviewDTO.getEncounter().getPatientReference());
        fhirAssessmentMapper.createObservationComponent(hivMedicalReviewDTO.getArtCode(),
                Constants.ART_CODE, observation.getComponent());

        if (hivMedicalReviewDTO.getAncRegNumber() > Constants.ZERO) {
            fhirAssessmentMapper.createVitalObservation(bundle, hivMedicalReviewDTO.getEncounter(), Constants.ANC_REG_NUMBER,
                    hivMedicalReviewDTO.getAncRegNumber(), hivMedicalReviewDTO.getEncounter().getPatientReference());
            fhirAssessmentMapper.createObservationComponent(hivMedicalReviewDTO.getAncRegNumber(),
                    Constants.ANC_REG_NUMBER, observation.getComponent());
        }

        if (hivMedicalReviewDTO.getEncounter().getType().equalsIgnoreCase(Constants.EMTCT_HIV_MEDICAL_REVIEW)) {
            fhirAssessmentMapper.createVitalObservation(bundle, hivMedicalReviewDTO.getEncounter(), Constants.ANC_VISIT_NUMBER,
                    hivMedicalReviewDTO.getEncounter().getVisitNumber(), hivMedicalReviewDTO.getEncounter().getPatientReference());
            if (!checkObservationByVitalType(Constants.EMTCT_ENROLL_DATE, hivMedicalReviewDTO.getEncounter().getMemberId())) {
                fhirAssessmentMapper.createVitalObservation(bundle, hivMedicalReviewDTO.getEncounter(), Constants.EMTCT_ENROLL_DATE,
                        new Date(), hivMedicalReviewDTO.getEncounter().getPatientReference());
                fhirAssessmentMapper.createObservationComponent(new Date(), Constants.EMTCT_ENROLL_DATE, observation.getComponent());
            }
        }

        fhirAssessmentMapper.createVitalObservation(bundle, hivMedicalReviewDTO.getEncounter(), Constants.IS_HIV_TESTED_POSITIVE,
                Boolean.TRUE, hivMedicalReviewDTO.getEncounter().getPatientReference());
        fhirAssessmentMapper.createObservationComponent(Boolean.TRUE,Constants.IS_HIV_TESTED_POSITIVE, observation.getComponent());

        fhirAssessmentMapper.createVitalObservation(bundle, hivMedicalReviewDTO.getEncounter(), Constants.WEIGHT,
                hivMedicalReviewDTO.getWeight(), hivMedicalReviewDTO.getEncounter().getPatientReference());
        fhirAssessmentMapper.createObservationComponent(hivMedicalReviewDTO.getWeight(),
                Constants.WEIGHT, observation.getComponent(), Constants.KG);

        fhirAssessmentMapper.createVitalObservation(bundle, hivMedicalReviewDTO.getEncounter(), Constants.WHO_CLINICAL_STAGE,
                hivMedicalReviewDTO.getClinicalStage(), hivMedicalReviewDTO.getEncounter().getPatientReference());
        fhirAssessmentMapper.createObservationComponent(hivMedicalReviewDTO.getClinicalStage(),
                Constants.WHO_CLINICAL_STAGE, observation.getComponent());

        fhirAssessmentMapper.createVitalObservation(bundle, hivMedicalReviewDTO.getEncounter(), Constants.EMTCT_VISIT_STATUS,
                hivMedicalReviewDTO.getEmtctVisitStatus(), hivMedicalReviewDTO.getEncounter().getPatientReference());
        fhirAssessmentMapper.createObservationComponent(hivMedicalReviewDTO.getEmtctVisitStatus(),
                Constants.EMTCT_VISIT_STATUS, observation.getComponent());

        if (!Objects.isNull(hivMedicalReviewDTO.getClinicalNotes())) {
            Observation observationNotes = fhirAssessmentMapper.createNotes(Constants.CLINICAL_NOTES,
                    hivMedicalReviewDTO.getClinicalNotes(), hivMedicalReviewDTO.getEncounter());
            fhirAssessmentMapper.addObservationToBundle(observationNotes, bundle,
                    hivMedicalReviewDTO.getEncounter().getProvenance());
        }
    }

    /**
     * This method is used to add Presenting Complaints in Observation resource.
     *
     * @param dto The HIVMedicalReviewDTO object containing the presenting complaints details
     * @param bundle The Bundle object to which the observation will be added
     */
    private void addPresentingComplaints(HIVMedicalReviewDTO dto, Bundle bundle) {
        Observation obs = fhirAssessmentMapper.createSignsObservation(dto.getPresentingComplaints(),
                dto.getEncounter(), Constants.PRESENTING_COMPLAINTS, dto.getPresentingComplaintsNotes());
        if (Objects.nonNull(obs)) {
            fhirAssessmentMapper.addObservationToBundle(obs, bundle, dto.getEncounter().getProvenance());
        }
    }

    /**
     * This method is used to add Systemic Examinations in Observation resource.
     *
     * @param dto The HIVMedicalReviewDTO object containing the systemic examinations details
     * @param bundle The Bundle object to which the observation will be added
     */
    private void addSystemicExaminations(HIVMedicalReviewDTO dto, Bundle bundle) {
        if (Objects.isNull(dto.getSystemicExaminations()))
            return;
        Observation obs = fhirAssessmentMapper.setObservation(dto.getEncounter(), Constants.SYSTEMIC_EXAMINATIONS, Constants.SYSTEMIC_EXAMINATIONS);
        dto.getSystemicExaminations().forEach((k, v) -> fhirAssessmentMapper.createObservationComponent(v, k, obs.getComponent()));
        fhirAssessmentMapper.addObservationToBundle(obs, bundle, dto.getEncounter().getProvenance());
    }

    /**
     * This method is used to add Obstetric Examinations in Observation resource.
     *
     * @param dto The HIVMedicalReviewDTO object containing the obstetric examinations details
     * @param bundle The Bundle object to which the observation will be added
     */
    private void addObstetricExaminations(HIVMedicalReviewDTO dto, Bundle bundle) {
        if (Objects.isNull(dto.getObstetricExaminations()))
            return;
        Observation obs = fhirAssessmentMapper.setObservation(dto.getEncounter(), Constants.OBSTETRIC_EXAMINATION, Constants.OBSTETRIC_EXAMINATION);
        dto.getObstetricExaminations().forEach((k, v) -> fhirAssessmentMapper.createObservationComponent(v, k, obs.getComponent()));
        if (Objects.nonNull(dto.getObstetricExaminationNotes())) {
            obs.addNote(new Annotation().setText(dto.getObstetricExaminationNotes()));
        }
        fhirAssessmentMapper.addObservationToBundle(obs, bundle, dto.getEncounter().getProvenance());
    }

    /**
     * This method is used to add Comorbidities in Observation resource.
     *
     * @param dto The HIVMedicalReviewDTO object containing the comorbidities details
     * @param bundle The Bundle object to which the observation will be added
     */
    private void addComorbidities(HIVMedicalReviewDTO dto, Bundle bundle) {
        Observation obs = fhirAssessmentMapper.createSignsObservation(dto.getComorbiditiesCoinfections(),
                dto.getEncounter(), Constants.COMORBIDITIES_COINFECTIONS, dto.getComorbiditiesCoinfectionsNotes());
        if (obs != null) {
            fhirAssessmentMapper.addObservationToBundle(obs, bundle, dto.getEncounter().getProvenance());
        }
    }


    /**
     * <p>
     *     This method is used to record the HIV Status Observation
     * </p>
     * @param observation The Observation object to extract signs from
     * @param hivMedicalReviewDTO The HIVMedicalReviewDTO object containing the HIV status details
     * @return A list of signs extracted from the observation
     */
    private void recordHivStatusObservation(HIVMedicalReviewDTO hivMedicalReviewDTO, Observation observation) {
        HIVStatusDTO hivStatusDTO = hivMedicalReviewDTO.getHivStatus();
        fhirAssessmentMapper.createObservationComponent(hivStatusDTO.getPregnancyBreastfeedStatus(),
                Constants.PREGNANCY_BREAST_FEED_STATUS, observation.getComponent());
        fhirAssessmentMapper.createObservationComponent(hivStatusDTO.getTbStatus(), Constants.TB_STATUS,
                observation.getComponent());
        fhirAssessmentMapper.createObservationComponent(hivStatusDTO.getAhdStatus(), Constants.AHD_STATUS,
                observation.getComponent());
        fhirAssessmentMapper.createObservationComponent(hivStatusDTO.getDsdStatus(), Constants.DSD_STATUS,
                observation.getComponent());
        fhirAssessmentMapper.createObservationComponent(hivStatusDTO.getModel(), Constants.MODEL,
                observation.getComponent());
        fhirAssessmentMapper.createObservationComponent(hivStatusDTO.getLastMenstrualPeriod(), Constants.LAST_MENSTRUAL_PERIOD,
                observation.getComponent());
        fhirAssessmentMapper.createObservationComponent(hivStatusDTO.getGestationalInWeeks(), Constants.GESTATIONAL_IN_WEEKS,
                observation.getComponent());
        fhirAssessmentMapper.createObservationComponent(hivStatusDTO.getExpectedDateOfDelivery(), Constants.EXPECTED_DATE_OF_DELIVERY,
                observation.getComponent());
    }

    /**
     * <p>
     * This method is used to record the Opportunistic Infection Observation
     * </p>
     *
     * @param hivMedicalReviewDTO The HIVMedicalReviewDTO object containing the HIV status details
     * @param bundle The Bundle object to which the observation will be added
     */
    private void recordOpportunisticInfectionObservation(HIVMedicalReviewDTO hivMedicalReviewDTO, Bundle bundle) {
        EncounterDetailsDTO encounterDetailsDTO = hivMedicalReviewDTO.getEncounter();
        OpportunisticInfectionsDTO opportunisticInfectionsDTO = hivMedicalReviewDTO.getOpportunisticInfections();
        if (Objects.nonNull(opportunisticInfectionsDTO)) {// EMTCT Not having Opportunistic Infections
            OpportunisticInfectionsDTO.DatePeriod tbPreventiveDateRange = opportunisticInfectionsDTO.getTbPreventiveDateRange();
            if (Objects.nonNull(tbPreventiveDateRange)) {
                fhirAssessmentMapper.createVitalObservation(bundle, hivMedicalReviewDTO.getEncounter(), Constants.TB_PREVENTIVE_TREATMENT,
                        tbPreventiveDateRange.getStartDate(), tbPreventiveDateRange.getEndDate(), hivMedicalReviewDTO.getEncounter().getPatientReference());
                Observation tbPreventiveComponent = fhirAssessmentMapper.createOpportunisticInfectionComponent(tbPreventiveDateRange.getStartDate(), tbPreventiveDateRange.getEndDate(), encounterDetailsDTO,
                        Constants.TB_PREVENTIVE_TREATMENT);
                fhirAssessmentMapper.addObservationToBundle(tbPreventiveComponent, bundle, hivMedicalReviewDTO.getEncounter().getProvenance());
            }
            OpportunisticInfectionsDTO.DatePeriod cotrimoxazoleDateRange = opportunisticInfectionsDTO.getCotrimoxazoleDateRange();
            if (Objects.nonNull(cotrimoxazoleDateRange)) {
                fhirAssessmentMapper.createVitalObservation(bundle, hivMedicalReviewDTO.getEncounter(), Constants.COTRIMOXAZOLE,
                        cotrimoxazoleDateRange.getStartDate(), cotrimoxazoleDateRange.getEndDate(), hivMedicalReviewDTO.getEncounter().getPatientReference());
                Observation cotrimoxazoleComponent = fhirAssessmentMapper.createOpportunisticInfectionComponent(cotrimoxazoleDateRange.getStartDate(),
                        cotrimoxazoleDateRange.getEndDate(), encounterDetailsDTO, Constants.COTRIMOXAZOLE);
                fhirAssessmentMapper.addObservationToBundle(cotrimoxazoleComponent, bundle, hivMedicalReviewDTO.getEncounter().getProvenance());
            }
            OpportunisticInfectionsDTO.DatePeriod tbTreatmentDateRange = opportunisticInfectionsDTO.getTbTreatmentDateRange();
            if (Objects.nonNull(tbTreatmentDateRange)) {
                fhirAssessmentMapper.createVitalObservation(bundle, hivMedicalReviewDTO.getEncounter(), Constants.TB_TREATMENT,
                        tbTreatmentDateRange.getStartDate(), tbTreatmentDateRange.getEndDate(), hivMedicalReviewDTO.getEncounter().getPatientReference());
                Observation tbTreatMentComponent = fhirAssessmentMapper.createOpportunisticInfectionComponent(tbTreatmentDateRange.getStartDate(),
                        tbTreatmentDateRange.getEndDate(), encounterDetailsDTO, Constants.TB_TREATMENT);
                fhirAssessmentMapper.addObservationToBundle(tbTreatMentComponent, bundle, hivMedicalReviewDTO.getEncounter().getProvenance());

            }
            OpportunisticInfectionsDTO.DatePeriod cryptococcalMeningitisDateRange = opportunisticInfectionsDTO.getCryptococcalMeningitisDateRange();
            if (Objects.nonNull(cryptococcalMeningitisDateRange)) {
                fhirAssessmentMapper.createVitalObservation(bundle, hivMedicalReviewDTO.getEncounter(), Constants.CRYPTOCOCCAL_MENINGITIS,
                        cryptococcalMeningitisDateRange.getStartDate(), cryptococcalMeningitisDateRange.getEndDate(), hivMedicalReviewDTO.getEncounter().getPatientReference());
                Observation cryptococalMeningitisComponent = fhirAssessmentMapper.createOpportunisticInfectionComponent(cryptococcalMeningitisDateRange.getStartDate(),
                        cryptococcalMeningitisDateRange.getEndDate(), encounterDetailsDTO, Constants.CRYPTOCOCCAL_MENINGITIS);
                fhirAssessmentMapper.addObservationToBundle(cryptococalMeningitisComponent, bundle, hivMedicalReviewDTO.getEncounter().getProvenance());
            }
        }
    }


    /**
     * <p>
     *     This method is used to get the Opportunistic Infections date range.
     * </p>
     *
     * @param observation - The observation object
     * @return The date range of the opportunistic infections
     */
    private OpportunisticInfectionsDTO.DatePeriod getOpportunisticInfectionsDateRange(Observation observation) {
        OpportunisticInfectionsDTO.DatePeriod datePeriod = new OpportunisticInfectionsDTO.DatePeriod();
        observation.getComponent().forEach(component -> {
            if (Constants.START_DATE.equalsIgnoreCase(component.getCode().getText())) {
                datePeriod.setStartDate(component.getValueDateTimeType().getValue());
            }
            if (Constants.END_DATE.equalsIgnoreCase(component.getCode().getText())) {
                datePeriod.setEndDate(component.getValueDateTimeType().getValue());
            }
        });
        return datePeriod;
    }

    /**
     * <p>
     * This method extracts the signs from the given Observation object.
     * The signs are obtained from the 'code' field of the 'component' of the Observation.
     * </p>
     *
     * @param observation The Observation object containing the signs.
     * @return A list of signs extracted from the Observation object.
     */
    private List<String> getSignsFromObservation(Observation observation) {
        return observation.getComponent().stream().map(component -> fhirUtils.getText(component.getCode().getText()))
                .toList();
    }

    /**
     *<p>
     *  This method is used to get the signs from the observation.
     *</p>
     *
     * @param observation - The observation object
     * @param hivScreeningSummaryDTO - The HIV screening summary DTO
     */
    private void setScreeningDetailsFromObservationComponent(Observation observation, HIVScreeningSummaryDTO hivScreeningSummaryDTO) {
        observation.getComponent().forEach(component -> {
            switch (component.getCode().getText()) {
                case Constants.HIV_ENTRY_POINT:
                    hivScreeningSummaryDTO.setEntryPoint(component.getValueCodeableConcept().getText());
                    break;
                case Constants.EMTCT_HIV_ENTRY_POINT:
                    hivScreeningSummaryDTO.setEntryPoint(component.getValueCodeableConcept().getText());
                    break;
                case Constants.HIV_A1_TEST_RESULT:
                    hivScreeningSummaryDTO.setA1TestResult(component.getValueCodeableConcept().getText());
                    break;
                case Constants.HIV_A2_TEST_RESULT:
                    hivScreeningSummaryDTO.setA2TestResult(component.getValueCodeableConcept().getText());
                    break;
                case Constants.HIV_A3_TEST_RESULT:
                    hivScreeningSummaryDTO.setA3TestResult(component.getValueCodeableConcept().getText());
                    break;
                case Constants.HIV_SYPHILLIS_DUO_TEST:
                    hivScreeningSummaryDTO.setHivSyphilisDuoTest(component.getValueCodeableConcept().getText());
                    break;
                case Constants.HBSAG_TEST:
                    hivScreeningSummaryDTO.setHbsAGTest(component.getValueCodeableConcept().getText());
                    break;
                default:
                    break;
            }
        });
    }

    /**
     * <p>
     * This method extracts the systemic examinations from the given Observation object.
     * The systemic examinations are obtained from the 'code' field of the 'component' of the Observation.
     * </p>
     *
     * @param observation The Observation object containing the systemic examinations.
     * @return A map of systemic examinations extracted from the Observation object.
     */
    private Map<String, String> getSystemicExaminationsFromObservation(Observation observation) {
        Map<String, String> result = new HashMap<>();
        for (Observation.ObservationComponentComponent component : observation.getComponent()) {
            String value = Constants.EMPTY_STRING;
            if(!Objects.isNull(component.getValue())) {
                CodeableConcept componentValue = (CodeableConcept) component.getValue();
                value = componentValue.getText();
            }
            result.put(fhirUtils.getText(component.getCode().getText()), value);
        }
        return result;
    }

    /**
     * This method checks if the observation is present for the given vital type and member ID.
     *
     * @param identifierValue The identifier value of the observation
     * @param memberId The member ID to check
     * @return true if the observation is present, false otherwise
     */
    private Boolean checkObservationByVitalType(String identifierValue, String memberId) {
        String searchVitalSigns = String.format(Constants.SEARCH_RELATED_PERSON_VITAL_SIGNS,
                FhirIdentifierConstants.VITALS_TYPE_SYSTEM_URL, identifierValue, memberId);
        Bundle vitalResponseBundle = restApiUtil.getBatchRequest(searchVitalSigns);
        if (Objects.isNull(vitalResponseBundle) || vitalResponseBundle.getEntry().isEmpty()) {
            return Boolean.FALSE;
        }
        return Boolean.TRUE;
    }
}
