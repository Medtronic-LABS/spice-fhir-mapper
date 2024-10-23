package com.mdtlabs.coreplatform.fhirmapper.mentalhealth.service;

import java.util.Date;
import java.util.List;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Location;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.QuestionnaireResponse;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.RelatedPerson;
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
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.VitalSignsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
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

    @InjectMocks
    MentalHealthServiceImpl mentalHealthService;

    @Mock
    RestApiUtil restApiUtil;

    @Mock
    EncounterConverter encounterConverter;

    @Mock
    QuestionnaireResponseConverter questionnaireResponseConverter;

    @Mock
    VitalSignsConverter vitalSignsConverter;
    
    @Mock
    CommonConverter commonConverter;

    @Test
    void createMentalHealth() {
        AssessmentDTO request = TestDataProvider.getAssessmentDTO();
        request.setPhq9(TestDataProvider.getMentalHealthRequest());
        request.setMemberReference(TestConstants.ONE.toString());
        request.setUserId(1L);
        request.setSiteId(2L);
//        request.setRelatedPersonFhirId(TestConstants.ONE.toString());
        request.getEncounter().setPatientReference(TestConstants.PATIENT_REFERENCE);
        request.setId(TestConstants.ENCOUNTER_REFERENCE);
        request.setAssessmentTakenOn(new Date());
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        Encounter encounter = TestDataProvider.getEncounter();
        Location location = TestDataProvider.getLocation();
        Observation observation = TestDataProvider.getBloodPressureObservation();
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
        ReflectionTestUtils.setField(mentalHealthService, TestConstants.FHIR_SERVER_URL, TestConstants.URL);
        Bundle relatedBundle = TestDataProvider.getRelatedPersonBundle();
        VitalSignsDTO vitalSignsDTO = new VitalSignsDTO();
        vitalSignsDTO.setPhq9(TestDataProvider.getQuestionnaireResponse());


        when(restApiUtil.getBatchRequest(url)).thenReturn(bundle);
        when(encounterConverter.createEncounter(null, relatedPerson, location,
                null, new Date())).thenReturn(encounter);
        when(questionnaireResponseConverter.createMentalHealthQuestionnaireResponse(request.getPhq9(), request.getAssessmentTakenOn() , Constants.PHQ9)).thenReturn(questionnaireResponse);
        Observation vitalSignsObservation = vitalSignsConverter.createOrUpdateVitalSigns(vitalSignsDTO, bundle);
        when(vitalSignsConverter.createOrUpdateVitalSigns(vitalSignsDTO,bundle)).thenReturn(observation);
        when(restApiUtil.constructRequestEntity(bundle)).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(restApiUtil.postBatchRequest(TestConstants.URL, new HttpEntity<>(bundleDto, headers))).thenReturn(
                response);


        mentalHealthService.createMentalHealth(request);
        verify(questionnaireResponseConverter, atLeastOnce()).createMentalHealthQuestionnaireResponse(request.getPhq9(), request.getAssessmentTakenOn() , Constants.PHQ9);
    }

}
