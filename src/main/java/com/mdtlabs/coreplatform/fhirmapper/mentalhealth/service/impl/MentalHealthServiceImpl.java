package com.mdtlabs.coreplatform.fhirmapper.mentalhealth.service.impl;

import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.MetaCodeConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RiskDetailsRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.VitalSignsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.converter.CommonConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.EncounterConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.QuestionnaireResponseConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.VitalSignsConverter;
import com.mdtlabs.coreplatform.fhirmapper.mentalhealth.service.MentalHealthService;
import org.hl7.fhir.r4.model.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * <p>
 * This class implements the mental health service class and contains business logic for the operations of mental health
 * entity.
 * </p>
 *
 * @author Karthick Murugesan created on Feb 07, 2023
 */
@Service
public class MentalHealthServiceImpl implements MentalHealthService {

    private final RestApiUtil restApiUtil;

    @Value("${app.fhir-server-url}")
    private String fhirServerUrl;

    private final QuestionnaireResponseConverter questionnaireResponseConverter;
    private final EncounterConverter encounterConverter;
    private final CommonConverter commonConverter;
    private final VitalSignsConverter vitalSignsConverter;

    public MentalHealthServiceImpl(QuestionnaireResponseConverter questionnaireResponseConverter,
            EncounterConverter encounterConverter, CommonConverter commonConverter, RestApiUtil restApiUtil,
            VitalSignsConverter vitalSignsConverter) {
        this.questionnaireResponseConverter = questionnaireResponseConverter;
        this.encounterConverter = encounterConverter;
        this.commonConverter = commonConverter;
        this.restApiUtil = restApiUtil;
        this.vitalSignsConverter = vitalSignsConverter;
    }

