package com.mdtlabs.coreplatform.fhirmapper.screening.service;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.PatientStatusConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DashboardDetails;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DashboardDetailsRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ScreeningLogRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ScreeningLogResponseDTO;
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
import org.hl7.fhir.r4.model.Identifier;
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

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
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
        BioDataDTO response = null;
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
        when(relatedPersonConverter.createRelatedPerson(any(), any(), any(), any(), any(), any(), any())).thenReturn(relatedPerson);
        when(encounterConverter.createEncounter(patient, relatedPerson, location,
                requestDTO.getCategory(), requestDTO.getScreeningDateTime())).thenReturn(encounter);
        when(commonConverter.createSubstanceAbuseObservation(requestDTO.getSubstanceAbuse(),
                requestDTO.getCageAid(),
                requestDTO.getScreeningDateTime())).thenReturn(substanceAbuseObservation);
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(httpEntity);
        when(restApiUtil.postBatchRequest(fhirServerUrl,
                httpEntity)).thenReturn(responseDTOResponseEntity);
        when(restApiUtil.getBatchRequest("Observation?code:text=pregnancy&status=preliminary&performer" +
                "=RelatedPerson/abcd-efgh-ijkl-mnop&_sort=-_lastUpdated&_count=1")).thenReturn(new Bundle());
        when(fhirUtils.getFhirIdsFromResponse(responseDTOResponseEntity.getBody())).thenReturn(new HashMap<>());
        response = screeningServiceImpl.processScreeningLog(requestDTO);
        Assertions.assertNotNull(response);
    }

//    @Test
//    void testGetPatientCountOfUsersToday() {
//        DashboardDetailsRequestDTO requestDTO = new DashboardDetailsRequestDTO();
//        requestDTO.setUserId("user123");
//        requestDTO.setSortField(Constants.TODAY);
//        when(restApiUtil.getBatchRequest(anyString())).thenReturn(getSampleBundle());
//
//        DashboardDetails result = screeningServiceImpl.getPatientCountOfUsers(requestDTO);
//
//        Assertions.assertNotNull(result);
//        verify(restApiUtil).getBatchRequest(anyString());
//    }
//
//    @Test
//    void testGetPatientCountOfUsersYesterday() throws Exception {
//        DashboardDetailsRequestDTO requestDTO = new DashboardDetailsRequestDTO();
//        requestDTO.setUserId("user123");
//        requestDTO.setSortField(Constants.YESTERDAY);
//        when(restApiUtil.getBatchRequest(anyString())).thenReturn(getSampleBundle());
//
//        DashboardDetails result = screeningServiceImpl.getPatientCountOfUsers(requestDTO);
//
//        Assertions.assertNotNull(result);
//        verify(restApiUtil).getBatchRequest(anyString());
//    }
//
//    @Test
//    void testGetPatientCountOfUsersThisWeek() throws Exception {
//        DashboardDetailsRequestDTO requestDTO = new DashboardDetailsRequestDTO();
//        requestDTO.setUserId("user123");
//        requestDTO.setSortField(Constants.THIS_WEEK);
//        when(restApiUtil.getBatchRequest(anyString())).thenReturn(getSampleBundle());
//
//        DashboardDetails result = screeningServiceImpl.getPatientCountOfUsers(requestDTO);
//
//        Assertions.assertNotNull(result);
//        verify(restApiUtil).getBatchRequest(anyString());
//    }
//
//    @Test
//    void testGetPatientCountOfUsersThisMonth() throws Exception {
//        DashboardDetailsRequestDTO requestDTO = new DashboardDetailsRequestDTO();
//        requestDTO.setUserId("user123");
//        requestDTO.setSortField(Constants.THIS_MONTH);
//        when(restApiUtil.getBatchRequest(anyString())).thenReturn(getSampleBundle());
//
//        DashboardDetails result = screeningServiceImpl.getPatientCountOfUsers(requestDTO);
//
//        Assertions.assertNotNull(result);
//        verify(restApiUtil).getBatchRequest(anyString());
//    }

    @Test
    void testGetPatientCountOfUsers() {
        DashboardDetailsRequestDTO requestDTO = new DashboardDetailsRequestDTO();
        requestDTO.setUserId(null);

        assertThrows(BadRequestException.class, () -> {
            screeningServiceImpl.getPatientCountOfUsers(requestDTO);
        });
    }

