package com.mdtlabs.coreplatform.fhirmapper.hiv.service.impl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import org.hl7.fhir.r4.model.Annotation;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.DiagnosticReport;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.ResourceType;
import org.hl7.fhir.r4.model.ServiceRequest;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.DomainResource;
import org.hl7.fhir.r4.model.StringType;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.util.DateUtil;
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
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyAncDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ViralLoadDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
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

    @Value("${app.tb-confirmation-lab-test-id}")
    private String tbConfirmationLabTestId;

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

        fhirAssessmentMapper.createVitalObservation(bundle, hivScreeningDTO.getEncounter(),
                Constants.IS_HIV_TESTED_POSITIVE, isHivPositive, hivScreeningDTO.getEncounter().getPatientReference());

        fhirAssessmentMapper.createObservationComponent(isHivPositive, Constants.IS_HIV_TESTED_POSITIVE, observation.getComponent());

        if (isHivPositive) {
            Date now = new Date();
            fhirAssessmentMapper.createVitalObservation(bundle, hivScreeningDTO.getEncounter(),
                    Constants.HIV_CONFIRMED_DATE, now, hivScreeningDTO.getEncounter().getPatientReference());
            fhirAssessmentMapper.createObservationComponent(now, Constants.HIV_CONFIRMED_DATE,
                    observation.getComponent());
        }
        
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

        if (!Objects.isNull(hivScreeningDTO.getIsConsentGiven())) {
            fhirAssessmentMapper.createConsent(hivScreeningDTO, bundle);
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
        Observation hivPopulationObservation = fhirAssessmentMapper.createSignsObservation(hivScreeningDTO.getPopulationTypeList(),
                hivScreeningDTO.getEncounter(), Constants.HIV_POPULATION_TYPE, null);
        if (Objects.nonNull(hivPopulationObservation)) {
            fhirAssessmentMapper.addObservationToBundle(hivPopulationObservation, bundle, hivScreeningDTO.getEncounter().getProvenance());
            String hivPopulationType = StringUtil.getCommaSeparatedValues(hivScreeningDTO.getPopulationTypeList());
            if(Objects.nonNull(hivScreeningDTO.getOtherPopulationType())) {
                hivPopulationType = StringUtil.concatString(hivPopulationType, Constants.EMPTY_SPACE, Constants.UNDER_SCORE,
                        Constants.EMPTY_SPACE, hivScreeningDTO.getOtherPopulationType());
            }
            fhirAssessmentMapper.createVitalObservation(bundle, hivScreeningDTO.getEncounter(), Constants.HIV_POPULATION_TYPE,
                    hivPopulationType, hivScreeningDTO.getEncounter().getPatientReference());
            if (hivScreeningDTO.getPopulationTypeList().stream().anyMatch(Constants.META_VALUE_PREGNANT::equals)) {
                RequestDTO requestDTO = new RequestDTO();
                requestDTO.setProvenance(hivScreeningDTO.getEncounter().getProvenance());
                requestDTO.setMemberId(hivScreeningDTO.getEncounter().getMemberId());
                requestDTO.setClosedEncounterType(Constants.HIV);
                requestDTO.setClosedReason(Constants.PREGNANCY);
                requestDTO.setAncStarted(Boolean.TRUE);
                patientService.closePncDetails(bundle, requestDTO);
                updatePregnancyDetails(hivScreeningDTO.getEncounter().getMemberId(), bundle, hivScreeningDTO.getEncounter().getProvenance());
            }
        }

        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getOtherPopulationType(), Constants.OTHER_POPULATION_TYPE,
                observation.getComponent());
        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getIsHIVTestedBefore(), Constants.IS_HIV_TESTED_BEFORE,
                observation.getComponent());
        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getHivTestDuration(), Constants.HIV_TEST_DURATION,
                observation.getComponent());
        fhirAssessmentMapper.createVitalObservation(bundle, hivScreeningDTO.getEncounter(), Constants.ESTIMATED_DELIVERY_DATE,
                hivScreeningDTO.getExpectedDateOfDelivery(), hivScreeningDTO.getEncounter().getPatientReference());
        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getExpectedDateOfDelivery(),
                Constants.ESTIMATED_DELIVERY_DATE, observation.getComponent());
        fhirAssessmentMapper.createVitalObservation(bundle, hivScreeningDTO.getEncounter(), Constants.LAST_MENSTRUAL_PERIOD,
                hivScreeningDTO.getLastMenstrualPeriod(), hivScreeningDTO.getEncounter().getPatientReference());
        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getLastMenstrualPeriod(),
                Constants.LAST_MENSTRUAL_PERIOD, observation.getComponent());
        if (Objects.nonNull(hivScreeningDTO.getGestationalInWeeks())) {
            fhirAssessmentMapper.createVitalObservation(bundle, hivScreeningDTO.getEncounter(), Constants.GESTATIONAL_AGE,
                    hivScreeningDTO.getGestationalInWeeks(), hivScreeningDTO.getEncounter().getPatientReference());
            fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getGestationalInWeeks(),
                    Constants.GESTATIONAL_AGE, observation.getComponent());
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
                hivScreeningDTO.getEntryPoint(), hivScreeningDTO.getOtherEntryPoint(),
                hivScreeningDTO.getEncounter().getPatientReference());
        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getEntryPoint(),
                entryPoint, observation.getComponent());
        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getOtherEntryPoint(),
                Constants.OTHER_ENTRY_POINT, observation.getComponent());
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
            if (ResourceType.Encounter.equals(resourceType)) {
                Encounter encounter = (Encounter) entry.getResource();
                encounter.getIdentifier().forEach(identifier -> {
                    if (FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL.equals(identifier.getSystem()) && !Objects.isNull(identifier.getValue())) {
                        hivScreeningSummaryDTO.setPatientStatus(Constants.PATIENT_STATUS_DISPLAY_NAMES.get(identifier.getValue().toLowerCase()));
                    }
                });
            }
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
                                        hivScreeningSummaryDTO.getEligibilities().put(Constants.POPULATION_TYPE, getSignsFromObservation(observation));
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
                Map<String, Boolean> summaryStatus = Map.of(Constants.SHOW_PREGNANCY, Boolean.FALSE, Constants.SHOW_DIED, Boolean.FALSE,
                  Constants.SHOW_RECOVERED, Boolean.FALSE, Constants.SHOW_ON_TREATMENT, Boolean.FALSE, Constants.SHOW_REFERRED, Boolean.TRUE,
                        Constants.SHOW_RETEST, Boolean.TRUE);
                hivScreeningSummaryDTO.setSummaryStatus(patientService.getSummaryStatus(patient, summaryStatus));
            }
        });
        requestDTO.setType(Constants.HIV_REVIEW);
        hivScreeningSummaryDTO.setDiagnosis(patientService.getPatientDiagnosis(requestDTO, Boolean.TRUE, Boolean.TRUE));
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
        url = StringUtil.concatString(url, Constants.AND, String.format(Constants.PAGINATE_PARAMS,
                requestDTO.getLimit(), requestDTO.getSkip()));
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
        OpportunisticInfectionsDTO.DatePeriod tbPreventiveDateRange = Objects.nonNull(opportunisticInfectionsDTO.getTbPreventiveDateRange())?
                opportunisticInfectionsDTO.getTbPreventiveDateRange(): new OpportunisticInfectionsDTO.DatePeriod();
        OpportunisticInfectionsDTO.DatePeriod tbTreatmentDateRange = Objects.nonNull(opportunisticInfectionsDTO.getTbTreatmentDateRange())?
                opportunisticInfectionsDTO.getTbTreatmentDateRange(): new OpportunisticInfectionsDTO.DatePeriod();
        Date tbConfirmedDate = getTBConfirmedDate(requestDTO.getPatientReference());
        Date tbRecoveredDate = getLatestTBRecoveredTicket(requestDTO.getPatientReference());
        if (Objects.nonNull(tbConfirmedDate)) {
            tbPreventiveDateRange.setStartDate(tbConfirmedDate);
            tbTreatmentDateRange.setStartDate(tbConfirmedDate);
            if (Objects.nonNull(tbRecoveredDate) && tbRecoveredDate.after(tbConfirmedDate)) {
                tbPreventiveDateRange.setEndDate(tbRecoveredDate);
                tbTreatmentDateRange.setEndDate(tbRecoveredDate);
            }
            opportunisticInfectionsDTO.setTbPreventiveDateRange(tbPreventiveDateRange);
            opportunisticInfectionsDTO.setTbTreatmentDateRange(tbTreatmentDateRange);
        }
        return opportunisticInfectionsDTO;
    }

    /**
     * <p>
     *    This Method used to get Recovered date from Latest TB Recovered Ticket
     * </p>
     *
     * @param patientRereference patient reference
     * @return latest TB recovered ticket date
     */
    private Date getLatestTBRecoveredTicket(String patientRereference) {
        String url = String.format(Constants.GET_RECOVERED_SERVICE_SERQUEST, patientRereference,
                FhirIdentifierConstants.TICKET_CATEGORY_SYSTEM_URL,
                Constants.TB,
                FhirIdentifierConstants.PATIENT_CURRENT_STATUS_SYSTEM_URL,
                Constants.RECOVERED);
        Bundle bundle = restApiUtil.getBatchRequest(url);
        if (Objects.isNull(bundle) || bundle.getEntry().isEmpty()) {
            return null;
        }
        ServiceRequest recoveredRequest = (ServiceRequest)bundle.getEntry().getFirst().getResource();
        return recoveredRequest.getMeta().getLastUpdated();
    }

    /**
     * <p>
     *     This method used to retrive Confirmed or Start Date of TB Patient
     * </p>
     * @param patientReference patient reference
     * @return TB confirmed date
     */
    private Date getTBConfirmedDate(String patientReference) {
        AtomicReference<Date> tbConfirmedDate = new AtomicReference<>();
        String investigationUrl = String.format(Constants.INVESTIGATION_LIST,
                FhirIdentifierConstants.LAB_TEST_ID_URL, tbConfirmationLabTestId, patientReference,
                String.join(Constants.COMMA, List.of(Constants.FINAL_STATUS, Constants.REGISTERED_STATUS)), String.valueOf(Constants.MAX_LIMIT));
        Bundle investigatedBundle = restApiUtil.getBatchRequest(investigationUrl);
        AtomicReference<Boolean> checkUpdated = new AtomicReference<>(Boolean.FALSE);
        investigatedBundle.getEntry().forEach(entry -> {
            if (entry.getResource() instanceof DiagnosticReport diagnosticReport) {
                if (Objects.nonNull(diagnosticReport.getResult()) && !diagnosticReport.getResult().isEmpty()) {
                        diagnosticReport.getResult().forEach(id -> {
                            String observationId = fhirUtils.getIdFromReference(id.getReference());
                            investigatedBundle.getEntry().forEach(investigationEntry -> {
                                if (investigationEntry.getResource() instanceof Observation observation
                                        && observation.getIdPart().equals(observationId)) {
                                    if (observation.getCode().getText().toLowerCase().contains(Constants.GENE_XPERT_MTB.toLowerCase())
                                            && checkUpdated.get().equals(Boolean.FALSE)) {
                                        boolean isPositive = observation.getValueStringType().getValue().contains(Constants.POSITIVE);
                                        if (Boolean.TRUE.equals(isPositive)) {
                                            checkUpdated.set(Boolean.TRUE);
                                            tbConfirmedDate.set(diagnosticReport.getIssued());
                                        }
                                    }
                                }
                            });
                        });
                }
            }
        });
        return tbConfirmedDate.get();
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
            encounterType = Constants.EMTCT_HIV_MEDICAL_REVIEW;
            hivMedicalReviewDTO.getEncounter().setType(encounterType);
            RequestDTO requestDTO = new RequestDTO();
            requestDTO.setProvenance(hivMedicalReviewDTO.getEncounter().getProvenance());
            requestDTO.setMemberId(hivMedicalReviewDTO.getEncounter().getMemberId());
            requestDTO.setClosedEncounterType(Constants.HIV);
            requestDTO.setClosedReason(Constants.PREGNANCY);
            requestDTO.setAncStarted(Boolean.TRUE);
            patientService.closePncDetails(bundle, requestDTO);
            updatePregnancyDetails(hivMedicalReviewDTO.getEncounter().getMemberId(), bundle, hivMedicalReviewDTO.getEncounter().getProvenance());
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
        recordHivStatusObservation(hivMedicalReviewDTO,bundle, observation);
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
                });
            } else if (ResourceType.Patient.equals(resourceType)) {
                Patient patient = (Patient) entry.getResource();
                Map<String, Boolean> summaryStatus = Map.of(Constants.SHOW_PREGNANCY, Boolean.FALSE, Constants.SHOW_DIED, Boolean.TRUE,
                        Constants.SHOW_RECOVERED, Boolean.FALSE, Constants.SHOW_ON_TREATMENT, Boolean.TRUE);
                hivMedicalReviewSummaryDTO.setSummaryStatus(patientService.getSummaryStatus(patient,summaryStatus));
            }
        });

        bundle = restApiUtil.getBatchRequest(String.format(Constants.PATIENT_ANC_VISIT_NUMBER_VITAL_OBSERVATION_LIST_PARAMS, FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL,
                Constants.PATIENT_VITAL_INFORMATION, Constants.PREGNANCY_ANC_MEDICAL_REVIEW, patientReference));

        if (!bundle.getEntry().isEmpty() && bundle.getEntry().getFirst().getResource() instanceof Observation observation) {
            hivMedicalReviewSummaryDTO.setAncVisitNumber(observation.getValueIntegerType().getValue());
        }

        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPatientReference(patientReference);
        requestDTO.setType(Constants.HIV_REVIEW);
        hivMedicalReviewSummaryDTO.setDiagnosis(patientService.getPatientDiagnosis(requestDTO, Boolean.TRUE, Boolean.TRUE));
        hivMedicalReviewSummaryDTO.setPrescriptions(prescriptionService.getPrescriptionsByEncounter(id, patientReference));
        hivMedicalReviewSummaryDTO.setInvestigations(investigationService.getInvestigationsByEncounter(id, patientReference));
        return hivMedicalReviewSummaryDTO;
    }

    /**
     * Creates a list of components to observation for ANC.
     *
     * @param bundle The FHIR bundle containing the encounter details.
     * @param observation The observation to which the components will be added.
     * @param hivMedicalReviewDTO The HIV medical review details containing pregnancy information.
     * @return List<ObservationComponentComponent>
     */
    private List<Observation.ObservationComponentComponent> createComponentsForPregnancySummary(Bundle bundle,Observation observation,
                                                                                                HIVMedicalReviewDTO hivMedicalReviewDTO) {
        PregnancyAncDetailsDTO pregnancyDetails = hivMedicalReviewDTO.getPregnancyDetails();
        if (null != pregnancyDetails) {
            fhirAssessmentMapper.createObservationComponent(pregnancyDetails.getLastMenstrualPeriod(), Constants.LAST_MENSTRUAL_PERIOD,
                    observation.getComponent());
            fhirAssessmentMapper.createVitalObservation(bundle, hivMedicalReviewDTO.getEncounter(), Constants.LAST_MENSTRUAL_PERIOD,
                    pregnancyDetails.getLastMenstrualPeriod(), hivMedicalReviewDTO.getEncounter().getPatientReference());
            fhirAssessmentMapper.createObservationComponent(pregnancyDetails.getBmi(), Constants.BMI,
                    observation.getComponent(), Constants.KGM2);
            fhirAssessmentMapper.createVitalObservation(bundle, hivMedicalReviewDTO.getEncounter(), Constants.BMI,
                    pregnancyDetails.getBmi(), hivMedicalReviewDTO.getEncounter().getPatientReference());
            fhirAssessmentMapper.createObservationComponent(pregnancyDetails.getEstimatedDeliveryDate(),
                    Constants.ESTIMATED_DELIVERY_DATE,
                    observation.getComponent());
            fhirAssessmentMapper.createVitalObservation(bundle, hivMedicalReviewDTO.getEncounter(), Constants.ESTIMATED_DELIVERY_DATE,
                    pregnancyDetails.getEstimatedDeliveryDate(), hivMedicalReviewDTO.getEncounter().getPatientReference());
            fhirAssessmentMapper.createObservationComponent(pregnancyDetails.getNoOfFetus(),
                    Constants.NO_OF_FETUS,
                    observation.getComponent());
            fhirAssessmentMapper.createObservationComponent(pregnancyDetails.getGravida(),
                    Constants.GRAVIDA,
                    observation.getComponent());
            fhirAssessmentMapper.createObservationComponent(pregnancyDetails.getParity(),
                    Constants.PARITY,
                    observation.getComponent());
            fhirAssessmentMapper.createObservationComponent(pregnancyDetails.getPatientBloodGroup(),
                    Constants.PATIENT_BLOOD_GROUP,
                    observation.getComponent());
            fhirAssessmentMapper.createObservationComponent(pregnancyDetails.getGestationalAge(),
                    Constants.GESTATIONAL_AGE,
                    observation.getComponent());
            fhirAssessmentMapper.createVitalObservation(bundle, hivMedicalReviewDTO.getEncounter(), Constants.GESTATIONAL_AGE,
                    pregnancyDetails.getGestationalAge(), hivMedicalReviewDTO.getEncounter().getPatientReference());
            fhirAssessmentMapper.createObservationComponent(pregnancyDetails.getHeight(),
                    Constants.HEIGHT,
                    observation.getComponent(), Constants.CM);
            fhirAssessmentMapper.createObservationComponent(pregnancyDetails.getPulse(),
                    Constants.PULSE,
                    observation.getComponent(), Constants.BPM);
            fhirAssessmentMapper.createObservationComponent(pregnancyDetails.getSystolic(),
                    Constants.SYSTOLIC,
                    observation.getComponent(), Constants.MMHG);
            fhirAssessmentMapper.createObservationComponent(pregnancyDetails.getDiastolic(),
                    Constants.DIASTOLIC,
                    observation.getComponent(), Constants.MMHG);
            fhirAssessmentMapper.createObservationComponent(pregnancyDetails.getWeight(),
                    Constants.WEIGHT,
                    observation.getComponent(), Constants.KG);
        }
        return observation.getComponent();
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
        Map<String, Boolean> response = new HashMap<>();
        Date hivConfirrmedDate = getLatestHIVObservation(requestDTO.getMemberId());
        if (Objects.isNull(hivConfirrmedDate)) {
            response.put(Constants.IS_VIRAL_LOAD_TEST_RECOMMENDED, Boolean.FALSE);
            return response;
        }
        Date viralLoadTestDate = getLatestViralLoadTest(requestDTO.getPatientReference());
        if (Objects.isNull(viralLoadTestDate)) {
            response.put(Constants.IS_VIRAL_LOAD_TEST_RECOMMENDED, Boolean.TRUE);
            return response;
        }
        boolean isViralLoadTestRecommended;
        Date now = new Date();
        int monthsSinceConfirmed = DateUtil.getMonthDifference(hivConfirrmedDate, now);

        Calendar firstSixMonth = Calendar.getInstance();
        firstSixMonth.setTime(hivConfirrmedDate);
        firstSixMonth.add(Calendar.MONTH, 6);

        Calendar SecondSixMonth = Calendar.getInstance();
        SecondSixMonth.setTime(firstSixMonth.getTime());
        SecondSixMonth.add(Calendar.MONTH, 6);

        if (monthsSinceConfirmed <= 6) {
                isViralLoadTestRecommended = !DateUtil.isBetween(viralLoadTestDate, hivConfirrmedDate,
                        firstSixMonth.getTime());
        } else if (monthsSinceConfirmed <= 12) {
                isViralLoadTestRecommended = !DateUtil.isBetween(viralLoadTestDate, firstSixMonth.getTime(),
                        SecondSixMonth.getTime());
        } else {
            monthsSinceConfirmed = DateUtil.getMonthDifference(SecondSixMonth.getTime(), now);
            if (monthsSinceConfirmed <= 12) {
                    isViralLoadTestRecommended = !DateUtil.isBetween(viralLoadTestDate,
                            SecondSixMonth.getTime(), now);
            } else {
                Calendar beforeOneyear = Calendar.getInstance();
                beforeOneyear.setTime(now);
                beforeOneyear.add(Calendar.YEAR, -1);
                isViralLoadTestRecommended = !DateUtil.isBetween(viralLoadTestDate, beforeOneyear.getTime(), now);
            }
        }
        response.put(Constants.IS_VIRAL_LOAD_TEST_RECOMMENDED, isViralLoadTestRecommended);
        return response;
    }

    /**
     * <p>
     *     This method retrieves the latest viral load test date for a given patient.
     * </p>
     *
     * @param patientReference - patient reference
     * @return Latest viral load test date or null if not found
     */
    private Date getLatestViralLoadTest(String patientReference) {
        String encounterUrl = String.format(Constants.LATEST_DIAGNOSTIC_REPORT, FhirIdentifierConstants.LAB_TEST_KEY_NAME_URL,
                Constants.VIRAL_LOAD, patientReference, String.join(Constants.COMMA,
                        List.of(Constants.FINAL_STATUS, Constants.REGISTERED_STATUS)));
        Bundle investigationBundle = restApiUtil.getBatchRequest(encounterUrl);
        if (Objects.isNull(investigationBundle) || investigationBundle.getEntry().isEmpty()) {
            return null;
        }
        DiagnosticReport diagnosticReport = (DiagnosticReport) investigationBundle.getEntry().getFirst().getResource();
        return diagnosticReport.getIssued();
    }

    /**
     * <p>
     *     This method retrieves the latest HIV observation date for a given member ID.
     * </p>
     *
     * @param memberId - The member ID to search for
     * @return The latest HIV observation date or null if not found
     */
    private Date getLatestHIVObservation(String memberId) {
        String hivConfirmedurl = String.format(Constants.LATEST_VITAL_OBSERVATION, FhirIdentifierConstants.VITALS_TYPE_SYSTEM_URL,
                Constants.HIV_CONFIRMED_DATE, memberId);
        Bundle hivConfirmedBundle = restApiUtil.getBatchRequest(hivConfirmedurl);
        if (Objects.isNull(hivConfirmedBundle) || hivConfirmedBundle.getEntry().isEmpty()) {
            return null;
        }
        Observation hivConfirmObservation =  (Observation)hivConfirmedBundle.getEntry().getFirst().getResource();
        return hivConfirmObservation.getValueDateTimeType().getValue();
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
                hivMedicalReviewSummaryDTO.setObstetricExaminations(getSignsFromObservation(observation));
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
            observation.setComponent(createComponentsForPregnancySummary(bundle,observation, hivMedicalReviewDTO));
            fhirAssessmentMapper.createVitalObservation(bundle, hivMedicalReviewDTO.getEncounter(), Constants.PREGNANCY_ANC_MEDICAL_REVIEW,
                    hivMedicalReviewDTO.getEncounter().getVisitNumber(), hivMedicalReviewDTO.getEncounter().getPatientReference());
            fhirAssessmentMapper.createObservationComponent(hivMedicalReviewDTO.getEncounter().getVisitNumber(),
                    Constants.PREGNANCY_ANC_MEDICAL_REVIEW, observation.getComponent());
            if (Objects.isNull(observationByVitalType(Constants.EMTCT_ENROLL_DATE, hivMedicalReviewDTO.getEncounter().getMemberId()))) {
                fhirAssessmentMapper.createVitalObservation(bundle, hivMedicalReviewDTO.getEncounter(), Constants.EMTCT_ENROLL_DATE,
                        new Date(), hivMedicalReviewDTO.getEncounter().getPatientReference());
                fhirAssessmentMapper.createObservationComponent(new Date(), Constants.EMTCT_ENROLL_DATE, observation.getComponent());
            }
        }

        Observation hivResultObservation = observationByVitalType(Constants.IS_HIV_TESTED_POSITIVE, hivMedicalReviewDTO.getEncounter().getMemberId());
        if (Objects.isNull(hivResultObservation) || Boolean.FALSE.equals(hivResultObservation.getValueBooleanType().getValue())) {
            fhirAssessmentMapper.createVitalObservation(bundle, hivMedicalReviewDTO.getEncounter(), Constants.IS_HIV_TESTED_POSITIVE,
                    Boolean.TRUE, hivMedicalReviewDTO.getEncounter().getPatientReference());
            fhirAssessmentMapper.createObservationComponent(Boolean.TRUE, Constants.IS_HIV_TESTED_POSITIVE, observation.getComponent());

            Date now = new Date();
            fhirAssessmentMapper.createVitalObservation(bundle, hivMedicalReviewDTO.getEncounter(),
                    Constants.HIV_CONFIRMED_DATE, now, hivMedicalReviewDTO.getEncounter().getPatientReference());
            fhirAssessmentMapper.createObservationComponent(now, Constants.HIV_CONFIRMED_DATE,
                    observation.getComponent());
        }

        fhirAssessmentMapper.createObservationComponent(hivMedicalReviewDTO.getWeight(),
                Constants.WEIGHT, observation.getComponent(), Constants.KG);
        fhirAssessmentMapper.createObservationComponent(hivMedicalReviewDTO.getHeight(), Constants.HEIGHT,
                observation.getComponent(), Constants.CM);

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
        if ((!Objects.isNull(dto.getObstetricExaminations()) && !dto.getObstetricExaminations().isEmpty())
                || !Objects.isNull(dto.getObstetricExaminationNotes())
                || !Objects.isNull(dto.getFundalHeight()) || !Objects.isNull(dto.getFetalHeartRate())) {
            Observation observation = fhirAssessmentMapper.setObservation(dto.getEncounter(),
                    Constants.OBSTETRIC_EXAMINATION, Constants.OBSTETRIC_EXAMINATION);
            if (!Objects.isNull(dto.getObstetricExaminationNotes())) {
                observation.addNote(new Annotation().setText(dto.getObstetricExaminationNotes()));
            }
            if (!Objects.isNull(dto.getObstetricExaminations())) {
                dto.getObstetricExaminations().forEach(sign -> {
                    fhirAssessmentMapper.createObservationComponent(Boolean.TRUE, sign, observation.getComponent());
                });
            }
            fhirAssessmentMapper.createObservationComponent(dto.getFundalHeight(), Constants.FUNDAL_HEIGHT,
                    observation.getComponent(), Constants.CMS);
            fhirAssessmentMapper.createObservationComponent(dto.getFetalHeartRate(),
                    Constants.FETAL_HEART_RATE, observation.getComponent(), Constants.BPM);
            fhirAssessmentMapper.addObservationToBundle(observation, bundle, dto.getEncounter().getProvenance());
        }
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
    private void recordHivStatusObservation(HIVMedicalReviewDTO hivMedicalReviewDTO, Bundle bundle, Observation observation) {
        HIVStatusDTO hivStatusDTO = hivMedicalReviewDTO.getHivStatus();
        fhirAssessmentMapper.createObservationComponent(hivStatusDTO.getPregnancyBreastfeedStatus(),
                Constants.PREGNANCY_BREAST_FEED_STATUS, observation.getComponent());
        fhirAssessmentMapper.createVitalObservation(bundle, hivMedicalReviewDTO.getEncounter(), Constants.PREGNANCY_BREAST_FEED_STATUS,
                hivStatusDTO.getPregnancyBreastfeedStatus(), hivMedicalReviewDTO.getEncounter().getPatientReference());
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
        fhirAssessmentMapper.createVitalObservation(bundle, hivMedicalReviewDTO.getEncounter(), Constants.LAST_MENSTRUAL_PERIOD,
                hivStatusDTO.getLastMenstrualPeriod(), hivMedicalReviewDTO.getEncounter().getPatientReference());
        if (Objects.nonNull(hivStatusDTO.getGestationalInWeeks())) {
            fhirAssessmentMapper.createObservationComponent(hivStatusDTO.getGestationalInWeeks(), Constants.GESTATIONAL_AGE,
                    observation.getComponent());
            fhirAssessmentMapper.createVitalObservation(bundle, hivMedicalReviewDTO.getEncounter(), Constants.GESTATIONAL_AGE,
                    hivStatusDTO.getGestationalInWeeks(), hivMedicalReviewDTO.getEncounter().getPatientReference());
        }
        fhirAssessmentMapper.createObservationComponent(hivStatusDTO.getExpectedDateOfDelivery(), Constants.ESTIMATED_DELIVERY_DATE,
                observation.getComponent());
        fhirAssessmentMapper.createVitalObservation(bundle, hivMedicalReviewDTO.getEncounter(), Constants.ESTIMATED_DELIVERY_DATE,
                hivStatusDTO.getExpectedDateOfDelivery(), hivMedicalReviewDTO.getEncounter().getPatientReference());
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
        return observation.getComponent().stream().
                filter(component -> !Arrays.asList(Constants.FUNDAL_HEIGHT,Constants.FETAL_HEART_RATE).contains(component.getCode().getText())).
                map(component -> fhirUtils.getText(component.getCode().getText()))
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
                    hivScreeningSummaryDTO.setEntryPoint(fhirUtils.getText(component.getValueCodeableConcept().getText()));
                    break;
                case Constants.EMTCT_HIV_ENTRY_POINT:
                    hivScreeningSummaryDTO.setEntryPoint(fhirUtils.getText(component.getValueCodeableConcept().getText()));
                    break;
                case Constants.OTHER_ENTRY_POINT:
                    hivScreeningSummaryDTO.setOtherEntryPoint(fhirUtils.getText(component.getValueCodeableConcept().getText()));
                    break;
                case Constants.HIV_A1_TEST_RESULT:
                    hivScreeningSummaryDTO.setA1TestResult(fhirUtils.getText(component.getValueCodeableConcept().getText()));
                    break;
                case Constants.HIV_A2_TEST_RESULT:
                    hivScreeningSummaryDTO.setA2TestResult(fhirUtils.getText(component.getValueCodeableConcept().getText()));
                    break;
                case Constants.HIV_A3_TEST_RESULT:
                    hivScreeningSummaryDTO.setA3TestResult(fhirUtils.getText(component.getValueCodeableConcept().getText()));
                    break;
                case Constants.HIV_SYPHILLIS_DUO_TEST:
                    hivScreeningSummaryDTO.setHivSyphilisDuoTest(fhirUtils.getText(component.getValueCodeableConcept().getText()));
                    break;
                case Constants.HBSAG_TEST:
                    hivScreeningSummaryDTO.setHbsAGTest(fhirUtils.getText(component.getValueCodeableConcept().getText()));
                    break;
                case Constants.OTHER_POPULATION_TYPE:
                    hivScreeningSummaryDTO.setOtherPopulationType(component.getValueCodeableConcept().getText());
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
    private Observation observationByVitalType(String identifierValue, String memberId) {
        String searchVitalSigns = String.format(Constants.SEARCH_RELATED_PERSON_VITAL_SIGNS,
                FhirIdentifierConstants.VITALS_TYPE_SYSTEM_URL, identifierValue, memberId);
        Bundle vitalResponseBundle = restApiUtil.getBatchRequest(searchVitalSigns);
        if (Objects.isNull(vitalResponseBundle) || vitalResponseBundle.getEntry().isEmpty()) {
            return null;
        }
        return (Observation)vitalResponseBundle.getEntry().getFirst().getResource();
    }

    /**
     * Updates Pregnancy  details for patient and related person
     *
     * @param memberReference
     * @param bundle
     * @param provenanceDTO
     */
    private void updatePregnancyDetails(String memberReference, Bundle bundle, ProvenanceDTO provenanceDTO) {
        Extension pregnancyExtension = new Extension();
        pregnancyExtension.setUrl(FhirIdentifierConstants.IS_PREGNANT_EXTENSION_URL);
        pregnancyExtension.setValue(new StringType(Constants.YES));

        boolean isRelatedPerson = false;
        boolean isPatient = false;
        for(Bundle.BundleEntryComponent bundleEntryComponent : bundle.getEntry()) {
            if (bundleEntryComponent.getResource() instanceof Patient patient) {
                updatePregnancyExtension(patient, pregnancyExtension);
                isPatient = true;
            } else if (bundleEntryComponent.getResource() instanceof RelatedPerson relatedPerson) {
                updatePregnancyExtension(relatedPerson, pregnancyExtension);
                isRelatedPerson = true;
            }
        }

        if (!(isPatient && isRelatedPerson)) {
            Bundle resultBundle = restApiUtil.getBatchRequest(String.format(Constants.SEARCH_RELATED_PERSON, memberReference));
            for (Bundle.BundleEntryComponent entry : resultBundle.getEntry()) {
                if (entry.getResource() instanceof  Patient patient && !isPatient) {
                    updatePregnancyExtension(patient, pregnancyExtension);
                    fhirUtils.setBundle(String.format(FhirConstants.PATIENT_ID, patient.getIdPart()),
                            StringUtil.concatString(Constants.FHIR_BASE_URL, patient.getIdPart()),
                            Bundle.HTTPVerb.PUT, patient, bundle, provenanceDTO);
                } else if (entry.getResource() instanceof RelatedPerson relatedPerson && !isRelatedPerson) {
                    updatePregnancyExtension(relatedPerson, pregnancyExtension);
                    fhirUtils.setBundle(String.format(FhirConstants.RELATED_PERSON_ID, relatedPerson.getIdPart()),
                            StringUtil.concatString(Constants.FHIR_BASE_URL, relatedPerson.getIdPart()),
                            Bundle.HTTPVerb.PUT, relatedPerson, bundle, provenanceDTO);
                }
            }
        }

    }

    /**
     * Updates the pregnancy extension in resource.
     *
     * @param resource DomainResource
     * @param pregnancyExtension Extension
     */
    private void updatePregnancyExtension(DomainResource resource, Extension pregnancyExtension) {
        AtomicBoolean isPresent = new AtomicBoolean(false);
        resource.getExtension().forEach(extension -> {
            if (extension.getUrl().equals(FhirIdentifierConstants.IS_PREGNANT_EXTENSION_URL)) {
                extension.setValue(new StringType(Constants.YES));
                isPresent.set(true);
            }
        });
        if (!isPresent.get()) {
            resource.addExtension(pregnancyExtension);
        }
    }
}
