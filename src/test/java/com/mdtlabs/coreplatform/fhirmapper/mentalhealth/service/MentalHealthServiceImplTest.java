package com.mdtlabs.coreplatform.fhirmapper.mentalhealth.service;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.assessment.service.AssessmentService;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.MetaCodeConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.*;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import org.hl7.fhir.r4.model.*;
import org.hl7.fhir.r4.model.Bundle;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirBundlePoster;
import com.mdtlabs.coreplatform.fhirmapper.converter.CommonConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.EncounterConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.QuestionnaireResponseConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.VitalSignsConverter;
import com.mdtlabs.coreplatform.fhirmapper.mentalhealth.service.impl.MentalHealthServiceImpl;

/**
 * <p>
 * MentalHealthServiceImplTest class used to test all possible positive
 * and negative cases for all methods and conditions used in
 * MentalHealthServiceImpl class.
 * </p>
 *
 * @author Nandhakumar Karthikeyan created on Feb 9, 2023
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class MentalHealthServiceImplTest {

    /**
     * Production code that needs a complete result set calls a {@code getAllPages*} variant, which
     * pages the same FHIR search rather than issuing a different one. Delegating each variant to its
     * unpaged counterpart keeps every URL stub in this class meaningful without having to write it
     * twice, and preserves the district scoping the unpaged call had. Paging itself is covered by
     * {@code RestApiUtilTest}.
     */
    @BeforeEach
    void stubPagedFhirFetch() {
        lenient().doAnswer(invocation -> restApiUtil.getBatchRequest(invocation.getArgument(0)))
                .when(restApiUtil).getAllPagesForCurrentUser(anyString());
        lenient().doAnswer(invocation -> restApiUtil.getBatchRequestForCurrentUser(invocation.getArgument(0)))
                .when(restApiUtil).getAllPagesForCurrentUser(anyString());
        lenient().doAnswer(invocation -> restApiUtil.getBatchRequest(invocation.getArgument(0),
                        invocation.getArgument(1)))
                .when(restApiUtil).getAllPages(anyString(), any());
    }

    @InjectMocks
    MentalHealthServiceImpl mentalHealthService;

    @Mock
    RestApiUtil restApiUtil;

    @Mock
    FhirBundlePoster fhirBundlePoster;

    @Mock
    EncounterConverter encounterConverter;

    @Mock
    QuestionnaireResponseConverter questionnaireResponseConverter;

    @Mock
    VitalSignsConverter vitalSignsConverter;
    
    @Mock
    CommonConverter commonConverter;

    @Mock
    FhirUtils fhirUtils;

    @Mock
    AssessmentService assessmentService;

    @Test
    void createMentalHealth() {
        AssessmentDTO request = TestDataProvider.getAssessmentDTO();
        request.setPhq9(TestDataProvider.getMentalHealthRequest());
        request.setMemberReference(TestConstants.ONE.toString());
        request.setUserId(1L);
        request.setSiteId(2L);
        request.setPhq4(TestDataProvider.getMentalHealthRequest());
        request.setGad7(TestDataProvider.getMentalHealthRequest());
        request.setEncounter(TestDataProvider.getEncounterDTO());
        request.getEncounter().setId(TestDataProvider.getEncounterDTO().getId());
        request.getEncounter().setProvenance(TestDataProvider.getProvenance());
        request.getEncounter().getProvenance().setOrganizationId(TestConstants.UNIQUE_ID);
        request.getEncounter().setPatientReference(TestConstants.PATIENT_REFERENCE);
        request.setPatientId(TestConstants.PATIENT_ID);
        request.setId(TestConstants.ENCOUNTER_REFERENCE);
        request.setAssessmentTakenOn(new Date());
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        Encounter encounter = TestDataProvider.getEncounter();
        Location location = TestDataProvider.getLocation();
        Observation observation = TestDataProvider.getMentalHealthObservation();
        //Observation observation = new Observation();
        // Observation mentalHealthObservation = TestDataProvider.getMentalHealthObservation();
        observation.setDerivedFrom(List.of((new Reference(
                String.format(FhirConstants.QUESTIONNAIRE_RESPONSE_ID,TestConstants.ONE_STR)))));
        QuestionnaireResponse questionnaireResponse = TestDataProvider.getQuestionnaireResponse();
        ResponseEntity<FhirResponseDTO> response = new ResponseEntity<>(new FhirResponseDTO(), HttpStatus.OK);
        Bundle bundle = new Bundle();
        String bundleDto = "";
        String url = String.format(Constants.GET_MEMBER_ID, request.getMemberReference());
        HttpHeaders headers = new HttpHeaders();
        bundle.addEntry()
                .setFullUrl(request.getMemberReference())
                .setResource(relatedPerson)
                .getRequest()
                .setUrl(String.format(FhirConstants.RELATED_PERSON_ID, relatedPerson.getIdPart()))
                .setMethod(Bundle.HTTPVerb.PUT);
        Bundle relatedBundle = TestDataProvider.getRelatedPersonBundle();
        relatedBundle.addEntry()
                        .setResource(relatedPerson);
        VitalSignsDTO vitalSignsDTO = new VitalSignsDTO();
        Observation vitalSignsObservation = vitalSignsConverter.createOrUpdateVitalSigns(vitalSignsDTO, bundle);

        //when
        when(restApiUtil.getPatientById(any())).thenReturn(TestDataProvider.getPatient());
        when(restApiUtil.getBatchRequestForCurrentUser(url)).thenReturn(bundle);
        when(encounterConverter.createEncounter(null, relatedPerson, location,
                null, new Date())).thenReturn(encounter);
        when(questionnaireResponseConverter.createMentalHealthQuestionnaireResponse(request.getPhq9(), request.getAssessmentTakenOn() , Constants.PHQ9)).thenReturn(questionnaireResponse);
        when(questionnaireResponseConverter.createMentalHealthQuestionnaireResponse(request.getPhq9(), request.getAssessmentTakenOn() , Constants.PHQ4)).thenReturn(questionnaireResponse);
        when(questionnaireResponseConverter.createMentalHealthQuestionnaireResponse(request.getPhq9(), request.getAssessmentTakenOn() , Constants.GAD7)).thenReturn(questionnaireResponse);

        when(vitalSignsConverter.createOrUpdateVitalSigns(vitalSignsDTO,bundle)).thenReturn(observation);
        when(restApiUtil.constructRequestEntity(bundle)).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(restApiUtil.postBatchRequest(TestConstants.URL, new HttpEntity<>(bundleDto, headers))).thenReturn(
                response);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(
                response);

        mentalHealthService.createMentalHealth(request);
        verify(questionnaireResponseConverter, atLeastOnce()).createMentalHealthQuestionnaireResponse(request.getPhq9(), request.getAssessmentTakenOn() , Constants.PHQ9);
    }


    @Test
    void createQuestionnaireResponse(){
        AssessmentDTO request = TestDataProvider.getAssessmentDTO();
        request.setPhq4(TestDataProvider.getMentalHealthRequest());
        request.setPhq9(TestDataProvider.getMentalHealthRequest());
        request.setGad7(TestDataProvider.getMentalHealthRequest());
        Patient patient = TestDataProvider.getPatient();
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        Encounter encounter = TestDataProvider.getEncounter();
        Bundle bundle = new Bundle();
        ProvenanceDTO provenanceDTO = TestDataProvider.getProvenance();
        request.getEncounter().getProvenance().setOrganizationId(TestConstants.UNIQUE_ID);
              QuestionnaireResponse questionnaireResponse = TestDataProvider.getQuestionnaireResponse();
        questionnaireResponse.setAuthor(TestDataProvider.getQuestionnaireResponse().getAuthor());
        Map<String, QuestionnaireResponse> questionnaireResponses = new HashMap<>();
        questionnaireResponses.put(Constants.PHQ4, questionnaireResponse);

        //when
        when(questionnaireResponseConverter.createMentalHealthQuestionnaireResponse(
                request.getPhq4(), request.getAssessmentTakenOn(), Constants.PHQ4)).thenReturn(questionnaireResponse);
        when(questionnaireResponseConverter.createMentalHealthQuestionnaireResponse(
                request.getPhq9(), request.getAssessmentTakenOn(), Constants.PHQ9)).thenReturn(questionnaireResponse);
        when(questionnaireResponseConverter.createMentalHealthQuestionnaireResponse(
                request.getGad7(), request.getAssessmentTakenOn(), Constants.GAD7)).thenReturn(questionnaireResponse);
        mentalHealthService.createQuestionnaireResponse(request,patient,relatedPerson,encounter,bundle,provenanceDTO);
    }

    @Test
    void getMentalHealthDetails() {
        RequestDTO request = TestDataProvider.getRequestDTO();
        MentalHealthDTO mentalHealthDTO = new MentalHealthDTO();
        QuestionnaireResponse response = TestDataProvider.getQuestionnaireResponse();
        request.setMemberReference(TestConstants.STRING_VALUE);
        mentalHealthDTO.setMentalHealthDetails(List.of(TestDataProvider.getMentalHealthDetailsDTO()));
        mentalHealthDTO.setEncounterId(fhirUtils.getIdFromReference(response.getEncounter().getReference()));
        mentalHealthDTO.setQuestionnaireId(TestConstants.UNIQUE_ID);
        Bundle bundle = new Bundle();
        bundle.addEntry()
                .setFullUrl(request.getMemberReference())
                .setResource(response)
                .getRequest()
                .setUrl(String.format(Constants.QUESTIONNAIRE_RESPONSE_BY_MEMBER_ID, request.getMemberReference(), request.getType()))
                .setMethod(Bundle.HTTPVerb.GET);
        //when
        when(restApiUtil.getBatchRequestForCurrentUser(any())).thenReturn(bundle);
        mentalHealthService.getMentalHealthDetails(request);

    }

    @Test
    void createMentalHealthCondition() {
        AssessmentDTO mentalHealth = TestDataProvider.getAssessmentDTO();
        Bundle bundle = new Bundle();
        Bundle relatedPersonBundle = TestDataProvider.getRelatedPersonBundle();
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();

        bundle.addEntry()
                .setResource(relatedPerson);
        Patient patient = TestDataProvider.getPatient();
        mentalHealth.setEncounter(TestDataProvider.getEncounterDTO());
        Observation substanceAbuse = TestDataProvider.getSubstanceAbuseObservation();
        Observation suicideScreener = TestDataProvider.getSuicideScreenerObservation();
        Encounter encounter = TestDataProvider.getEncounter();

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(any())).thenReturn(bundle);
        when(restApiUtil.getEncounterByIdForCurrentUser(mentalHealth.getEncounter().getId())).thenReturn(encounter);
        when(assessmentService.createSubstanceAbuseObservation(mentalHealth, encounter)).thenReturn(substanceAbuse);
        when(assessmentService.createSuicideObservation(mentalHealth, encounter)).thenReturn(suicideScreener);
        mentalHealthService.createMentalHealthCondition(mentalHealth);
    }

    @Test
    void getMentalHealthCondition() {
        AssessmentDTO request = TestDataProvider.getAssessmentDTO();
        request.setMemberReference(TestConstants.STRING_VALUE);
        Bundle observationBundle = TestDataProvider.getObservationBundle();
        request.setType(MetaCodeConstants.SUICIDE_SCREENER_KEY);
        request.setType(MetaCodeConstants.SUBSTANCE_ABUSE_KEY);
        Observation response = new Observation();
        response.setComponent(TestDataProvider.getObservstionComponentList());

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(any())).thenReturn(observationBundle);
        mentalHealthService.getMentalHealthCondition(request);
    }

}
