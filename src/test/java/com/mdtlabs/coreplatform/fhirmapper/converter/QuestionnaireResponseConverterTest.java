package com.mdtlabs.coreplatform.fhirmapper.converter;

import java.util.Date;

import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.QuestionnaireResponse;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MentalHealthDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class QuestionnaireResponseConverterTest {

    @Mock
    FhirUtils fhirUtils;

    @InjectMocks
    QuestionnaireResponseConverter questionnaireResponseConverter;

    @Test
    void createPhq4Test() {
        MentalHealthDTO phq4DTO = TestDataProvider.getMentalHealthRequest();
        QuestionnaireResponse questionnaireResponse = null;

        // when
        when(fhirUtils.setCodes(anyString())).thenReturn(TestDataProvider.getCodeableConceptTest());

        // response
        questionnaireResponse = questionnaireResponseConverter
                .createMentalHealthQuestionnaireResponse(phq4DTO, new Date(), Constants.PHQ4);
        Assertions.assertNotNull(questionnaireResponse);
    }

    @Test
    void createPhq4TestWithDateAsNull() {
        MentalHealthDTO phq4DTO = TestDataProvider.getMentalHealthRequest();
        QuestionnaireResponse questionnaireResponse = null;

        // when
        when(fhirUtils.setCodes(anyString())).thenReturn(TestDataProvider.getCodeableConceptTest());

        // response
        questionnaireResponse = questionnaireResponseConverter
                .createMentalHealthQuestionnaireResponse(phq4DTO, null, Constants.PHQ4);
        Assertions.assertNotNull(questionnaireResponse);
    }

    @Test
    void testSetReference_PatientWithIdPart() {
        // Mock the Patient and QuestionnaireResponse
        RelatedPerson relatedPerson = Mockito.mock(RelatedPerson.class);
        QuestionnaireResponse questionnaireResponse = new QuestionnaireResponse();

        // Define behavior for relatedPerson.getIdPart()
        when(relatedPerson.getIdPart()).thenReturn("123");

        // Call the method under test
        questionnaireResponseConverter.setReference(questionnaireResponse, null, relatedPerson);

        // Verify the source is set correctly
        assertEquals("RelatedPerson/123", questionnaireResponse.getSource().getReference());
    }

    @Test
    void testSetReference_PatientWithoutIdPart() {
        // Mock the Patient and QuestionnaireResponse
        RelatedPerson relatedPerson = Mockito.mock(RelatedPerson.class);
        QuestionnaireResponse questionnaireResponse = new QuestionnaireResponse();

        // Define behavior for relatedPerson.getIdPart()
        when(relatedPerson.getIdPart()).thenReturn(null);

        // Call the method under test
        questionnaireResponseConverter.setReference(questionnaireResponse, null, relatedPerson);

        // Verify the source is set correctly
        assertEquals(FhirConstants.RELATED_PERSON_IDENTIFIER_URL, questionnaireResponse.getSource().getReference());
    }

    @Test
    void testSetReference_RelatedPersonWithIdPart() {
        // Mock the RelatedPerson and QuestionnaireResponse
        RelatedPerson relatedPerson = Mockito.mock(RelatedPerson.class);
        QuestionnaireResponse questionnaireResponse = new QuestionnaireResponse();

        // Define behavior for relatedPerson.getIdPart()
        when(relatedPerson.getIdPart()).thenReturn("456");

        // Call the method under test
        questionnaireResponseConverter.setReference(questionnaireResponse, null, relatedPerson);

        // Verify the source is set correctly
        assertEquals("RelatedPerson/456", questionnaireResponse.getSource().getReference());
    }

    @Test
    void testSetReference_RelatedPersonWithoutIdPart() {
        // Mock the RelatedPerson and QuestionnaireResponse
        RelatedPerson relatedPerson = Mockito.mock(RelatedPerson.class);
        QuestionnaireResponse questionnaireResponse = new QuestionnaireResponse();

        // Define behavior for relatedPerson.getIdPart()
        when(relatedPerson.getIdPart()).thenReturn(null);

        // Call the method under test
        questionnaireResponseConverter.setReference(questionnaireResponse, null, relatedPerson);

        // Verify the source is set correctly
        assertEquals(FhirConstants.RELATED_PERSON_IDENTIFIER_URL,
                questionnaireResponse.getSource().getReference());
    }

    @Test
    void testSetReference_NullPatientAndRelatedPerson() {
        // Mock the QuestionnaireResponse
        QuestionnaireResponse questionnaireResponse = new QuestionnaireResponse();

        // Call the method under test with null patient and relatedPerson
        questionnaireResponseConverter.
                setReference(questionnaireResponse, null, null);

        // Verify the source is not set
        assertEquals(null, questionnaireResponse.getSource().getReference());
    }
}