//    @Test
//    void testGetPatientCountOfUsersCustomDateRange() throws Exception {
//        DashboardDetailsRequestDTO requestDTO = new DashboardDetailsRequestDTO();
//        requestDTO.setUserId("user123");
//        requestDTO.setCustomDate(Map.of(
//                Constants.START_DATE, new Date(),
//                Constants.END_DATE, new Date()));
//        when(restApiUtil.getBatchRequest(anyString())).thenReturn(getSampleBundle());
//
//        DashboardDetails result = screeningServiceImpl.getPatientCountOfUsers(requestDTO);
//
//        Assertions.assertNotNull(result);
//    }
//
//    @Test
//    void testGetPatientCountOfUsersThrowsBadRequestException() {
//        DashboardDetailsRequestDTO requestDTO = new DashboardDetailsRequestDTO();
//        requestDTO.setUserId("user123");
//        requestDTO.setSortField("invalid_field");
//
//        assertThrows(BadRequestException.class, () -> {
//            screeningServiceImpl.getPatientCountOfUsers(requestDTO);
//        });
//    }

    private Bundle getSampleBundle() {
        Bundle bundle = new Bundle();
        Bundle.BundleEntryComponent entry = new Bundle.BundleEntryComponent();
        RelatedPerson relatedPerson = new RelatedPerson();
        Identifier identifier = new Identifier();
        identifier.setSystem(Constants.PATIENT_STATUS_TYPE);
        identifier.setValue(PatientStatusConstants.ENROLLED);
        relatedPerson.setIdentifier(List.of(identifier));
        entry.setResource(relatedPerson);
        List<Bundle.BundleEntryComponent> entryComponents = new ArrayList<>();
        entryComponents.add(entry);
        bundle.setEntry(entryComponents);
        return bundle;
    }

//    @Test
//    void testGetCountOfPatientsWithEntries() {
//        Bundle bundle = getSampleBundle();
//        RelatedPerson relatedPerson = new RelatedPerson();
//        relatedPerson.setIdentifier(List.of(new Identifier().setSystem(Constants.PATIENT_STATUS_TYPE)
//                .setValue(PatientStatusConstants.SCREENING)));
//        bundle.getEntry().add(new Bundle.BundleEntryComponent().setResource(relatedPerson));
//        Encounter encounter = new Encounter();
//        encounter.setIdentifier(List.of(new Identifier().setSystem(Constants.TYPE).setValue(PatientStatusConstants.ASSESSMENT)));
//        bundle.getEntry().add(new Bundle.BundleEntryComponent().setResource(encounter));
//        DashboardDetails result = screeningServiceImpl.getCountOfPatients(bundle);
//
//        Assertions.assertEquals(1, result.getAssessed());
//        Assertions.assertEquals(0, result.getScreened());
//        Assertions.assertEquals(1, result.getRegistered());
//    }

    @Test
    void testGetCountOfPatientsEmptyBundle() {
        Bundle bundle = new Bundle();

        DashboardDetails result = screeningServiceImpl.getCountOfPatients(bundle);

        Assertions.assertEquals(0, result.getScreened());
        Assertions.assertEquals(0, result.getAssessed());
        Assertions.assertEquals(0, result.getRegistered());
    }

    @Test
    void testGetCountOfPatientsWithNullIdentifier() {
        Bundle bundle = new Bundle();
        Bundle.BundleEntryComponent entry = new Bundle.BundleEntryComponent();
        RelatedPerson relatedPerson = new RelatedPerson();
        entry.setResource(relatedPerson);
        bundle.setEntry(List.of(entry));

        DashboardDetails result = screeningServiceImpl.getCountOfPatients(bundle);

        Assertions.assertEquals(0, result.getScreened());
        Assertions.assertEquals(0, result.getAssessed());
        Assertions.assertEquals(0, result.getRegistered());
    }

//    @Test
//    void testGetPatientCountOfUsersThrowWhenInputSortFieldIsNull() {
//        DashboardDetailsRequestDTO requestDTO = new DashboardDetailsRequestDTO();
//        requestDTO.setUserId("abc");
//        String errorMessage = assertThrows(BadRequestException.class, () -> screeningServiceImpl.getPatientCountOfUsers(requestDTO)).getMessage();
//        Assertions.assertEquals("Date is not valid", errorMessage);
//    }
}
