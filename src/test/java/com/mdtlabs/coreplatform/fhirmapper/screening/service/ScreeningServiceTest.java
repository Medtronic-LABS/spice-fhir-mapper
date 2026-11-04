package com.mdtlabs.coreplatform.fhirmapper.screening.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Location;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Organization;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.ResourceType;
import org.hl7.fhir.r4.model.ServiceRequest;
import org.hl7.fhir.r4.model.StringType;
import org.junit.jupiter.api.AfterEach;
import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.Assert.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Role;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.AdminServiceApiResponse;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaKormiUserSummaryDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaShebikaDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SubVillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserFhirSummaryDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Timezone;
import com.mdtlabs.coreplatform.commonservice.common.util.DateUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.PatientStatusConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentHistoryItemDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DashboardDetails;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DashboardDetailsRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PractitionerDashboardCountDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RmnchServiceCountDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ScreeningLog;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ScreeningLogRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirBundlePoster;
import com.mdtlabs.coreplatform.fhirmapper.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.fhirmapper.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;
import com.mdtlabs.coreplatform.fhirmapper.converter.BloodGlucoseConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.BloodPressureConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.CommonConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.EncounterConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.LocationConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PatientConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PregnancyConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.QuestionnaireResponseConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.RelatedPersonConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.SymptomConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.VitalSignsConverter;
import com.mdtlabs.coreplatform.fhirmapper.screening.service.impl.ScreeningServiceImpl;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ScreeningServiceTest {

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
                .when(restApiUtil).getAllPages(anyString());
        lenient().doAnswer(invocation -> restApiUtil.getBatchRequestForCurrentUser(invocation.getArgument(0)))
                .when(restApiUtil).getAllPagesForCurrentUser(anyString());
        lenient().doAnswer(invocation -> restApiUtil.getBatchRequest(invocation.getArgument(0),
                        invocation.getArgument(1)))
                .when(restApiUtil).getAllPages(anyString(), any());
    }
    @Mock
    FhirUtils fhirUtils;
    @Mock
    RestApiUtil restApiUtil;

    @Mock
    FhirBundlePoster fhirBundlePoster;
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
    @Mock
    SymptomConverter symptomConverter;
    @Mock
    PatientService patientService;
    @Mock
    AdminServiceApiInterface adminServiceApiInterface;
    @Mock
    UserServiceApiInterface userServiceApiInterface;

    private MockedStatic<DateUtil> dateUtil;

    private MockedStatic<UserContextHolder> userContextHolder;

    @InjectMocks
    ScreeningServiceImpl screeningServiceImpl;

    @AfterEach
    void closeStaticMocks() {
        try {
            if (userContextHolder != null) {
                userContextHolder.close();
            }
        } catch (Exception _) {
            // already closed by test
        } finally {
            userContextHolder = null;
        }
        try {
            if (dateUtil != null) {
                dateUtil.close();
            }
        } catch (Exception _) {
            // already closed by test
        } finally {
            dateUtil = null;
        }
    }

    @Test
    void processScreeningLogTest() {
        ScreeningLogRequestDTO requestDTO = TestDataProvider.getScreeningLogRequest();
        requestDTO.setIsReferAssessment(Boolean.TRUE);
        requestDTO.setReferredReasons(List.of(TestConstants.BLANK_STRING));
        Patient patient = TestDataProvider.getFhirPatient();
        patient.setId(TestConstants.TWO_STR);
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        List<Identifier> theIdentifiers = new ArrayList<>();
        theIdentifiers.add(new Identifier().setSystem("patient-status"));
        relatedPerson.setIdentifier(theIdentifiers);
        userContextHolder = mockStatic(UserContextHolder.class);
        Country country = new Country();
        country.setId(1L);
        country.setName("United States");
        UserContextDTO userContextDTO = new UserContextDTO();
        userContextDTO.setCountry(country);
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
        CodeableConcept valueCodeableConcept = new CodeableConcept();
        Coding coding = new Coding()
                .setSystem(FhirIdentifierConstants.FHIR_YES_NO_CODE)
                .setCode(Constants.YES.equalsIgnoreCase(requestDTO.getSuicidalIdeation()) ? Constants.YES_CODE : Constants.NO_CODE)
                .setDisplay(Constants.YES.equalsIgnoreCase(requestDTO.getSuicidalIdeation()) ? Constants.YES : Constants.NO);
        valueCodeableConcept.addCoding(coding);
        substanceAbuseObservation.setValue(valueCodeableConcept);
        Location location = TestDataProvider.getLocation();
        Encounter encounter = TestDataProvider.getEncounter();
        BioDataDTO response = null;
        String fhirServerUrl = TestConstants.FHIR_SERVER_URL;
        HttpEntity httpEntity = new HttpEntity<>(bundle, new HttpHeaders());
        ResponseEntity<FhirResponseDTO> responseDTOResponseEntity = new ResponseEntity<>(new FhirResponseDTO(), HttpStatus.OK);
        Bundle serviceRequestBundle = new Bundle();
        serviceRequestBundle.addEntry().setResource(new ServiceRequest());

        // set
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
        when(commonConverter.createSuicideScreenerObservation(requestDTO.getSuicideScreener(),
                requestDTO.getScreeningDateTime())).thenReturn(substanceAbuseObservation);
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(httpEntity);
        when(restApiUtil.postBatchRequest(fhirServerUrl,
                httpEntity)).thenReturn(responseDTOResponseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseDTOResponseEntity);
        when(restApiUtil.getBatchRequestForCurrentUser("Observation?code:text=pregnancy&status=preliminary&performer=RelatedPerson/abcd-efgh-ijkl-mnop&_sort=-date&_count=1")).thenReturn(new Bundle());
        when(fhirUtils.getFhirIdsFromResponse(responseDTOResponseEntity.getBody())).thenReturn(Map.of(String.valueOf(ResourceType.Location), List.of(TestConstants.TWO_STR)));
        when(restApiUtil.getBatchRequestForCurrentUser("ServiceRequest?subject=Patient/2&status=active&_sort=-_lastUpdated")).thenReturn(serviceRequestBundle);
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);

        //then
        response = screeningServiceImpl.processScreeningLog(requestDTO);
        Assertions.assertNotNull(response);
        userContextHolder.close();
    }

    @Test
    void processScreeningLogCheckDuplicateNudgeTest() {
        //given
        ScreeningLogRequestDTO requestDTO = TestDataProvider.getScreeningLogRequest();
        requestDTO.setCountryId(TestConstants.NATIONAL_ID);
        String relatedPersonByNationalIdUrl = "RelatedPerson?identifier=nullnational-id|national-id&identifier=nullcountry-id|nationalId&&active=true";
        String relatedPersonByBasicDetailsUrl = "RelatedPerson?name:contains=TEXT&name:contains=TEXT&telecom=Text&active=true&identifier=nullcountry-id|nationalId&&active=true";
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
        CodeableConcept valueCodeableConcept = new CodeableConcept();
        Coding coding = new Coding()
                .setSystem(FhirIdentifierConstants.FHIR_YES_NO_CODE)
                .setCode(Constants.YES.equalsIgnoreCase(requestDTO.getSuicidalIdeation()) ? Constants.YES_CODE : Constants.NO_CODE)
                .setDisplay(Constants.YES.equalsIgnoreCase(requestDTO.getSuicidalIdeation()) ? Constants.YES : Constants.NO);
        valueCodeableConcept.addCoding(coding);
        substanceAbuseObservation.setValue(valueCodeableConcept);
        Location location = TestDataProvider.getLocation();
        Encounter encounter = TestDataProvider.getEncounter();
        BioDataDTO response = null;
        String fhirServerUrl = TestConstants.FHIR_SERVER_URL;
        HttpEntity httpEntity = new HttpEntity<>(bundle, new HttpHeaders());
        ResponseEntity<FhirResponseDTO> responseDTOResponseEntity = new ResponseEntity<>(new FhirResponseDTO(), HttpStatus.OK);
        Map<String, Object> siteDetails = new HashMap<>();
        Patient patientObject = TestDataProvider.getFhirPatient();
        patientObject.setId(TestConstants.TWO_STR);
        List<Identifier> theIdentifiers = new ArrayList<>();
        theIdentifiers.add(new Identifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL).setValue("ENROLLED"));
        theIdentifiers.add(new Identifier().setSystem(FhirIdentifierConstants.VIRTUAL_ID_SYSTEM_URL).setValue(TestConstants.TWO_STR));
        patientObject.setIdentifier(theIdentifiers);
        siteDetails.put("Organization" , new Organization());
        siteDetails.put("Patient", patientObject);
        RelatedPerson relatedPersonByNationalId = TestDataProvider.getRelatedPerson();
        List<StringType> theGiven = new ArrayList<>();
        theGiven.add(new StringType("John"));
        theGiven.add(new StringType("Doe"));
        relatedPersonByNationalId.getName().getFirst().setGiven(theGiven);
        TestDataProvider.init();

        //when
        when(restApiUtil.getRelatedPerson(relatedPersonByNationalIdUrl)).thenReturn(relatedPersonByNationalId);
        when(restApiUtil.getRelatedPerson(relatedPersonByBasicDetailsUrl)).thenReturn(relatedPersonByNationalId);
        when(fhirUtils.getOldestEncounter(any())).thenReturn(new Encounter());
        when(fhirUtils.getRelatedPersonIdFromEncounter(any())).thenReturn("abcd-efgh-ijkl-mnop");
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
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseDTOResponseEntity);
        when(restApiUtil.getBatchRequestForCurrentUser("Observation?code:text=pregnancy&status=preliminary&performer=RelatedPerson/abcd-efgh-ijkl-mnop&_sort=-date&_count=1")).thenReturn(new Bundle());
        when(fhirUtils.getFhirIdsFromResponse(responseDTOResponseEntity.getBody())).thenReturn(Map.of(String.valueOf(ResourceType.Location), List.of(TestConstants.TWO_STR)));
        when(restApiUtil.getSiteDetails(anyString())).thenReturn(siteDetails);
        when(commonConverter.createSuicideScreenerObservation(any(), any())).thenReturn(substanceAbuseObservation);
        TestDataProvider.getStaticMock();

        //then
        response = screeningServiceImpl.processScreeningLog(requestDTO);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void testGetPatientCountOfUsersToday() {
        DashboardDetailsRequestDTO requestDTO = new DashboardDetailsRequestDTO();
        userContextHolder = mockStatic(UserContextHolder.class);
        dateUtil = mockStatic(DateUtil.class);
        UserDTO userDTO = new UserDTO();
        userDTO.setTimezone(new Timezone());
        userDTO.getTimezone().setOffset("TimeZone");
        UserContextDTO userContextDTO = new UserContextDTO();
        userContextDTO.setTimezone(new Timezone());
        userContextDTO.getTimezone().setOffset("TimeZone");
        requestDTO.setUserId("user123");
        requestDTO.setSortField(Constants.TODAY);
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(getSampleBundle());
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
        dateUtil.when(()-> DateUtil.getUserTimezoneTime(userContextDTO.getTimezone().getOffset(), TestConstants.INT_ONE, Boolean.TRUE)).thenReturn(TestConstants.BLANK_STRING);

        DashboardDetails result = screeningServiceImpl.getPatientCountOfUsers(requestDTO);

        Assertions.assertNotNull(result);
        userContextHolder.close();
        dateUtil.close();
    }

    @Test
    void testGetPatientCountOfUsersYesterday() throws Exception {
        DashboardDetailsRequestDTO requestDTO = new DashboardDetailsRequestDTO();
        userContextHolder = mockStatic(UserContextHolder.class);
        dateUtil = mockStatic(DateUtil.class);
        UserDTO userDTO = new UserDTO();
        userDTO.setTimezone(new Timezone());
        userDTO.getTimezone().setOffset("TimeZone");
        UserContextDTO userContextDTO = new UserContextDTO();
        userContextDTO.setTimezone(new Timezone());
        userContextDTO.getTimezone().setOffset("TimeZone");
        requestDTO.setUserId("user123");
        requestDTO.setSortField(Constants.YESTERDAY);
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(getSampleBundle());
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
        dateUtil.when(()-> DateUtil.getUserTimezoneTime(userContextDTO.getTimezone().getOffset(), TestConstants.INT_ONE, Boolean.TRUE)).thenReturn(TestConstants.BLANK_STRING);
        DashboardDetails result = screeningServiceImpl.getPatientCountOfUsers(requestDTO);

        Assertions.assertNotNull(result);
        dateUtil.close();
        userContextHolder.close();
    }

    @Test
    void testGetPatientCountOfUsersThisWeek() throws Exception {
        DashboardDetailsRequestDTO requestDTO = new DashboardDetailsRequestDTO();
        userContextHolder = mockStatic(UserContextHolder.class);
        dateUtil = mockStatic(DateUtil.class);
        UserDTO userDTO = new UserDTO();
        userDTO.setTimezone(new Timezone());
        userDTO.getTimezone().setOffset("TimeZone");
        UserContextDTO userContextDTO = new UserContextDTO();
        userContextDTO.setTimezone(new Timezone());
        userContextDTO.getTimezone().setOffset("TimeZone");
        requestDTO.setUserId("user123");
        requestDTO.setSortField(Constants.THIS_WEEK);
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(getSampleBundle());
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
        dateUtil.when(()-> DateUtil.getUserTimezoneTime(userContextDTO.getTimezone().getOffset(), TestConstants.INT_ONE, Boolean.TRUE)).thenReturn(TestConstants.BLANK_STRING);

        DashboardDetails result = screeningServiceImpl.getPatientCountOfUsers(requestDTO);

        Assertions.assertNotNull(result);
        userContextHolder.close();
        dateUtil.close();
    }

    @Test
    void testGetPatientCountOfUsersThisMonth() throws Exception {
        DashboardDetailsRequestDTO requestDTO = new DashboardDetailsRequestDTO();
        userContextHolder = mockStatic(UserContextHolder.class);
        dateUtil = mockStatic(DateUtil.class);
        UserDTO userDTO = new UserDTO();
        userDTO.setTimezone(new Timezone());
        userDTO.getTimezone().setOffset("TimeZone");
        UserContextDTO userContextDTO = new UserContextDTO();
        userContextDTO.setTimezone(new Timezone());
        userContextDTO.getTimezone().setOffset("TimeZone");
        requestDTO.setUserId("user123");
        requestDTO.setSortField(Constants.THIS_MONTH);
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(getSampleBundle());
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
        dateUtil.when(()-> DateUtil.getUserTimezoneTime(userContextDTO.getTimezone().getOffset(), TestConstants.INT_ONE, Boolean.TRUE)).thenReturn(TestConstants.BLANK_STRING);

        DashboardDetails result = screeningServiceImpl.getPatientCountOfUsers(requestDTO);

        Assertions.assertNotNull(result);
        dateUtil.close();
        userContextHolder.close();
    }

    @Test
    void testGetPatientCountOfUsers() {
        DashboardDetailsRequestDTO requestDTO = new DashboardDetailsRequestDTO();
        requestDTO.setUserId(null);

        assertThrows(BadRequestException.class, () -> {
            screeningServiceImpl.getPatientCountOfUsers(requestDTO);
        });
    }

    @Test
    void testGetPatientCountOfUsersCustomDateRange() throws Exception {
        DashboardDetailsRequestDTO requestDTO = new DashboardDetailsRequestDTO();
        userContextHolder = mockStatic(UserContextHolder.class);
        dateUtil = mockStatic(DateUtil.class);
        UserDTO userDTO = new UserDTO();
        userDTO.setTimezone(new Timezone());
        userDTO.getTimezone().setOffset("TimeZone");
        UserContextDTO userContextDTO = new UserContextDTO();
        userContextDTO.setTimezone(new Timezone());
        userContextDTO.getTimezone().setOffset("TimeZone");
        requestDTO.setUserId("user123");
        requestDTO.setCustomDate(Map.of(
                Constants.START_DATE, new Date(),
                Constants.END_DATE, new Date()));
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(getSampleBundle());
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
        dateUtil.when(()-> DateUtil.getUserTimezoneTime(userContextDTO.getTimezone().getOffset(), TestConstants.INT_ONE, Boolean.TRUE)).thenReturn(TestConstants.BLANK_STRING);

        DashboardDetails result = screeningServiceImpl.getPatientCountOfUsers(requestDTO);

        Assertions.assertNotNull(result);
        dateUtil.close();
        userContextHolder.close();
    }

    @Test
    void testGetPatientCountOfUsersPropagatesFailureFromEitherBranch() {
        DashboardDetailsRequestDTO requestDTO = new DashboardDetailsRequestDTO();
        userContextHolder = mockStatic(UserContextHolder.class);
        dateUtil = mockStatic(DateUtil.class);
        UserContextDTO userContextDTO = new UserContextDTO();
        userContextDTO.setTimezone(new Timezone());
        userContextDTO.getTimezone().setOffset("TimeZone");
        requestDTO.setUserId("user123");
        requestDTO.setCustomDate(Map.of(
                Constants.START_DATE, new Date(),
                Constants.END_DATE, new Date()));
        when(restApiUtil.getBatchRequestForCurrentUser(argThat(url -> url != null && url.contains(Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE))))
                .thenThrow(new RuntimeException("fhir down"));
        when(restApiUtil.getBatchRequestForCurrentUser(argThat(url -> url != null && !url.contains(Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE))))
                .thenReturn(getSampleBundle());
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
        dateUtil.when(()-> DateUtil.getUserTimezoneTime(userContextDTO.getTimezone().getOffset(), TestConstants.INT_ONE, Boolean.TRUE)).thenReturn(TestConstants.BLANK_STRING);

        assertThrows(RuntimeException.class, () -> screeningServiceImpl.getPatientCountOfUsers(requestDTO));

        dateUtil.close();
        userContextHolder.close();
    }

    @Test
    void testGetPatientCountOfUsersThrowsBadRequestException() {
        DashboardDetailsRequestDTO requestDTO = new DashboardDetailsRequestDTO();

        assertThrows(BadRequestException.class, () -> {
            screeningServiceImpl.getPatientCountOfUsers(requestDTO);
        });
    }

    @Test
    void testGetRmnchServiceCount() {
        DashboardDetailsRequestDTO requestDTO = new DashboardDetailsRequestDTO();
        userContextHolder = mockStatic(UserContextHolder.class);
        dateUtil = mockStatic(DateUtil.class);
        UserContextDTO userContextDTO = new UserContextDTO();
        userContextDTO.setTimezone(new Timezone());
        userContextDTO.getTimezone().setOffset("TimeZone");
        requestDTO.setUserId("user123");
        requestDTO.setSortField(Constants.TODAY);
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(getSampleBundle());
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
        dateUtil.when(() -> DateUtil.getUserTimezoneTime(userContextDTO.getTimezone().getOffset(), TestConstants.INT_ONE, Boolean.TRUE)).thenReturn(TestConstants.BLANK_STRING);

        RmnchServiceCountDTO result = screeningServiceImpl.getRmnchServiceCount(requestDTO);

        Assertions.assertNotNull(result);
        Assertions.assertEquals("user123", result.getUserId());
        Assertions.assertEquals(Constants.RMNCH_ASSESSMENTS.size(), result.getCountByAssessmentType().size());
        Assertions.assertEquals(
                result.getCountByAssessmentType().values().stream().mapToLong(Long::longValue).sum(),
                result.getRmnchServiceCount());
        userContextHolder.close();
        dateUtil.close();
    }

    @Test
    void testGetRmnchServiceCountCustomDateRange() {
        DashboardDetailsRequestDTO requestDTO = new DashboardDetailsRequestDTO();
        userContextHolder = mockStatic(UserContextHolder.class);
        dateUtil = mockStatic(DateUtil.class);
        UserContextDTO userContextDTO = new UserContextDTO();
        userContextDTO.setTimezone(new Timezone());
        userContextDTO.getTimezone().setOffset("TimeZone");
        requestDTO.setUserId("user123");
        requestDTO.setCustomDate(Map.of(
                Constants.START_DATE, new Date(),
                Constants.END_DATE, new Date()));
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(getSampleBundle());
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
        dateUtil.when(() -> DateUtil.getUserTimezoneTime(userContextDTO.getTimezone().getOffset(), TestConstants.INT_ONE, Boolean.TRUE)).thenReturn(TestConstants.BLANK_STRING);

        RmnchServiceCountDTO result = screeningServiceImpl.getRmnchServiceCount(requestDTO);

        Assertions.assertNotNull(result);
        userContextHolder.close();
        dateUtil.close();
    }

    @Test
    void testGetRmnchServiceCountThrowsBadRequestException() {
        DashboardDetailsRequestDTO requestDTO = new DashboardDetailsRequestDTO();

        assertThrows(BadRequestException.class, () -> {
            screeningServiceImpl.getRmnchServiceCount(requestDTO);
        });
    }

    @Test
    void testGetRmnchServiceCountPropagatesFailure() {
        DashboardDetailsRequestDTO requestDTO = new DashboardDetailsRequestDTO();
        userContextHolder = mockStatic(UserContextHolder.class);
        dateUtil = mockStatic(DateUtil.class);
        UserContextDTO userContextDTO = new UserContextDTO();
        userContextDTO.setTimezone(new Timezone());
        userContextDTO.getTimezone().setOffset("TimeZone");
        requestDTO.setUserId("user123");
        requestDTO.setCustomDate(Map.of(
                Constants.START_DATE, new Date(),
                Constants.END_DATE, new Date()));
        when(restApiUtil.getBatchRequestForCurrentUser(argThat(url -> url != null && url.contains(Constants.ANC))))
                .thenThrow(new RuntimeException("fhir down"));
        when(restApiUtil.getBatchRequestForCurrentUser(argThat(url -> url != null && !url.contains(Constants.ANC))))
                .thenReturn(getSampleBundle());
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
        dateUtil.when(() -> DateUtil.getUserTimezoneTime(userContextDTO.getTimezone().getOffset(), TestConstants.INT_ONE, Boolean.TRUE)).thenReturn(TestConstants.BLANK_STRING);

        assertThrows(RuntimeException.class, () -> screeningServiceImpl.getRmnchServiceCount(requestDTO));

        dateUtil.close();
        userContextHolder.close();
    }

    @Test
    void getFoDashboardCount_callerAskingForAnotherFo_isForbidden() {
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        request.setFoId("fo1");
        request.setCustomDate(Map.of(
                Constants.START_DATE, new Date(),
                Constants.END_DATE, new Date()));
        UserContextDTO caller = new UserContextDTO();
        caller.setFhirId("fo2");
        userContextHolder = mockStatic(UserContextHolder.class);
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(caller);

        assertThrows(ForbiddenException.class, () -> screeningServiceImpl.getFoDashboardCount(request));

        userContextHolder.close();
    }

    @Test
    void getFoDashboardCount_requiresFoId() {
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();

        assertThrows(BadRequestException.class, () -> screeningServiceImpl.getFoDashboardCount(request));
    }

    @Test
    void getFoDashboardCount_ssIdWithoutSkId_throwsBadRequest() {
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        request.setFoId("fo1");
        request.setSsId(55L);

        assertThrows(BadRequestException.class, () -> screeningServiceImpl.getFoDashboardCount(request));
    }

    @Test
    void getFoDashboardCount_withSkAndSs_matchesPoCountsForSameScope() {
        DashboardDetailsRequestDTO foRequest = new DashboardDetailsRequestDTO();
        foRequest.setFoId("fo1");
        foRequest.setSkId(99L);
        foRequest.setSsId(55L);
        foRequest.setCustomDate(Map.of(
                Constants.START_DATE, new Date(),
                Constants.END_DATE, new Date()));

        userContextHolder = mockStatic(UserContextHolder.class);
        dateUtil = mockStatic(DateUtil.class);
        UserContextDTO userContextDTO = new UserContextDTO();
        userContextDTO.setFhirId("fo1");
        userContextDTO.setTimezone(new Timezone());
        userContextDTO.getTimezone().setOffset("TimeZone");
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
        dateUtil.when(() -> DateUtil.getISOString(any())).thenReturn("2026-01-01T00:00:00+00:00");
        UserFhirSummaryDTO foSummary = new UserFhirSummaryDTO();
        foSummary.setId(201L);
        when(userServiceApiInterface.getUsersByFhirIds(any(), any(), eq(List.of("fo1"))))
                .thenReturn(ResponseEntity.ok(List.of(foSummary)));
        when(userServiceApiInterface.getUserVillageIds(any(), any(), eq(201L)))
                .thenReturn(ResponseEntity.ok(List.of(30L)));
        ShasthyaKormiUserSummaryDTO foTeamKormi = new ShasthyaKormiUserSummaryDTO();
        foTeamKormi.setId(99L);
        when(userServiceApiInterface.getShasthyaKormiUsersByVillageIds(any(), any(), eq(List.of(30L))))
                .thenReturn(ResponseEntity.ok(List.of(foTeamKormi)));

        SubVillageDTO subVillageDTO = new SubVillageDTO();
        subVillageDTO.setId(10L);
        ShasthyaShebikaDTO shasthyaShebikaDTO = new ShasthyaShebikaDTO();
        shasthyaShebikaDTO.setId(55L);
        shasthyaShebikaDTO.setSubVillages(List.of(subVillageDTO));
        when(adminServiceApiInterface.getShasthyaShebikasByShasthyaKormiId(any(), any(), eq(99L)))
                .thenReturn(List.of(shasthyaShebikaDTO));

        Date visitDate = new Date();
        dateUtil.when(() -> DateUtil.formatDate(anyString())).thenReturn(visitDate);
        AssessmentHistoryItemDTO ncdItem = assessmentHistoryItem("500", "rp1", "ncd", visitDate);
        stubDashboardFetch("village-id", List.of(ncdItem));

        PractitionerDashboardCountDTO result = screeningServiceImpl.getFoDashboardCount(foRequest);

        Assertions.assertNotNull(result);
        Assertions.assertEquals(1, result.getTotalNcdServices());
        Assertions.assertEquals(1, result.getNcdScreening());
        Assertions.assertEquals(0, result.getNcdFollowUpAssessment());
        Assertions.assertEquals(0, result.getNcdReferred());
        verify(restApiUtil, atLeastOnce()).getBatchRequestForCurrentUser(argThat((String url) -> url != null
                && url.contains("village-id|10") && url.contains("date=ge")));

        userContextHolder.close();
        dateUtil.close();
    }

    @Test
    void getPoDashboardCount_requiresPoId() {
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();

        assertThrows(BadRequestException.class, () -> screeningServiceImpl.getPoDashboardCount(request));
    }

    @Test
    void getPoDashboardCount_ssIdWithoutSkId_throwsBadRequest() {
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        request.setPoId("po1");
        request.setSsId(55L);

        assertThrows(BadRequestException.class, () -> screeningServiceImpl.getPoDashboardCount(request));
    }

    @Test
    void getPoDashboardCount_withSkAndSs_computesNcdCounts() {
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        request.setPoId("po1");
        request.setSkId(99L);
        request.setSsId(55L);
        request.setCustomDate(Map.of(
                Constants.START_DATE, new Date(),
                Constants.END_DATE, new Date()));

        userContextHolder = mockStatic(UserContextHolder.class);
        dateUtil = mockStatic(DateUtil.class);
        UserContextDTO userContextDTO = new UserContextDTO();
        userContextDTO.setFhirId("po1");
        userContextDTO.setTimezone(new Timezone());
        userContextDTO.getTimezone().setOffset("TimeZone");
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
        dateUtil.when(() -> DateUtil.getISOString(any())).thenReturn("2026-01-01T00:00:00+00:00");
        stubPoTeamContainingSk99();

        SubVillageDTO subVillageDTO = new SubVillageDTO();
        subVillageDTO.setId(10L);
        ShasthyaShebikaDTO shasthyaShebikaDTO = new ShasthyaShebikaDTO();
        shasthyaShebikaDTO.setId(55L);
        shasthyaShebikaDTO.setSubVillages(List.of(subVillageDTO));
        when(adminServiceApiInterface.getShasthyaShebikasByShasthyaKormiId(any(), any(), eq(99L)))
                .thenReturn(List.of(shasthyaShebikaDTO));

        Date visitDate = new Date();
        dateUtil.when(() -> DateUtil.formatDate(anyString())).thenReturn(visitDate);
        AssessmentHistoryItemDTO ncdItem = assessmentHistoryItem("500", "rp1", "ncd", visitDate);
        stubDashboardFetch("village-id", List.of(ncdItem));

        PractitionerDashboardCountDTO result = screeningServiceImpl.getPoDashboardCount(request);

        Assertions.assertNotNull(result);
        Assertions.assertEquals(1, result.getTotalNcdServices());
        Assertions.assertEquals(1, result.getNcdScreening());
        Assertions.assertEquals(0, result.getNcdFollowUpAssessment());
        Assertions.assertEquals(0, result.getNcdReferred());

        userContextHolder.close();
        dateUtil.close();
    }

    @Test
    void getPoDashboardCount_skOnly_doesNotRequireSs() {
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        request.setPoId("po1");
        request.setSkId(99L);
        request.setCustomDate(Map.of(
                Constants.START_DATE, new Date(),
                Constants.END_DATE, new Date()));

        userContextHolder = mockStatic(UserContextHolder.class);
        dateUtil = mockStatic(DateUtil.class);
        UserContextDTO userContextDTO = new UserContextDTO();
        userContextDTO.setFhirId("po1");
        userContextDTO.setTimezone(new Timezone());
        userContextDTO.getTimezone().setOffset("TimeZone");
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
        dateUtil.when(() -> DateUtil.getISOString(any())).thenReturn("2026-01-01T00:00:00+00:00");
        stubPoTeamContainingSk99();

        SubVillageDTO subVillageOne = new SubVillageDTO();
        subVillageOne.setId(10L);
        ShasthyaShebikaDTO ssOne = new ShasthyaShebikaDTO();
        ssOne.setId(55L);
        ssOne.setSubVillages(List.of(subVillageOne));
        SubVillageDTO subVillageTwo = new SubVillageDTO();
        subVillageTwo.setId(20L);
        ShasthyaShebikaDTO ssTwo = new ShasthyaShebikaDTO();
        ssTwo.setId(56L);
        ssTwo.setSubVillages(List.of(subVillageTwo));
        when(adminServiceApiInterface.getShasthyaShebikasByShasthyaKormiId(any(), any(), eq(99L)))
                .thenReturn(List.of(ssOne, ssTwo));

        PractitionerDashboardCountDTO result = screeningServiceImpl.getPoDashboardCount(request);

        Assertions.assertNotNull(result);
        verify(restApiUtil, atLeastOnce()).getBatchRequestForCurrentUser(argThat((String url) -> url != null
                && url.contains("village-id|10") && url.contains("village-id|20") && url.contains("date=ge")));

        userContextHolder.close();
        dateUtil.close();
    }

    @Test
    void getPoDashboardCount_ssNotBelongingToSk_throwsBadRequest() {
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        request.setPoId("po1");
        request.setSkId(99L);
        request.setSsId(77L);
        request.setCustomDate(Map.of(
                Constants.START_DATE, new Date(),
                Constants.END_DATE, new Date()));

        userContextHolder = mockStatic(UserContextHolder.class);
        dateUtil = mockStatic(DateUtil.class);
        UserContextDTO userContextDTO = new UserContextDTO();
        userContextDTO.setFhirId("po1");
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
        dateUtil.when(() -> DateUtil.getISOString(any())).thenReturn("2026-01-01T00:00:00+00:00");
        stubPoTeamContainingSk99();

        ShasthyaShebikaDTO shasthyaShebikaDTO = new ShasthyaShebikaDTO();
        shasthyaShebikaDTO.setId(55L);
        when(adminServiceApiInterface.getShasthyaShebikasByShasthyaKormiId(any(), any(), eq(99L)))
                .thenReturn(List.of(shasthyaShebikaDTO));

        assertThrows(BadRequestException.class, () -> screeningServiceImpl.getPoDashboardCount(request));

        userContextHolder.close();
        dateUtil.close();
    }

    @Test
    void getPoDashboardCount_skHasNoShasthyaShebikas_throwsBadRequest() {
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        request.setPoId("po1");
        request.setSkId(99L);
        request.setCustomDate(Map.of(
                Constants.START_DATE, new Date(),
                Constants.END_DATE, new Date()));

        userContextHolder = mockStatic(UserContextHolder.class);
        dateUtil = mockStatic(DateUtil.class);
        UserContextDTO userContextDTO = new UserContextDTO();
        userContextDTO.setFhirId("po1");
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
        dateUtil.when(() -> DateUtil.getISOString(any())).thenReturn("2026-01-01T00:00:00+00:00");
        stubPoTeamContainingSk99();

        when(adminServiceApiInterface.getShasthyaShebikasByShasthyaKormiId(any(), any(), eq(99L)))
                .thenReturn(null);

        assertThrows(BadRequestException.class, () -> screeningServiceImpl.getPoDashboardCount(request));

        userContextHolder.close();
        dateUtil.close();
    }

    @Test
    void getPoDashboardCount_noSkNoSs_resolvesPoWideTeamScope() {
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        request.setPoId("po1");
        request.setCustomDate(Map.of(
                Constants.START_DATE, new Date(),
                Constants.END_DATE, new Date()));

        userContextHolder = mockStatic(UserContextHolder.class);
        dateUtil = mockStatic(DateUtil.class);
        UserContextDTO userContextDTO = new UserContextDTO();
        userContextDTO.setFhirId("po1");
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
        dateUtil.when(() -> DateUtil.getISOString(any())).thenReturn("2026-01-01T00:00:00+00:00");

        UserFhirSummaryDTO poSummary = new UserFhirSummaryDTO();
        poSummary.setId(200L);
        when(userServiceApiInterface.getUsersByFhirIds(any(), any(), eq(List.of("po1"))))
                .thenReturn(ResponseEntity.ok(List.of(poSummary)));
        when(userServiceApiInterface.getUserVillageIds(any(), any(), eq(200L)))
                .thenReturn(ResponseEntity.ok(List.of(30L)));

        ShasthyaKormiUserSummaryDTO kormi = new ShasthyaKormiUserSummaryDTO();
        kormi.setId(99L);
        when(userServiceApiInterface.getShasthyaKormiUsersByVillageIds(any(), any(), eq(List.of(30L))))
                .thenReturn(ResponseEntity.ok(List.of(kormi)));

        SubVillageDTO subVillageDTO = new SubVillageDTO();
        subVillageDTO.setId(10L);
        subVillageDTO.setVillageId(30L);
        ShasthyaShebikaDTO shasthyaShebikaDTO = new ShasthyaShebikaDTO();
        shasthyaShebikaDTO.setId(55L);
        shasthyaShebikaDTO.setSubVillages(List.of(subVillageDTO));
        AdminServiceApiResponse<Map<Long, List<ShasthyaShebikaDTO>>> shebikaResponse = new AdminServiceApiResponse<>();
        shebikaResponse.setData(Map.of(99L, List.of(shasthyaShebikaDTO)));
        when(adminServiceApiInterface.getShasthyaShebikasByShasthyaKormiIds(any(), any(), eq(List.of(99L))))
                .thenReturn(shebikaResponse);

        AssessmentHistoryItemDTO ownNcd = assessmentHistoryItem("500", "rp1", "ncd", new Date());
        ownNcd.setPractitionerId("po1");
        AssessmentHistoryItemDTO teamEnrollment = assessmentHistoryItem("600", "rp2", "enrollment", new Date());
        teamEnrollment.setPractitionerId("sk9");
        stubDashboardFetch("participant=Practitioner/po1", List.of(ownNcd));
        stubDashboardFetch("|enrollment", List.of(teamEnrollment));

        PractitionerDashboardCountDTO result = screeningServiceImpl.getPoDashboardCount(request);

        Assertions.assertNotNull(result);
        Assertions.assertEquals(1, result.getTotalNcdServices());
        Assertions.assertEquals(1, result.getNcdScreening());
        // The PO's own Encounters are filtered server-side by practitioner, the team is only queried for
        // in-range enrollments, and every fetch is date-bounded or member-bounded - never an all-time
        // village-wide sweep.
        verify(restApiUtil, atLeastOnce()).getBatchRequestForCurrentUser(argThat((String url) -> url != null
                && url.contains("participant=Practitioner/po1") && url.contains("date=ge")));
        verify(restApiUtil, atLeastOnce()).getBatchRequestForCurrentUser(argThat((String url) -> url != null
                && url.contains("village-id|10") && url.contains("|enrollment") && url.contains("date=ge")));
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(argThat((String url) -> url != null
                && !url.contains("date=ge") && !url.contains("participant=RelatedPerson")));

        userContextHolder.close();
        dateUtil.close();
    }

    @Test
    void getPoDashboardCount_largeTeam_batchesVillageIdsAcrossRequests() {
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        request.setPoId("po1");
        request.setCustomDate(Map.of(
                Constants.START_DATE, new Date(),
                Constants.END_DATE, new Date()));

        userContextHolder = mockStatic(UserContextHolder.class);
        dateUtil = mockStatic(DateUtil.class);
        UserContextDTO userContextDTO = new UserContextDTO();
        userContextDTO.setFhirId("po1");
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
        dateUtil.when(() -> DateUtil.getISOString(any())).thenReturn("2026-01-01T00:00:00+00:00");

        UserFhirSummaryDTO poSummary = new UserFhirSummaryDTO();
        poSummary.setId(200L);
        when(userServiceApiInterface.getUsersByFhirIds(any(), any(), eq(List.of("po1"))))
                .thenReturn(ResponseEntity.ok(List.of(poSummary)));
        when(userServiceApiInterface.getUserVillageIds(any(), any(), eq(200L)))
                .thenReturn(ResponseEntity.ok(List.of(30L)));
        ShasthyaKormiUserSummaryDTO kormi = new ShasthyaKormiUserSummaryDTO();
        kormi.setId(99L);
        when(userServiceApiInterface.getShasthyaKormiUsersByVillageIds(any(), any(), eq(List.of(30L))))
                .thenReturn(ResponseEntity.ok(List.of(kormi)));

        int teamSize = Constants.DASHBOARD_VILLAGE_BATCH_SIZE * 2 + 20;
        List<SubVillageDTO> subVillages = new ArrayList<>();
        for (long id = 1; id <= teamSize; id++) {
            SubVillageDTO subVillageDTO = new SubVillageDTO();
            subVillageDTO.setId(id);
            subVillageDTO.setVillageId(30L);
            subVillages.add(subVillageDTO);
        }
        ShasthyaShebikaDTO shasthyaShebikaDTO = new ShasthyaShebikaDTO();
        shasthyaShebikaDTO.setId(55L);
        shasthyaShebikaDTO.setSubVillages(subVillages);
        AdminServiceApiResponse<Map<Long, List<ShasthyaShebikaDTO>>> shebikaResponse = new AdminServiceApiResponse<>();
        shebikaResponse.setData(Map.of(99L, List.of(shasthyaShebikaDTO)));
        when(adminServiceApiInterface.getShasthyaShebikasByShasthyaKormiIds(any(), any(), eq(List.of(99L))))
                .thenReturn(shebikaResponse);

        screeningServiceImpl.getPoDashboardCount(request);

        org.mockito.ArgumentCaptor<String> urlCaptor = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(restApiUtil, atLeastOnce()).getBatchRequestForCurrentUser(urlCaptor.capture());
        List<String> enrollmentUrls = urlCaptor.getAllValues().stream()
                .filter(url -> url != null && url.contains("|enrollment")).toList();
        Assertions.assertEquals(3, enrollmentUrls.size());
        Set<String> coveredVillageIds = new HashSet<>();
        for (String url : enrollmentUrls) {
            String villageParam = url.substring(url.indexOf("identifier=") + "identifier=".length(), url.indexOf('&'));
            String[] identifiers = villageParam.split(",");
            Assertions.assertTrue(identifiers.length <= Constants.DASHBOARD_VILLAGE_BATCH_SIZE,
                    "one request carried " + identifiers.length + " sub-villages");
            for (String identifier : identifiers) {
                coveredVillageIds.add(identifier.substring(identifier.indexOf('|') + 1));
            }
        }
        Assertions.assertEquals(teamSize, coveredVillageIds.size());

        userContextHolder.close();
        dateUtil.close();
    }

    @Test
    void getPoDashboardCount_cataractCampRecordDoesNotCountTowardNcdScreening() {
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        request.setPoId("po1");
        request.setSkId(99L);
        request.setSsId(55L);
        request.setCustomDate(Map.of(
                Constants.START_DATE, new Date(),
                Constants.END_DATE, new Date()));

        userContextHolder = mockStatic(UserContextHolder.class);
        dateUtil = mockStatic(DateUtil.class);
        UserContextDTO userContextDTO = new UserContextDTO();
        userContextDTO.setFhirId("po1");
        userContextDTO.setTimezone(new Timezone());
        userContextDTO.getTimezone().setOffset("TimeZone");
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
        dateUtil.when(() -> DateUtil.getISOString(any())).thenReturn("2026-01-01T00:00:00+00:00");
        stubPoTeamContainingSk99();

        SubVillageDTO subVillageDTO = new SubVillageDTO();
        subVillageDTO.setId(10L);
        ShasthyaShebikaDTO shasthyaShebikaDTO = new ShasthyaShebikaDTO();
        shasthyaShebikaDTO.setId(55L);
        shasthyaShebikaDTO.setSubVillages(List.of(subVillageDTO));
        when(adminServiceApiInterface.getShasthyaShebikasByShasthyaKormiId(any(), any(), eq(99L)))
                .thenReturn(List.of(shasthyaShebikaDTO));

        // The member's earliest NCD-type contact is a cataract-camp service, not a plain 'ncd' one.
        // The mobile SQL's ncdScreeningFirstServiceCount/ncdFollowUpAssessmentCount only ever look at
        // serviceProvided='ncd' rows, so this cataract-camp row must be excluded from both counts, and
        // the later plain 'ncd' encounter (the member's actual first 'ncd' contact) must be the one
        // counted as ncdScreening rather than as a follow-up.
        Date visitDate = new Date();
        dateUtil.when(() -> DateUtil.formatDate(anyString())).thenReturn(visitDate);
        AssessmentHistoryItemDTO cataractCampItem = assessmentHistoryItem("400", "rp1", "cataract", visitDate);
        cataractCampItem.setCustomStatus(List.of(Constants.NCD_SERVICE_IN_CATARACT_CAMP_TAG));
        AssessmentHistoryItemDTO ncdItem = assessmentHistoryItem("500", "rp1", "ncd", visitDate);
        stubDashboardFetch("village-id", List.of(cataractCampItem, ncdItem));

        PractitionerDashboardCountDTO result = screeningServiceImpl.getPoDashboardCount(request);

        Assertions.assertNotNull(result);
        Assertions.assertEquals(2, result.getTotalNcdServices());
        Assertions.assertEquals(1, result.getNcdServicesInCataractCamp());
        Assertions.assertEquals(1, result.getNcdScreening());
        Assertions.assertEquals(0, result.getNcdFollowUpAssessment());

        userContextHolder.close();
        dateUtil.close();
    }

    /** Makes "po1" resolve to a team whose only Shasthya Kormi is the internal user id 99. */
    private void stubPoTeamContainingSk99() {
        UserFhirSummaryDTO poSummary = new UserFhirSummaryDTO();
        poSummary.setId(200L);
        when(userServiceApiInterface.getUsersByFhirIds(any(), any(), eq(List.of("po1"))))
                .thenReturn(ResponseEntity.ok(List.of(poSummary)));
        when(userServiceApiInterface.getUserVillageIds(any(), any(), eq(200L)))
                .thenReturn(ResponseEntity.ok(List.of(30L)));
        ShasthyaKormiUserSummaryDTO kormi = new ShasthyaKormiUserSummaryDTO();
        kormi.setId(99L);
        when(userServiceApiInterface.getShasthyaKormiUsersByVillageIds(any(), any(), eq(List.of(30L))))
                .thenReturn(ResponseEntity.ok(List.of(kormi)));
    }

    private DashboardDetailsRequestDTO poRequest(String poId, Long skId) {
        DashboardDetailsRequestDTO request = new DashboardDetailsRequestDTO();
        request.setPoId(poId);
        request.setSkId(skId);
        request.setCustomDate(Map.of(
                Constants.START_DATE, new Date(),
                Constants.END_DATE, new Date()));
        return request;
    }

    private void mockCaller(UserContextDTO caller) {
        userContextHolder = mockStatic(UserContextHolder.class);
        dateUtil = mockStatic(DateUtil.class);
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(caller);
        dateUtil.when(() -> DateUtil.getISOString(any())).thenReturn("2026-01-01T00:00:00+00:00");
    }

    @Test
    void getPoDashboardCount_callerAskingForAnotherPo_isForbidden() {
        UserContextDTO caller = new UserContextDTO();
        caller.setFhirId("po2");
        mockCaller(caller);

        DashboardDetailsRequestDTO request = poRequest("po1", null);
        assertThrows(ForbiddenException.class, () -> screeningServiceImpl.getPoDashboardCount(request));

        verify(restApiUtil, never()).getBatchRequestForCurrentUser(anyString());
        userContextHolder.close();
        dateUtil.close();
    }

    @Test
    void getPoDashboardCount_callerWithoutFhirId_isForbidden() {
        mockCaller(new UserContextDTO());

        DashboardDetailsRequestDTO request = poRequest("po1", null);
        assertThrows(ForbiddenException.class, () -> screeningServiceImpl.getPoDashboardCount(request));

        userContextHolder.close();
        dateUtil.close();
    }

    @Test
    void getPoDashboardCount_skOutsideCallersTeam_isForbidden() {
        UserContextDTO caller = new UserContextDTO();
        caller.setFhirId("po1");
        mockCaller(caller);
        stubPoTeamContainingSk99();

        DashboardDetailsRequestDTO request = poRequest("po1", 77L);
        assertThrows(ForbiddenException.class, () -> screeningServiceImpl.getPoDashboardCount(request));

        verify(adminServiceApiInterface, never()).getShasthyaShebikasByShasthyaKormiId(any(), any(), any());
        userContextHolder.close();
        dateUtil.close();
    }

    @Test
    void getPoDashboardCount_webBypassRoleCanViewAnotherPoAndAnySk() {
        UserContextDTO caller = new UserContextDTO();
        caller.setFhirId("admin1");
        Role hoRole = new Role();
        hoRole.setName("HO");
        caller.setRoles(List.of(hoRole));
        mockCaller(caller);
        when(adminServiceApiInterface.getShasthyaShebikasByShasthyaKormiId(any(), any(), eq(77L)))
                .thenReturn(List.of());

        PractitionerDashboardCountDTO result = screeningServiceImpl.getPoDashboardCount(poRequest("po1", 77L));

        Assertions.assertNotNull(result);
        userContextHolder.close();
        dateUtil.close();
    }

    @Test
    void getPoDashboardCount_superUserCanViewAnotherPo() {
        UserContextDTO caller = new UserContextDTO();
        caller.setFhirId("admin1");
        caller.setIsSuperUser(true);
        mockCaller(caller);

        Assertions.assertNotNull(screeningServiceImpl.getPoDashboardCount(poRequest("po1", null)));

        userContextHolder.close();
        dateUtil.close();
    }

    /**
     * Makes any dashboard Encounter search whose URL contains {@code urlFragment} return a bundle that
     * {@link PatientService#buildLightweightAssessmentHistory} turns into {@code items}.
     */
    private void stubDashboardFetch(String urlFragment, List<AssessmentHistoryItemDTO> items) {
        Bundle bundle = new Bundle();
        when(restApiUtil.getBatchRequestForCurrentUser(argThat((String url) -> url != null && url.contains(urlFragment))))
                .thenReturn(bundle);
        when(patientService.buildLightweightAssessmentHistory(bundle)).thenReturn(items);
    }

    private AssessmentHistoryItemDTO assessmentHistoryItem(String encounterId, String memberId,
            String serviceProvided, Date visitDate) {
        AssessmentHistoryItemDTO item = new AssessmentHistoryItemDTO();
        item.setEncounterId(encounterId);
        item.setHouseholdMemberId(memberId);
        item.setServiceProvided(serviceProvided);
        item.setVisitDate(visitDate);
        return item;
    }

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

    @Test
    void testGetPatientCountOfUsersThrowWhenInputSortFieldIsNull() {
        DashboardDetailsRequestDTO requestDTO = new DashboardDetailsRequestDTO();
        userContextHolder = mockStatic(UserContextHolder.class);
        UserDTO userDTO = new UserDTO();
        userDTO.setTimezone(new Timezone());
        userDTO.getTimezone().setOffset("TimeZone");
        UserContextDTO userContextDTO = new UserContextDTO();
        userContextDTO.setTimezone(new Timezone());
        userContextDTO.getTimezone().setOffset("TimeZone");
        requestDTO.setSortField(null);
        requestDTO.setUserId("abc");
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
        String errorMessage = assertThrows(BadRequestException.class, () -> screeningServiceImpl.getPatientCountOfUsers(requestDTO)).getMessage();
        Assertions.assertEquals("Date is not valid", errorMessage);
        userContextHolder.close();
    }

    @Test
    void getScreeningLog() {
        //given
        ScreeningLogRequestDTO screeningLogRequestDTO = TestDataProvider.getScreeningLogRequest();
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        Bundle observationBundle = TestDataProvider.getObservationBundle();
        Observation observation = new Observation();
        CodeableConcept code = new CodeableConcept();
        code.setText("pregnancy");
        observation.setCode(code);
        observation.setId(TestConstants.TWO_STR);
        Observation observationOne = new Observation();
        CodeableConcept codeOne = new CodeableConcept();
        codeOne.setText("riskLevel");
        observationOne.setCode(codeOne);
        observationOne.setId(TestConstants.ONE_STR);
        Bundle.BundleEntryComponent observationEntry = new Bundle.BundleEntryComponent();
        Bundle.BundleEntryComponent observationEntryOne = new Bundle.BundleEntryComponent();
        observationEntry.setResource(observation);
        observationEntryOne.setResource(observationOne);
        observationEntry.getRequest().setMethod(Bundle.HTTPVerb.POST).setUrl("Observation");
        observationBundle.addEntry(observationEntry);
        observationBundle.addEntry(observationEntryOne);
        observationBundle.getEntry().removeFirst();
        Bundle bundle = new Bundle();
        bundle.addEntry()
                .setFullUrl(relatedPerson.getId())
                .setResource(relatedPerson)
                .getRequest()
                .setUrl(String.format(FhirConstants.RELATED_PERSON_ID, relatedPerson.getIdPart()))
                .setMethod(Bundle.HTTPVerb.PUT);
        String url = "Observation?code:text=riskLevel,pregnancy&performer=RelatedPerson/abcd-efgh-ijkl-mnop&_sort=-_lastUpdated";

        //when
        when(restApiUtil.getBatchRequestForCurrentUser("RelatedPerson?_id=null")).thenReturn(bundle);
        when(restApiUtil.getBatchRequestForCurrentUser(url)).thenReturn(observationBundle);

        //then
        ScreeningLog response = screeningServiceImpl.getScreeningLog(screeningLogRequestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void dashboardCountWithoutVillageScopeDoesNotQueryDiagnosisPatients() {
        stubDashboardClock();
        stubEncounterCounts(12, 4);
        DashboardDetailsRequestDTO requestDTO = dashboardRequest(null);

        DashboardDetails result = screeningServiceImpl.getPatientCountOfUsers(requestDTO);

        Assertions.assertEquals(12, result.getRegistered());
        Assertions.assertEquals(4, result.getMedicalReview());
        Assertions.assertEquals(0, result.getHypertensionOnly());
        Assertions.assertEquals(0, result.getDiabetesOnly());
        Assertions.assertEquals(0, result.getHypertensionAndDiabetes());
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(argThat(this::isPatientCount));
        capturedUrls().stream().filter(url -> url.startsWith("Encounter?")).forEach(url -> {
            Assertions.assertTrue(url.contains("date=ge2026-01-01T00:00:00+00:00"));
            Assertions.assertTrue(url.contains("date=le2026-01-31T23:59:59+00:00"));
            Assertions.assertTrue(url.contains("participant="));
        });
        closeDashboardMocks();
    }

    @Test
    void dashboardCountWithEmptyVillageScopeReturnsZeroDiagnosisCountsWithoutPatientSearch() {
        stubDashboardClock();
        stubEncounterCounts(12, 4);

        DashboardDetails result = screeningServiceImpl.getPatientCountOfUsers(dashboardRequest(List.of()));
        DashboardDetails nullIds = screeningServiceImpl.getPatientCountOfUsers(
                dashboardRequest(Arrays.asList((Long) null)));

        Assertions.assertEquals(12, result.getRegistered());
        Assertions.assertEquals(0, result.getHypertensionOnly());
        Assertions.assertEquals(0, result.getDiabetesOnly());
        Assertions.assertEquals(0, result.getHypertensionAndDiabetes());
        Assertions.assertEquals(0, nullIds.getHypertensionAndDiabetes());
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(argThat(this::isPatientCount));
        closeDashboardMocks();
    }

    @Test
    void dashboardCountReturnsExclusiveDiagnosisCountsAndKeepsEncounterMetrics() {
        stubDashboardClock();
        stubEncounterCounts(12, 4);
        stubDiagnosisCounts(5, 4, 2);

        DashboardDetails result = screeningServiceImpl.getPatientCountOfUsers(dashboardRequest(List.of(11L, 22L)));

        Assertions.assertEquals(12, result.getRegistered());
        Assertions.assertEquals(4, result.getMedicalReview());
        Assertions.assertEquals(3, result.getHypertensionOnly());
        Assertions.assertEquals(2, result.getDiabetesOnly());
        Assertions.assertEquals(2, result.getHypertensionAndDiabetes());
        Assertions.assertEquals(5, result.getHypertensionOnly() + result.getHypertensionAndDiabetes());
        Assertions.assertEquals(4, result.getDiabetesOnly() + result.getHypertensionAndDiabetes());
        capturedUrls().stream().filter(url -> url.startsWith("Encounter?")).forEach(url -> {
            Assertions.assertTrue(url.contains("date=ge2026-01-01T00:00:00+00:00"));
            Assertions.assertTrue(url.contains("date=le2026-01-31T23:59:59+00:00"));
            Assertions.assertTrue(url.contains("participant="));
            Assertions.assertFalse(url.contains(Constants.PATIENT_ENROLLMENT_AT));
        });
        closeDashboardMocks();
    }

    @Test
    void dashboardDiagnosisSearchesFilterRegisteredPatientsByTheSameRangeAsTheRegisteredMetric() {
        stubDashboardClock();
        stubEncounterCounts(12, 4);
        stubDiagnosisCounts(5, 4, 2);

        screeningServiceImpl.getPatientCountOfUsers(dashboardRequest(List.of(11L, 22L)));

        List<String> urls = capturedUrls();
        List<String> patientUrls = urls.stream().filter(this::isPatientCount).toList();
        Assertions.assertEquals(3, patientUrls.size());
        patientUrls.forEach(url -> {
            Assertions.assertTrue(url.contains(Constants.PATIENT_ENROLLMENT_AT + "ge2026-01-01T00:00:00+00:00"));
            Assertions.assertTrue(url.contains(Constants.PATIENT_ENROLLMENT_AT + "le2026-01-31T23:59:59+00:00"));
            Assertions.assertTrue(url.contains(FhirIdentifierConstants.UNION_SYSTEM_URL + Constants.VERTICAL_BAR + "11"));
            Assertions.assertTrue(url.contains(FhirIdentifierConstants.UNION_SYSTEM_URL + Constants.VERTICAL_BAR + "22"));
            Assertions.assertTrue(url.contains(Constants.ENROLLMENT));
            Assertions.assertTrue(url.contains(Constants.NCD));
            Assertions.assertTrue(url.contains("active-diagnosis"));
            Assertions.assertFalse(url.contains("participant="));
        });
        closeDashboardMocks();
    }

    @Test
    void dashboardDiagnosisRangeIsBoundedByTheFromDayStartAndTheToDayEnd() {
        stubDashboardClock("2026-10-01T00:00:00+00:00", "2026-10-31T23:59:59+00:00");
        stubEncounterCounts(0, 0);
        stubDiagnosisCounts(0, 0, 0);

        screeningServiceImpl.getPatientCountOfUsers(dashboardRequest(List.of(11L)));

        capturedUrls().stream().filter(this::isPatientCount).forEach(url -> {
            Assertions.assertTrue(url.contains("&enrollment-at=ge2026-10-01T00:00:00+00:00"));
            Assertions.assertTrue(url.contains("&enrollment-at=le2026-10-31T23:59:59+00:00"));
        });
        closeDashboardMocks();
    }

    @Test
    void dashboardDiagnosisSearchesNeverUseTheDiagnosisDate() {
        stubDashboardClock();
        stubEncounterCounts(1, 1);
        stubDiagnosisCounts(1, 1, 1);

        screeningServiceImpl.getPatientCountOfUsers(dashboardRequest(List.of(11L)));

        capturedUrls().stream().filter(this::isPatientCount).forEach(url -> {
            Assertions.assertFalse(url.contains("_has:Condition:subject:date"));
            Assertions.assertFalse(url.contains("recorded-date"));
            Assertions.assertFalse(url.contains("onset-date"));
            Assertions.assertEquals(1, StringUtils.countMatches(url, Constants.PATIENT_ENROLLMENT_AT + "ge"));
            Assertions.assertEquals(1, StringUtils.countMatches(url, Constants.PATIENT_ENROLLMENT_AT + "le"));
        });
        closeDashboardMocks();
    }

    @Test
    void changingTheDateRangeChangesTheRegistrationWindowOfEveryDiagnosisSearch() {
        stubDashboardClock("2026-10-01T00:00:00+00:00", "2026-10-31T23:59:59+00:00",
                "2026-11-01T00:00:00+00:00", "2026-11-03T23:59:59+00:00");
        stubEncounterCounts(0, 0);
        stubDiagnosisCounts(0, 0, 0);

        screeningServiceImpl.getPatientCountOfUsers(dashboardRequest(List.of(11L)));
        screeningServiceImpl.getPatientCountOfUsers(dashboardRequest(List.of(11L)));

        List<String> patientUrls = capturedUrls().stream().filter(this::isPatientCount).toList();
        Assertions.assertEquals(6, patientUrls.size());
        Assertions.assertEquals(3, patientUrls.stream()
                .filter(url -> url.contains("enrollment-at=ge2026-10-01T00:00:00+00:00")
                        && url.contains("enrollment-at=le2026-10-31T23:59:59+00:00")).count());
        Assertions.assertEquals(3, patientUrls.stream()
                .filter(url -> url.contains("enrollment-at=ge2026-11-01T00:00:00+00:00")
                        && url.contains("enrollment-at=le2026-11-03T23:59:59+00:00")).count());
        closeDashboardMocks();
    }

    @Test
    void dashboardDiagnosisSearchFailureFailsTheWholeDashboard() {
        stubDashboardClock();
        stubEncounterCounts(12, 4);
        stubDiagnosisCounts(0, 4, 2);
        when(restApiUtil.getBatchRequestForCurrentUser(argThat(this::isHypertensionPatientCount)))
                .thenThrow(new RuntimeException("fhir down"));

        DashboardDetailsRequestDTO request = dashboardRequest(List.of(11L));

        RuntimeException failure = assertThrows(RuntimeException.class,
                () -> screeningServiceImpl.getPatientCountOfUsers(request));

        Assertions.assertTrue(failure.getMessage().contains("fhir down"));
        closeDashboardMocks();
    }

    @Test
    void dashboardExclusiveCountsNeverGoNegative() {
        stubDashboardClock();
        stubEncounterCounts(1, 1);
        stubDiagnosisCounts(2, 1, 5);

        DashboardDetails result = screeningServiceImpl.getPatientCountOfUsers(dashboardRequest(List.of(11L)));

        Assertions.assertEquals(0, result.getHypertensionOnly());
        Assertions.assertEquals(0, result.getDiabetesOnly());
        Assertions.assertEquals(5, result.getHypertensionAndDiabetes());
        closeDashboardMocks();
    }

    private DashboardDetailsRequestDTO dashboardRequest(List<Long> villageIds) {
        DashboardDetailsRequestDTO requestDTO = new DashboardDetailsRequestDTO();
        requestDTO.setUserId("user123");
        requestDTO.setCustomDate(Map.of(Constants.START_DATE, new Date(0), Constants.END_DATE, new Date(1)));
        requestDTO.setVillageIds(villageIds);
        return requestDTO;
    }

    private void closeDashboardMocks() {
        userContextHolder.close();
        dateUtil.close();
    }

    @Test
    void diagnosisCountsAreExclusiveAndMatchTheInclusiveExample() {
        DashboardDetails result = loadScopedDiagnosisCounts(5, 4, 2);

        Assertions.assertEquals(3, result.getHypertensionOnly());
        Assertions.assertEquals(2, result.getDiabetesOnly());
        Assertions.assertEquals(2, result.getHypertensionAndDiabetes());
        Assertions.assertEquals(5, result.getHypertensionOnly() + result.getHypertensionAndDiabetes());
        Assertions.assertEquals(4, result.getDiabetesOnly() + result.getHypertensionAndDiabetes());
        Assertions.assertEquals(7, result.getHypertensionOnly() + result.getDiabetesOnly() + result.getHypertensionAndDiabetes());
        assertSharedDiagnosisSearch(capturedUrls());
    }

    @Test
    void hypertensionOnlyPatient() {
        DashboardDetails result = loadScopedDiagnosisCounts(1, 0, 0);

        Assertions.assertEquals(1, result.getHypertensionOnly());
        Assertions.assertEquals(0, result.getDiabetesOnly());
        Assertions.assertEquals(0, result.getHypertensionAndDiabetes());
    }

    @Test
    void diabetesOnlyPatient() {
        DashboardDetails result = loadScopedDiagnosisCounts(0, 1, 0);

        Assertions.assertEquals(0, result.getHypertensionOnly());
        Assertions.assertEquals(1, result.getDiabetesOnly());
        Assertions.assertEquals(0, result.getHypertensionAndDiabetes());
    }

    @Test
    void patientWithBothDiagnoses() {
        DashboardDetails result = loadScopedDiagnosisCounts(1, 1, 1);

        Assertions.assertEquals(0, result.getHypertensionOnly());
        Assertions.assertEquals(0, result.getDiabetesOnly());
        Assertions.assertEquals(1, result.getHypertensionAndDiabetes());
    }

    @Test
    void patientWithNeitherDiagnosisIsExcluded() {
        DashboardDetails result = loadScopedDiagnosisCounts(0, 0, 0);

        Assertions.assertEquals(0, result.getHypertensionOnly());
        Assertions.assertEquals(0, result.getDiabetesOnly());
        Assertions.assertEquals(0, result.getHypertensionAndDiabetes());
    }

    @Test
    void duplicateConditionsStillCountThePatientOnce() {
        DashboardDetails result = loadScopedDiagnosisCounts(1, 1, 1);
        List<String> patientUrls = capturedUrls().stream().filter(this::isPatientCount).toList();

        Assertions.assertEquals(1, result.getHypertensionAndDiabetes());
        Assertions.assertEquals(0, result.getHypertensionOnly());
        Assertions.assertEquals(0, result.getDiabetesOnly());
        Assertions.assertEquals(3, patientUrls.size());
        patientUrls.forEach(url -> {
            Assertions.assertTrue(url.startsWith(Constants.PATIENT_TOTAL_PARAMS));
            Assertions.assertFalse(url.startsWith("Condition?"));
        });
    }

    @Test
    void inactiveDiagnosisIsExcludedByTheActiveDiagnosisParameter() {
        loadScopedDiagnosisCounts(0, 0, 0);

        capturedUrls().stream().filter(this::isPatientCount).forEach(url -> {
            Assertions.assertTrue(url.contains("active-diagnosis"));
            Assertions.assertFalse(url.contains("clinical-status"));
        });
    }

    @Test
    void exclusiveCountDoesNotGoNegativeWhenBothExceedsAnInclusiveTotal() {
        DashboardDetails result = loadScopedDiagnosisCounts(2, 1, 5);

        Assertions.assertEquals(0, result.getHypertensionOnly());
        Assertions.assertEquals(0, result.getDiabetesOnly());
        Assertions.assertEquals(5, result.getHypertensionAndDiabetes());
    }

    @Test
    void patientsOutsideTheSuppliedVillagesAreExcludedByTheIdentifierFilter() {
        loadScopedDiagnosisCounts(1, 0, 0);
        capturedUrls().stream().filter(this::isPatientCount).forEach(url -> {
            Assertions.assertTrue(url.contains(FhirIdentifierConstants.UNION_SYSTEM_URL + Constants.VERTICAL_BAR + "11"));
            Assertions.assertTrue(url.contains(FhirIdentifierConstants.UNION_SYSTEM_URL + Constants.VERTICAL_BAR + "22"));
            Assertions.assertFalse(url.contains("participant="));
        });
    }

    /** Runs the dashboard-count flow for a two-village scope with the given inclusive Patient counts. */
    private DashboardDetails loadScopedDiagnosisCounts(int hypertensionInclusive, int diabetesInclusive,
            int bothInclusive) {
        stubDashboardClock();
        stubEncounterCounts(0, 0);
        stubDiagnosisCounts(hypertensionInclusive, diabetesInclusive, bothInclusive);
        DashboardDetails result = screeningServiceImpl.getPatientCountOfUsers(dashboardRequest(List.of(11L, 22L)));
        closeDashboardMocks();
        return result;
    }

    private void stubDashboardClock() {
        stubDashboardClock("2026-01-01T00:00:00+00:00", "2026-01-31T23:59:59+00:00");
    }

    /** Each dashboard call reads two ISO strings, the start and then the end of its date range. */
    private void stubDashboardClock(String first, String... rest) {
        userContextHolder = mockStatic(UserContextHolder.class);
        dateUtil = mockStatic(DateUtil.class);
        UserContextDTO userContextDTO = new UserContextDTO();
        userContextDTO.setTimezone(new Timezone());
        userContextDTO.getTimezone().setOffset("+06:00");
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
        dateUtil.when(() -> DateUtil.getISOString(any(Calendar.class))).thenReturn(first, rest);
    }

    private void stubEncounterCounts(int registered, int medicalReview) {
        when(restApiUtil.getBatchRequestForCurrentUser(argThat(this::isEnrollmentEncounterCount)))
                .thenReturn(bundleWithTotal(registered));
        when(restApiUtil.getBatchRequestForCurrentUser(argThat(this::isMedicalReviewCount)))
                .thenReturn(bundleWithTotal(medicalReview));
    }

    private void stubDiagnosisCounts(int hypertensionInclusive, int diabetesInclusive, int bothInclusive) {
        when(restApiUtil.getBatchRequestForCurrentUser(argThat(this::isHypertensionPatientCount)))
                .thenReturn(bundleWithTotal(hypertensionInclusive));
        when(restApiUtil.getBatchRequestForCurrentUser(argThat(this::isDiabetesPatientCount)))
                .thenReturn(bundleWithTotal(diabetesInclusive));
        when(restApiUtil.getBatchRequestForCurrentUser(argThat(this::isBothPatientCount)))
                .thenReturn(bundleWithTotal(bothInclusive));
    }

    private Bundle bundleWithTotal(int total) {
        Bundle bundle = new Bundle();
        bundle.setTotal(total);
        return bundle;
    }

    private List<String> capturedUrls() {
        ArgumentCaptor<String> urls = ArgumentCaptor.forClass(String.class);
        verify(restApiUtil, atLeastOnce()).getBatchRequestForCurrentUser(urls.capture());
        return urls.getAllValues();
    }

    private void assertSharedDiagnosisSearch(List<String> urls) {
        List<String> patientUrls = urls.stream().filter(this::isPatientCount).toList();
        Assertions.assertEquals(3, patientUrls.size());
        String shared = withoutDiagnosis(patientUrls.getFirst());
        for (String url : patientUrls) {
            Assertions.assertEquals(shared, withoutDiagnosis(url));
            Assertions.assertFalse(url.contains("date=ge"));
            Assertions.assertFalse(url.contains("date=le"));
            Assertions.assertTrue(url.contains(Constants.PATIENT_ENROLLMENT_AT + "ge"));
            Assertions.assertTrue(url.contains(Constants.PATIENT_ENROLLMENT_AT + "le"));
            Assertions.assertFalse(url.contains("participant="));
            Assertions.assertTrue(url.contains("active-diagnosis"));
            Assertions.assertFalse(url.contains("clinical-status"));
            Assertions.assertTrue(url.contains(FhirIdentifierConstants.UNION_SYSTEM_URL + Constants.VERTICAL_BAR + "11"));
            Assertions.assertTrue(url.contains(FhirIdentifierConstants.UNION_SYSTEM_URL + Constants.VERTICAL_BAR + "22"));
            Assertions.assertTrue(url.contains(Constants.ENROLLMENT));
            Assertions.assertTrue(url.contains(Constants.NCD));
        }
    }

    private String withoutDiagnosis(String url) {
        String hypertension = Constants.HAS_CONDITION_ACTIVE_DIAGNOSIS
                + FhirIdentifierConstants.PATIENT_STATUS_DIAGNOSIS_SYSTEM_URL
                + Constants.VERTICAL_BAR + Constants.HYPERTENSION;
        String diabetes = Constants.HAS_CONDITION_ACTIVE_DIAGNOSIS
                + FhirIdentifierConstants.PATIENT_STATUS_DIAGNOSIS_SYSTEM_URL
                + Constants.VERTICAL_BAR + Constants.DIABETES;
        return url.replace(hypertension, "").replace(diabetes, "");
    }

    private boolean isPatientCount(String url) {
        return url != null && url.startsWith(Constants.PATIENT_TOTAL_PARAMS);
    }

    private boolean hasDisease(String url, String disease) {
        return url.contains(Constants.VERTICAL_BAR + disease);
    }

    private boolean isHypertensionPatientCount(String url) {
        return isPatientCount(url) && hasDisease(url, Constants.HYPERTENSION) && !hasDisease(url, Constants.DIABETES);
    }

    private boolean isDiabetesPatientCount(String url) {
        return isPatientCount(url) && hasDisease(url, Constants.DIABETES) && !hasDisease(url, Constants.HYPERTENSION);
    }

    private boolean isBothPatientCount(String url) {
        return isPatientCount(url) && hasDisease(url, Constants.HYPERTENSION) && hasDisease(url, Constants.DIABETES);
    }

    private boolean isEnrollmentEncounterCount(String url) {
        return url != null && url.startsWith("Encounter?")
                && url.contains(PatientStatusConstants.ENROLLMENT)
                && !url.contains(Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE);
    }

    private boolean isMedicalReviewCount(String url) {
        return url != null && url.contains(Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE);
    }
}
