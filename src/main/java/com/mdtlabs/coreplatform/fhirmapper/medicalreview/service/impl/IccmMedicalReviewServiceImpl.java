package com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.Condition.ConditionStageComponent;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Location;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Observation.ObservationComponentComponent;
import org.hl7.fhir.r4.model.Period;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.ResourceType;
import org.hl7.fhir.r4.model.StringType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.CodeDetailsConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ClinicalSummaryAndSignsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.UnderFiveIccmDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.AnaemiaDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.BreastfeedingProblemDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.CoughDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.DiarrhoeaDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.EarProblemDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.FeverDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.GeneralDangerSigns;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.HIVInfectionDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.HivRdtTestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.JaundiceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.NonBreastfeedingProblemDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.VerySevereDiseaseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.IccmMedicalReviewService;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;

import ca.uhn.fhir.rest.client.api.IGenericClient;

/**
 * <p>
 * This class is a service class to perform operation on iccm medical review
 * operations.
 * </p>
 *
 * @author Karthick M created on Mar 15, 2024
 */
@Service
public class IccmMedicalReviewServiceImpl implements IccmMedicalReviewService {

    @Autowired
    private FhirUtils fhirUtils;

    @Autowired
    private FhirAssessmentMapper fhirAssessmentMapper;

    @Autowired
    private PatientService patientService;

    @Autowired 
    private RestApiUtil restApiUtil;
   
    /**
     * {@inheritDoc}
     */
    public Map<String, String> createMedicalReviewForUnder5years(UnderFiveIccmDTO request) {
        if (Objects.isNull(request.getPatientId())) {
            throw new DataNotAcceptableException(2002);
        }
        fhirUtils.initiateCodesMap();
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        if (Objects.isNull(request.getPatientReference())) {
            Map<String, String> patientRefDetails = patientService.createPatient(request.getPatientId(),
                    bundle, request.getProvenance());
            request.setPatientReference(patientRefDetails.get(String.valueOf(ResourceType.Patient)));
        } else {
            request.setPatientReference(StringUtil.concatString(String.valueOf(ResourceType.Patient), Constants.FORWARD_SLASH, request.getPatientReference()));
        }
        createEncounter(request, bundle, request.getAssessmentName());
        createAssessment(request, bundle);
        ResponseEntity<FhirResponseDTO> responseEntity = restApiUtil.postBatchRequest(fhirUtils.getFhirBaseUrl(), restApiUtil.constructRequestEntity(bundle));
        if (Objects.isNull(responseEntity.getBody())) {
            throw new Validation(1006);
        }
        Map<String, String> response = new HashMap<>();
        Map<String, List<String>> fhirResponse = fhirUtils.getFhirIdsFromResponse(responseEntity.getBody());
        response.put(Constants.KEY_ENCOUNTER_ID, !Objects.isNull(fhirResponse.get(String.valueOf(ResourceType.Encounter)))
                    && !fhirResponse.get(String.valueOf(ResourceType.Encounter)).isEmpty()
                    ? fhirResponse.get(String.valueOf(ResourceType.Encounter)).getFirst()
                    : null);

        response.put(Constants.KEY_PATIENT_REFERENCE, !Objects.isNull(fhirResponse.get(Constants.FHIR_RESOURCE_PATIENT)) &&
                    !fhirResponse.get(Constants.FHIR_RESOURCE_PATIENT).isEmpty() ?
                    fhirResponse.get(Constants.FHIR_RESOURCE_PATIENT).getFirst() :
                    fhirUtils.getIdFromReference(request.getPatientReference()));
        return response;
    }