    /**
     * {@inheritDoc}
     */
    public void createMentalHealth(AssessmentDTO mentalHealth) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId(mentalHealth.getUserId().toString());
        provenanceDTO.setOrganizationId(mentalHealth.getSiteId().toString());
        provenanceDTO.setModifiedDate(new Date());
        String url = String.format(Constants.GET_MEMBER_ID, mentalHealth.getRelatedPersonFhirId());
        Bundle relatedPersonBundle = restApiUtil.getBatchRequest(url);
        RelatedPerson relatedPerson = (RelatedPerson) relatedPersonBundle.getEntry().getFirst().getResource();
        Patient patient = Objects.isNull(mentalHealth.getPatientId())
                ? null
                : restApiUtil.getPatientById(
                        StringUtil.concatString(fhirServerUrl, FhirConstants.PATIENT, Constants.FORWARD_SLASH,
                                mentalHealth.getPatientId()));
        if (Objects.nonNull(patient) || Objects.nonNull(relatedPerson)) {
            Encounter encounter = encounterConverter.createEncounter(patient, relatedPerson, null, null,
                    mentalHealth.getAssessmentTakenOn());
            commonConverter.setEncounterDetailsInBundle(bundle, encounter, FhirConstants.ENCOUNTER_IDENTIFIER_URL, provenanceDTO);
            Map<String, QuestionnaireResponse> questionnaireResponses = createQuestionnaireResponse(mentalHealth,
                    patient, relatedPerson, encounter, bundle, provenanceDTO);
            Observation riskObservation = createRiskDetailsObservation(mentalHealth, encounter);
            setObservationDetails(bundle, patient, relatedPerson, riskObservation,
                    FhirConstants.RISK_DETAILS_IDENTIFIER_URL, provenanceDTO);
            setVitalSigns(patient, relatedPerson, bundle, riskObservation, questionnaireResponses, provenanceDTO);
            restApiUtil.postBatchRequest(fhirServerUrl, restApiUtil.constructRequestEntity(bundle));
        }
    }

    /**
     * <p>
     * This method is used to set Vital Sign information of Mental health.
     * </p>
     *
     * @param patient                {@link Patient} - Patient details
     * @param relatedPerson          {@link RelatedPerson} - Related person details
     * @param bundle                 {@link Bundle} - Bundle Object with all entities
     * @param riskObservation        {@link Observation} - Observation entity
     * @param questionnaireResponses a {@link Map} of Questionnaire entities
     */
    private void setVitalSigns(Patient patient, RelatedPerson relatedPerson, Bundle bundle, Observation riskObservation,
            Map<String, QuestionnaireResponse> questionnaireResponses, ProvenanceDTO provenanceDTO) {
        VitalSignsDTO vitalSignsDTO = new VitalSignsDTO();
        vitalSignsDTO.setRelatedPersonId(relatedPerson.getIdPart());
        if (questionnaireResponses.containsKey(Constants.PHQ4)) {
            vitalSignsDTO.setPhq4(questionnaireResponses.get(Constants.PHQ4));
        }
        if (questionnaireResponses.containsKey(Constants.PHQ9)) {
            vitalSignsDTO.setPhq9(questionnaireResponses.get(Constants.PHQ9));
        }
        if (questionnaireResponses.containsKey(Constants.GAD7)) {
            vitalSignsDTO.setGad7(questionnaireResponses.get(Constants.GAD7));
        }
        vitalSignsDTO.setRiskDetailsObservation(riskObservation);
        Observation vitalSignsObservation = vitalSignsConverter.createOrUpdateVitalSigns(vitalSignsDTO, bundle);
        commonConverter.setObservationText(vitalSignsObservation, FhirConstants.VITAL_SIGNS);
        setObservationDetails(bundle, patient, null, vitalSignsObservation,
                FhirConstants.VITAL_SIGNS_IDENTIFIER_URL, provenanceDTO);
    }

    /**
     * {@inheritDoc}
     */
    public Map<String, QuestionnaireResponse> createQuestionnaireResponse(AssessmentDTO requestDTO, Patient patient,
            RelatedPerson relatedPerson, Encounter encounter, Bundle bundle, ProvenanceDTO provenanceDTO) {
        Map<String, QuestionnaireResponse> questionnaireResponses = new HashMap<>();
        QuestionnaireResponse questionnaireResponse = null;
        if (Objects.nonNull(requestDTO.getPhq4())) {
            questionnaireResponse = questionnaireResponseConverter.createMentalHealthQuestionnaireResponse(
                    requestDTO.getPhq4(), requestDTO.getAssessmentTakenOn(), Constants.PHQ4);
            questionnaireResponseConverter.setReference(questionnaireResponse, patient, relatedPerson);
            commonConverter.setQuestionnaireResponseReference(questionnaireResponse, null, encounter);
            questionnaireResponse.setAuthor(new Reference(String.format(FhirConstants.ORGANIZATION_ID,
                    requestDTO.getEncounter().getProvenance().getOrganizationId())));
            commonConverter.setQuestionnarieDetailsInBundle(bundle, questionnaireResponse,
                    FhirConstants.PHQ4_QUESTIONNAIRERESPONSE_IDENTIFIER_URL, provenanceDTO);
            questionnaireResponses.put(Constants.PHQ4, questionnaireResponse);
        }

        if (Objects.nonNull(requestDTO.getPhq9())) {
            questionnaireResponse = questionnaireResponseConverter.createMentalHealthQuestionnaireResponse(
                    requestDTO.getPhq9(), requestDTO.getAssessmentTakenOn(), Constants.PHQ9);
            questionnaireResponseConverter.setReference(questionnaireResponse, patient, relatedPerson);
            commonConverter.setQuestionnaireResponseReference(questionnaireResponse, null, encounter);
            questionnaireResponse.setAuthor(new Reference(String.format(FhirConstants.ORGANIZATION_ID,
                    requestDTO.getEncounter().getProvenance().getOrganizationId())));
            commonConverter.setQuestionnarieDetailsInBundle(bundle, questionnaireResponse,
                    FhirConstants.PHQ9_QUESTIONNAIRERESPONSE_IDENTIFIER_URL, provenanceDTO);
            questionnaireResponses.put(Constants.PHQ9, questionnaireResponse);
        }

        if (Objects.nonNull(requestDTO.getGad7())) {
            questionnaireResponse = questionnaireResponseConverter.createMentalHealthQuestionnaireResponse(
                    requestDTO.getGad7(), requestDTO.getAssessmentTakenOn(), Constants.GAD7);
            questionnaireResponseConverter.setReference(questionnaireResponse, patient, relatedPerson);
            commonConverter.setQuestionnaireResponseReference(questionnaireResponse, null, encounter);
            questionnaireResponse.setAuthor(new Reference(String.format(FhirConstants.ORGANIZATION_ID,
                    requestDTO.getEncounter().getProvenance().getOrganizationId())));
            commonConverter.setQuestionnarieDetailsInBundle(bundle, questionnaireResponse,
                    FhirConstants.GAD7_QUESTIONNAIRERESPONSE_IDENTIFIER_URL, provenanceDTO);
            questionnaireResponses.put(Constants.GAD7, questionnaireResponse);
        }
        return questionnaireResponses;
    }

    /**
     * <p>
     * This method is used to create Risk detail observation entity.
     * </p>
     *
     * @param assessmentDTO {@link AssessmentDTO} - Request Object with mental health details
     * @param encounter     {@link Encounter} - Encounter entity with current encounter details
     * @return A {@link Observation} Entity with Risk details.
     */
    private Observation createRiskDetailsObservation(AssessmentDTO assessmentDTO, Encounter encounter) {
        RiskDetailsRequestDTO riskDetailsRequestDTO = new RiskDetailsRequestDTO();
        Observation observation = null;
        if (Objects.nonNull(assessmentDTO.getPhq4())) {
            riskDetailsRequestDTO.getRiskDetails()
                    .put(FhirConstants.PHQ4_RISK_LEVEL, assessmentDTO.getPhq4().getRiskLevel());
        }
        if (Objects.nonNull(assessmentDTO.getPhq9())) {
            riskDetailsRequestDTO.getRiskDetails()
                    .put(FhirConstants.PHQ9_RISK_LEVEL, assessmentDTO.getPhq9().getRiskLevel());
        }
        if (Objects.nonNull(assessmentDTO.getGad7())) {
            riskDetailsRequestDTO.getRiskDetails()
                    .put(FhirConstants.GAD7_RISK_LEVEL, assessmentDTO.getGad7().getRiskLevel());
        }
        if (!riskDetailsRequestDTO.getRiskDetails().isEmpty()) {
            observation = commonConverter.createRiskDetailsObservation(riskDetailsRequestDTO,
                    assessmentDTO.getAssessmentTakenOn(), MetaCodeConstants.RISK_DETAILS_KEY);
            commonConverter.setObservationEncounterAndOrganization(observation, null, encounter);
            commonConverter.setObservationText(observation, MetaCodeConstants.RISK_DETAILS);
        }
        return observation;
    }

    /**
     * Set observation details in FHIR bundle resource
     *
     * @param bundle        {@link Bundle} -   The FHIR bundle resource
     * @param patient       {@link Patient} -  The FHIR Patient entity
     * @param relatedPerson {@link RelatedPerson} - The FHIR Related Person entity
     * @param observation   {@link Observation} - The FHIR Observation entity
     * @param identifierUrl {@link String} The Observation identifier url
     */
    private void setObservationDetails(Bundle bundle, Patient patient, RelatedPerson relatedPerson,
            Observation observation, String identifierUrl, ProvenanceDTO provenanceDTO) {
        if (Objects.nonNull(observation)) {
            commonConverter.setObservationReference(observation, patient, relatedPerson);
            commonConverter.setObservationDetailsInBundle(bundle, observation, identifierUrl, provenanceDTO);
        }
    }

}
