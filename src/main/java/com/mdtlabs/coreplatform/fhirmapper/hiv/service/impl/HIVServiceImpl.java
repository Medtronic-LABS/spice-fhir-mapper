package com.mdtlabs.coreplatform.fhirmapper.hiv.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.ResourceType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HIVScreeningDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HIVScreeningSummaryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ObservationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.OpportunisticInfectionsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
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
        //Create Patient
        patientService.setPatientReferenceInEncounterDetails(hivScreeningDTO.getEncounter(), bundle);
        String encounterId = patientService.createOrUpdateMedicalReviewEncounter(hivScreeningDTO.getId(),
                hivScreeningDTO.getEncounter(), Constants.HIV_MEDICAL_REVIEW, null, bundle);
        hivScreeningDTO.setId(encounterId);

        String urlSign = StringUtil.concatString(String.valueOf(ResourceType.Observation), Constants.FORWARD_SLASH,
                Constants.FHIR_BASE_URL);
        Observation observation = fhirAssessmentMapper.setObservation(hivScreeningDTO.getEncounter(),
                Constants.HIV_SCREENING_DETAILS, Constants.HIV_SCREENING_DETAILS);

        hivEligibilityCriteria(hivScreeningDTO, bundle, observation);
        hivTestCreation(hivScreeningDTO, bundle, observation);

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
    private void hivEligibilityCriteria(HIVScreeningDTO hivScreeningDTO,Bundle bundle,Observation observation) {
        Observation hivHistory = fhirAssessmentMapper.createSignsObservation(hivScreeningDTO.getHistoryList(),
                hivScreeningDTO.getEncounter(), Constants.HIV_HISTORY, null);
        if (Objects.nonNull(hivHistory)) {
            fhirAssessmentMapper.addObservationToBundle(hivHistory, bundle, hivScreeningDTO.getEncounter().getProvenance());
        }
        Observation hivPopulationType = fhirAssessmentMapper.createSignsObservation(hivScreeningDTO.getPopulationTypeList(),
                hivScreeningDTO.getEncounter(), Constants.HIV_POPULATION_TYPE, null);
        if (Objects.nonNull(hivPopulationType)) {
            fhirAssessmentMapper.addObservationToBundle(hivPopulationType, bundle, hivScreeningDTO.getEncounter().getProvenance());
        }
        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getIsHIVTestedBefore(), Constants.IS_HIV_TESTED_BEFORE,
                observation.getComponent());
        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getHivTestDuration(), Constants.HIV_TEST_DURATION,
                observation.getComponent());
        fhirAssessmentMapper.createVitalObservation(bundle, hivScreeningDTO.getEncounter(), Constants.IS_HIV_TESTED_POSITIVE,
                hivScreeningDTO.getIsHivTestedPositive(), hivScreeningDTO.getEncounter().getPatientReference());
        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getIsHivTestedPositive(),
                Constants.IS_HIV_TESTED_POSITIVE, observation.getComponent());
    }

    /**
     * This method is used to create HIV test observations.
     *
     * @param hivScreeningDTO The HIV screening details.
     * @param bundle          The FHIR bundle to which the observations will be added.
     * @param observation     The observation object to which the components will be added.
     */
    private void hivTestCreation(HIVScreeningDTO hivScreeningDTO,Bundle bundle,Observation observation) {
        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getA1TestResult(), Constants.HIV_A1_TEST_RESULT,
                observation.getComponent());
        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getA2TestResult(), Constants.HIV_A2_TEST_RESULT,
                observation.getComponent());
        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getA3TestResult(), Constants.HIV_A3_TEST_RESULT,
                observation.getComponent());
        fhirAssessmentMapper.createVitalObservation(bundle, hivScreeningDTO.getEncounter(), Constants.HIV_ENTRY_POINT,
                hivScreeningDTO.getEntryPoint(), hivScreeningDTO.getEncounter().getPatientReference());
        fhirAssessmentMapper.createObservationComponent(hivScreeningDTO.getEntryPoint(),
                Constants.HIV_ENTRY_POINT, observation.getComponent());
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
                                    default:
                                        break;
                                }
                            }
                        }
                );
            }
        });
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
            observationDTO.setDoubleValue(valueQuantity.getValue().doubleValue());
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
                case Constants.HIV_A1_TEST_RESULT:
                    hivScreeningSummaryDTO.setA1TestResult(component.getValueCodeableConcept().getText());
                    break;
                case Constants.HIV_A2_TEST_RESULT:
                    hivScreeningSummaryDTO.setA2TestResult(component.getValueCodeableConcept().getText());
                    break;
                case Constants.HIV_A3_TEST_RESULT:
                    hivScreeningSummaryDTO.setA3TestResult(component.getValueCodeableConcept().getText());
                    break;
                default:
                    break;
            }
        });

    }



}
