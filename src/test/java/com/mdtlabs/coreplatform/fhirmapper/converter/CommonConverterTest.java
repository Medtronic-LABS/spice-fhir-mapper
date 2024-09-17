package com.mdtlabs.coreplatform.fhirmapper.converter;

import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioMetricsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RiskDetailsRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.ContactPoint;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.HumanName;
import org.hl7.fhir.r4.model.Location;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Organization;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.QuestionnaireResponse;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.ResourceType;
import org.hl7.fhir.r4.model.ServiceRequest;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Date;
import java.util.Map;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CommonConverterTest {

    @Mock
    FhirUtils fhirUtils;

    @InjectMocks
    CommonConverter commonConverter;

    @Test
    void createHeightObservationTest() {
        BioMetricsDTO bioMetricsDTO = TestDataProvider.getBioMetricsDTO();
        Observation observation = null;

        // when
        when(fhirUtils.setCodes(anyString())).thenReturn(TestDataProvider.getCodeableConceptTest());
        observation = commonConverter.createBasicObservation(bioMetricsDTO, new Date(), FhirConstants.HEIGHT);

        // Assertions
        Assertions.assertNotNull(observation);
        Assertions.assertEquals(FhirConstants.CM_CODE, observation.getValueQuantity().getUnit());
    }

    @Test
    void createWeightObservationTest() {
        BioMetricsDTO bioMetricsDTO = TestDataProvider.getBioMetricsDTO();
        Observation observation = null;

        // when
        when(fhirUtils.setCodes(anyString())).thenReturn(TestDataProvider.getCodeableConceptTest());
        observation = commonConverter.createBasicObservation(bioMetricsDTO, new Date(), FhirConstants.WEIGHT);

        // Assertions
        Assertions.assertNotNull(observation);
        Assertions.assertEquals(FhirConstants.KG_CODE, observation.getValueQuantity().getUnit());
    }

    @Test
    void createBmiObservationTest() {
        BioMetricsDTO bioMetricsDTO = TestDataProvider.getBioMetricsDTO();
        Observation observation = null;

        // when
        when(fhirUtils.setCodes(anyString())).thenReturn(TestDataProvider.getCodeableConceptTest());
        observation = commonConverter.createBasicObservation(bioMetricsDTO, new Date(), FhirConstants.BMI);

        // Assertions
        Assertions.assertNotNull(observation);
        Assertions.assertEquals(FhirConstants.KG_PER_M2_CODE, observation.getValueQuantity().getUnit());
    }

    @Test
    void createBmiObservationTestWithDateAsNull() {
        BioMetricsDTO bioMetricsDTO = TestDataProvider.getBioMetricsDTO();
        Observation observation = null;

        // when
        when(fhirUtils.setCodes(anyString())).thenReturn(TestDataProvider.getCodeableConceptTest());
        observation = commonConverter.createBasicObservation(bioMetricsDTO, null, FhirConstants.BMI);

        // Assertions
        Assertions.assertNotNull(observation);
        Assertions.assertEquals(FhirConstants.KG_PER_M2_CODE, observation.getValueQuantity().getUnit());
    }

    @Test
    void createRegularSmokerObservationTest() {
        Observation observation = null;

        // when
        when(fhirUtils.setCodes(anyString())).thenReturn(TestDataProvider.getCodeableConceptTest());
        observation = commonConverter.createRegularSmokerObservation(new Date());

        // Assertions
        Assertions.assertNotNull(observation);
    }

    @Test
    void createRegularSmokerObservationTestWithDateAsNull() {
        Observation observation = null;

        // when
        when(fhirUtils.setCodes(anyString())).thenReturn(TestDataProvider.getCodeableConceptTest());
        observation = commonConverter.createRegularSmokerObservation(null);

        // Assertions
        Assertions.assertNotNull(observation);
    }

    @Test
    void createRiskDetailsObservationTest() {
        RiskDetailsRequestDTO riskDetailsRequestDTO = TestDataProvider.getRiskDetailsRequest();
        Observation observation = null;

        // when
        when(fhirUtils.setCodes(anyString())).thenReturn(TestDataProvider.getCodeableConceptTest());
        observation = commonConverter.createRiskDetailsObservation(riskDetailsRequestDTO, new Date(),
                TestConstants.TEXT);

        // Assertions
        Assertions.assertNotNull(observation);
    }

    @Test
    void createRiskDetailsObservationTestWithDateAsNull() {
        RiskDetailsRequestDTO riskDetailsRequestDTO = TestDataProvider.getRiskDetailsRequest();
        Observation observation = null;

        // when
        when(fhirUtils.setCodes(anyString())).thenReturn(TestDataProvider.getCodeableConceptTest());
        observation = commonConverter.createRiskDetailsObservation(riskDetailsRequestDTO, null,
                TestConstants.TEXT);

        // Assertions
        Assertions.assertNotNull(observation);
    }

    @Test
    void createSuicideScreenerObservationTest() {
        Map<String, String> suicideScreenerDetails = TestDataProvider.getSuicideScreenerDetails();
        Observation observation = null;

        // when
        when(fhirUtils.setCodes(anyString())).thenReturn(TestDataProvider.getCodeableConceptTest());
        observation = commonConverter.createSuicideScreenerObservation(suicideScreenerDetails, new Date());

        // Assertions
        Assertions.assertNotNull(observation);
    }

    @Test
    void createSuicideScreenerObservationTestWithDateAsNull() {
        Map<String, String> suicideScreenerDetails = TestDataProvider.getSuicideScreenerDetails();
        Observation observation = null;

        // when
        when(fhirUtils.setCodes(anyString())).thenReturn(TestDataProvider.getCodeableConceptTest());
        observation = commonConverter.createSuicideScreenerObservation(suicideScreenerDetails, null);

        // Assertions
        Assertions.assertNotNull(observation);
    }

    @Test
    void createSubstanceAbuseObservationTest() {
        Map<String, String> substanceAbuseDetails = TestDataProvider.getSubstanceAbuseDetails();
        Observation observation = null;

        // when
        when(fhirUtils.setCodes(anyString())).thenReturn(TestDataProvider.getCodeableConceptTest());
        observation = commonConverter.createSubstanceAbuseObservation(substanceAbuseDetails, TestConstants.ONE_DOUBLE,
                new Date());

        // Assertions
        Assertions.assertNotNull(observation);
    }

    @Test
    void createSubstanceAbuseObservationTestWithDateAsNull() {
        Map<String, String> substanceAbuseDetails = TestDataProvider.getSubstanceAbuseDetails();
        Observation observation = null;

        // when
        when(fhirUtils.setCodes(anyString())).thenReturn(TestDataProvider.getCodeableConceptTest());
        observation = commonConverter.createSubstanceAbuseObservation(substanceAbuseDetails, TestConstants.ONE_DOUBLE,
                null);

        // Assertions
        Assertions.assertNotNull(observation);
    }


    @Test
    void setPatientReferenceTest() {
        Patient patient = new Patient();
        Organization organization = Mockito.mock(Organization.class);

        // when
        when(organization.getIdPart()).thenReturn(TestConstants.ONE_TWO_THREE);
        commonConverter.setPatientOrganization(patient, organization);

        // Assertions
        Assertions.assertEquals(TestConstants.ORGANIZATION
                + Constants.FORWARD_SLASH + organization.getIdPart(),
                patient.getManagingOrganization().getReference());
    }


    @Test
    void setEncounterOrganizationTest() {
        Encounter encounter = new Encounter();
        Organization organization = Mockito.mock(Organization.class);

        // when
        when(organization.getIdPart()).thenReturn(TestConstants.ONE_TWO_THREE);
        commonConverter.setEncounterOrganization(encounter, organization);

        // Assertions
        Assertions.assertEquals(TestConstants.ORGANIZATION
                + Constants.FORWARD_SLASH + organization.getIdPart(),
                encounter.getServiceProvider().getReference());
    }

    @Test
    void setLocationOrganizationTest() {
        Location location = new Location();
        Organization organization = Mockito.mock(Organization.class);

        // when
        when(organization.getIdPart()).thenReturn(TestConstants.ONE_TWO_THREE);
        commonConverter.setLocationOrganization(location, organization);

        // Assertions
        Assertions.assertEquals(TestConstants.ORGANIZATION
                        + Constants.FORWARD_SLASH + organization.getIdPart(),
                location.getManagingOrganization().getReference());
    }

    @Test
    void setQuestionnaireResponseReferenceTest() {
        QuestionnaireResponse questionnaireResponse = new QuestionnaireResponse();
        Encounter encounter =  Mockito.mock(Encounter.class);
        Organization organization = Mockito.mock(Organization.class);

        // when
        when(organization.getIdPart()).thenReturn(TestConstants.ONE_TWO_THREE);
        when(encounter.getIdPart()).thenReturn(TestConstants.ONE_TWO_THREE);
        commonConverter.setQuestionnaireResponseReference(questionnaireResponse, organization,
                encounter);

        // Assertions
        Assertions.assertEquals(TestConstants.ORGANIZATION
                        + Constants.FORWARD_SLASH + organization.getIdPart(),
                questionnaireResponse.getAuthor().getReference());
        Assertions.assertEquals(FhirConstants.ENCOUNTER_IDENTIFIER_URL,
                questionnaireResponse.getEncounter().getReference());
    }

    @Test
    void setQuestionnaireResponseReferenceTestWithEmptyEncounter() {
        QuestionnaireResponse questionnaireResponse = new QuestionnaireResponse();
        Encounter encounter =  new Encounter();
        Organization organization = Mockito.mock(Organization.class);

        // when
        when(organization.getIdPart()).thenReturn(TestConstants.ONE_TWO_THREE);
        commonConverter.setQuestionnaireResponseReference(questionnaireResponse, organization,
                encounter);

        // Assertions
        Assertions.assertEquals(TestConstants.ORGANIZATION
                        + Constants.FORWARD_SLASH + organization.getIdPart(),
                questionnaireResponse.getAuthor().getReference());
        Assertions.assertEquals(FhirConstants.ENCOUNTER_IDENTIFIER_URL,
                questionnaireResponse.getEncounter().getReference());
    }

    @Test
    void setObservationEncounterAndOrganizationTest() {
        Observation observation = new Observation();
        Encounter encounter =  Mockito.mock(Encounter.class);
        Organization organization = Mockito.mock(Organization.class);

        // when
        when(organization.getIdPart()).thenReturn(TestConstants.ONE_TWO_THREE);
        when(encounter.getIdPart()).thenReturn(TestConstants.ONE_TWO_THREE);
        commonConverter.setObservationEncounterAndOrganization(observation, organization,
                encounter);

        // Assertions
        Assertions.assertEquals(TestConstants.ORGANIZATION
                        + Constants.FORWARD_SLASH + organization.getIdPart(),
                observation.getPerformer().get(TestConstants.ZERO.intValue()).getReference());
        Assertions.assertEquals(FhirConstants.ENCOUNTER_IDENTIFIER_URL,
                observation.getEncounter().getReference());
    }

    @Test
    void setObservationEncounterAndOrganizationTestWithEmptyEncounter() {
        Observation observation = new Observation();
        Encounter encounter =  new Encounter();
        Organization organization = Mockito.mock(Organization.class);

        // when
        when(organization.getIdPart()).thenReturn(TestConstants.ONE_TWO_THREE);
        commonConverter.setObservationEncounterAndOrganization(observation, organization,
                encounter);

        // Assertions
        Assertions.assertEquals(TestConstants.ORGANIZATION
                        + Constants.FORWARD_SLASH + organization.getIdPart(),
                observation.getPerformer().get(TestConstants.ZERO.intValue()).getReference());
        Assertions.assertEquals(FhirConstants.ENCOUNTER_IDENTIFIER_URL,
                observation.getEncounter().getReference());
    }

    @Test
    void setObservationReferenceTest() {
        Observation observation = new Observation();
        Patient patient =  Mockito.mock(Patient.class);
        RelatedPerson relatedPerson = Mockito.mock(RelatedPerson.class);

        // when
        when(patient.getIdPart()).thenReturn(TestConstants.ONE_TWO_THREE);
        when(relatedPerson.getIdPart()).thenReturn(TestConstants.ONE_TWO_THREE);
        commonConverter.setObservationReference(observation, patient,
                relatedPerson);

        // Assertions
        Assertions.assertEquals(TestConstants.PATIENT
                        + Constants.FORWARD_SLASH + patient.getIdPart(),
                observation.getSubject().getReference());
        Assertions.assertEquals(TestConstants.RELATED_PERSON
                + Constants.FORWARD_SLASH + relatedPerson.getIdPart(),
                observation.getPerformer().get(TestConstants.ZERO.intValue()).getReference());
    }

    @Test
    void setObservationReferenceTestWithEmptyPatientDetails() {
        Observation observation = new Observation();
        Patient patient =  new Patient();
        RelatedPerson relatedPerson = new RelatedPerson();

        // when
        commonConverter.setObservationReference(observation, patient,
                relatedPerson);

        // Assertions
        Assertions.assertEquals(FhirConstants.PATIENT_IDENTIFIER_URL,
                observation.getSubject().getReference());
        Assertions.assertEquals(FhirConstants.RELATED_PERSON_IDENTIFIER_URL,
                observation.getPerformer().get(TestConstants.ZERO.intValue()).getReference());
    }

    @Test
    void setObservationInBundleTest() {
        Bundle bundle = new Bundle();
        Observation observation =  new Observation();

        // when
        commonConverter.setObservationDetailsInBundle(bundle, observation,
                FhirConstants.BLOOD_PRESSURE_IDENTIFIER_URL, new ProvenanceDTO());

        // Assertions
        Assertions.assertEquals(FhirConstants.BLOOD_PRESSURE_IDENTIFIER_URL,
                bundle.getEntry().get(TestConstants.ZERO.intValue()).getFullUrl());
    }

    @Test
    void setLocationInBundleTest() {
        Bundle bundle = new Bundle();
        Location location =  new Location();

        // when
        commonConverter.setLocationDetailsInBundle(bundle, location,
                FhirConstants.LOCATION_IDENTIFIER_URL, new ProvenanceDTO());

        // Assertions
        Assertions.assertEquals(FhirConstants.LOCATION_IDENTIFIER_URL,
                bundle.getEntry().get(TestConstants.ZERO.intValue()).getFullUrl());
    }

    @Test
    void setPatientDetailsInBundleTest() {
        Bundle bundle = new Bundle();
        Patient patient =  Mockito.mock(Patient.class);

        // when
        when(patient.getIdPart()).thenReturn(TestConstants.ONE_TWO_THREE);
        when(patient.getId()).thenReturn(TestConstants.ONE_TWO_THREE);
        commonConverter.setPatientDetailsInBundle(bundle, patient,
                FhirConstants.PATIENT_IDENTIFIER_URL, new ProvenanceDTO());

        // Assertions
        Assertions.assertEquals(TestConstants.ONE_TWO_THREE,
                bundle.getEntry().get(TestConstants.ZERO.intValue()).getFullUrl());
    }

    @Test
    void setPatientDetailsInBundleTestWithEmptyPatient() {
        Bundle bundle = new Bundle();
        Patient patient =  new Patient();

        // when
        commonConverter.setPatientDetailsInBundle(bundle, patient,
                FhirConstants.PATIENT_IDENTIFIER_URL, new ProvenanceDTO());

        // Assertions
        Assertions.assertEquals(StringUtil.concatString(String.valueOf(ResourceType.Patient),
                Constants.FORWARD_SLASH, FhirConstants.PATIENT_IDENTIFIER_URL),
                bundle.getEntry().get(TestConstants.ZERO.intValue()).getFullUrl());
    }

    @Test
    void setRelatedPersonDetailsInBundleTest() {
        Bundle bundle = new Bundle();
        RelatedPerson relatedPerson =  Mockito.mock(RelatedPerson.class);

        // when
        when(relatedPerson.getIdPart()).thenReturn(TestConstants.ONE_TWO_THREE);
        when(relatedPerson.getId()).thenReturn(TestConstants.ONE_TWO_THREE);
        commonConverter.setRelatedPersonDetailsInBundle(bundle, relatedPerson,
                FhirConstants.RELATED_PERSON_IDENTIFIER_URL, new ProvenanceDTO());

        // Assertions
        Assertions.assertEquals(TestConstants.ONE_TWO_THREE,
                bundle.getEntry().get(TestConstants.ZERO.intValue()).getFullUrl());
    }

    @Test
    void setRelatedPersonDetailsInBundleTestWithEmptyPerson() {
        Bundle bundle = new Bundle();
        RelatedPerson relatedPerson =  new RelatedPerson();

        commonConverter.setRelatedPersonDetailsInBundle(bundle, relatedPerson,
                FhirConstants.RELATED_PERSON_IDENTIFIER_URL, new ProvenanceDTO());

        // Assertions
        Assertions.assertEquals(FhirConstants.RELATED_PERSON_IDENTIFIER_URL,
                bundle.getEntry().get(TestConstants.ZERO.intValue()).getFullUrl());
    }

    @Test
    void setEncounterDetailsInBundleTest() {
        Bundle bundle = new Bundle();
        Encounter encounter =  new Encounter();

        commonConverter.setEncounterDetailsInBundle(bundle, encounter,
                FhirConstants.ENCOUNTER_IDENTIFIER_URL, new ProvenanceDTO());

        // Assertions
        Assertions.assertEquals(StringUtil.concatString(String.valueOf(ResourceType.Encounter),
                        Constants.FORWARD_SLASH,  FhirConstants.ENCOUNTER_IDENTIFIER_URL),
                bundle.getEntry().get(TestConstants.ZERO.intValue()).getFullUrl());
    }

    @Test
    void setQuestionnarieDetailsInBundleTest() {
        Bundle bundle = new Bundle();
        QuestionnaireResponse questionnaireResponse =  new QuestionnaireResponse();

        commonConverter.setQuestionnarieDetailsInBundle(bundle, questionnaireResponse,
                FhirConstants.QUESTIONNAIRERESPONSE_IDENTIFIER_URL, new ProvenanceDTO());

        // Assertions
        Assertions.assertEquals(FhirConstants.PHQ4_QUESTIONNAIRERESPONSE_IDENTIFIER_URL,
                bundle.getEntry().get(TestConstants.ZERO.intValue()).getFullUrl());
    }

    @Test
    void setObservationTextTest() {
        Observation observation = new Observation();

        // when
        commonConverter.setObservationText(observation, TestConstants.TEXT);

        // Assertions
        Assertions.assertNotNull(observation.getText());
    }

    @Test
    void setObservationCodeTest() {
        Observation observation = new Observation();
        CodeableConcept codeableConcept = TestDataProvider.getCodeableConceptTest();

        commonConverter.setObservationCode(observation, codeableConcept);

        // Assertions
        Assertions.assertNotNull(observation.getCode());
    }

    @Test
    void setObservationNoteTest() {
        Observation observation = new Observation();

        commonConverter.setObservationNote(observation, TestConstants.TEXT,
                TestConstants.ONE_TWO_THREE);

        // Assertions
        Assertions.assertNotNull(observation.getNote());
    }

    @Test
    void calculateBirthDateTest() {
        Date dateOfBirth = null;

        dateOfBirth = commonConverter.calculateBirthDate(new Date(), TestConstants.ONE.intValue());

        // Assertions
        Assertions.assertNotNull(dateOfBirth);
    }

    @Test
    void setPatientLinkComponentReferenceTest() {
        Patient patient = new Patient();
        RelatedPerson relatedPerson =  Mockito.mock(RelatedPerson.class);

        // when
        when(relatedPerson.getIdPart()).thenReturn(TestConstants.ONE_TWO_THREE);
        commonConverter.setPatientLinkComponentReference(patient, relatedPerson);

        // Assertions
        Assertions.assertEquals(TestConstants.RELATED_PERSON + Constants.FORWARD_SLASH +
                        TestConstants.ONE_TWO_THREE,
                patient.getLinkFirstRep().getOther().getReference());
    }

    @Test
    void setPatientLinkComponentReferenceTestWithEmptyPerson() {
        Patient patient = new Patient();
        RelatedPerson relatedPerson =  new RelatedPerson();

        // when
        commonConverter.setPatientLinkComponentReference(patient, relatedPerson);

        // Assertions
        Assertions.assertEquals(FhirConstants.RELATED_PERSON_IDENTIFIER_URL,
                patient.getLinkFirstRep().getOther().getReference());
    }

    @Test
    void getFhirPhoneNumberCategoryTest() {

        String mobile = commonConverter.getFhirPhoneNumberCategory(Constants.PERSONAL)
                .getDisplay();
        String home = commonConverter.getFhirPhoneNumberCategory(Constants.FAMILY_MEMBER)
                .getDisplay();
        String temp = commonConverter.getFhirPhoneNumberCategory(Constants.FRIEND)
                .getDisplay();

        // Assertions
        Assertions.assertEquals(ContactPoint.ContactPointUse.MOBILE.getDisplay(), mobile);
        Assertions.assertEquals(ContactPoint.ContactPointUse.HOME.getDisplay(), home);
        Assertions.assertEquals(ContactPoint.ContactPointUse.TEMP.getDisplay(), temp);
        Assertions.assertEquals(null,
                commonConverter.getFhirPhoneNumberCategory(TestConstants.TEXT));
    }

    @Test
    void createHumanNameTest() {
        HumanName humanName = new HumanName();

        humanName = commonConverter.createHumanName(TestConstants.FIRST_NAME,
                TestConstants.TEXT, TestConstants.LAST_NAME);
        // Assertions
        Assertions.assertTrue(TestConstants.FIRST_NAME.equals(
                humanName.getGiven().getFirst().getValue()));
    }

    @Test
    void createServiceRequestTest() {
        ServiceRequest response;

        response = commonConverter.createServiceRequest(TestConstants.ONE_TWO_THREE,
                TestConstants.ONE_TWO_THREE, TestConstants.ONE_TWO_THREE, TestConstants.TEXT, new Date());
        // Assertions
        Assertions.assertNotNull(response);
    }
}