    /**
     * Creates encounter for assessment under 2 months.
     * 
     * @param assessment
     * @param bundle
     */
    private void createEncounter(UnderFiveIccmDTO assessment, Bundle bundle, String indentifierValue) {
        String uuid = fhirUtils.getUniqueId();
        String url = StringUtil.concatString(String.valueOf(ResourceType.Encounter), Constants.FORWARD_SLASH,
        Constants.FHIR_BASE_URL, uuid);
        assessment.setEncounter(url);
        Encounter encounter = new Encounter();
        Period period = new Period();
        period.setStart(new Date());
        period.setEnd(new Date());
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue(indentifierValue);
        if (!Objects.isNull(assessment.getLatitude()) && !Objects.isNull(assessment.getLongitude())) {
            Encounter.EncounterLocationComponent component = new Encounter.EncounterLocationComponent();
            Location location = new Location();
            location.getPosition().setLatitude(assessment.getLatitude());
            location.getPosition().setLongitude(assessment.getLongitude());
            component.setLocation(new Reference(location));
            encounter.addLocation(component);
        }
        encounter.setPeriod(period);
        encounter.setServiceProvider(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Organization),
                Constants.FORWARD_SLASH, assessment.getProvenance().getOrganizationId())));
        encounter.setStatus(Encounter.EncounterStatus.INPROGRESS);
        encounter.setSubject(new Reference(assessment.getPatientReference()));

        fhirUtils.setBundle(url, StringUtil.concatString(Constants.FHIR_BASE_URL, uuid),
                Bundle.HTTPVerb.POST,
                encounter, bundle, assessment.getProvenance());
    }

    /**
     * Creates assessment.
     * 
     * @param assessment
     * @param bundle
     */
    private void createAssessment(UnderFiveIccmDTO assessment, Bundle bundle) {
        if (!Objects.isNull(assessment.getClinicalSummaryAndSigns())) {
            createClinicalSummary(assessment, bundle, assessment.getProvenance());
        }
        if (!Objects.isNull(assessment.getExamination())) {
            createExamination(assessment, bundle);
        }
        if (Objects.isNull(assessment.getPresentingcomplaints())) {
            Observation observation = createNotes(CodeDetailsConstants.OBSERVATION_PRESENTING_COMPLAINTS, assessment.getPresentingcomplaints());
            addObservationToBundle(observation, bundle, assessment);
        }
        if (!Objects.isNull(assessment.getClinicalNotes())) {
            Observation observation = createNotes(CodeDetailsConstants.OBSERVATION_CLINICAL_NOTES, assessment.getClinicalNotes());
            addObservationToBundle(observation, bundle, assessment);
        }
        if (!Objects.isNull(assessment.getSystemicExamination())) {
            Observation observation = createNotes(CodeDetailsConstants.OBSERVATION_SYSTEMIC_EXAMINATION, assessment.getSystemicExaminationNotes());
			for (String sign : assessment.getSystemicExamination()) {
				observation.getComponent().add(fhirAssessmentMapper.createObservationComponent(sign));
			}
            addObservationToBundle(observation, bundle, assessment);
        }
    }

    /**
     * Creates observation resource.
     * 
     * @param observationName
     * @return
     */
    private Observation createObservation(String observationName) {
        Observation observation = new Observation();  
        observation.getEffectiveDateTimeType().setValue(new Date());
        observation.setStatus(Observation.ObservationStatus.PRELIMINARY);
        observation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL).setValue(observationName);
        CodeableConcept codeableConcept = fhirUtils.createCodeableConcept(observationName);
        codeableConcept.setText(observationName);
        observation.setCode(codeableConcept);
        return observation;
    }


    /**
     * Adds a observation to the bundle.
     * 
     * @param observation
     * @param bundle
     * @param provenanceDTO
     * @return String
     */
    private String addObservationToBundle(Observation observation, Bundle bundle, UnderFiveIccmDTO assessment) {
        String uuid = fhirUtils.getUniqueId();
        String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
        String url = StringUtil.concatString(String.valueOf(ResourceType.Observation), Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuid);
        observation.setEncounter(new Reference(assessment.getEncounter()));
        observation.setSubject(new Reference(assessment.getPatientReference()));
        fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, observation, bundle, assessment.getProvenance());
        return url;
    }

    /**
     * Creates a Examination.
     * 
     * @param assessment
     * @param bundle
     * @param codes
     */
    private void createExamination(UnderFiveIccmDTO assessment, Bundle bundle) {
        UnderFiveIccmDTO.Examination examination = assessment.getExamination();

        if (!Objects.isNull(examination.getJaundice())) {
            addObservationToBundle(createJaundice(examination.getJaundice()), bundle, assessment);
        }
        if (!Objects.isNull(examination.getBreastfeedingProblem())) {
            Observation breastfeeding = createBreastfeedingProblem(examination.getBreastfeedingProblem());
            String url = addObservationToBundle(breastfeeding, bundle, assessment);
            if (Boolean.TRUE.equals(examination.getBreastfeedingProblem().getUnderweight())) {
                createCondition(CodeDetailsConstants.UNDER_WEIGHT, url, assessment, bundle);
            }
            if (Boolean.TRUE.equals(examination.getBreastfeedingProblem().getMouthUlcersOrThrush())) {
                createCondition(CodeDetailsConstants.MOUTH_ULCER_OR_THRUSH, url, assessment, bundle);
            }
        }
        if (!Objects.isNull(examination.getDiarrhoea())) {
            String url = addObservationToBundle(createDiarrhea(examination.getDiarrhoea()), bundle, assessment);
            if (!Objects.isNull(examination.getDiarrhoea().getSigns())) {
				if (!Objects.isNull(examination.getDiarrhoea().getSigns())) {
					addObservationToBundle(createSigns(examination.getDiarrhoea().getSigns(), CodeDetailsConstants.OBSERVATION_DIARRHOEA_SIGNS, url), bundle, assessment);
				}
            }
        }
        if (!Objects.isNull(examination.getNonBreastfeedingProblem())) {
            addObservationToBundle(createNonBreastfeedingProblem(examination.getNonBreastfeedingProblem()), bundle, assessment);
        }
        if (!Objects.isNull(examination.getVerySevereDisease())) {
            addObservationToBundle(createVerySevereDisease(examination.getVerySevereDisease()), bundle, assessment);
        } 
        
        if (!Objects.isNull(examination.getHivInfection())) {
            addObservationToBundle(createHivInfection(examination.getHivInfection()), bundle, assessment);
        }
        
        if (!Objects.isNull(examination.getGeneralDangerSigns())) {
            addObservationToBundle(createGeneralDangerSigns(examination.getGeneralDangerSigns()), bundle, assessment);
        }

		if (!Objects.isNull(examination.getCough())) {
            addObservationToBundle(createCough(examination.getCough()), bundle, assessment);
        }
		if (!Objects.isNull(examination.getFever())) {
            String url = addObservationToBundle(createFever(examination.getFever()), bundle, assessment);
			if (!Objects.isNull(examination.getFever().getSigns())) {
				addObservationToBundle(createSigns(examination.getFever().getSigns(), CodeDetailsConstants.OBSERVATION_FEVER_SIGNS, url), bundle, assessment);
			}
        }
		if (!Objects.isNull(examination.getEarProblem())) {
            addObservationToBundle(createEarProblem(examination.getEarProblem()), bundle, assessment);
        }
		if (!Objects.isNull(examination.getAnaemia())) {
            String url = addObservationToBundle(createAnaemia(examination.getAnaemia()), bundle, assessment);
			if (!Objects.isNull(examination.getAnaemia().getSigns())) {
				addObservationToBundle(createSigns(examination.getAnaemia().getSigns(), CodeDetailsConstants.OBSERVATION_ANAEMIA_SIGNS, url), bundle, assessment);
			}
        }
        if (!Objects.isNull(examination.getHivRDT())) {
            addObservationToBundle(createHIVRDT(examination.getHivRDT()), bundle, assessment);
        }
    }

    /**
     * Mapping for hiv infection observation.
     * 
     * @param hivInfection
     * @return
     */
    private Observation createHivInfection(HIVInfectionDTO hivInfection) {
        Observation observation = createObservation(CodeDetailsConstants.OBSERVATION_HIV_INFECTION);
        List<ObservationComponentComponent> componentComponents = new ArrayList<>();

        fhirAssessmentMapper.createObservationComponent(hivInfection.getHasPositiveVirologicalTestForInfant(), CodeDetailsConstants.POSITIVE_VIROLOGICAL_TEST_INFANT , componentComponents);
        fhirAssessmentMapper.createObservationComponent(hivInfection.getIsMotherPostiveAndChildNegative(), CodeDetailsConstants.MOTHER_POSITIVE_CHILD_NEGATIVE, componentComponents);
        fhirAssessmentMapper.createObservationComponent(hivInfection.getHasPositiveAntibodyTestForInfant(), CodeDetailsConstants.POSITIVE_ANTIBODY_FOR_INFANT, componentComponents);
        fhirAssessmentMapper.createObservationComponent(hivInfection.getIsMotherPostiveAndInfantNotTested(), CodeDetailsConstants.MOTHER_POSITIVE_AND_INFANT_NOT_TESTED , componentComponents);
        fhirAssessmentMapper.createObservationComponent(hivInfection.getHasNegativeForMotherAndChild(), CodeDetailsConstants.NEGATIVE_MOTHER_AND_CHILD, componentComponents);
        observation.setComponent(componentComponents);
        return observation;
    }

    /**
     * Mapping for jaundice observation.
     * 
     * @param jaundice
     * @param codes
     * @return Observation
     */
    private Observation createJaundice(JaundiceDTO jaundice) {
        Observation observation = createObservation(CodeDetailsConstants.OBSERVATION_JAUNDICE);
        List<ObservationComponentComponent> componentComponents = new ArrayList<>();

        fhirAssessmentMapper.createObservationComponent(jaundice.getYellowSkinLessThan24hrs(), CodeDetailsConstants.YELLOW_SKIN_LESS_TNAN24 , componentComponents);
        fhirAssessmentMapper.createObservationComponent(jaundice.getYellowPalmsAndSoles(), CodeDetailsConstants.YELLOW_PALMS_AND_SOLES, componentComponents);
        fhirAssessmentMapper.createObservationComponent(jaundice.getJaundiceAppearing(), CodeDetailsConstants.JAUNDICE_APPEARING, componentComponents);
        fhirAssessmentMapper.createObservationComponent(jaundice.getNoJaundice(), CodeDetailsConstants.NO_JAUNDICE , componentComponents);
        fhirAssessmentMapper.createObservationComponent(jaundice.getSolesNotYellow(), CodeDetailsConstants.SOLES_NOT_YELLOW, componentComponents);
        observation.setComponent(componentComponents);
        return observation;
    }

    /**
     * Mapping for verySevereDisease observation.
     * 
     * @param verySevereDisease
     * @param codes
     * @return Observation
     */
    private Observation createVerySevereDisease(VerySevereDiseaseDTO verySevereDisease) {
        Observation observation = createObservation(CodeDetailsConstants.OBSERVATION_VERY_RARE_DISEASE);

        List<ObservationComponentComponent> componentComponents = new ArrayList<>();
        fhirAssessmentMapper.createObservationComponent(verySevereDisease.getStoppedFeeding(), CodeDetailsConstants.STOPED_FEEDING , componentComponents);
        fhirAssessmentMapper.createObservationComponent(verySevereDisease.getConvulsions(), CodeDetailsConstants.CONVULSIONS, componentComponents);
        fhirAssessmentMapper.createObservationComponent(verySevereDisease.getLowBodyTemperature(), CodeDetailsConstants.LOW_BODY_TEMPERATURE, componentComponents);
        fhirAssessmentMapper.createObservationComponent(verySevereDisease.getMovementOnStimulation(), CodeDetailsConstants.MOVEMENT_ON_STIMULATION , componentComponents);
        fhirAssessmentMapper.createObservationComponent(verySevereDisease.getSkinPustules(), CodeDetailsConstants.SKIN_PUSTULES, componentComponents);
        fhirAssessmentMapper.createObservationComponent(verySevereDisease.getUmbilicusRedOrDrainingPus(), CodeDetailsConstants.UNBILICUS_RED_OR_DRAINING_PUS, componentComponents);
        fhirAssessmentMapper.createObservationComponent(verySevereDisease.getSevereChestIndrawing(), CodeDetailsConstants.SEVERE_CHEST_INDRAWING, componentComponents);
        observation.setComponent(componentComponents);

        return observation;
    } 
    
    /**
     * Mapping for diarrhoea observation.
     * 
     * @param diarrhoea
     * @param codes
     * @return Observation
     */
    private Observation createDiarrhea(DiarrhoeaDTO diarrhoea) {
        Observation observation = createObservation(CodeDetailsConstants.OBSERVATION_DIARRHOEA);

        List<ObservationComponentComponent> componentComponents = new ArrayList<>();

        fhirAssessmentMapper.createObservationComponent(diarrhoea.getBloodInStool(), CodeDetailsConstants.BLOOD_IN_STOOL , componentComponents);
        fhirAssessmentMapper.createObservationComponent(diarrhoea.getMovementOnStimulation(), CodeDetailsConstants.MOVEMENT_ON_STIMULATION, componentComponents);
        fhirAssessmentMapper.createObservationComponent(diarrhoea.getNoMovementOnStimulation(), CodeDetailsConstants.NO_MOVEMENT_ON_STIMILATION, componentComponents);
        fhirAssessmentMapper.createObservationComponent(diarrhoea.getSkinPinch(), CodeDetailsConstants.SKIN_PINCH , componentComponents);
        fhirAssessmentMapper.createObservationComponent(diarrhoea.getSunkenEyes(), CodeDetailsConstants.SUNKEN_EYES, componentComponents);
        fhirAssessmentMapper.createObservationComponent(diarrhoea.getTimePeriod(), CodeDetailsConstants.TIME_PERIOD, componentComponents);
        fhirAssessmentMapper.createObservationComponent(diarrhoea.getRestlessOrIrritable(), CodeDetailsConstants.RESTLESS_OR_IRRITABLE, componentComponents);

        fhirAssessmentMapper.createObservationComponent(diarrhoea.getHasDiarrhoea(), "has diarrhoea", componentComponents);
        fhirAssessmentMapper.createObservationComponent(diarrhoea.getBloodyDiarrhoea(), " bloddy diarrhoea", componentComponents);
        observation.setComponent(componentComponents);
        
        return observation;
    } 

    /**
     * Mapping for breastfeedingProblem observation.
     * 
     * @param breastfeedingProblem
     * @param codes
     * @return Observation
     */
    private Observation createBreastfeedingProblem(BreastfeedingProblemDTO breastfeedingProblem) {
        Observation observation = createObservation(CodeDetailsConstants.OBSERVATION_BREAST_FEEDING_PROBLEM);

        List<ObservationComponentComponent> componentComponents = new ArrayList<>();

        fhirAssessmentMapper.createObservationComponent(breastfeedingProblem.getAnyBreastfeedingDifficulty(), CodeDetailsConstants.ANY_BREAST_FEEDING_DIFFICULTY , componentComponents);
        fhirAssessmentMapper.createObservationComponent(breastfeedingProblem.getLessThan8BreastfeedIn24hrs(), CodeDetailsConstants.LESS_THNA_8_BREASTFEED_IN_24HRS, componentComponents);
        fhirAssessmentMapper.createObservationComponent(breastfeedingProblem.getSwitchingBreastFrequently(), CodeDetailsConstants.SWITCHING_BREAST_FREQUENTLY, componentComponents);
        fhirAssessmentMapper.createObservationComponent(breastfeedingProblem.getNotIncreasingBFInIllness(), CodeDetailsConstants.NOT_INCREASING_BF_IN_ILLNESS , componentComponents);
        fhirAssessmentMapper.createObservationComponent(breastfeedingProblem.getReceivesOtherFoodsOrDrinks(), CodeDetailsConstants.RECEIVES_OTHER_FOOD_OR_DRINKS, componentComponents);
        fhirAssessmentMapper.createObservationComponent(breastfeedingProblem.getPositioning(), CodeDetailsConstants.POSITIONING, componentComponents);
        fhirAssessmentMapper.createObservationComponent(breastfeedingProblem.getAttachment(), CodeDetailsConstants.ATTACHMENT, componentComponents);
        fhirAssessmentMapper.createObservationComponent(breastfeedingProblem.getSuckling(), CodeDetailsConstants.SUCKLING, componentComponents);
        fhirAssessmentMapper.createObservationComponent(breastfeedingProblem.getNoFeedingProblem(), CodeDetailsConstants.NO_FEEDING_PROBLEM, componentComponents);
        observation.setComponent(componentComponents);

        return observation;
    }

    /**
     * Creats condition for diagnosis.
     * 
     * @param diagnosis
     * @param assessmenturl
     * @param assessment
     * @param bundle
     */
    private void createCondition(String diagnosis, String assessmenturl, UnderFiveIccmDTO assessment, Bundle bundle) {
        Condition condition = new Condition();
        condition.setSubject(new Reference(assessment.getPatientReference()));
        condition.setEncounter(new Reference(assessment.getEncounter()));
        condition.getRecordedDateElement().setValue(new Date());
        condition.setRecorder(new Reference(StringUtil.concatString(String.valueOf(ResourceType.Practitioner), Constants.FORWARD_SLASH,assessment.getProvenance().getUserId()))); // user
        ConditionStageComponent conditionStageComponent = new ConditionStageComponent();
        conditionStageComponent.setAssessment(List.of(new Reference(assessmenturl)));

        condition.setStage(List.of(conditionStageComponent));
        condition.setCode(fhirUtils.createCodeableConcept(diagnosis));

        String uuid = fhirUtils.getUniqueId();
        String fullUrl = StringUtil.concatString(Constants.FHIR_BASE_URL, uuid);
        String url = StringUtil.concatString(String.valueOf(ResourceType.Condition), Constants.FORWARD_SLASH, Constants.FHIR_BASE_URL, uuid);
        fhirUtils.setBundle(url, fullUrl, Bundle.HTTPVerb.POST, condition, bundle, assessment.getProvenance());
    }

    /**
     * Mapping for breastfeedingProblem observation.
     * 
     * @param nonBreastfeedingProblem
     * @param codes
     * @return
     */
    private Observation createNonBreastfeedingProblem(NonBreastfeedingProblemDTO nonBreastfeedingProblem) {
        Observation observation = createObservation(CodeDetailsConstants.OBSERVATION_NON_BREAST_FEEDING_PROBLEM);

        List<ObservationComponentComponent> componentComponents = new ArrayList<>();

        fhirAssessmentMapper.createObservationComponent(nonBreastfeedingProblem.getIncorrectlyPreparedMilk(), CodeDetailsConstants.INCORRECTLY_PREPARED_MILK , componentComponents);
        fhirAssessmentMapper.createObservationComponent(nonBreastfeedingProblem.getInsufficientReplacementFeeds(), CodeDetailsConstants.INSUFFICENT_REPLACEMENT_FEEDS, componentComponents);
        fhirAssessmentMapper.createObservationComponent(nonBreastfeedingProblem.getInappropriateReplacementFeeds(), CodeDetailsConstants.INAPPROPRIATE_REPLACEMENT_FEEDS, componentComponents);
        fhirAssessmentMapper.createObservationComponent(nonBreastfeedingProblem.getBottleFeeding(), CodeDetailsConstants.BOTTLE_FEEDING , componentComponents);
        fhirAssessmentMapper.createObservationComponent(nonBreastfeedingProblem.getFeedFormHIVPositiveMother(), CodeDetailsConstants.FEED_FROM_HIV_POSITIVE_MOTHER, componentComponents);
        fhirAssessmentMapper.createObservationComponent(nonBreastfeedingProblem.getLowWeightForAge(), CodeDetailsConstants.LOW_WEIGHT_FOR_AGE, componentComponents);
        fhirAssessmentMapper.createObservationComponent(nonBreastfeedingProblem.getThrush(), CodeDetailsConstants.THRUSH, componentComponents);    
        observation.setComponent(componentComponents);
        return observation;
    }

    /**
     * Creates notes mapping.
     * 
     * @param title
     * @param notes
     * @return Observation
     */
    private Observation createNotes(String title, String notes) {
        Observation observation = createObservation(title);
        if (StringUtils.isEmpty(notes)) {
            CodeableConcept codeableConcept = new CodeableConcept();
            codeableConcept.setText(notes);
            observation.setValue(codeableConcept);
        }
        return observation;
    }

    /**
     * Creates a clinical 
     * 
     * @param assessment
     * @param codes
     * @param bundle
     * @param provenance
     */
    private void createClinicalSummary(UnderFiveIccmDTO assessment, Bundle bundle, ProvenanceDTO provenance) {
        ClinicalSummaryAndSignsDTO clinicalSummaryAndSigns = assessment.getClinicalSummaryAndSigns();
        if (!Objects.isNull(clinicalSummaryAndSigns.getHeight())) {
            Observation heightObservation = createObservation(CodeDetailsConstants.OBSERVATION_HEIGHT);
            Quantity heightQuantity = new Quantity(null, clinicalSummaryAndSigns.getHeight(), null, null, clinicalSummaryAndSigns.getHeightUnit());
            heightObservation.setValue(heightQuantity);        
            ObservationComponentComponent heightObservationComponent = fhirAssessmentMapper.createObservationComponent("WAZ");
            heightObservationComponent.setValue(new Quantity(clinicalSummaryAndSigns.getWhz()));
            heightObservation.getComponent().add(heightObservationComponent);
            heightObservation.setEncounter(new Reference(assessment.getEncounter()));
            addObservationToBundle(heightObservation, bundle, assessment);
        }

        if (!Objects.isNull(clinicalSummaryAndSigns.getWeight())) {
            Observation weightObservation = createObservation(CodeDetailsConstants.OBSERVATION_WEIGHT);
            Quantity weightQuantity = new Quantity(null, clinicalSummaryAndSigns.getWeight(), null, null, clinicalSummaryAndSigns.getWeightUnit());
            weightObservation.setValue(weightQuantity);
            ObservationComponentComponent weightObservationComponent = fhirAssessmentMapper.createObservationComponent("WHZ");
            weightObservationComponent.setValue(new Quantity(clinicalSummaryAndSigns.getWhz()));
            weightObservation.getComponent().add(weightObservationComponent);
            addObservationToBundle(weightObservation, bundle, assessment);
        }

        if(!Objects.isNull(clinicalSummaryAndSigns.getTemperature())) {
            Observation temperatureObservation = createObservation(CodeDetailsConstants.OBSERVATION_TEMPERATURE);
            Quantity temperatureQuantity = new Quantity(null, clinicalSummaryAndSigns.getTemperature(), null, null, clinicalSummaryAndSigns.getTemperatureUnit());
            temperatureObservation.setValue(temperatureQuantity);
            addObservationToBundle(temperatureObservation, bundle, assessment);
        }

        Observation signsObservation = createObservation(CodeDetailsConstants.OBSERVATION_CLINICAL_SUMMARY);
        List<ObservationComponentComponent> componentComponents = new ArrayList<>();
        fhirAssessmentMapper.createObservationComponent(clinicalSummaryAndSigns.getAlbendazole(), CodeDetailsConstants.ALBENDAZOLE , componentComponents);
        fhirAssessmentMapper.createObservationComponent(clinicalSummaryAndSigns.getImmunisationStatus(), CodeDetailsConstants.IMMUNISATION_STATUS, componentComponents);
        fhirAssessmentMapper.createObservationComponent(clinicalSummaryAndSigns.getVitAForMother(), CodeDetailsConstants.VIT_A_FOR_MOTHER, componentComponents);
        fhirAssessmentMapper.createObservationComponent(clinicalSummaryAndSigns.getImmunisationStatus(), CodeDetailsConstants.IMMUNISATION_STATUS , componentComponents);
        fhirAssessmentMapper.createObservationComponent(clinicalSummaryAndSigns.getBreastFeeding(), CodeDetailsConstants.BREAST_FEEDING , componentComponents);
        fhirAssessmentMapper.createObservationComponent(clinicalSummaryAndSigns.getExclusiveBreastFeeding(), CodeDetailsConstants.EXCLUSIVELY_BREASTFEEDING , componentComponents);
        fhirAssessmentMapper.createObservationComponent(clinicalSummaryAndSigns.getMuac(), CodeDetailsConstants.MUAC , componentComponents);

        if (Objects.isNull(clinicalSummaryAndSigns.getRespirationRate())) {
            for (Double rate : clinicalSummaryAndSigns.getRespirationRate()) {
                ObservationComponentComponent observationComponent = fhirAssessmentMapper.createObservationComponent(CodeDetailsConstants.RESPIRATION_RATE);
                Quantity respirationQuantity = new Quantity(null, rate, null, null, "min");
                observationComponent.setValue(respirationQuantity);
                componentComponents.add(observationComponent);
            }
        }
        signsObservation.setComponent(componentComponents);
        addObservationToBundle(signsObservation, bundle, assessment);   
    }

    /**
     * {@inheritDoc}
     */
    public Map<String, Object> getMedicalReviewSummaryByEncouter(MedicalReviewRequestDTO request, List<String> examinationNames) { 
        IGenericClient client = fhirUtils.getClient(fhirUtils.getFhirBaseUrl(), UserContextHolder.getUserDto().getClient(), CommonUtil.getAuthToken());
        fhirUtils.initiateCodesMap();
        Map<String, Object> response = new HashMap<>();
        if (!Objects.isNull(request.getEncounterId())) {
            Bundle bundle = client.search().byUrl(String.format(Constants.MEDICAL_REVIEW_UNDER_5_DETAILS_QUERY, request.getPatientReference(), request.getEncounterId())).returnBundle(Bundle.class).execute();
            if (!Objects.isNull(bundle.getEntry()) && !bundle.getEntry().isEmpty()) {
                bundle.getEntry().forEach(resource -> {
                    Observation observation = (Observation) resource.getResource();
                    String keyName = observation.getCode().getText();
                    if (keyName.equals(CodeDetailsConstants.OBSERVATION_PRESENTING_COMPLAINTS) || keyName.equals(CodeDetailsConstants.OBSERVATION_CLINICAL_NOTES)
                            || keyName.equals(CodeDetailsConstants.OBSERVATION_SYSTEMIC_EXAMINATION)) {
                        response.put(keyName, observation.getCode().getText());
                    } else if (examinationNames.contains(keyName)) {
                        if (!response.containsKey(CodeDetailsConstants.EXAMINATION)) {
                            response.put(CodeDetailsConstants.EXAMINATION, new HashMap<>());
                        }
                        Map<String, Object> examinations = (Map) response.get(CodeDetailsConstants.EXAMINATION);
                        examinations.put(keyName, setObservationComponent(observation.getComponent()));
                    } else if (CodeDetailsConstants.UNDER_5_SIGNS.contains(keyName)) {
                        response.put(keyName, observation.getComponent()
                                    .stream()
                                    .map(component -> component.getCode().getText())
                                    .collect(Collectors.toList()));
                    }
                });
            }         
        } 
        return response;
    }

    /**
     * Sets a observation componenet from observation resoure.
     * 
     * @param componentComponents
     * @param questionMap
     * @return List<Map<String, Object>>
     */
    private List<Map<String, Object>> setObservationComponent(List<ObservationComponentComponent> componentComponents) {
        List<Map<String, Object>> componentResponse = new ArrayList<>();
        componentComponents.forEach(component -> {
            Object value = null;
            String keyName = component.getCode().getText();
            Map<String, Object> dataMap = new HashMap<>();
            if (component.getValue() instanceof CodeableConcept) {
                value = component.getValueCodeableConcept().getText();
                if (Constants.YES.equals(value) || Constants.NO.equals(value)) {
                    value = Constants.YES.equals(value) ? true : false;
                } 
            } else if (component.getValue() instanceof Quantity) {
                Quantity quantity = component.getValueQuantity();
                value = quantity.getValueElement();
            } else if (component.getValue() instanceof StringType) {
                value = component.getValueStringType();
            }
            dataMap.put(Constants.TITLE, fhirUtils.getCodeDetails().get(keyName));
            dataMap.put(Constants.VALUE, value);
            componentResponse.add(dataMap);
        });
        return componentResponse;
    }

    /**
     * Mapping for general danger signs observation.
     * 
     * @param generalDangerSigns
     * @return
     */
    private Observation createGeneralDangerSigns(GeneralDangerSigns generalDangerSigns) {
        Observation observation = createObservation(CodeDetailsConstants.OBSERVATION_GENERAL_DANGER_SIGNS);

        List<ObservationComponentComponent> componentComponents = new ArrayList<>();
        fhirAssessmentMapper.createObservationComponent(generalDangerSigns.getConvulsingNow(), CodeDetailsConstants.CONVULSING_NOW , componentComponents);
        fhirAssessmentMapper.createObservationComponent(generalDangerSigns.getUnableToDringOrBreastfeed(), CodeDetailsConstants.UNABLE_TO_DRINK_OR_BREASTFEED , componentComponents);
        fhirAssessmentMapper.createObservationComponent(generalDangerSigns.getVomitingEverything(), CodeDetailsConstants.VOMITING_EVERYTHING , componentComponents);
        fhirAssessmentMapper.createObservationComponent(generalDangerSigns.getHistoryOfConvulsion(), CodeDetailsConstants.HISTORY_OF_CONVULSION , componentComponents);
        fhirAssessmentMapper.createObservationComponent(generalDangerSigns.getLethargicOrUnconscious(), CodeDetailsConstants.LETHARGIC_OR_UNCONSCIOUS , componentComponents);

        observation.setComponent(componentComponents);

        return observation;

    }

    /**
     * Mapping for cough observation.
     * 
     * @param cough
     * @return
     */
    private Observation createCough(CoughDTO cough) {
        Observation observation = createObservation(CodeDetailsConstants.OBSERVATION_COUGH);

        List<ObservationComponentComponent> componentComponents = new ArrayList<>();
        fhirAssessmentMapper.createObservationComponent(cough.getCoughOrDIfficultBreathing(), CodeDetailsConstants.COUGH_OR_DIFFICULT_BREATHING , componentComponents);
        fhirAssessmentMapper.createObservationComponent(cough.getNoOfDays(), "days", CodeDetailsConstants.NO_OF_DAYS, componentComponents);
        fhirAssessmentMapper.createObservationComponent(cough.getChestIndrawing(), CodeDetailsConstants.CHEST_INDRAWING , componentComponents);
        fhirAssessmentMapper.createObservationComponent(cough.getStridor(), CodeDetailsConstants.STRIDOR , componentComponents);

        observation.setComponent(componentComponents);

        return observation;
    }

    /**
     * Mapping for fever observation.
     * 
     * @param fever
     * @return
     */
    private Observation createFever(FeverDTO fever) {
        Observation observation = createObservation(CodeDetailsConstants.OBSERVATION_FEVER);

        List<ObservationComponentComponent> componentComponents = new ArrayList<>();
        fhirAssessmentMapper.createObservationComponent(fever.getHasFever(), CodeDetailsConstants.HAS_FEVER , componentComponents);
        fhirAssessmentMapper.createObservationComponent(fever.getIsMotherHasFever(), CodeDetailsConstants.IS_MOTHER_HAS_FEVER , componentComponents);
        fhirAssessmentMapper.createObservationComponent(fever.getNoOfDays(), "days", CodeDetailsConstants.NO_OF_DAYS, componentComponents);
        fhirAssessmentMapper.createObservationComponent(fever.getMicroscopyResult(), CodeDetailsConstants.MICROSCOPY_RESULT, componentComponents);
        observation.setComponent(componentComponents);

        return observation;
    }

    /**
     * Mapping for ear problem observation.
     * 
     * @param earProblem
     * @return
     */
    private Observation createEarProblem(EarProblemDTO earProblem) {
        Observation observation = createObservation(CodeDetailsConstants.OBSERVATION_EAR_PROBLEM);

        List<ObservationComponentComponent> componentComponents = new ArrayList<>();
        fhirAssessmentMapper.createObservationComponent(earProblem.getEarDischarge(), CodeDetailsConstants.EAR_DISCHARGE, componentComponents);
        fhirAssessmentMapper.createObservationComponent(earProblem.getHasEarPain(), CodeDetailsConstants.HAS_EAR_PAIN, componentComponents);
        fhirAssessmentMapper.createObservationComponent(earProblem.getNoOfDays(), "days", CodeDetailsConstants.NO_OF_DAYS, componentComponents);
        observation.setComponent(componentComponents);

        return observation;
    }

    /**
     * Mapping for anaemia observation.
     * 
     * @param anaemia
     * @return
     */
    private Observation createAnaemia(AnaemiaDTO anaemia) {
        Observation observation = createObservation(CodeDetailsConstants.OBSERVATION_ANAEMIA);

        List<ObservationComponentComponent> componentComponents = new ArrayList<>();
        fhirAssessmentMapper.createObservationComponent(anaemia.getAppetiteTest(), CodeDetailsConstants.APPETITE_TEST , componentComponents);
        observation.setComponent(componentComponents);

        return observation;
    }

    /**
     * Mapping signs.
     * 
     * @param signs
     * @param observationName
     * @param refUrl
     * @return
     */
    private Observation createSigns(List<String> signs, String observationName, String refUrl) {
        Observation observation = createObservation(observationName);
        observation.addHasMember(new Reference(refUrl));
		for (String sign : signs) {
            observation.getComponent().add(fhirAssessmentMapper.createObservationComponent(sign));
        }
		return observation;
    }

    /**
     * Creates hiv rdt test observation.
     * 
     * @param hivrdt
     * @return observation
     */
    private Observation createHIVRDT(HivRdtTestDTO hivrdt) {
        Observation observation = createObservation(CodeDetailsConstants.OBSERVATION_HIV_RDT);

        List<ObservationComponentComponent> componentComponents = new ArrayList<>();
        fhirAssessmentMapper.createObservationComponent(hivrdt.getMother(), CodeDetailsConstants.MOTHER, componentComponents);
        fhirAssessmentMapper.createObservationComponent(hivrdt.getChild(), CodeDetailsConstants.CHILD, componentComponents);
        observation.setComponent(componentComponents);
        return observation;
    }

    /*
     * {@inheritDoc}
     */
    public Map<String, Object> getMedicalReviewDetailsForUnderFive(MedicalReviewRequestDTO request) {
        Map<String, Object> response = null;
        if (Constants.ICCM_ABOVE_2M_5Y.equals(request.getAssessmentName())) {
            response = getMedicalReviewSummaryByEncouter(request, CodeDetailsConstants.UNDER_5_YEARS_EXAMNIANTION);
        } else if (Constants.ICCM_UNDER_2M.equals(request.getAssessmentName())) {
            response = getMedicalReviewSummaryByEncouter(request, CodeDetailsConstants.UNDER_2_MONTHS_EXAMNIANTION);
        }
        return response;
    }
}
