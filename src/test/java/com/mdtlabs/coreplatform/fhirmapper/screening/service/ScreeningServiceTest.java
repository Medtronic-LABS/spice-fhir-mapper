package com.mdtlabs.coreplatform.fhirmapper.screening.service;

import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ScreeningLogRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.converter.BloodGlucoseConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.BloodPressureConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.CommonConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.EncounterConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.LocationConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PatientConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PregnancyConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.QuestionnaireResponseConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.RelatedPersonConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.VitalSignsConverter;
import com.mdtlabs.coreplatform.fhirmapper.screening.service.impl.ScreeningServiceImpl;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Location;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.junit.jupiter.api.Assertions;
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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ScreeningServiceTest {
    @Mock
    FhirUtils fhirUtils;
    @Mock
    RestApiUtil restApiUtil;
    @Mock
    RelatedPersonConverter relatedPersonConverter;
    @Mock
    PatientConverter patientConverter;
    @Mock
    QuestionnaireResponseConverter questionnaireResponseConverter;
    @Mock
    BloodPressureConverter bloodPressureConverter;
    @Mock
    BloodGlucoseConverter bloodGlucoseConverter;
    @Mock
    PregnancyConverter pregnancyConverter;
    @Mock
    EncounterConverter encounterConverter;
    @Mock
    LocationConverter locationConverter;
    @Mock
    CommonConverter commonConverter;
    @Mock
    VitalSignsConverter vitalSignsConverter;

    @InjectMocks
    ScreeningServiceImpl screeningServiceImpl;

    @Test
    void processScreeningLogTest() {
        ScreeningLogRequestDTO requestDTO = TestDataProvider.getScreeningLogRequest();
        Patient patient = TestDataProvider.getFhirPatient();
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        Bundle bundle = new Bundle();
        bundle.addEntry()
                .setFullUrl(patient.getId())
                .setResource(patient)
                .getRequest()
                .setUrl(String.format(FhirConstants.PATIENT_ID, patient.getIdPart()))
                .setMethod(Bundle.HTTPVerb.PUT);
        bundle.addEntry()
                .setFullUrl(relatedPerson.getId())
                .setResource(relatedPerson)
                .getRequest()
                .setUrl(String.format(FhirConstants.RELATED_PERSON_ID, relatedPerson.getIdPart()))
                .setMethod(Bundle.HTTPVerb.PUT);
        Observation substanceAbuseObservation = TestDataProvider.getSubstanceAbuseObservation();
        Location location = TestDataProvider.getLocation();
        Encounter encounter = TestDataProvider.getEncounter();
        Map<String, List<String>> response = null;
        String fhirServerUrl = TestConstants.FHIR_SERVER_URL;
        HttpEntity httpEntity = new HttpEntity<>(bundle, new HttpHeaders());
        ResponseEntity<FhirResponseDTO> responseDTOResponseEntity = new ResponseEntity<>(new FhirResponseDTO(), HttpStatus.OK);

        // set
        ReflectionTestUtils.setField(screeningServiceImpl,fhirServerUrl, fhirServerUrl);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        when(fhirUtils.setCodes(anyString())).thenReturn(TestDataProvider.getCodeableConceptTest());
        when(locationConverter.createLocation(anyString(), anyString(), anyString())).thenReturn(location);
        when(patientConverter.createPatient(patient, requestDTO.getBioData(), requestDTO.getBioMetrics(),
                requestDTO.getBioMetrics().getDateOfBirth())).thenReturn(patient);
        when(relatedPersonConverter.createRelatedPerson(relatedPerson, requestDTO.getBioData(), requestDTO.getBioMetrics(),
               requestDTO.getBioMetrics().getDateOfBirth(), FhirConstants.SCREENED, TestConstants.TEXT,
                TestConstants.TEXT)).thenReturn(relatedPerson);
        when(encounterConverter.createEncounter(patient, relatedPerson, location,
                requestDTO.getCategory(), requestDTO.getScreeningDateTime())).thenReturn(encounter);
        when(commonConverter.createSubstanceAbuseObservation(requestDTO.getSubstanceAbuse(),
                requestDTO.getCageAid(),
                requestDTO.getScreeningDateTime())).thenReturn(substanceAbuseObservation);
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(httpEntity);
        when(restApiUtil.postBatchRequest(fhirServerUrl,
                httpEntity)).thenReturn(responseDTOResponseEntity);
        when(fhirUtils.getFhirIdsFromResponse(responseDTOResponseEntity.getBody())).thenReturn(new HashMap<>());
        response = screeningServiceImpl.processScreeningLog(requestDTO);
        Assertions.assertNotNull(response);
    }
}
