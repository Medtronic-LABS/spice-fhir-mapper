package com.mdtlabs.coreplatform.fhirmapper.patient.service.impl;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.hl7.fhir.r4.model.Appointment;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.Coverage;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.DiagnosticReport;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.Group;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Immunization;
import org.hl7.fhir.r4.model.IntegerType;
import org.hl7.fhir.r4.model.HumanName;
import org.hl7.fhir.r4.model.Address;
import org.hl7.fhir.r4.model.ContactPoint;
import org.hl7.fhir.r4.model.Enumerations;
import org.hl7.fhir.r4.model.Organization;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Period;
import org.hl7.fhir.r4.model.Provenance;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.Resource;
import org.hl7.fhir.r4.model.ResourceType;
import org.hl7.fhir.r4.model.ServiceRequest;
import org.hl7.fhir.r4.model.StringType;
import org.hl7.fhir.r4.model.BooleanType;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;

import org.mockito.ArgumentCaptor;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ResponseListDTO;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.util.DateUtil;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.MetaCodeConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentHistoryItemDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ChildVaccinationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BpLogDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GlucoseLogDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ConfirmDiagnosisDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DiagnosisDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EnrollmentResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FollowUpListDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FollowUpDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.NcdPatientStatus;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientFilterDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientFilterRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientSortRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyInfo;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralTicketDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ScreeningLogRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.fhir.SearchPersonDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.enums.FollowUpType;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirBundlePoster;
import com.mdtlabs.coreplatform.fhirmapper.apiinterface.CqlApiInterface;
import com.mdtlabs.coreplatform.fhirmapper.converter.CommonConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.ConditionConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.EncounterConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PatientConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PregnancyConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.SearchPersonDetailsConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.SpiceConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.SymptomConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.VitalSignsConverter;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirMapper;
import com.mdtlabs.coreplatform.fhirmapper.household.service.HouseholdService;
import com.mdtlabs.coreplatform.fhirmapper.patientvisit.service.PatientVisitService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PatientServiceImplTest {

    /**
     * Production code that needs a complete result set calls a {@code getAllPages*} variant, which
     * pages the same FHIR search rather than issuing a different one. Delegating each variant to its
     * unpaged counterpart keeps every URL stub in this class meaningful without having to write it
     * twice, and preserves the district scoping the unpaged call had. Paging itself is covered by
     * {@code RestApiUtilTest}.
     */
    @BeforeEach
    void stubPagedFhirFetch() {
        // Every district-scoped / paged RestApiUtil variant delegates to getBatchRequest so
        // URL stubs in this class stay meaningful. Paging itself is covered by RestApiUtilTest.
        lenient().doAnswer(invocation -> restApiUtil.getBatchRequest(invocation.getArgument(0)))
                .when(restApiUtil).getAllPages(anyString());
        lenient().doAnswer(invocation -> restApiUtil.getBatchRequest(invocation.getArgument(0)))
                .when(restApiUtil).getAllPagesForCurrentUser(anyString());
        lenient().doAnswer(invocation -> restApiUtil.getBatchRequest(invocation.getArgument(0)))
                .when(restApiUtil).getBatchRequestForCurrentUser(anyString());
        lenient().doAnswer(invocation -> restApiUtil.getBatchRequest(invocation.getArgument(0),
                        invocation.getArgument(1)))
                .when(restApiUtil).getAllPages(anyString(), any());
    }

    /** Days since the last NCD review that place a member squarely inside the OVERDUE bucket. */
    private static final int DEFAULT_LAST_REVIEW_DAYS_AGO = 30;

    @InjectMocks
    private PatientServiceImpl patientService;

    @Mock
    private RestApiUtil restApiUtil;

    @Mock
    private FhirBundlePoster fhirBundlePoster;

    @Mock
    private PatientConverter patientConverter;

    @Mock
    private HouseholdService householdService;

    @Mock
    private FhirMapper fhirMapper;

    @Mock
    private FhirUtils fhirUtils;

    @Mock
    private FhirAssessmentMapper fhirAssessmentMapper;

    @Mock
    private CqlApiInterface cqlApiInterface;

    @Mock
    private HttpEntity<?> httpEntity;

    @Mock
    PregnancyConverter pregnancyConverter;

    @Mock
    private CommonConverter commonConverter;

    @Mock
    private VitalSignsConverter vitalSignsConverter;

    @Mock
    private SpiceConverter spiceConverter;

    @Mock
    private SearchPersonDetailsConverter searchPersonDetailsConverter;

    @Mock
    private SymptomConverter symptomConverter;

    @Mock
    private PatientVisitService patientVisitService;

    @Mock
    private EncounterConverter encounterConverter;

    @Mock
    private ConditionConverter conditionConverter;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(patientService, "restApiUtil", restApiUtil);
        ReflectionTestUtils.setField(patientService, "fhirBundlePoster", fhirBundlePoster);
        ReflectionTestUtils.setField(patientService, "patientConverter", patientConverter);
        ReflectionTestUtils.setField(patientService, "householdService", householdService);
        ReflectionTestUtils.setField(patientService, "fhirMapper", fhirMapper);
        ReflectionTestUtils.setField(patientService, "fhirUtils", fhirUtils);
        ReflectionTestUtils.setField(patientService, "fhirAssessmentMapper", fhirAssessmentMapper);
        ReflectionTestUtils.setField(patientService, "cqlApiInterface", cqlApiInterface);
        ReflectionTestUtils.setField(patientService, "pregnancyConverter", pregnancyConverter);
        ReflectionTestUtils.setField(patientService, "commonConverter", commonConverter);
        ReflectionTestUtils.setField(patientService, "vitalSignsConverter", vitalSignsConverter);
        ReflectionTestUtils.setField(patientService, "spiceConverter", spiceConverter);
        ReflectionTestUtils.setField(patientService, "searchPersonDetailsConverter", searchPersonDetailsConverter);
        ReflectionTestUtils.setField(patientService, "symptomConverter", symptomConverter);
        ReflectionTestUtils.setField(patientService, "patientVisitService", patientVisitService);
        ReflectionTestUtils.setField(patientService, "encounterConverter", encounterConverter);
        ReflectionTestUtils.setField(patientService, "conditionConverter", conditionConverter);
        ReflectionTestUtils.setField(patientService, "followUpOptimizedQueryEnabled", false);
        ReflectionTestUtils.setField(patientService, "followUpCompareOptimizedQuery", false);
    }

    @Test
    void getPatientListIsOne() {
        //given
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        patientRequestDTO.setSearchText(TestConstants.DIAGNOSIS_TYPE);
        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(TestDataProvider.getPatient());

        String encounterTypeFilter = "&_has:Encounter:subject:identifier=nullencounter-type|enrollment,nullencounter-type|NCD";
        String listBaseUrl = "Patient?_count=10&_getpagesoffset=0&active=true&_sort=-_lastUpdated&identifier=nullunion-id|1L"
                + encounterTypeFilter;
        String countBaseUrl = "Patient?active=true&identifier=nullunion-id|1L" + encounterTypeFilter;

        //when
        when(restApiUtil.getBatchRequest(listBaseUrl + "&name:contains=malaria")).thenReturn(bundle);
        when(restApiUtil.getBatchRequest(listBaseUrl + "&national-id-search:contains=malaria")).thenReturn(bundle);
        when(restApiUtil.getBatchRequest(countBaseUrl + "&name:contains=malaria&_summary=count")).thenReturn(bundle);
        when(restApiUtil.getBatchRequest(countBaseUrl + "&national-id-search:contains=malaria&_summary=count"))
                .thenReturn(bundle);
        when(fhirMapper.toPatient(any(), any())).thenReturn(TestDataProvider.getPatientDTO());

        //then
        Map<String, Object> response = patientService.getPatientList(patientRequestDTO);
        assertFalse(response.isEmpty());
    }

    @Test
    void getPatientListAndSizeIsZero() {
        //given
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        patientRequestDTO.setReferencePatientId(TestConstants.PATIENT_ID);
        patientRequestDTO.setSkip(50);
        patientRequestDTO.setSearchText(TestConstants.ONE_STR);
        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(TestDataProvider.getPatient());
        bundle.addEntry().setResource(TestDataProvider.getPatient());

        //when
        when(restApiUtil.getBatchRequest(any())).thenReturn(bundle);
        when(fhirMapper.toPatient(any(), any())).thenReturn(TestDataProvider.getPatientDTO());
        //then
        Map<String, Object> response = patientService.getPatientList(patientRequestDTO);
        assertFalse(response.isEmpty());
    }

    @Test
    void getPatientList() {
        //given
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        PatientFilterDTO filterDTO = new PatientFilterDTO();
        patientRequestDTO.setSkip(100);
        filterDTO.setPatientStatus(List.of("Recovered"));
        filterDTO.setVisitDate(List.of(TestConstants.ONE_STR, TestConstants.TWO_STR));
        patientRequestDTO.setFilter(filterDTO);
        Bundle bundle = new Bundle();

        //when
        when(restApiUtil.getBatchRequest(any())).thenReturn(bundle);

        //then
        Map<String, Object> response = patientService.getPatientList(patientRequestDTO);
        assertFalse(response.isEmpty());
    }

    @Test
    void getPatientList_firstPageFetchesRequestedFhirPageAndSummaryCount() {
        PatientRequestDTO request = patientListRequest(0, 15);
        stubPatientListFhir(patientPage(15), 2320);

        Map<String, Object> response = patientService.getPatientList(request);

        List<String> patientUrls = capturedPatientUrls();
        Assertions.assertEquals(2, patientUrls.size());
        String listUrl = patientUrls.stream().filter(url -> !url.contains(Constants.TOTAL_COUNT_PARAM)).findFirst()
                .orElseThrow();
        String countUrl = patientUrls.stream().filter(url -> url.contains(Constants.TOTAL_COUNT_PARAM)).findFirst()
                .orElseThrow();

        Assertions.assertTrue(listUrl.contains("_count=15"));
        Assertions.assertTrue(listUrl.contains("_getpagesoffset=0"));
        Assertions.assertTrue(listUrl.contains("active=true"));
        Assertions.assertTrue(listUrl.contains("_sort=-_lastUpdated"));
        Assertions.assertTrue(listUrl.contains("union-id|"));
        Assertions.assertTrue(listUrl.contains("_has:Encounter:subject:identifier="));
        Assertions.assertTrue(listUrl.contains(Constants.ENROLLMENT));
        Assertions.assertTrue(listUrl.contains(Constants.NCD));
        Assertions.assertFalse(listUrl.contains("_count=500"));

        Assertions.assertTrue(countUrl.contains(Constants.TOTAL_COUNT_PARAM));
        Assertions.assertTrue(countUrl.contains("active=true"));
        Assertions.assertTrue(countUrl.contains("union-id|"));
        Assertions.assertTrue(countUrl.contains("_has:Encounter:subject:identifier="));
        Assertions.assertTrue(countUrl.contains(Constants.ENROLLMENT));
        Assertions.assertTrue(countUrl.contains(Constants.NCD));
        Assertions.assertFalse(countUrl.contains("_count=500"));
        Assertions.assertFalse(countUrl.contains("_getpagesoffset"));
        Assertions.assertFalse(countUrl.contains("_sort="));
        verify(restApiUtil, never()).getAllPagesForCurrentUser(anyString());

        Assertions.assertEquals(15, ((List<?>) response.get(Constants.PATIENT_LIST)).size());
        Assertions.assertEquals(2320, response.get(Constants.TOTAL_COUNT));
        Assertions.assertTrue(response.containsKey(Constants.REFERENCE_PATIENT_ID));
        Assertions.assertEquals("pat-14", response.get(Constants.REFERENCE_PATIENT_ID));
    }

    @Test
    void getPatientList_secondPageUsesRequestedOffset() {
        PatientRequestDTO request = patientListRequest(15, 15);
        stubPatientListFhir(patientPage(15), 2320);

        Map<String, Object> response = patientService.getPatientList(request);

        List<String> patientUrls = capturedPatientUrls();
        String listUrl = patientUrls.stream().filter(url -> !url.contains(Constants.TOTAL_COUNT_PARAM)).findFirst()
                .orElseThrow();
        Assertions.assertTrue(listUrl.contains("_count=15"));
        Assertions.assertTrue(listUrl.contains("_getpagesoffset=15"));
        Assertions.assertFalse(listUrl.contains("_count=500"));
        verify(restApiUtil, never()).getAllPagesForCurrentUser(anyString());
        Assertions.assertEquals(15, ((List<?>) response.get(Constants.PATIENT_LIST)).size());
        Assertions.assertEquals(2320, response.get(Constants.TOTAL_COUNT));
    }

    @Test
    void getPatientList_returnsFewerRecordsWhenPageIsShort() {
        PatientRequestDTO request = patientListRequest(0, 15);
        stubPatientListFhir(patientPage(5), 5);

        Map<String, Object> response = patientService.getPatientList(request);

        Assertions.assertEquals(5, ((List<?>) response.get(Constants.PATIENT_LIST)).size());
        Assertions.assertEquals(5, response.get(Constants.TOTAL_COUNT));
        Assertions.assertEquals("pat-4", response.get(Constants.REFERENCE_PATIENT_ID));
        verify(restApiUtil, never()).getAllPagesForCurrentUser(anyString());
    }

    @Test
    void getPatientList_returnsEmptyListAndZeroTotalWhenNoPatientsMatch() {
        PatientRequestDTO request = patientListRequest(0, 15);
        stubPatientListFhir(new Bundle(), 0);

        Map<String, Object> response = patientService.getPatientList(request);

        Assertions.assertTrue(((List<?>) response.get(Constants.PATIENT_LIST)).isEmpty());
        Assertions.assertEquals(0, response.get(Constants.TOTAL_COUNT));
        Assertions.assertNull(response.get(Constants.REFERENCE_PATIENT_ID));
        verify(restApiUtil, never()).getAllPagesForCurrentUser(anyString());
    }

    @Test
    void getPatientList_searchTextStillUsesSummaryCountInsteadOfPagingAllMatches() {
        PatientRequestDTO request = patientListRequest(0, 15);
        request.setSearchText(TestConstants.ONE_STR);
        stubPatientListFhir(patientPage(2), 7);

        Map<String, Object> response = patientService.getPatientList(request);

        List<String> patientUrls = capturedPatientUrls();
        Assertions.assertTrue(patientUrls.stream().anyMatch(url -> url.contains(Constants.TOTAL_COUNT_PARAM)
                && url.contains("national-id-search")));
        Assertions.assertTrue(patientUrls.stream().anyMatch(url -> url.contains(Constants.TOTAL_COUNT_PARAM)
                && url.contains("phone-search")));
        Assertions.assertTrue(patientUrls.stream().noneMatch(url -> url.contains("_count=500")));
        verify(restApiUtil, never()).getAllPagesForCurrentUser(anyString());
        Assertions.assertEquals(14, response.get(Constants.TOTAL_COUNT));
    }

    private PatientRequestDTO patientListRequest(int skip, int limit) {
        PatientRequestDTO request = TestDataProvider.getPatientRequestDTO();
        request.setSkip(skip);
        request.setLimit(limit);
        return request;
    }

    private Bundle patientPage(int count) {
        Bundle bundle = new Bundle();
        for (int i = 0; i < count; i++) {
            Patient patient = TestDataProvider.getPatient();
            patient.setId("pat-" + i);
            bundle.addEntry().setResource(patient);
        }
        return bundle;
    }

    private Bundle countOnlyBundle(int total) {
        Bundle bundle = new Bundle();
        bundle.setTotal(total);
        return bundle;
    }

    private void stubPatientListFhir(Bundle listBundle, int total) {
        when(fhirMapper.toPatient(any(), any())).thenAnswer(invocation -> {
            Patient patient = invocation.getArgument(0);
            PatientDTO dto = new PatientDTO();
            dto.setId(patient.getIdPart());
            return dto;
        });
        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url != null && url.contains(Constants.TOTAL_COUNT_PARAM)) {
                return countOnlyBundle(total);
            }
            return listBundle;
        });
    }

    private List<String> capturedPatientUrls() {
        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(restApiUtil, atLeastOnce()).getBatchRequestForCurrentUser(captor.capture());
        return captor.getAllValues().stream()
                .filter(url -> url != null && url.startsWith("Patient"))
                .toList();
    }

    @Test
    void getPatientDetails() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        requestDTO.setPatientId(TestConstants.TWO_STR);
        Bundle bundle = new Bundle();
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setId(TestConstants.TWO_STR);
        householdMemberDTO.setCreatedByRoleName("PO");

        //when
        when(restApiUtil.getBatchRequest(String.format(Constants.GET_PATIENT_BY_ID, FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, requestDTO.getPatientId()))).thenReturn(bundle);
        when(householdService.getHouseholdMemberByPatientId(requestDTO.getPatientId())).thenReturn(null);

        //then
        Assertions.assertThrows(DataNotFoundException.class, () -> patientService.getPatientDetails(requestDTO));

        //given
        HouseholdDTO householdDTO = TestDataProvider.getHouseholdData();
        RequestDTO householdRequestDTO = new RequestDTO();
        householdRequestDTO.setId(householdMemberDTO.getHouseholdId());

        Reference reference = new Reference();
        reference.setId(TestConstants.TWO_STR);

        CodeableConcept codeableConcept = new CodeableConcept();
        codeableConcept.setText(Constants.ANC_VISIT_NUMBER);
        Observation observation = new Observation();
        observation.setCode(codeableConcept);
        observation.setPerformer(List.of(reference));

        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(observation);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        //when
        when(restApiUtil.getBatchRequest(String.format(Constants.GET_PATIENT_BY_ID, FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, requestDTO.getPatientId()))).thenReturn(bundle);
        when(householdService.getHouseholdMemberByPatientId(requestDTO.getPatientId())).thenReturn(householdMemberDTO);
        when(householdService.getHouseholdList(householdRequestDTO)).thenReturn(List.of(householdDTO));
        when(restApiUtil.getBatchRequest(any())).thenReturn(bundle);
        when(fhirUtils.getIdFromReference(observation.getPerformer().getFirst().getReference())).thenReturn(TestConstants.TWO_STR);

        //then
        PatientDetailsDTO response = patientService.getPatientDetails(requestDTO);
        Assertions.assertNotNull(response);
        Assertions.assertEquals("PO", response.getCreatedByRoleName());
    }

    @Test
    void getPatientDetailsElsePart() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        requestDTO.setPatientId(TestConstants.TWO_STR);
        Bundle patientBundle = new Bundle();
        patientBundle.setTotal(1);
        Patient patient = new Patient();
        patient.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL).setValue(Constants.REFERRED);
        patientBundle.addEntry().setResource(patient);

        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setId(TestConstants.STRING_THREE);
        householdMemberDTO.setVillageId(1L);
        householdMemberDTO.setHouseholdId(TestConstants.TWO_STR);
        householdMemberDTO.setGender(Constants.FEMALE);
        householdMemberDTO.setCreatedByRoleName("FO");

        HouseholdDTO householdDTO = TestDataProvider.getHouseholdData();
        householdDTO.setHouseholdNo(TestConstants.ONE_STR);

        Bundle emptyBundle = new Bundle();
        //when
        when(restApiUtil.getBatchRequest(String.format(Constants.GET_PATIENT_BY_ID,
                FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, requestDTO.getPatientId()))).thenReturn(patientBundle);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(emptyBundle);
        when(fhirAssessmentMapper.getPatientBasicDetails(anyString(), any())).thenReturn(emptyBundle);
        when(householdService.getHouseholdMemberByPatientId(requestDTO.getPatientId())).thenReturn(householdMemberDTO);
        when(householdService.getHouseholdList(any(RequestDTO.class))).thenReturn(List.of(householdDTO));
        when(fhirAssessmentMapper.extractStatus(anyString(), any())).thenReturn(Constants.REFERRED);
        doAnswer(invocation -> {
            PatientDTO dto = invocation.getArgument(1);
            dto.setPatientId(TestConstants.PATIENT_ID);
            dto.setName(TestConstants.NAME);
            dto.setBirthDate(new Date());
            dto.setAge(TestConstants.ONE);
            dto.setPhoneNumber(TestConstants.ONE_STR);
            dto.setPhoneNumberCategory("PERSONAL");
            dto.setGender(Constants.FEMALE);
            dto.setId(TestConstants.STRING_THREE);
            dto.setIsPregnant(Boolean.TRUE);
            return null;
        }).when(fhirMapper).toPatient(any(Patient.class), any(PatientDTO.class));

        //then
        PatientDetailsDTO response = patientService.getPatientDetails(requestDTO);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(TestConstants.PATIENT_ID, response.getPatientId());
        Assertions.assertEquals("FO", response.getCreatedByRoleName());
    }

    @Test
    void getPatientDetails_returnsText_whenTextMatchesNameParts() {
        PatientDetailsDTO response = getPatientDetailsForMemberName("Md Monzur Alom", "Md", "Monzur", "Alom");

        Assertions.assertEquals(TestConstants.PATIENT_ID, response.getPatientId());
        Assertions.assertEquals("Md Monzur Alom", response.getFirstName());
        Assertions.assertNull(response.getMiddleName());
        Assertions.assertNull(response.getLastName());
    }

    @Test
    void getPatientDetails_returnsText_whenTextMatchesNamePartsIgnoringCaseAndSpaces() {
        PatientDetailsDTO response = getPatientDetailsForMemberName("md  monzur alom ", "MD", null, " MONZUR  ALOM");

        Assertions.assertEquals("md monzur alom", response.getFirstName());
        Assertions.assertNull(response.getLastName());
    }

    @Test
    void getPatientDetails_returnsNameParts_whenTextWasSavedWithoutSpace() {
        // UHIS-3951 records: text "ROHIMA BEGUMBEGUM", given ["ROHIMA BEGUM", "BEGUM"].
        PatientDetailsDTO response = getPatientDetailsForMemberName("ROHIMA BEGUMBEGUM", "ROHIMA BEGUM", null, "BEGUM");

        Assertions.assertEquals("ROHIMA BEGUM BEGUM", response.getFirstName());
        Assertions.assertNull(response.getMiddleName());
        Assertions.assertNull(response.getLastName());
    }

    @Test
    void getPatientDetails_returnsNameParts_whenTextLacksMiddleName() {
        PatientDetailsDTO response = getPatientDetailsForMemberName("Rahim Uddin", "Rahim", "Karim", "Uddin");

        Assertions.assertEquals("Rahim Karim Uddin", response.getFirstName());
    }

    @Test
    void getPatientDetails_returnsNameParts_whenWordsAreInDifferentOrder() {
        PatientDetailsDTO response = getPatientDetailsForMemberName("Alom Md", "Md", null, "Alom");

        Assertions.assertEquals("Md Alom", response.getFirstName());
    }

    @Test
    void getPatientDetails_returnsWholeText_whenNamePartsWereCutFromText() {
        // A name with only text: FhirMapper keeps the first, second and last words, so "Monzur" is not in the parts.
        PatientDetailsDTO response = getPatientDetailsForMemberName("Md Abdul Monzur Alom", "Md", "Abdul", "Alom");

        Assertions.assertEquals("Md Abdul Monzur Alom", response.getFirstName());
        Assertions.assertNull(response.getMiddleName());
        Assertions.assertNull(response.getLastName());
    }

    @Test
    void getPatientDetails_returnsText_whenMemberHasNoNameParts() {
        PatientDetailsDTO response = getPatientDetailsForMemberName("Md Monzur Alom", null, " ", null);

        Assertions.assertEquals("Md Monzur Alom", response.getFirstName());
    }

    @Test
    void getPatientDetails_returnsNameParts_whenMemberHasNoText() {
        PatientDetailsDTO response = getPatientDetailsForMemberName(null, "Md", null, "Alom");

        Assertions.assertEquals("Md Alom", response.getFirstName());
    }

    @Test
    void getPatientDetails_fallsBackToPatientName_whenMemberHasNoName() {
        PatientDetailsDTO response = getPatientDetailsForMemberName(null, null, null, null);

        Assertions.assertEquals(TestConstants.NAME, response.getFirstName());
        Assertions.assertNull(response.getMiddleName());
        Assertions.assertNull(response.getLastName());
    }

    @Test
    void getPatientDetails_returnsFullNameInFirstName_whenOnlyHouseholdMemberExists() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        requestDTO.setPatientId(TestConstants.TWO_STR);
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setId(TestConstants.TWO_STR);
        householdMemberDTO.setGender(Constants.FEMALE);
        householdMemberDTO.setName("Md Monzur Alom");
        householdMemberDTO.setFirstName("Md");
        householdMemberDTO.setMiddleName("Monzur");
        householdMemberDTO.setLastName("Alom");
        Bundle emptyBundle = new Bundle();

        //when
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(emptyBundle);
        when(fhirAssessmentMapper.getPatientBasicDetails(anyString(), any())).thenReturn(emptyBundle);
        when(householdService.getHouseholdMemberByPatientId(requestDTO.getPatientId())).thenReturn(householdMemberDTO);
        when(householdService.getHouseholdList(any(RequestDTO.class))).thenReturn(List.of(TestDataProvider.getHouseholdData()));

        //then
        PatientDetailsDTO response = patientService.getPatientDetails(requestDTO);
        Assertions.assertEquals("Md Monzur Alom", response.getFirstName());
        Assertions.assertNull(response.getMiddleName());
        Assertions.assertNull(response.getLastName());
        Assertions.assertEquals("Md Monzur Alom", response.getName());
    }

    /**
     * Calls getPatientDetails for a patient that has a FHIR Patient, with the given household member
     * name text and first, middle and last names, as FhirMapper fills them from the RelatedPerson.
     * The Patient's own name is {@link TestConstants#NAME}.
     */
    private PatientDetailsDTO getPatientDetailsForMemberName(String text, String firstName, String middleName,
            String lastName) {
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        requestDTO.setPatientId(TestConstants.TWO_STR);
        Bundle patientBundle = new Bundle();
        patientBundle.setTotal(1);
        patientBundle.addEntry().setResource(new Patient());

        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setId(TestConstants.STRING_THREE);
        householdMemberDTO.setHouseholdId(TestConstants.TWO_STR);
        householdMemberDTO.setName(text);
        householdMemberDTO.setFirstName(firstName);
        householdMemberDTO.setMiddleName(middleName);
        householdMemberDTO.setLastName(lastName);
        Bundle emptyBundle = new Bundle();

        when(restApiUtil.getBatchRequest(anyString())).thenReturn(emptyBundle);
        when(restApiUtil.getBatchRequest(String.format(Constants.GET_PATIENT_BY_ID,
                FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, requestDTO.getPatientId()))).thenReturn(patientBundle);
        when(fhirAssessmentMapper.getPatientBasicDetails(anyString(), any())).thenReturn(emptyBundle);
        when(householdService.getHouseholdMemberByPatientId(requestDTO.getPatientId())).thenReturn(householdMemberDTO);
        when(householdService.getHouseholdList(any(RequestDTO.class))).thenReturn(List.of(TestDataProvider.getHouseholdData()));
        doAnswer(invocation -> {
            PatientDTO dto = invocation.getArgument(1);
            dto.setPatientId(TestConstants.PATIENT_ID);
            dto.setName(TestConstants.NAME);
            dto.setBirthDate(new Date());
            dto.setAge(TestConstants.ONE);
            dto.setGender(Constants.FEMALE);
            dto.setId(TestConstants.STRING_THREE);
            return null;
        }).when(fhirMapper).toPatient(any(Patient.class), any(PatientDTO.class));

        return patientService.getPatientDetails(requestDTO);
    }

    @Test
    void shallShowEMTCTWhenInvalidInput() {
        Boolean response = ReflectionTestUtils.invokeMethod(patientService, "shallShowEMTCT", null, null);
        Assertions.assertEquals(Boolean.FALSE, response);
    }

    @Test
    void shallShowEMTCTWhenInconclusiveAndFollowUpActive() {
        Bundle bundle = new Bundle();
        Encounter encounter = new Encounter();
        encounter.setPeriod(new org.hl7.fhir.r4.model.Period().setStart(new Date()));
        ServiceRequest serviceRequest = new ServiceRequest();
        // diffCurrNev uses getCalendarDiff(nextVisitDate, now), so keep next visit in past to make it >= 0
        serviceRequest.setOccurrence(new DateTimeType(new Date(System.currentTimeMillis() - 86400000L)));
        Observation observation = new Observation();
        observation.setCode(new CodeableConcept().setText(Constants.HIV_SCREENING_DETAILS));
        Observation.ObservationComponentComponent component = new Observation.ObservationComponentComponent();
        component.setValue(new CodeableConcept().setText(Constants.INCONCLUSIVE));
        observation.setComponent(List.of(component));
        bundle.addEntry().setResource(encounter);
        bundle.addEntry().setResource(serviceRequest);
        bundle.addEntry().setResource(observation);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);

        Boolean response = ReflectionTestUtils.invokeMethod(patientService, "shallShowEMTCT", new Date(), "member-1");
        Assertions.assertEquals(Boolean.TRUE, response);
    }

    @Test
    void getTbPatientVitalsViaReflection() {
        //given
        PatientDetailsDTO dto = new PatientDetailsDTO();
        dto.setMemberId(TestConstants.STRING_THREE);
        Bundle bundle = new Bundle();
        Observation tbImr = new Observation();
        tbImr.setCode(new CodeableConcept().setText(Constants.TB_IMR_STATUS));
        tbImr.setValue(new org.hl7.fhir.r4.model.BooleanType(Boolean.TRUE));
        tbImr.setSubject(new Reference("Patient/pat-1"));
        Observation presumptive = new Observation();
        presumptive.setCode(new CodeableConcept().setText(Constants.TB_PRESUMPTIVE_NO));
        presumptive.setValue(new StringType("TB-123"));
        presumptive.setSubject(new Reference("Patient/pat-1"));
        bundle.addEntry().setResource(tbImr);
        bundle.addEntry().setResource(presumptive);

        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        when(fhirUtils.getIdFromReference(anyString())).thenReturn("pat-1");

        //when
        ReflectionTestUtils.invokeMethod(patientService, "getTbPatientVitals", dto);

        //then
        Assertions.assertTrue(dto.isTbIMRCompleted());
        Assertions.assertEquals("TB-123", dto.getPresumptiveTbNo());
        Assertions.assertEquals("pat-1", dto.getPatientReference());
    }

    @Test
    void getHIVPatientVitalsViaReflection() {
        //given
        PatientDetailsDTO dto = new PatientDetailsDTO();
        dto.setMemberId(TestConstants.STRING_THREE);
        Bundle bundle = new Bundle();
        Observation flow = new Observation();
        flow.setCode(new CodeableConcept().setText(Constants.HIV_FLOW_TYPE));
        flow.setSubject(new Reference("Patient/pat-1"));
        Observation art = new Observation();
        art.setCode(new CodeableConcept().setText(Constants.ART_CODE));
        art.setValue(new StringType("ART-001"));
        art.setSubject(new Reference("Patient/pat-1"));
        bundle.addEntry().setResource(flow);
        bundle.addEntry().setResource(art);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        when(fhirUtils.getIdFromReference(anyString())).thenReturn("pat-1");

        //when
        ReflectionTestUtils.invokeMethod(patientService, "getHIVPatientVitals", dto);

        //then
        Assertions.assertTrue(dto.isHivIMRCompleted());
        Assertions.assertEquals("ART-001", dto.getArtCode());
        Assertions.assertEquals("pat-1", dto.getPatientReference());
    }

    @Test
    void getHIVPatientVitalsCoversAdditionalSwitchCases() {
        PatientDetailsDTO dto = new PatientDetailsDTO();
        dto.setMemberId(TestConstants.STRING_THREE);
        Bundle bundle = new Bundle();

        Observation population = new Observation();
        population.setCode(new CodeableConcept().setText(Constants.HIV_POPULATION_TYPE));
        population.setValue(new StringType("key_population"));
        population.setSubject(new Reference("Patient/pat-2"));

        Observation entryPoint = new Observation();
        entryPoint.setCode(new CodeableConcept().setText(Constants.EMTCT_HIV_ENTRY_POINT));
        Observation.ObservationComponentComponent c1 = new Observation.ObservationComponentComponent();
        c1.setCode(new CodeableConcept().setText(Constants.ENTRY_POINT));
        c1.setValue(new CodeableConcept().setText("anc_clinic"));
        Observation.ObservationComponentComponent c2 = new Observation.ObservationComponentComponent();
        c2.setCode(new CodeableConcept().setText(Constants.OTHER_ENTRY_POINT));
        c2.setValue(new CodeableConcept().setText("community"));
        entryPoint.setComponent(List.of(c1, c2));
        entryPoint.setSubject(new Reference("Patient/pat-2"));

        Observation ancReg = new Observation();
        ancReg.setCode(new CodeableConcept().setText(Constants.ANC_REG_NUMBER));
        ancReg.setValue(new IntegerType(7));
        ancReg.setSubject(new Reference("Patient/pat-2"));

        Observation emtctEnroll = new Observation();
        emtctEnroll.setCode(new CodeableConcept().setText(Constants.EMTCT_ENROLL_DATE));
        emtctEnroll.setValue(new DateTimeType(new Date()));
        emtctEnroll.setSubject(new Reference("Patient/pat-2"));

        Observation testedPositive = new Observation();
        testedPositive.setCode(new CodeableConcept().setText(Constants.IS_HIV_TESTED_POSITIVE));
        testedPositive.setValue(new BooleanType(Boolean.TRUE));
        testedPositive.setSubject(new Reference("Patient/pat-2"));

        Observation marital = new Observation();
        marital.setCode(new CodeableConcept().setText(Constants.MARITAL_STATUS));
        marital.setValue(new StringType("married"));
        marital.setSubject(new Reference("Patient/pat-2"));

        Observation breastFeed = new Observation();
        breastFeed.setCode(new CodeableConcept().setText(Constants.PREGNANCY_BREAST_FEED_STATUS));
        breastFeed.setValue(new StringType("breastfeeding"));
        breastFeed.setSubject(new Reference("Patient/pat-2"));

        Observation bmi = new Observation();
        bmi.setCode(new CodeableConcept().setText(Constants.BMI));
        bmi.setValue(new Quantity(22.5));
        bmi.setSubject(new Reference("Patient/pat-2"));

        bundle.addEntry().setResource(population);
        bundle.addEntry().setResource(entryPoint);
        bundle.addEntry().setResource(ancReg);
        bundle.addEntry().setResource(emtctEnroll);
        bundle.addEntry().setResource(testedPositive);
        bundle.addEntry().setResource(marital);
        bundle.addEntry().setResource(breastFeed);
        bundle.addEntry().setResource(bmi);

        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        when(fhirUtils.getIdFromReference(anyString())).thenReturn("pat-2");
        when(fhirUtils.getText(anyString())).thenAnswer(inv -> inv.getArgument(0));

        ReflectionTestUtils.invokeMethod(patientService, "getHIVPatientVitals", dto);

        Assertions.assertEquals("pat-2", dto.getPatientReference());
        Assertions.assertEquals(7, dto.getAncRegNumber());
        Assertions.assertTrue(dto.isHivTestedPositive());
        Assertions.assertEquals("married", dto.getMaritalStatus());
        Assertions.assertEquals("breastfeeding", dto.getPregnancyBreastFeedStatus());
        Assertions.assertEquals(22.5, dto.getBmi());
        Assertions.assertNotNull(dto.getPopulationTypes());
        Assertions.assertEquals("anc_clinic", dto.getEntryPoint());
        Assertions.assertEquals("community", dto.getOtherEntryPoint());
    }

    @Test
    void updatePatientTbStatusWhenTbImrCompletedTriggersUpdate() {
        PatientServiceImpl spyService = spy(patientService);
        FollowUpDTO followUpDTO = new FollowUpDTO();
        followUpDTO.setMemberId("member-1");
        followUpDTO.setProvenance(TestDataProvider.getProvenance());

        Bundle vitals = new Bundle();
        Observation tbImr = new Observation();
        tbImr.setCode(new CodeableConcept().setText(Constants.TB_IMR_STATUS));
        tbImr.setValue(new BooleanType(Boolean.TRUE));
        tbImr.setSubject(new Reference("Patient/p-1"));
        vitals.addEntry().setResource(tbImr);

        when(restApiUtil.getBatchRequest(anyString())).thenReturn(vitals);
        when(restApiUtil.getBatchRequest(anyString(), any())).thenReturn(vitals);
        when(fhirUtils.getIdFromReference(anyString())).thenReturn("p-1");
        doNothing().when(spyService).updatePatientTbVitals(anyString(), any(), any(Bundle.class), anyString());
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(mock(HttpEntity.class));
        when(restApiUtil.postBatchRequest(anyString(), any())).thenReturn(new ResponseEntity<>(HttpStatus.OK));
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(new ResponseEntity<>(HttpStatus.OK));

        spyService.updatePatientTbStatus(followUpDTO);
        verify(spyService).updatePatientTbVitals(anyString(), any(), any(Bundle.class), anyString());
    }

    @Test
    void getPatientPregnancyDetailsSmartAncPath() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(patientService, "isSmartAnc", Boolean.TRUE);
        ResponseEntity<Map<String, Object>> response = new ResponseEntity<>(Map.of("risk", "high"), HttpStatus.OK);
        when(cqlApiInterface.getAncResultByPatientId(anyString(), any(), any())).thenReturn(response);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(new Bundle());

        PregnancyDetailsDTO dto = patientService.getPatientPregnancyDetails("id-1", "member-1", "patient-1");
        Assertions.assertNotNull(dto.getSmartAncContactDetails());
        TestDataProvider.cleanUp();
    }

    @Test
    void updatePatientTbVitals() {
        //given
                ReflectionTestUtils.setField(patientService, "tbConfirmationLabTestId", "tb-confirm");
        Bundle txn = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        Bundle investigationBundle = new Bundle();
        DiagnosticReport report = new DiagnosticReport();
        report.setId("DiagnosticReport/diag-1");
        report.setStatus(DiagnosticReport.DiagnosticReportStatus.REGISTERED);
        investigationBundle.addEntry().setResource(report);

        when(restApiUtil.getBatchRequest(anyString())).thenReturn(new Bundle());
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(investigationBundle);
        when(restApiUtil.getBatchRequest(anyString(), any())).thenReturn(investigationBundle);
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(mock(HttpEntity.class));
        when(restApiUtil.postBatchRequest(anyString(), any())).thenReturn(new ResponseEntity<>(HttpStatus.OK));
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(new ResponseEntity<>(HttpStatus.OK));

        //when
        patientService.updatePatientTbVitals(TestConstants.STRING_THREE, provenanceDTO, txn, "Patient/pat-1");

        //then
        verify(fhirAssessmentMapper, atLeastOnce()).updateVitalObservationsStatus(any(), any(), any(), any());
        verify(fhirBundlePoster, atLeastOnce()).post(any(Bundle.class));
    }

    @Test
    void getPatientPregnancyDetailsIfPart() {
        //given
        ReflectionTestUtils.setField(patientService, "isSmartAnc", Boolean.FALSE);
        // Base pull is now two steps: resolve RMNCH encounters first, then fetch observations
        // scoped to those encounters. Fall back to a matching Encounter for any other lookup.
        Bundle encounterBundle = new Bundle();
        Encounter rmnchEncounter = new Encounter();
        rmnchEncounter.setId("Encounter/rmnch-enc-1");
        encounterBundle.addEntry().setResource(rmnchEncounter);

        Bundle bundle = new Bundle();
        Observation observation = new Observation();
        observation.setStatus(Observation.ObservationStatus.PRELIMINARY);
        observation.setCode(new CodeableConcept().setText(Constants.ANC_VISIT_NUMBER));
        observation.setValue(new IntegerType(TestConstants.TEN));
        observation.setPerformer(List.of(new Reference("RelatedPerson/" + TestConstants.STRING_THREE)));
        bundle.addEntry().setResource(observation);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(encounterBundle);
        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.contains("encounter=")))).thenReturn(bundle);
        when(fhirUtils.getIdFromReference(anyString())).thenReturn(TestConstants.STRING_THREE);

        //when
        PregnancyDetailsDTO response = patientService.getPatientPregnancyDetails(TestConstants.TWO_STR,
                TestConstants.STRING_THREE, TestConstants.PATIENT_ID);

        //then
        Assertions.assertNotNull(response);
        Assertions.assertNotNull(response.getAncVisitNumber());
    }

    @Test
    void getPregnancyStatusIfPart() {
        //given
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId(TestConstants.STRING_THREE);
        HouseholdMemberDTO member = TestDataProvider.getHouseHoldMember();
        member.setGender(Constants.FEMALE);
        when(householdService.getHouseholdMemberById(TestConstants.STRING_THREE)).thenReturn(member);

        // Base pull is now two steps: resolve RMNCH encounters first, then fetch observations
        // scoped to those encounters. Fall back to a matching Encounter for any other lookup.
        Bundle encounterBundle = new Bundle();
        Encounter rmnchEncounter = new Encounter();
        rmnchEncounter.setId("Encounter/rmnch-enc-1");
        encounterBundle.addEntry().setResource(rmnchEncounter);

        Bundle observationBundle = new Bundle();
        Observation delivery = new Observation();
        delivery.setStatus(Observation.ObservationStatus.PRELIMINARY);
        delivery.setCode(new CodeableConcept().setText(Constants.DATE_OF_DELIVERY));
        delivery.setValue(new DateTimeType(new Date()));
        delivery.setPerformer(List.of(new Reference("RelatedPerson/" + TestConstants.STRING_THREE)));
        observationBundle.addEntry().setResource(delivery);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(encounterBundle);
        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.contains("encounter="))))
                .thenReturn(observationBundle);
        when(fhirUtils.getIdFromReference(anyString())).thenReturn(TestConstants.STRING_THREE);

        //when
        String response = patientService.getPregnancyStatus(requestDTO);

        //then
        Assertions.assertNotNull(response);
    }

    @Test
    void getPregnancyStatusWhenHouseholdMemberMissingPreservesAncStatus() {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId(TestConstants.STRING_THREE);
        requestDTO.setEncounterType(Constants.PREGNANCY_ANC_MEDICAL_REVIEW);
        when(householdService.getHouseholdMemberById(TestConstants.STRING_THREE)).thenReturn(null);

        String response = patientService.getPregnancyStatus(requestDTO);

        Assertions.assertEquals(Constants.PATIENT_STATUS_DISPLAY_NAMES.get(Constants.PREGNANCY.toLowerCase()),
                response);
    }

    @Test
    void createReferralTicketWhenHouseholdMemberMissingPreservesPatientIdAndSkipsPregnancyLookup() {
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId(TestConstants.TWO_STR);
        provenanceDTO.setOrganizationId(TestConstants.TWO_STR);

        ReferralDetailsDTO referralDetailsDTO = TestDataProvider.getReferralDetailsDTO();
        referralDetailsDTO.setMemberId(TestConstants.STRING_THREE);
        referralDetailsDTO.setPatientStatus(TestConstants.RECOVERED);
        referralDetailsDTO.setPatientId(TestConstants.TWO_STR);
        referralDetailsDTO.setProvenance(provenanceDTO);

        Bundle bundle = new Bundle();

        when(householdService.getHouseholdMemberById(TestConstants.STRING_THREE)).thenReturn(null);
        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.TWO_STR);
        when(fhirAssessmentMapper.createReferralTicket(referralDetailsDTO)).thenReturn(new ServiceRequest());

        ReferralDetailsDTO response = patientService.createReferralTicket(referralDetailsDTO, bundle, false, false,
                null);

        Assertions.assertNotNull(response);
        Assertions.assertEquals(TestConstants.TWO_STR, response.getPatientId());
        verify(householdService, times(2)).getHouseholdMemberById(TestConstants.STRING_THREE);
    }

//    @Test
    void getPatientDetailsWithBundleTotalOne() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(TestDataProvider.getPatient());
        bundle.setTotal(TestConstants.TEN);

        //when
        when(restApiUtil.getBatchRequest(any())).thenReturn(bundle);
        when(householdService.getHouseholdMemberByPatientId(requestDTO.getPatientId())).thenReturn(householdMemberDTO);

        //then
        PatientDetailsDTO response = patientService.getPatientDetails(requestDTO);
        Assertions.assertNotNull(response);
    }

   @Test
    void getPatientDetailsByPatientReference() {
        //when
        when(restApiUtil.getBatchRequest(String.format(Constants.GET_PATIENT_BY_PATIENT_REFERENCE, TestConstants.STRING_THREE).concat("&active=true"))).thenReturn(new Bundle());

        //then
        Bundle response = patientService.getPatientDetailsByPatientReference(TestConstants.STRING_THREE, Boolean.TRUE);
        Assertions.assertNotNull(response);
    }

    @Test
    void searchPatient() {
        PatientRequestDTO alphabeticRequest = buildSearchPatientRequest(TestConstants.TEXT, List.of("1"));
        when(fhirMapper.relatedPersonToPatient(any(RelatedPerson.class), any(PatientDTO.class))).thenAnswer(this::mapRelatedPersonId);
        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.contains("name:contains=")) {
                return bundleWithRelatedPersons("member-1", "member-2");
            }
            return new Bundle();
        });

        Map<String, Object> response = patientService.searchPatient(alphabeticRequest);

        Assertions.assertNotNull(response);
        Assertions.assertEquals(2L, response.get(Constants.TOTAL_COUNT));
        Assertions.assertNotNull(response.get(Constants.PATIENT_LIST));

        PatientRequestDTO numericRequest = buildSearchPatientRequest(TestConstants.ONE_TWO_THREE_FOUR, List.of("1"));
        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.contains("national-id-search")) {
                return bundleWithRelatedPersons("member-1");
            }
            if (url.contains("phone-search")) {
                return bundleWithRelatedPersons("member-1", "member-2");
            }
            return new Bundle();
        });

        response = patientService.searchPatient(numericRequest);

        Assertions.assertNotNull(response);
        // national-id count (1) + phone count (2); the paged results dedup to 2 distinct members.
        Assertions.assertEquals(3L, response.get(Constants.TOTAL_COUNT));
    }

    @Test
    void searchPatient_returnsTotalCountAcrossVillagesInSingleQuery() {
        PatientRequestDTO request = buildSearchPatientRequest("John", List.of("10", "20"));
        when(fhirMapper.relatedPersonToPatient(any(RelatedPerson.class), any(PatientDTO.class))).thenAnswer(this::mapRelatedPersonId);
        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.contains("name:contains=John")) {
                return bundleWithRelatedPersons("member-a", "member-b");
            }
            return new Bundle();
        });

        Map<String, Object> response = patientService.searchPatient(request);

        Assertions.assertEquals(2L, response.get(Constants.TOTAL_COUNT));
        // Villages are scoped in one comma-joined identifier clause rather than one query per village.
        verify(restApiUtil, atLeastOnce()).getBatchRequestForCurrentUser(argThat(url ->
                url.contains("|10") && url.contains("|20")));
    }

    @Test
    void searchPatient_includesTotalCountWhenSkipIsGreaterThanZero() {
        PatientRequestDTO request = buildSearchPatientRequest(TestConstants.TEXT, List.of("1"));
        request.setSkip(TestConstants.INT_ONE);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(new Bundle());

        Map<String, Object> response = patientService.searchPatient(request);

        Assertions.assertNotNull(response);
        Assertions.assertTrue(response.containsKey(Constants.TOTAL_COUNT));
        // The count is always resolved from FHIR via _summary=count, even beyond the first page.
        verify(restApiUtil, atLeastOnce()).getBatchRequestForCurrentUser(argThat(url -> url.contains(Constants.TOTAL_COUNT_PARAM)));
    }

    @Test
    void searchPatient_appliesNotEnrolledStatusFilter() {
        PatientRequestDTO request = buildSearchPatientRequest("Mary", List.of("5"));
        request.setStatus(Constants.NOT_ENROLLED);
        when(fhirMapper.relatedPersonToPatient(any(RelatedPerson.class), any(PatientDTO.class))).thenAnswer(this::mapRelatedPersonId);
        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            Assertions.assertTrue(url.contains(String.format(Constants.IDENTIFIER_NOT,
                    FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL, Constants.ENROLLED)));
            if (url.contains(Constants.TOTAL_COUNT_PARAM) && url.contains("name:contains=")) {
                return bundleWithRelatedPersons("not-enrolled-member");
            }
            return new Bundle();
        });

        Map<String, Object> response = patientService.searchPatient(request);

        Assertions.assertEquals(1L, response.get(Constants.TOTAL_COUNT));
    }

    @Test
    void searchPatient_appliesEnrolledStatusFilter() {
        PatientRequestDTO request = buildSearchPatientRequest("Mary", List.of("5"));
        request.setStatus(Constants.ENROLLED);
        String expectedEnrolledClause = String.format(Constants.IDENTIFIER_QUERY, StringUtil.concatString(
                FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL, Constants.VERTICAL_BAR, Constants.ENROLLED));
        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            Assertions.assertTrue(url.contains(expectedEnrolledClause));
            return new Bundle();
        });

        Map<String, Object> response = patientService.searchPatient(request);

        Assertions.assertNotNull(response);
        Assertions.assertTrue(response.containsKey(Constants.TOTAL_COUNT));
    }

    @Test
    void searchPatient_nullStatusAppliesNoStatusFilter() {
        PatientRequestDTO request = buildSearchPatientRequest("Mary", List.of("5"));
        request.setStatus(null);
        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            // Null status is a plain RelatedPerson search: no patient-existence or status clause.
            Assertions.assertFalse(url.contains("patient:missing"));
            Assertions.assertFalse(url.contains(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL));
            return new Bundle();
        });

        Map<String, Object> response = patientService.searchPatient(request);

        Assertions.assertNotNull(response);
    }

    @Test
    void searchPatient_appliesMedicineDispenseFilter() {
        PatientRequestDTO request = buildSearchPatientRequest("Mary", List.of("5"));
        request.setMedicineDispense(Boolean.TRUE);
        when(fhirMapper.relatedPersonToPatient(any(RelatedPerson.class), any(PatientDTO.class)))
                .thenAnswer(this::mapRelatedPersonId);
        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            Assertions.assertTrue(url.contains(Constants.HAS_ACTIVE_MEDICATION_REQUEST));
            if (url.contains(Constants.TOTAL_COUNT_PARAM) && url.contains("name:contains=")) {
                return bundleWithRelatedPersons("dispense-member");
            }
            return new Bundle();
        });

        Map<String, Object> response = patientService.searchPatient(request);

        Assertions.assertEquals(1L, response.get(Constants.TOTAL_COUNT));
    }

    @Test
    void searchPatient_medicineDispenseWithoutSearchTextListsMatchingMembers() {
        PatientRequestDTO request = buildSearchPatientRequest(null, List.of("5"));
        request.setSearchText(null);
        request.setSearchQRValue(null);
        request.setMedicineDispense(Boolean.TRUE);
        when(fhirMapper.relatedPersonToPatient(any(RelatedPerson.class), any(PatientDTO.class)))
                .thenAnswer(this::mapRelatedPersonId);
        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            Assertions.assertTrue(url.startsWith("RelatedPerson"));
            Assertions.assertTrue(url.contains(Constants.HAS_ACTIVE_MEDICATION_REQUEST));
            return bundleWithRelatedPersons("dispense-member");
        });

        Map<String, Object> response = patientService.searchPatient(request);
        List<PatientDTO> patients = (List<PatientDTO>) response.get(Constants.PATIENT_LIST);

        Assertions.assertEquals(1, patients.size());
        Assertions.assertEquals("dispense-member", patients.get(0).getId());
        verify(restApiUtil, atLeastOnce()).getBatchRequestForCurrentUser(
                argThat(url -> url.contains(Constants.HAS_ACTIVE_MEDICATION_REQUEST)));
    }

    private PatientRequestDTO buildSearchPatientRequest(String searchText, List<String> villageIds) {
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        patientRequestDTO.setSearchText(searchText);
        patientRequestDTO.setVillageIds(villageIds);
        patientRequestDTO.setSkip(Constants.ZERO);
        patientRequestDTO.setLimit(10);
        return patientRequestDTO;
    }

    private Bundle bundleWithRelatedPersons(String... memberIds) {
        Bundle bundle = new Bundle();
        for (String memberId : memberIds) {
            RelatedPerson relatedPerson = new RelatedPerson();
            relatedPerson.setId(memberId);
            bundle.addEntry().setResource(relatedPerson);
        }
        bundle.setTotal(memberIds.length);
        return bundle;
    }

    private PatientDTO mapRelatedPersonId(org.mockito.invocation.InvocationOnMock invocation) {
        RelatedPerson relatedPerson = invocation.getArgument(0);
        PatientDTO patientDTO = invocation.getArgument(1);
        patientDTO.setId(relatedPerson.getIdElement().getIdPart());
        patientDTO.setMemberReference(relatedPerson.getIdElement().getIdPart());
        return patientDTO;
    }

    @Test
    void searchPatient_byQrCode_composesAsFilterForCommunityAppType() {
        PatientRequestDTO request = buildSearchPatientRequest(null, List.of("1"));
        request.setSearchText(null);
        request.setSearchQRValue("QR-COMMUNITY-1");
        request.setAppType("COMMUNITY");

        when(fhirMapper.relatedPersonToPatient(any(RelatedPerson.class), any(PatientDTO.class))).thenAnswer(this::mapRelatedPersonId);

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson") && url.contains("patient-qr-code|QR-COMMUNITY-1")) {
                return bundleWithRelatedPersons("505314");
            }
            return new Bundle();
        });

        Map<String, Object> response = patientService.searchPatient(request);
        List<PatientDTO> patients = (List<PatientDTO>) response.get(Constants.PATIENT_LIST);

        Assertions.assertEquals(1L, response.get(Constants.TOTAL_COUNT));
        Assertions.assertEquals(1, patients.size());
        Assertions.assertEquals("505314", patients.get(0).getId());
        Assertions.assertEquals("505314", patients.get(0).getMemberReference());
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(argThat(url -> url.startsWith("Patient")));
    }

    @Test
    void searchPatient_byQrCode_composesAsFilterForNonCommunityAppType() {
        PatientRequestDTO request = buildSearchPatientRequest(null, List.of("1"));
        request.setSearchText(null);
        request.setSearchQRValue("QR-NON-COMMUNITY-1");
        request.setAppType(Constants.NON_COMMUNITY);

        when(fhirMapper.relatedPersonToPatient(any(RelatedPerson.class), any(PatientDTO.class))).thenAnswer(this::mapRelatedPersonId);

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson") && url.contains("patient-qr-code|QR-NON-COMMUNITY-1")) {
                return bundleWithRelatedPersons("505434");
            }
            return new Bundle();
        });

        Map<String, Object> response = patientService.searchPatient(request);
        List<PatientDTO> patients = (List<PatientDTO>) response.get(Constants.PATIENT_LIST);

        Assertions.assertEquals(1L, response.get(Constants.TOTAL_COUNT));
        Assertions.assertEquals(1, patients.size());
        // QR is now RelatedPerson-centric for all app types; it never queries the Patient resource.
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(argThat(url -> url.startsWith("Patient")));
    }

    @Test
    void getPatientPregnancyDetails() {
        //given
        Bundle bundle = new Bundle();
        Observation observation = new Observation();
        CodeableConcept codeableConcept = new CodeableConcept();
        Reference reference = new Reference();
        reference.setId(TestConstants.TWO_STR);
        reference.setReference(TestConstants.TEXT);
        codeableConcept.setText(Constants.ANC_VISIT_NUMBER);
        observation.setCode(codeableConcept);
        observation.setPerformer(List.of(reference));
        observation.setValue(new IntegerType(TestConstants.TEN));
        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(observation);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        //when
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        when(fhirUtils.getIdFromReference(anyString())).thenReturn(TestConstants.STRING_THREE);

        //then
        PregnancyDetailsDTO response = patientService.getPatientPregnancyDetails(TestConstants.TWO_STR, TestConstants.STRING_THREE, TestConstants.PATIENT_ID);
        Assertions.assertNotNull(response);

        //given
        codeableConcept.setText(Constants.WEIGHT);
        observation.setValue(new Quantity(TestConstants.TEN));
        //then
        response = patientService.getPatientPregnancyDetails(TestConstants.TWO_STR, TestConstants.STRING_THREE, TestConstants.PATIENT_ID);
        Assertions.assertNotNull(response);

        //given
        codeableConcept.setText(Constants.LAST_MENSTRUAL_PERIOD);
        observation.setValue(new DateTimeType(new Date()));
        //then
        response = patientService.getPatientPregnancyDetails(TestConstants.TWO_STR, TestConstants.STRING_THREE, TestConstants.PATIENT_ID);
        Assertions.assertNotNull(response);

        //given
        codeableConcept.setText(Constants.ESTIMATED_DELIVERY_DATE);
        observation.setValue(new DateTimeType(new Date()));
        //then
        response = patientService.getPatientPregnancyDetails(TestConstants.TWO_STR, TestConstants.STRING_THREE, TestConstants.PATIENT_ID);
        Assertions.assertNotNull(response);

        //given
        codeableConcept.setText(Constants.PNC_VISIT_NUMBER);
        observation.setValue(new IntegerType(TestConstants.TEN));
        //then
        response = patientService.getPatientPregnancyDetails(TestConstants.TWO_STR, TestConstants.STRING_THREE, TestConstants.PATIENT_ID);
        Assertions.assertNotNull(response);

        //given
        codeableConcept.setText(Constants.DATE_OF_DELIVERY);
        observation.setValue(new DateTimeType(new Date()));
        //then
        response = patientService.getPatientPregnancyDetails(TestConstants.TWO_STR, TestConstants.STRING_THREE, TestConstants.PATIENT_ID);
        Assertions.assertNotNull(response);

        //given
        codeableConcept.setText(Constants.NO_OF_NEONATES);
        observation.setValue(new IntegerType(TestConstants.TEN));
        //then
        response = patientService.getPatientPregnancyDetails(TestConstants.TWO_STR, TestConstants.STRING_THREE, TestConstants.PATIENT_ID);
        Assertions.assertNotNull(response);

        //given
        codeableConcept.setText(Constants.CHILDHOOD_VISIT_NUMBER);
        observation.setValue(new IntegerType(TestConstants.TEN));
        //then
        response = patientService.getPatientPregnancyDetails(TestConstants.TWO_STR, TestConstants.STRING_THREE, TestConstants.PATIENT_ID);
        Assertions.assertNotNull(response);

        //given
        codeableConcept.setText(Constants.PREGNANCY_ANC_MEDICAL_REVIEW);
        observation.setValue(new IntegerType(TestConstants.TEN));
        //then
        response = patientService.getPatientPregnancyDetails(TestConstants.TWO_STR, TestConstants.STRING_THREE, TestConstants.PATIENT_ID);
        Assertions.assertNotNull(response);

        //given
        codeableConcept.setText(Constants.PNC_MOTHER_MEDICAL_REVIEW);
        observation.setValue(new IntegerType(TestConstants.TEN));
        //then
        response = patientService.getPatientPregnancyDetails(TestConstants.TWO_STR, TestConstants.STRING_THREE, TestConstants.PATIENT_ID);
        Assertions.assertNotNull(response);
    }

    @Test
    void updateStatusOfServiceRequest() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId(TestConstants.TWO_STR);
        provenanceDTO.setOrganizationId(TestConstants.TWO_STR);
        requestDTO.setCategory(TestConstants.ASSESSMENT);
        requestDTO.setTicketType(TestConstants.ICCM);
        requestDTO.setMemberId(TestConstants.TWO_STR);
        requestDTO.setPatientStatus(TestConstants.RECOVERED);
        requestDTO.setProvenance(provenanceDTO);
        Bundle bundle = new Bundle();
        ServiceRequest serviceRequest = new ServiceRequest();
        Identifier identifier = new Identifier();
        identifier.setSystem(FhirIdentifierConstants.PATIENT_CURRENT_STATUS_SYSTEM_URL);
        identifier.setValue(TestConstants.RECOVERED);
        serviceRequest.setId(TestConstants.TWO_STR);
        serviceRequest.setIdentifier(List.of(identifier));
        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(serviceRequest);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        //when
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        when(fhirUtils.getIdFromHistoryUrl(serviceRequest.getId())).thenReturn(TestConstants.TWO_STR);
        doNothing().when(fhirUtils).setBundle(TestConstants.URL, TestConstants.URL, Bundle.HTTPVerb.PUT, serviceRequest, bundle, requestDTO.getProvenance());

        //then
        ResponseEntity<FhirResponseDTO> response = patientService.updateStatusOfServiceRequest(requestDTO);
        Assertions.assertNull(response);
    }

    //@Test
    void createReferralTicket() {
        //given
                ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId(TestConstants.TWO_STR);
        provenanceDTO.setOrganizationId(TestConstants.TWO_STR);

        ReferralDetailsDTO referralDetailsDTO = TestDataProvider.getReferralDetailsDTO();
        referralDetailsDTO.setPatientStatus(Constants.REFERRED);
        referralDetailsDTO.setPatientId(TestConstants.TWO_STR);
        referralDetailsDTO.setProvenance(provenanceDTO);

        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setPatientReference(TestConstants.TWO_STR);
        householdMemberDTO.setPatientId(TestConstants.TWO_STR);
        Patient patient = TestDataProvider.getPatient();
        Bundle bundle = new Bundle();
        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(patient);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        ServiceRequest serviceRequest = new ServiceRequest();
        Identifier identifier = new Identifier();
        identifier.setSystem(FhirIdentifierConstants.PATIENT_CURRENT_STATUS_SYSTEM_URL);
        identifier.setValue(TestConstants.RECOVERED);
        serviceRequest.setId(TestConstants.TWO_STR);
        serviceRequest.setIdentifier(List.of(identifier));

        //when
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        when(householdService.getHouseholdMemberByPatientId(TestConstants.TWO_STR)).thenReturn(householdMemberDTO);
        when(fhirUtils.getIdFromHistoryUrl(TestConstants.TWO_STR)).thenReturn(TestConstants.TWO_STR);
        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.TWO_STR);
        when(fhirAssessmentMapper.createReferralTicket(referralDetailsDTO)).thenReturn(serviceRequest);
        doNothing().when(fhirUtils).setBundle("", "", Bundle.HTTPVerb.POST, serviceRequest, bundle, referralDetailsDTO.getProvenance());
        when(restApiUtil.constructRequestEntity(bundle)).thenReturn(any());
        when(restApiUtil.postBatchRequest("fhirServerUrl", any())).thenReturn(any());
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(any());

        //then
        ReferralDetailsDTO response = patientService.createReferralTicket(referralDetailsDTO, bundle, true, false, Boolean.TRUE);
        Assertions.assertNotNull(response);
    }

   // @Test
    void createReferralTicketForMedicalReview() {
        //given
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId(TestConstants.TWO_STR);
        provenanceDTO.setOrganizationId(TestConstants.TWO_STR);

        ReferralDetailsDTO referralDetailsDTO = TestDataProvider.getReferralDetailsDTO();
        referralDetailsDTO.setPatientStatus(Constants.REFERRED);
        referralDetailsDTO.setPatientId(TestConstants.TWO_STR);
        referralDetailsDTO.setMemberId(TestConstants.TWO_STR);
        referralDetailsDTO.setEncounterId(TestConstants.TWO_STR);
        referralDetailsDTO.setCategory(TestConstants.ASSESSMENT);
        referralDetailsDTO.setProvenance(provenanceDTO);

        Bundle bundle = new Bundle();
        ServiceRequest serviceRequest = new ServiceRequest();
        Identifier identifier = new Identifier();
        identifier.setSystem(FhirIdentifierConstants.PATIENT_CURRENT_STATUS_SYSTEM_URL);
        identifier.setValue(TestConstants.RECOVERED);
        serviceRequest.setId(TestConstants.TWO_STR);
        serviceRequest.setIdentifier(List.of(identifier));
        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(serviceRequest);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setPatientReference(TestConstants.TWO_STR);
        householdMemberDTO.setPatientId(TestConstants.TWO_STR);

        Bundle patientBundle = new Bundle();
        List<Bundle.BundleEntryComponent> patientEntry = new ArrayList<>();
        Bundle.BundleEntryComponent patientBundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(patientBundle);
        entry.add(patientBundleEntryComponent);
        bundle.setEntry(patientEntry);

        //when
        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.TWO_STR);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        when(fhirUtils.getIdFromResourceUrl(referralDetailsDTO.getEncounterId())).thenReturn("Encounter/2");
        when(fhirAssessmentMapper.updateEncounterStatusDetails("Encounter/2", referralDetailsDTO.getProvenance(),  Constants.REFERRED, bundle)).thenReturn(new Encounter());

        when(restApiUtil.getBatchRequest(anyString())).thenReturn(patientBundle);
        when(householdService.getHouseholdMemberByPatientId(TestConstants.TWO_STR)).thenReturn(householdMemberDTO);
        when(fhirUtils.getIdFromHistoryUrl(TestConstants.TWO_STR)).thenReturn(TestConstants.TWO_STR);
        when(householdService.getHouseholdMemberById(referralDetailsDTO.getMemberId())).thenReturn(householdMemberDTO);
        when(fhirAssessmentMapper.createReferralTicket(referralDetailsDTO)).thenReturn(serviceRequest);

        //then
        ReferralDetailsDTO response = patientService.createReferralTicketForMedicalReview(referralDetailsDTO, bundle, true, true);
        Assertions.assertNotNull(response);
    }

    //@Test
    void closePncNeonateDetails() {
        //given
        Bundle bundle = new Bundle();
        ServiceRequest serviceRequest = new ServiceRequest();
        Identifier identifier = new Identifier();
        identifier.setSystem(FhirIdentifierConstants.PATIENT_CURRENT_STATUS_SYSTEM_URL);
        identifier.setValue(TestConstants.RECOVERED);
        serviceRequest.setId(TestConstants.TWO_STR);
        serviceRequest.setIdentifier(new ArrayList<>(Arrays.asList(identifier)));
        serviceRequest.setPatientInstruction(TestConstants.STRING_VALUE);
        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(serviceRequest);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId(TestConstants.TWO_STR);
        provenanceDTO.setOrganizationId(TestConstants.TWO_STR);

        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setCategory(StringUtil.concatString(Constants.RMNCH, Constants.COMMA, Constants.RMNCH_VISIT));
        requestDTO.setClosedReason(Constants.MISCARRIAGE);

        //when
        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.PATIENT_REFERENCE);
        when(fhirUtils.getIdFromHistoryUrl(serviceRequest.getId())).thenReturn(TestConstants.TWO_STR);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);

        //then
        patientService.closePncNeonateDetails(bundle, requestDTO);
        verify(restApiUtil).getBatchRequest(anyString());
    }

//    @Test
    void closeAncDetails() {
        //given
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId(TestConstants.TWO_STR);
        provenanceDTO.setOrganizationId(TestConstants.TWO_STR);

        Bundle bundle = new Bundle();
        ServiceRequest serviceRequest = new ServiceRequest();
        Identifier identifier = new Identifier();
        identifier.setSystem(FhirIdentifierConstants.PATIENT_CURRENT_STATUS_SYSTEM_URL);
        identifier.setValue(TestConstants.RECOVERED);
        serviceRequest.setId(TestConstants.TWO_STR);
        serviceRequest.setIdentifier(new ArrayList<>(Arrays.asList(identifier)));
        serviceRequest.setPatientInstruction(TestConstants.STRING_VALUE);
        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(serviceRequest);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setClosedReason(Constants.MISCARRIAGE);

        //when
        doNothing().when(fhirAssessmentMapper).updateVitalObservationsStatus(List.of(Constants.LAST_MENSTRUAL_PERIOD, Constants.ANC_VISIT_NUMBER, Constants.ESTIMATED_DELIVERY_DATE,
                Constants.PREGNANCY_ANC_MEDICAL_REVIEW), bundle, TestConstants.TWO_STR, provenanceDTO);

        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.PATIENT_REFERENCE);
        when(fhirUtils.getIdFromHistoryUrl(serviceRequest.getId())).thenReturn(TestConstants.TWO_STR);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);

        //then
        patientService.closeAncDetails(bundle, requestDTO);
        verify(fhirUtils).getIdFromHistoryUrl(serviceRequest.getId());
    }

   // @Test
    void closePncDetails() {
        //given
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId(TestConstants.TWO_STR);
        provenanceDTO.setOrganizationId(TestConstants.TWO_STR);

        Bundle bundle = new Bundle();
        ServiceRequest serviceRequest = new ServiceRequest();
        Identifier identifier = new Identifier();
        identifier.setSystem(FhirIdentifierConstants.PATIENT_CURRENT_STATUS_SYSTEM_URL);
        identifier.setValue(TestConstants.RECOVERED);
        serviceRequest.setId(TestConstants.TWO_STR);
        serviceRequest.setIdentifier(new ArrayList<>(Arrays.asList(identifier)));
        serviceRequest.setPatientInstruction(TestConstants.STRING_VALUE);
        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(serviceRequest);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setClosedReason(Constants.MISCARRIAGE);

        //closeChildhoodDetails
        //when
        doNothing().when(fhirAssessmentMapper).updateVitalObservationsStatus(List.of(Constants.CHILDHOOD_VISIT_NUMBER), bundle, TestConstants.TWO_STR, provenanceDTO);

        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.PATIENT_REFERENCE);
        when(fhirUtils.getIdFromHistoryUrl(serviceRequest.getId())).thenReturn(TestConstants.TWO_STR);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);

        //then
        patientService.closeChildhoodDetails(bundle, requestDTO);
        verify(fhirUtils).getIdFromHistoryUrl(serviceRequest.getId());
    }

   // @Test
    void closePncDetailsWithData() {
        //given
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId(TestConstants.TWO_STR);
        provenanceDTO.setOrganizationId(TestConstants.TWO_STR);

        Bundle bundle = new Bundle();
        ServiceRequest serviceRequest = new ServiceRequest();
        Identifier identifier = new Identifier();
        identifier.setSystem(FhirIdentifierConstants.PATIENT_CURRENT_STATUS_SYSTEM_URL);
        identifier.setValue(TestConstants.RECOVERED);
        serviceRequest.setId(TestConstants.TWO_STR);
        serviceRequest.setIdentifier(new ArrayList<>(Arrays.asList(identifier)));
        serviceRequest.setPatientInstruction(TestConstants.STRING_VALUE);
        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(serviceRequest);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setClosedReason(Constants.MISCARRIAGE);

        //closePncDetails
        //when
        doNothing().when(fhirAssessmentMapper).updateVitalObservationsStatus(List.of(Constants.PNC_VISIT_NUMBER, Constants.DATE_OF_DELIVERY, Constants.PNC_MOTHER_MEDICAL_REVIEW,
                Constants.NO_OF_NEONATES), bundle, TestConstants.TWO_STR, provenanceDTO);

        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.PATIENT_REFERENCE);
        when(fhirUtils.getIdFromHistoryUrl(serviceRequest.getId())).thenReturn(TestConstants.TWO_STR);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);

        //then
        patientService.closePncDetails(bundle, requestDTO);
        verify(restApiUtil).getBatchRequest(anyString());
    }

    @Test
    void getPatientById() {
        //given
        Patient patient = TestDataProvider.getPatient();
        patient.setId(TestConstants.TWO_STR);
        Bundle bundle = new Bundle();
        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(patient);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        //when
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);

        //then
        Patient response = patientService.getPatientById(TestConstants.TWO_STR);
        Assertions.assertNotNull(response);
    }

    @Test
    void createPatientByPatientId() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        requestDTO.setPatientId(null);

        //then
        Assertions.assertThrows(DataNotAcceptableException.class, () -> patientService.createPatientByPatientId(requestDTO));

        //given
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId(TestConstants.TWO_STR);
        provenanceDTO.setOrganizationId(TestConstants.TWO_STR);
        requestDTO.setPatientId(TestConstants.TWO_STR);
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setPatientReference(null);
        requestDTO.setProvenance(provenanceDTO);
        Patient patient = TestDataProvider.getPatient();

        //when
        when(householdService.getHouseholdMemberByPatientId(TestConstants.TWO_STR)).thenReturn(householdMemberDTO);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(new Bundle());
        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.UNIQUE_ID);
        when(fhirAssessmentMapper.setPatient(new Patient(), householdMemberDTO, provenanceDTO.getUserId())).thenReturn(patient);
        when(fhirUtils.getIdFromResourceUrl(TestConstants.TWO_STR)).thenReturn(TestConstants.TWO_STR);

        //then
        String response = patientService.createPatientByPatientId(requestDTO);
        Assertions.assertNull(response);
    }

    @Test
    void updatePregnancyStatusWithEmptyBundle() {
        //given
        Patient patient = TestDataProvider.getPatient();
        patient.setId(TestConstants.TWO_STR);
        Bundle bundle = new Bundle();
        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(patient);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId(TestConstants.TWO_STR);
        provenanceDTO.setOrganizationId(TestConstants.TWO_STR);

        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.setId(TestConstants.TWO_STR);

        //when
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        when(fhirAssessmentMapper.setPregnancyStatus(Boolean.TRUE, patient)).thenReturn(patient);
        when(fhirAssessmentMapper.setPregnancyStatus(Boolean.TRUE, relatedPerson)).thenReturn(relatedPerson);
        when(householdService.getRelatedPersonByPatientId(eq(TestConstants.TWO_STR), any())).thenReturn(relatedPerson);
        doNothing().when(fhirUtils).setBundleUsingId(relatedPerson.getId(), TestConstants.FHIR_SERVER_URL, Bundle.HTTPVerb.PUT, relatedPerson, bundle, provenanceDTO);

        //then
        patientService.updatePatientStatus(new Bundle(), Boolean.TRUE, provenanceDTO, TestConstants.TWO_STR, Boolean.TRUE, null);
        verify(householdService).getRelatedPersonByPatientId(eq(TestConstants.TWO_STR), any());
    }

    @Test
    void updatePregnancyStatus() {
        //given
        Patient patient = TestDataProvider.getPatient();
        patient.setId(TestConstants.TWO_STR);
        Bundle bundle = new Bundle();
        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(patient);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId(TestConstants.TWO_STR);
        provenanceDTO.setOrganizationId(TestConstants.TWO_STR);

        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.setId(TestConstants.TWO_STR);

        //when
        when(fhirAssessmentMapper.setPregnancyStatus(Boolean.TRUE, patient)).thenReturn(patient);
        when(householdService.getRelatedPersonByPatientId(eq(TestConstants.TWO_STR), any())).thenReturn(relatedPerson);
        when(fhirAssessmentMapper.setPregnancyStatus(Boolean.TRUE, relatedPerson)).thenReturn(relatedPerson);
        doNothing().when(fhirUtils).setBundleUsingId(relatedPerson.getId(), TestConstants.FHIR_SERVER_URL, Bundle.HTTPVerb.PUT, relatedPerson, bundle, provenanceDTO);

        //then
        patientService.updatePatientStatus(bundle, Boolean.TRUE, provenanceDTO, TestConstants.TWO_STR, Boolean.TRUE, null);
        verify(householdService).getRelatedPersonByPatientId(eq(TestConstants.TWO_STR), any());
    }

    @Test
    void createDiagnosis() {
        //given
        DiagnosisDTO diagnosisDTO = TestDataProvider.getDiagnosisDTO();

        //then
        Assertions.assertThrows(SpiceValidation.class, () -> patientService.createDiagnosis(diagnosisDTO));

        //given
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId(TestConstants.TWO_STR);
        provenanceDTO.setOrganizationId(TestConstants.TWO_STR);

        diagnosisDTO.setPatientId(TestConstants.TWO_STR);
        diagnosisDTO.setOtherNotes(TestConstants.TEXT);
        diagnosisDTO.setProvenance(provenanceDTO);
        diagnosisDTO.setType(TestConstants.ASSESSMENT);
        diagnosisDTO.setDiseases(new ArrayList<>());
        Condition condition = new Condition();
        Bundle bundle = new Bundle();

        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setId(TestConstants.TWO_STR);

        CodeableConcept codeableConcept = new CodeableConcept();
        codeableConcept.setText(TestConstants.TEXT);

        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.Organization),
                TestDataProvider.getHealthFacilityRequestDTO());
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);

        //when
        when(householdService.getHouseholdMemberByPatientId(TestConstants.TWO_STR)).thenReturn(householdMemberDTO);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(new Bundle());
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(new Bundle());
        when(fhirUtils.getIdFromResourceUrl(TestConstants.TWO_STR)).thenReturn(TestConstants.TWO_STR);
        when(fhirUtils.createCodeableConcept("otherNotes")).thenReturn(codeableConcept);

        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.UNIQUE_ID);
        doNothing().when(fhirUtils).setBundle("", "", Bundle.HTTPVerb.POST, condition, bundle, diagnosisDTO.getProvenance());
        when(fhirUtils.getFhirBaseUrl()).thenReturn(TestConstants.URL);
        when(restApiUtil.constructRequestEntity(bundle)).thenReturn(any());
        when(restApiUtil.postBatchRequest(TestConstants.URL, any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        //then
        patientService.createDiagnosis(diagnosisDTO);
    }

    @Test
    void listPatientsWithValidRequest() {
        TestDataProvider.init();
        TestDataProvider.dateUtilInit();
        try {
            PatientRequestDTO requestDTO = new PatientRequestDTO();
            PatientFilterDTO patientFilterDTO = new PatientFilterDTO();
            patientFilterDTO.setEnrollmentStatus(TestConstants.ACTIVE_UPPER);
            patientFilterDTO.setIsRedRiskPatient(Boolean.TRUE);
            patientFilterDTO.setIsRedRiskPatient(Boolean.TRUE);
            patientFilterDTO.setCvdRiskLevel(TestConstants.RISK_LEVEL);
            patientFilterDTO.setAssessmentDate(TestConstants.TEST_DATE);
            patientFilterDTO.setMedicalReviewDate("today");
            patientFilterDTO.setAssessmentDate("today");
            patientFilterDTO.setLabTestReferredOn("today");
            patientFilterDTO.setPrescriptionReferredOn("today");
            patientFilterDTO.setEnrollmentStatus("ENROLLED");
            requestDTO.setFilter(patientFilterDTO);
            requestDTO.setSiteId("siteId");
            requestDTO.setLimit(10);
            requestDTO.setType("nutritionLifestyle");
            Bundle bundle = new Bundle();
            List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
            Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
            bundleEntryComponent.setResource(TestDataProvider.getPatient());
            entry.add(bundleEntryComponent);
            bundle.setEntry(entry);

            TestDataProvider.getStaticMock();
            TestDataProvider.getDateUtilStaticMock();
            when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
            when(patientConverter.convertToPatientDetails(any(Patient.class), any(PatientDetailsDTO.class))).thenReturn(new PatientDetailsDTO());

            Map<String, Object> response = patientService.listPatients(requestDTO);
            Assertions.assertNotNull(response);
            assertTrue(response.containsKey(Constants.PATIENT_LIST));
            assertTrue(response.containsKey(Constants.TOTAL_COUNT));
        } finally {
            TestDataProvider.dateUtilCleanUp();
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void listPatientsWithValidRequestWithTypeInvestigation() {
        TestDataProvider.init();
        TestDataProvider.dateUtilInit();
        try {
            PatientRequestDTO requestDTO = new PatientRequestDTO();
            PatientFilterDTO patientFilterDTO = new PatientFilterDTO();
            patientFilterDTO.setMedicalReviewDate("tomorrow");
            patientFilterDTO.setAssessmentDate("tomorrow");
            patientFilterDTO.setLabTestReferredOn("tomorrow");
            patientFilterDTO.setPrescriptionReferredOn("tomorrow");
            patientFilterDTO.setEnrollmentStatus("NOT_ENROLLED");
            requestDTO.setFilter(patientFilterDTO);
            requestDTO.setSiteId("siteId");
            requestDTO.setLimit(10);
            requestDTO.setType("investigation");
            requestDTO.setFilter(patientFilterDTO);
            Bundle bundle = new Bundle();
            List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
            Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
            bundleEntryComponent.setResource(TestDataProvider.getPatient());
            entry.add(bundleEntryComponent);
            bundle.setEntry(entry);

            TestDataProvider.getStaticMock();
            TestDataProvider.getDateUtilStaticMock();
            when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
            when(patientConverter.convertToPatientDetails(any(Patient.class), any(PatientDetailsDTO.class))).thenReturn(new PatientDetailsDTO());

            Map<String, Object> response = patientService.listPatients(requestDTO);
            Assertions.assertNotNull(response);
            assertTrue(response.containsKey(Constants.PATIENT_LIST));
            assertTrue(response.containsKey(Constants.TOTAL_COUNT));
        } finally {
            TestDataProvider.dateUtilCleanUp();
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void listPatientsWithValidRequestWithTypeDispense() {
        TestDataProvider.init();
        TestDataProvider.dateUtilInit();
        try {
            PatientRequestDTO requestDTO = new PatientRequestDTO();
            PatientFilterDTO patientFilterDTO = new PatientFilterDTO();
            patientFilterDTO.setPrescriptionReferredOn(TestConstants.REFERRED);
            requestDTO.setFilter(patientFilterDTO);
            requestDTO.setSiteId("siteId");
            requestDTO.setLimit(10);
            requestDTO.setType("dispense");
            Bundle bundle = new Bundle();
            List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
            Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
            bundleEntryComponent.setResource(TestDataProvider.getPatient());
            entry.add(bundleEntryComponent);
            bundle.setEntry(entry);

            TestDataProvider.getStaticMock();
            TestDataProvider.getDateUtilStaticMock();
            when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
            when(patientConverter.convertToPatientDetails(any(Patient.class), any(PatientDetailsDTO.class))).thenReturn(new PatientDetailsDTO());

            Map<String, Object> response = patientService.listPatients(requestDTO);
            Assertions.assertNotNull(response);
            assertTrue(response.containsKey(Constants.PATIENT_LIST));
            assertTrue(response.containsKey(Constants.TOTAL_COUNT));
        } finally {
            TestDataProvider.dateUtilCleanUp();
            TestDataProvider.cleanUp();
        }
    }

    @Test
    void updatePatient(){
        // given
        EnrollmentRequestDTO enrollmentRequestDTO = TestDataProvider.getEnrollmentRequestDTO();
        enrollmentRequestDTO.setPatientReference("patient-ref");
        Bundle patientBundle = new Bundle();
        Bundle.BundleEntryComponent patientEntry = new Bundle.BundleEntryComponent();
        patientEntry.setResource(TestDataProvider.getPatient());
        patientBundle.setEntry(new ArrayList<>(List.of(patientEntry)));

        Bundle relatedPersonBundle = new Bundle();
        Bundle.BundleEntryComponent relatedPersonEntry = new Bundle.BundleEntryComponent();
        relatedPersonEntry.setResource(TestDataProvider.getRelatedPerson());
        relatedPersonBundle.setEntry(new ArrayList<>(List.of(relatedPersonEntry)));
        // when — call order: patient lookup, coverage lookup (updateCoverage),
        // regular-smoker observation lookup (updateRegularSmokerObservation), relatedPerson lookup
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(patientBundle, new Bundle(), new Bundle(),
                relatedPersonBundle);
        when(commonConverter.createRegularSmokerObservation(any(), any())).thenReturn(new Observation());
        // then
        EnrollmentResponseDTO enrollmentResponseDto = patientService.updatePatient(enrollmentRequestDTO);
        Assertions.assertNotNull(enrollmentResponseDto);
        verify(fhirBundlePoster, times(1)).post(any(Bundle.class));
        verify(restApiUtil, never()).postBatchRequest(anyString(), any(HttpEntity.class));
        verify(fhirAssessmentMapper, never()).setPregnancyStatus(any(), any());
    }

    @Test
    void updatePatientWritesPregnancyStatusOnPatientAndRelatedPerson() {
        EnrollmentRequestDTO enrollmentRequestDTO = TestDataProvider.getEnrollmentRequestDTO();
        enrollmentRequestDTO.setPatientReference("patient-ref");
        enrollmentRequestDTO.getBioMetrics().setIsPregnant(Boolean.TRUE);
        Patient patient = TestDataProvider.getPatient();
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        Bundle patientBundle = new Bundle();
        Bundle.BundleEntryComponent patientEntry = new Bundle.BundleEntryComponent();
        patientEntry.setResource(patient);
        patientBundle.setEntry(new ArrayList<>(List.of(patientEntry)));
        Bundle relatedPersonBundle = new Bundle();
        Bundle.BundleEntryComponent relatedPersonEntry = new Bundle.BundleEntryComponent();
        relatedPersonEntry.setResource(relatedPerson);
        relatedPersonBundle.setEntry(new ArrayList<>(List.of(relatedPersonEntry)));
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(patientBundle, new Bundle(), new Bundle(),
                relatedPersonBundle);
        when(commonConverter.createRegularSmokerObservation(any(), any())).thenReturn(new Observation());
        when(fhirAssessmentMapper.setPregnancyStatus(eq(Boolean.TRUE), any(Patient.class))).thenReturn(patient);
        when(fhirAssessmentMapper.setPregnancyStatus(eq(Boolean.TRUE), any(RelatedPerson.class)))
                .thenReturn(relatedPerson);

        EnrollmentResponseDTO enrollmentResponseDto = patientService.updatePatient(enrollmentRequestDTO);

        Assertions.assertNotNull(enrollmentResponseDto);
        verify(fhirAssessmentMapper).setPregnancyStatus(Boolean.TRUE, patient);
        verify(fhirAssessmentMapper).setPregnancyStatus(Boolean.TRUE, relatedPerson);
    }

    @Test
    void updatePatientWithNullPatientReferenceReturnsEmptyResponse() {
        EnrollmentRequestDTO enrollmentRequestDTO = TestDataProvider.getEnrollmentRequestDTO();
        enrollmentRequestDTO.setPatientReference(null);

        Assertions.assertThrows(DataNotFoundException.class,
                () -> patientService.updatePatient(enrollmentRequestDTO));
        verify(fhirBundlePoster, never()).post(any(Bundle.class));
    }


    @Test
    void testUpdatePregnancyANCRisk_WhenIsPregnancyRiskIsNull() {
        when(fhirUtils.initiateCodesMap()).thenReturn(null);
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(httpEntity);
        PregnancyDetailsDTO pregnancyDetailsDTO = new PregnancyDetailsDTO();
        pregnancyDetailsDTO.setIsPregnancyRisk(null);
        Boolean result = patientService.updatePregnancyANCRisk(pregnancyDetailsDTO);
        assertFalse(result, "Expected result to be false when IsPregnancyRisk is null");
        verify(restApiUtil, never()).getBatchRequest(anyString());
    }

    @Test
    void testUpdatePregnancyANCRisk_WhenPregnancyObservationNotFound() {
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId("106");
        provenanceDTO.setOrganizationId(String.valueOf(30));
        provenanceDTO.setModifiedDate(new Date());

        PregnancyDetailsDTO pregnancyDetailsDTO = new PregnancyDetailsDTO();
        pregnancyDetailsDTO.setIsPregnancyRisk(true);
        pregnancyDetailsDTO.setMemberReference("123");
        pregnancyDetailsDTO.setIsPregnant(true);
        pregnancyDetailsDTO.setPatientReference("23005");
        pregnancyDetailsDTO.setProvenance(provenanceDTO);
        when(fhirUtils.initiateCodesMap()).thenReturn(null);
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(httpEntity);

        Bundle pregnancyBundle = new Bundle();
        pregnancyBundle.setEntry(new ArrayList<>());
        Bundle relatedPersonBundle = getBundle(new RelatedPerson());
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(relatedPersonBundle);
        when(restApiUtil.getBatchRequest("Observation?code:text=pregnancy&status=preliminary&performer=RelatedPerson/123&_sort=-date&_count=1")).thenReturn(pregnancyBundle);

        // When
        Boolean result = patientService.updatePregnancyANCRisk(pregnancyDetailsDTO);

        // Then
        assertFalse(result, "Expected result to be false when no pregnancy observation is found");
        verify(fhirBundlePoster, never()).post(any(Bundle.class));  // No batch request sent
    }

    @Test
    void updatePregnancyANCRiskWhnPregnancyDetailIsValid() {
        when(fhirUtils.initiateCodesMap()).thenReturn(null);
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(httpEntity);
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId("106");
        provenanceDTO.setOrganizationId(String.valueOf(30));
        provenanceDTO.setModifiedDate(new Date());

        PregnancyDetailsDTO pregnancyDetailsDTO = new PregnancyDetailsDTO();
        pregnancyDetailsDTO.setIsPregnancyRisk(true);
        pregnancyDetailsDTO.setMemberReference("123");
        pregnancyDetailsDTO.setIsPregnant(true);
        pregnancyDetailsDTO.setPatientReference("23005");
        pregnancyDetailsDTO.setProvenance(provenanceDTO);

        Bundle relatedPersonBundle = getBundle(new RelatedPerson());
        Bundle pregnancyBundle = getBundle(new Observation());

        when(restApiUtil.getBatchRequest(anyString())).thenReturn(relatedPersonBundle);

        when(restApiUtil.getPatientById(anyString())).thenReturn(new Patient());
        when(restApiUtil.getBatchRequest("Observation?code:text=pregnancy&status=preliminary&performer=RelatedPerson/123&_sort=-date&_count=1")).thenReturn(pregnancyBundle);
        when(pregnancyConverter.updatePregnancyObservation(any(), any())).thenReturn(new Observation());
        Boolean status = patientService.updatePregnancyANCRisk(pregnancyDetailsDTO);
        assertNotNull(status);
        assertTrue(status);
    }

    private Bundle getBundle(Resource resource) {
        Bundle bundle = new Bundle();
        resource.setId(TestConstants.TWO_STR);

        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();

        bundleEntryComponent.setResource(resource);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);
        return bundle;
    }

    @Test
    void deletePatientByPatientIdThrowAnExceptionWhenRequsetObjectIsNull() {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPatientId(null);
        assertThrows(DataNotAcceptableException.class, () -> {
            patientService.deletePatientByPatientId(requestDTO);
        });
    }

    @Test
    void deletePatientByPatientId() {
        Patient patient = TestDataProvider.getPatient();
                new Patient();
        patient.setId("patient123");
        patient.addIdentifier().setSystem("http://example.com").setValue("patient123");

        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.setId("relatedPerson123");
        relatedPerson.addIdentifier().setSystem("http://example.com").setValue("relatedPerson123");


        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        requestDTO.setPatientId(TestConstants.TWO_STR);
        requestDTO.setReason(Constants.PATIENT_DEAD);
        requestDTO.setProvenance(TestDataProvider.getProvenance());

        Bundle relatedPersonBundle = getBundle(new RelatedPerson());
        Bundle patientBundle = new Bundle();
        patientBundle.getEntry().add(new Bundle.BundleEntryComponent().setResource(TestDataProvider.getPatient()));

        when(restApiUtil.getBatchRequest("Patient?_id=2", null)).thenReturn(patientBundle);
        when(restApiUtil.getBatchRequest("RelatedPerson?_id=1234", null)).thenReturn(relatedPersonBundle);

        patientService.deletePatientByPatientId(requestDTO);
        assertFalse(relatedPerson.getActive());
    }

    @Test
    void listNcdPatients(){
        PatientRequestDTO requestDTO = TestDataProvider.getPatientRequestDTO();
        requestDTO.setId(TestConstants.TWO_STR);
        Bundle bundle = new Bundle();
        bundle.getEntry().add(new Bundle.BundleEntryComponent().setResource(TestDataProvider.getPatient()));

        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        Map<String, PatientDetailsDTO> response = patientService.listNcdPatients(requestDTO);
        assertNotNull(response);
        assertEquals(1, response.size());
    }

    @Test
    void listNcdPatients_logsSearchTypeNotSearchText() {
        Bundle bundle = new Bundle();
        bundle.getEntry().add(new Bundle.BundleEntryComponent().setResource(TestDataProvider.getPatient()));
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);

        PatientRequestDTO phoneSearch = TestDataProvider.getPatientRequestDTO();
        phoneSearch.setId(TestConstants.TWO_STR);
        phoneSearch.setSearchText("01712345678");
        PatientRequestDTO nameSearch = TestDataProvider.getPatientRequestDTO();
        nameSearch.setId(TestConstants.TWO_STR);
        nameSearch.setSearchText("Rahima");

        List<ILoggingEvent> logs = new ArrayList<>();
        captureCommonLogs(logs, () -> patientService.listNcdPatients(phoneSearch));
        captureCommonLogs(logs, () -> patientService.listNcdPatients(nameSearch));

        assertLogged(logs, Level.INFO, "Search the patient by phone number");
        assertLogged(logs, Level.INFO, "Search the patient by name");
        assertNoPersonalDataLogged(logs, "01712345678", "Rahima");
    }

    @Test
    void listNcdPatients_mixedNationalIdSearch_doesNotLogSearchText() {
        Bundle bundle = new Bundle();
        bundle.getEntry().add(new Bundle.BundleEntryComponent().setResource(TestDataProvider.getPatient()));
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);

        PatientRequestDTO nationalIdSearch = TestDataProvider.getPatientRequestDTO();
        nationalIdSearch.setId(TestConstants.TWO_STR);
        nationalIdSearch.setSearchText("BD1990123456");

        List<ILoggingEvent> logs = new ArrayList<>();
        Map<String, PatientDetailsDTO> response = captureCommonLogs(logs,
                () -> patientService.listNcdPatients(nationalIdSearch));

        assertNotNull(response);
        assertNoPersonalDataLogged(logs, "BD1990123456");
    }

    @Test
    void searchPatients_noMatch_logsWithoutSearchText() {
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        patientRequestDTO.setSearchText("1990123456789");
        patientRequestDTO.setSkip(TestConstants.INT_ONE);
        when(restApiUtil.getBatchRequest(any())).thenReturn(new Bundle());

        List<ILoggingEvent> logs = new ArrayList<>();
        captureCommonLogs(logs, () -> patientService.searchPatients(patientRequestDTO));

        assertLogged(logs, Level.INFO, "No mapping related person found for the search");
        assertNoPersonalDataLogged(logs, "1990123456789");
    }

    @Test
    void searchPatientDetails() {
        when(fhirUtils.initiateCodesMap()).thenReturn(null);
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        requestDTO.setPatientId(TestConstants.TWO_STR);
        requestDTO.setReason(Constants.PATIENT_DEAD);
        requestDTO.setProvenance(TestDataProvider.getProvenance());
        requestDTO.setType("");

        Bundle bundle = getBundle(new Patient());
        bundle.getEntry().add(new Bundle.BundleEntryComponent().setResource(TestDataProvider.getRelatedPerson()));
        Bundle vitalResponsBundle = getBundle(new Observation());

        PatientDetailsDTO patientDetailsDTO = new PatientDetailsDTO();
        patientDetailsDTO.setId(TestConstants.TWO_STR);
        patientDetailsDTO.setPhq4score("1");
        SearchPersonDetailsDTO searchPersonDetailsDTO = new SearchPersonDetailsDTO();
        searchPersonDetailsDTO.setPatient((Patient) bundle.getEntry().getFirst().getResource());
        searchPersonDetailsDTO.setRelatedPerson((RelatedPerson) bundle.getEntry().getLast().getResource());

        when(restApiUtil.getBatchRequest("RelatedPerson?active=true&_id=2&_sort=-_lastUpdated&_count=1&_revinclude=Patient:link")).thenReturn(bundle);
        when((restApiUtil.getBatchRequest("Observation?identifier=nullobservation-type|vitalsigns&performer=RelatedPerson/2&_sort=-_lastUpdated&_count=1&_include=Observation:derived-from&_include=Observation:subject"))).thenReturn(vitalResponsBundle);
        when(searchPersonDetailsConverter.constructSearchPersonDetails(searchPersonDetailsDTO , requestDTO.getType())).thenReturn(patientDetailsDTO);
        when(restApiUtil.getBatchRequest("Condition?subject=Patient/2&verification-status:code=confirmed&_count=500")).thenReturn(vitalResponsBundle);
        when(restApiUtil.getBatchRequest("Condition?asserter=RelatedPerson/abcd-efgh-ijkl-mnop&verification-status:text=provisional&_count=500")).thenReturn(bundle);

        PatientDetailsDTO response = patientService.searchPatientDetails(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void testGetPatientDiagnosisDetails_noPatientReference() {
        RequestDTO request = new RequestDTO();
        request.setPatientReference(null);
        ConfirmDiagnosisDTO result = patientService.getPatientDiagnosisDetails(request, false);
        assertNotNull(result);
    }

    @Test
    void testGetPatientDiagnosisDetails_isFromDetailsFalse_nullDiagnosisTypeDoesNotThrow() {
        RequestDTO request = new RequestDTO();
        request.setPatientReference(TestConstants.PATIENT_ID);
        request.setDiagnosisType(null);

        String expectedUrl = String.format(Constants.CONDITION_QUERY_VERIFICATION_STATUS_WITH_IDENTIFIER,
                TestConstants.PATIENT_ID, Constants.COMMA_OTHER);

        Bundle mockBundle = mock(Bundle.class);
        when(restApiUtil.getBatchRequest(expectedUrl)).thenReturn(mockBundle);
        when(mockBundle.getEntry()).thenReturn(Collections.emptyList());

        ConfirmDiagnosisDTO result = patientService.getPatientDiagnosisDetails(request, false);

        assertNotNull(result);
        verify(restApiUtil).getAllPagesForCurrentUser(expectedUrl);
    }

    @Test
    void testGetPatientDiagnosisDetails_isFromDetailsTrue() {
        RequestDTO request = new RequestDTO();
        request.setPatientReference(TestConstants.PATIENT_ID);
        request.setDiagnosisType(Arrays.asList(TestConstants.DIAGNOSIS_TYPE, TestConstants.DIAGNOSIS_TYPE));

        String patientReference = TestConstants.PATIENT_ID;
        String url = String.format(Constants.CONDITION_QUERY_VERIFICATION_STATUS, patientReference);

        Bundle mockBundle = mock(Bundle.class);
        when(restApiUtil.getBatchRequest(url)).thenReturn(mockBundle);
        when(mockBundle.getEntry()).thenReturn(Collections.emptyList()); // Ensure the entry list is empty

        ConfirmDiagnosisDTO result = patientService.getPatientDiagnosisDetails(request, true);

        assertNotNull(result);
        verify(restApiUtil).getAllPagesForCurrentUser(url);
        verify(fhirAssessmentMapper, never()).mapToDiagnosis(any()); // Ensure mapToDiagnosis is not called when bundle entry is empty
    }

    @Test
    void createPatientByMemberReference() {
        //given
        ProvenanceDTO provenanceDTO = TestDataProvider.getProvenance();
        String memberReference = TestConstants.STRING_VALUE;
        Patient patient = TestDataProvider.getPatient();
        patient.setId(TestConstants.UNIQUE_ID);
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        Bundle bundle = TestDataProvider.getBundle(relatedPerson);
        bundle.getEntry().getFirst().setResource(relatedPerson);
        relatedPerson.setPatient(TestDataProvider.getRelatedPerson().getPatient());

        //when
        fhirUtils.setBundle(TestConstants.URL,TestConstants.URL, Bundle.HTTPVerb.POST, relatedPerson, bundle, provenanceDTO);
        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.UNIQUE_ID);
        when(patientConverter.createPatientFromRelatedPerson(relatedPerson)).thenReturn(patient);
        when(restApiUtil.getBatchRequest(StringUtil.concatString(ResourceType.RelatedPerson.name(),
                Constants.QUESTION_MARK, RelatedPerson.SP_RES_ID, Constants.EQUAL_SYMBOL,
                memberReference))).thenReturn(bundle);
        patientService.createPatientByMemberReference(memberReference, provenanceDTO, bundle);
    }

    @Test
    void updatePregnancyANCRisk() {
        PregnancyDetailsDTO pregnancyDetailsDTO = TestDataProvider.getPregnancyDetailsDTO();
        pregnancyDetailsDTO.setProvenance(TestDataProvider.getProvenance());
        assert pregnancyDetailsDTO != null;
        pregnancyDetailsDTO.setIsPregnancyRisk(true);
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        Bundle bundle =  new Bundle();
        Bundle relatedPersonBundle = TestDataProvider.getBundle(relatedPerson);
        relatedPersonBundle.addEntry().setResource(relatedPerson);
        bundle.addEntry().setResource(relatedPerson);
        pregnancyDetailsDTO.setPatientReference(TestConstants.PATIENT_REFERENCE);
        Patient patient = TestDataProvider.getPatient();
        Bundle pregnancyBundle = TestDataProvider.getBundle(patient);
        Observation pregnancyObservation = TestDataProvider.getPregnancyAncObservation();
        pregnancyBundle.getEntry().getFirst().setResource(pregnancyObservation);
        ProvenanceDTO pregnancyProvenanceDTO = TestDataProvider.getProvenance();
        pregnancyProvenanceDTO.setOrganizationId(TestConstants.UNIQUE_ID);
        pregnancyObservation.addPerformer(new Reference(String.format(FhirConstants.ORGANIZATION_ID,
                pregnancyProvenanceDTO.getOrganizationId())));

        //when
        when(restApiUtil.getPatientById(StringUtil.concatString(any(), FhirConstants.PATIENT,
                Constants.FORWARD_SLASH, pregnancyDetailsDTO.getPatientReference()))).thenReturn(patient);
        when(restApiUtil.getBatchRequest("RelatedPerson?_id=null")).thenReturn(relatedPersonBundle);
        when(restApiUtil.getBatchRequest("Observation?code:text=pregnancy&status=preliminary&performer=RelatedPerson/null&_sort=-date&_count=1")).thenReturn(pregnancyBundle);
        when(pregnancyConverter.updatePregnancyObservation(pregnancyObservation, pregnancyDetailsDTO)).thenReturn(pregnancyObservation);
        patientService.updatePregnancyANCRisk(pregnancyDetailsDTO);
    }

    @Test
    void updateReferredSite() {
        ScreeningLogRequestDTO requestDTO = TestDataProvider.getScreeningLogRequest();
        String memberFhirId = requestDTO.getMemberReference();
        String patientFhirId = TestConstants.PATIENT_ID;
        ProvenanceDTO provenanceDTO = TestDataProvider.getProvenance();
        provenanceDTO.setUserId(TestConstants.UNIQUE_ID);
        provenanceDTO.setOrganizationId(TestConstants.UNIQUE_ID);
        provenanceDTO.setModifiedDate(new Date());
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        Bundle relatedPersonbundle = TestDataProvider.getRelatedPersonBundle();
        List<Identifier> identifiers = new ArrayList<>();
        Identifier identifier = new Identifier();
        relatedPersonbundle.setIdentifier(identifier);
        identifier.setSystem("ORGANIZATION_ID_SYSTEM_URL");
        identifiers.add(identifier);
        relatedPerson.setIdentifier(identifiers);
        relatedPersonbundle.addEntry()
                .setResource(relatedPersonbundle);
        relatedPersonbundle.setEntry(TestDataProvider.getRelatedPersonBundle().getEntry());
        relatedPersonbundle.getEntry().getFirst().setResource(relatedPerson);
        Patient patient = TestDataProvider.getPatient();
        patient.setIdentifier(identifiers);
        patient.setId(patientFhirId);
        relatedPerson.setPatient(TestDataProvider.getRelatedPerson().getPatient());
        Bundle patientBundle = TestDataProvider.getBundle(patient);
        patientBundle.addEntry().setResource(patient);
        List<Bundle.BundleEntryComponent> patientBundleEntries = patientBundle.getEntry();
        patientBundle.setEntry(patientBundleEntries);
        patientBundle.setIdentifier(identifier);

        //when
        fhirUtils.setBundle(StringUtil.concatString(FhirConstants.RELATED_PERSON,
                        Constants.FORWARD_SLASH, memberFhirId),
                StringUtil.concatString(Constants.FHIR_BASE_URL, memberFhirId),
                Bundle.HTTPVerb.PUT, relatedPerson, relatedPersonbundle, provenanceDTO);
        when(restApiUtil.getBatchRequest(String.format(Constants.GET_MEMBER_ID, memberFhirId))).thenReturn(relatedPersonbundle);
        when(restApiUtil.getBatchRequest("Patient?_id=urn:uuid:null&active=true")).thenReturn(patientBundle);
        patientService.updateReferredSite(requestDTO);
    }

    @Test
    void getPregnancyDetails() {
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        PregnancyDetailsDTO pregnancyDetailsDTO = TestDataProvider.getPregnancyDetailsDTO();
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        Patient patient = TestDataProvider.getPatient();
        pregnancyDetailsDTO.setMemberReference(requestDTO.getId());
        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(TestDataProvider.getRelatedPerson());
        Observation observation = TestDataProvider.getHeightObservation();
        observation.setCode(new CodeableConcept().setText("pregnancy"));
        bundle.addEntry().setResource(observation);
        bundle.addEntry().setResource(TestDataProvider.getPatient());
        Bundle conditionBundle = new Bundle();
        conditionBundle.addEntry().setResource(TestDataProvider.getCondition());
        SearchPersonDetailsDTO searchPersonDetailsDTO = new SearchPersonDetailsDTO();
        searchPersonDetailsDTO.setRelatedPerson(relatedPerson);
        searchPersonDetailsDTO.setPatient(patient);
        searchPersonDetailsDTO.setPregnancyObservation(TestDataProvider.getPregnancyAncObservation());
        searchPersonDetailsDTO.setWeightObservation(TestDataProvider.getWeightObservation());
        String url = "Observation?identifier=nullobservation-type|vitalsigns&performer=RelatedPerson/2&_sort=-_lastUpdated&_count=1&_include=Observation:derived-from&_include=Observation:subject";

        //when
        when(restApiUtil.getBatchRequest("Condition?identifier=Pregnancy&asserter=RelatedPerson/2")).thenReturn(conditionBundle);
        when(restApiUtil.getBatchRequest(url)).thenReturn(bundle);
        PregnancyDetailsDTO result = patientService.getPregnancyDetails(requestDTO);
        Assertions.assertNotNull(result);
    }

    @Test
    void updateCoverage() {
        //given
        Patient patient = TestDataProvider.getPatient();
        EnrollmentRequestDTO enrollmentRequestDTO = TestDataProvider.getEnrollmentRequestDTO();
        Bundle transactionBundle = new Bundle();
        Coverage coverage = new Coverage();
        transactionBundle.addEntry().setResource(coverage);

        //when
        when(restApiUtil.getBatchRequest("Coverage?patient=Patient/2")).thenReturn(transactionBundle);

        //then
        patientService.updateCoverage(patient, enrollmentRequestDTO, transactionBundle);
        verify(restApiUtil, atLeastOnce()).getBatchRequestForCurrentUser("Coverage?patient=Patient/2");
    }

    @Test
    void updateCoverageWithNewBundle() {
        //given
        Patient patient = TestDataProvider.getPatient();
        EnrollmentRequestDTO enrollmentRequestDTO = TestDataProvider.getEnrollmentRequestDTO();
        Bundle transactionBundle = new Bundle();

        //when
        when(restApiUtil.getBatchRequest("Coverage?patient=Patient/2")).thenReturn(transactionBundle);

        //then
        patientService.updateCoverage(patient, enrollmentRequestDTO, transactionBundle);
        verify(restApiUtil, atLeastOnce()).getBatchRequestForCurrentUser("Coverage?patient=Patient/2");
    }

   // @Test
    void getReferralTicketes() {
        //given
        String patientId = TestConstants.TWO_STR;
        String serviceRequestId = TestConstants.TWO_STR;
        String type = TestConstants.DIAGNOSIS_TYPE;
        String assessmentType = TestConstants.ASSESSMENT;
        String url = "ServiceRequest?_count=500&_sort=-_id&subject=Patient/2&_include=ServiceRequest:requester&_include=" +
                "ServiceRequest:performer&_include=ServiceRequest:encounter&_include=ServiceRequest:subject&_revinclude=" +
                "Provenance:target&identifier:not=nullpatient-status|Recovered&_id=ServiceRequest/2&requisition=nullticket-type|malaria";
        Bundle bundle = new Bundle();
        Provenance provenance = new Provenance();
        List<Reference> theReference = new ArrayList<>();
        Reference reference = new Reference();
        reference.setReferenceElement(new StringType(TestConstants.ONE_STR));
        theReference.add(reference);
        provenance.setTarget(theReference);
        provenance.setAgent(List.of(new Provenance.ProvenanceAgentComponent().setRole(List.of(new CodeableConcept().setText("POST")))));
        ServiceRequest serviceRequest = new ServiceRequest();
        serviceRequest.setId(TestConstants.ONE_STR);
        serviceRequest.setIdentifier(List.of(new Identifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL).setValue("Referred")));
        bundle.addEntry().setResource(provenance);
        bundle.addEntry().setResource(serviceRequest);

        //when
        when(restApiUtil.getBatchRequest(url)).thenReturn(bundle);
        when(fhirAssessmentMapper.setReferralTicket(any(), any(), any(), any())).thenReturn(TestDataProvider.getReferralTicketDTO());

        //then
        List<ReferralTicketDTO> result = patientService.getReferralTicketes(patientId, patientId, serviceRequestId, type, assessmentType);
        Assertions.assertNotNull(result);
    }

    //@Test
    void getReferralTicketesForServiceRequest() {
        //given
        String patientId = TestConstants.TWO_STR;
        String serviceRequestId = TestConstants.TWO_STR;
        String type = TestConstants.DIAGNOSIS_TYPE;
        String assessmentType = TestConstants.ASSESSMENT;
        String url = "ServiceRequest?_count=500&_sort=-_id&subject=Patient/2&_include=ServiceRequest:requester&_include=" +
                "ServiceRequest:performer&_include=ServiceRequest:encounter&_include=ServiceRequest:subject&_revinclude=" +
                "Provenance:target&identifier:not=nullpatient-status|Recovered&_id=ServiceRequest/2&requisition=nullticket-type|malaria";
        Bundle bundle = new Bundle();
        ServiceRequest serviceRequest = new ServiceRequest();
        bundle.addEntry().setResource(serviceRequest);

        //when
        when(restApiUtil.getBatchRequest(url)).thenReturn(bundle);

        //then
        List<ReferralTicketDTO> result = patientService.getReferralTicketes(patientId, patientId, serviceRequestId, type, assessmentType);
        Assertions.assertNotNull(result);
    }

    @Test
    void getPatientDiagnosisAndPatientReferenceNull() {
        //given
        RequestDTO request = TestDataProvider.getRequestDTO();
        Boolean isMedicalReviewSummary = Boolean.TRUE;
        boolean includeAllCategories = Boolean.TRUE;

        //then
        List<DiagnosisDTO.DiseaseDTO> result = patientService.getPatientDiagnosis(request, isMedicalReviewSummary, includeAllCategories);
        Assertions.assertNotNull(result);
    }

    @Test
    void getPatientDiagnosis() {
        //given
        RequestDTO request = TestDataProvider.getRequestDTO();
        request.setPatientReference(TestConstants.PATIENT_REFERENCE);
        Boolean isMedicalReviewSummary = Boolean.TRUE;
        boolean includeAllCategories = Boolean.TRUE;
        Bundle bundle = new Bundle();
        Condition condition = TestDataProvider.getCondition();
        bundle.addEntry().setResource(condition);

        //when
        when(restApiUtil.getBatchRequest(any())).thenReturn(bundle);
        when(fhirAssessmentMapper.mapToDiagnosis(condition, isMedicalReviewSummary, request.getType())).thenReturn(new DiagnosisDTO.DiseaseDTO());

        //then
        List<DiagnosisDTO.DiseaseDTO> result = patientService.getPatientDiagnosis(request, isMedicalReviewSummary, includeAllCategories);
        Assertions.assertNotNull(result);
    }

    @Test
    void getPatientDiagnosisWithNullPatientReference() {
        //given
        RequestDTO request = TestDataProvider.getRequestDTO();
        request.setPatientReference(null);

        //when
        List<DiagnosisDTO.DiseaseDTO> result = patientService.getPatientDiagnosis(request, Boolean.TRUE, Boolean.TRUE);

        //then
        Assertions.assertNotNull(result);
        Assertions.assertTrue(result.isEmpty());
        verify(restApiUtil, never()).getBatchRequest(anyString());
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(anyString());
    }

    @Test
    void getPatientDiagnosisForTbUpdatesTypeFromConditionIdentifier() {
        //given
        RequestDTO request = TestDataProvider.getRequestDTO();
        request.setPatientReference(TestConstants.PATIENT_REFERENCE);
        request.setType(Constants.TB);
        Bundle bundle = new Bundle();
        Condition condition = TestDataProvider.getCondition();
        condition.addIdentifier().setSystem(FhirIdentifierConstants.CONDITION_SYSTEM_URL)
                .setValue(Constants.SITE_OF_DISEASE);
        bundle.addEntry().setResource(condition);

        DiagnosisDTO.DiseaseDTO diseaseDTO = new DiagnosisDTO.DiseaseDTO();
        diseaseDTO.setDiseaseCategory(Constants.DIAGNOSIS);
        diseaseDTO.setType(TestConstants.ONE_STR);

        //when
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        when(fhirAssessmentMapper.mapToDiagnosis(condition, Boolean.TRUE, Constants.TB)).thenReturn(diseaseDTO);
        List<DiagnosisDTO.DiseaseDTO> result = patientService.getPatientDiagnosis(request, Boolean.TRUE, Boolean.TRUE);

        //then
        Assertions.assertEquals(1, result.size());
        Assertions.assertEquals(Constants.SITE_OF_DISEASE, result.getFirst().getType());
    }

    @Test
    void getPatientDiagnosisExcludesDuplicateDiseaseCategoryWhenIncludeAllCategoriesFalse() {
        //given
        RequestDTO request = TestDataProvider.getRequestDTO();
        request.setPatientReference(TestConstants.PATIENT_REFERENCE);
        request.setType(Constants.TB);
        Bundle bundle = new Bundle();

        Condition firstCondition = TestDataProvider.getCondition();
        firstCondition.addIdentifier().setSystem(FhirIdentifierConstants.CONDITION_SYSTEM_URL)
                .setValue(Constants.ORGAN_AFFECTED);
        Condition secondCondition = TestDataProvider.getCondition();
        secondCondition.addIdentifier().setSystem(FhirIdentifierConstants.CONDITION_SYSTEM_URL)
                .setValue(Constants.SITE_OF_DISEASE);
        bundle.addEntry().setResource(firstCondition);
        bundle.addEntry().setResource(secondCondition);

        DiagnosisDTO.DiseaseDTO firstDisease = new DiagnosisDTO.DiseaseDTO();
        firstDisease.setDiseaseCategory(Constants.DIAGNOSIS);
        firstDisease.setType(TestConstants.ONE_STR);
        DiagnosisDTO.DiseaseDTO secondDisease = new DiagnosisDTO.DiseaseDTO();
        secondDisease.setDiseaseCategory(Constants.DIAGNOSIS);
        secondDisease.setType(TestConstants.TWO_STR);

        //when
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        when(fhirAssessmentMapper.mapToDiagnosis(firstCondition, Boolean.TRUE, Constants.TB)).thenReturn(firstDisease);
        when(fhirAssessmentMapper.mapToDiagnosis(secondCondition, Boolean.TRUE, Constants.TB)).thenReturn(secondDisease);
        List<DiagnosisDTO.DiseaseDTO> result = patientService.getPatientDiagnosis(request, Boolean.TRUE, Boolean.FALSE);

        //then
        Assertions.assertEquals(1, result.size());
        Assertions.assertEquals(Constants.ORGAN_AFFECTED, result.getFirst().getType());
    }

    @Test
    void setPatientReferenceInEncounterDetails() {
        //given
        EncounterDetailsDTO encounterDetails = TestDataProvider.getEncounterDetailsData();
        Bundle bundle = new Bundle();

        //when
        patientService.setPatientReferenceInEncounterDetails(encounterDetails, bundle);

        //then
        Assertions.assertNotNull(encounterDetails.getPatientReference());
        Assertions.assertTrue(encounterDetails.getPatientReference().startsWith(String.valueOf(ResourceType.Patient)));
    }

    @Test
    void setPatientReferenceInEncounterDetailsNull() {
        //given
        EncounterDetailsDTO encounterDetails = TestDataProvider.getEncounterDetailsData();
        encounterDetails.setPatientReference(null);
        encounterDetails.setMemberId(null);
        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(TestDataProvider.getPatient());

        //when
        when(householdService.getHouseholdMemberByPatientId(any())).thenReturn(TestDataProvider.getHouseHoldMember());
        when(restApiUtil.getBatchRequest(any())).thenReturn(bundle);

        //then
        patientService.setPatientReferenceInEncounterDetails(encounterDetails, bundle);
    }

    @Test
    void setPatientReferenceInEncounterDetails_WhenNoPatientReferenceAndNoMemberId_ShouldResolveMemberByPatientId() {
        //given
        EncounterDetailsDTO encounterDetails = TestDataProvider.getEncounterDetailsData();
        encounterDetails.setPatientReference(null);
        encounterDetails.setMemberId(null);
        encounterDetails.setPatientId("0550510561201");
        encounterDetails.setIsPatientCreationNeeded(Boolean.FALSE);
        Bundle bundle = new Bundle();
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setId("126288");

        //when
        when(householdService.getHouseholdMemberByPatientId("0550510561201")).thenReturn(householdMemberDTO);
        patientService.setPatientReferenceInEncounterDetails(encounterDetails, bundle);

        //then
        assertEquals("126288", encounterDetails.getMemberId());
        verify(householdService, times(1)).getHouseholdMemberByPatientId("0550510561201");
    }

    @Test
    void setPatientReferenceInEncounterDetails_WhenMemberIdPresentAndPatientIdStale_ShouldResolveByMemberId() {
        //given
        EncounterDetailsDTO encounterDetails = TestDataProvider.getEncounterDetailsData();
        encounterDetails.setPatientReference(null);
        encounterDetails.setMemberId("5923866");
        encounterDetails.setPatientId("0700610754802");
        encounterDetails.setIsPatientCreationNeeded(Boolean.FALSE);
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setId("5923866");
        householdMemberDTO.setPatientId("07006102374803");

        //when
        when(householdService.getHouseholdMemberById("5923866")).thenReturn(householdMemberDTO);
        patientService.setPatientReferenceInEncounterDetails(encounterDetails, new Bundle());

        //then
        assertEquals("5923866", encounterDetails.getMemberId());
        assertEquals("07006102374803", encounterDetails.getPatientId());
        verify(householdService, never()).getHouseholdMemberByPatientId(any());
    }

    @Test
    void setPatientReferenceInEncounterDetails_WhenMemberIdNotFound_ShouldFallBackToPatientId() {
        //given
        EncounterDetailsDTO encounterDetails = TestDataProvider.getEncounterDetailsData();
        encounterDetails.setPatientReference(null);
        encounterDetails.setMemberId("5923866");
        encounterDetails.setPatientId("0550510561201");
        encounterDetails.setIsPatientCreationNeeded(Boolean.FALSE);
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setId("126288");

        //when
        when(householdService.getHouseholdMemberById("5923866")).thenReturn(null);
        when(householdService.getHouseholdMemberByPatientId("0550510561201")).thenReturn(householdMemberDTO);
        patientService.setPatientReferenceInEncounterDetails(encounterDetails, new Bundle());

        //then
        assertEquals("126288", encounterDetails.getMemberId());
        verify(householdService, times(1)).getHouseholdMemberByPatientId("0550510561201");
    }

    @Test
    void setPatientReferenceInEncounterDetails_WhenPatientReferenceAndMemberIdPresent_ShouldPrefixPatientReference() {
        //given
        EncounterDetailsDTO encounterDetails = TestDataProvider.getEncounterDetailsData();
        encounterDetails.setPatientReference("497448");
        encounterDetails.setMemberId("126288");
        Bundle bundle = new Bundle();

        //when
        patientService.setPatientReferenceInEncounterDetails(encounterDetails, bundle);

        //then
        assertEquals("Patient/497448", encounterDetails.getPatientReference());
        verify(householdService, never()).getHouseholdMemberByPatientId(any());
    }

    @Test
    void createOrUpdateMedicalReviewEncounter() {
        //given
        String encounterId = TestConstants.STRING_THREE;
        EncounterDetailsDTO encounterDetailsDTO = TestDataProvider.getEncounterDTO();
        String encounterType = TestConstants.ENCOUNTER;
        String partOfEncounter = TestConstants.ENCOUNTER;
        Bundle bundle = new Bundle();

        //then
        String result = patientService.createOrUpdateMedicalReviewEncounter(encounterId, encounterDetailsDTO, encounterType, partOfEncounter, bundle);
        Assertions.assertNotNull(result);
    }

    @Test
    void createOrUpdateMedicalReviewEncounterIdIsNull() {
        //given
        String encounterId = null;
        EncounterDetailsDTO encounterDetailsDTO = TestDataProvider.getEncounterDTO();
        String encounterType = TestConstants.ENCOUNTER;
        String partOfEncounter = TestConstants.ENCOUNTER;
        Bundle bundle = new Bundle();

        //when
        when(fhirAssessmentMapper.createEncounter(encounterDetailsDTO, bundle, encounterType, partOfEncounter)).thenReturn(TestConstants.TWO_STR);

        //then
        String result = patientService.createOrUpdateMedicalReviewEncounter(encounterId, encounterDetailsDTO, encounterType, partOfEncounter, bundle);
        Assertions.assertNotNull(result);
    }

    @Test
    void getPregnancyInfoByVillages() {
        //given
        RequestDTO request = TestDataProvider.getRequestDTO();
        Bundle bundle = new Bundle();
        Observation observation = TestDataProvider.getHeightObservation();
        bundle.addEntry().setResource(observation);

        //when
        when(householdService.getHouseholdMemberByVillagesWithPatientVitals(request.getVillageIds(), request.getLastSyncTime(),
                request.getCurrentSyncTime(), List.of(Constants.ID), request.getSkip(), request.getLimit())).
                thenReturn(List.of(TestConstants.ONE_STR, TestConstants.TWO_STR));
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        when(fhirUtils.getIdFromReference(any())).thenReturn(TestConstants.TWO_STR);

        //then
        List<PregnancyInfo> result = patientService.getPregnancyInfoByVillages(request);
        Assertions.assertNotNull(result);
    }

    @Test
    void getPatientVitals() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        requestDTO.setMemberId(TestConstants.TWO_STR);
        Bundle bundle = new Bundle();
        Observation observation = TestDataProvider.getHeightObservation();
        bundle.addEntry().setResource(observation);

        //when
        when(restApiUtil.getBatchRequest(any())).thenReturn(bundle);

        //then
        PregnancyInfo result = patientService.getPatientVitals(requestDTO);
        Assertions.assertNotNull(result);
    }

    @Test
    void pncMotherEnrichmentHelperCoverage() {
        RequestDTO request = new RequestDTO();
        request.setVillageIds(List.of("1"));
        request.setLimit(10);
        request.setSkip(0);

        PregnancyInfo pregnancyInfo = new PregnancyInfo();
        pregnancyInfo.setHouseholdMemberId("member-1");
        pregnancyInfo.setPregnancyEpisodeId("ep-1");
        pregnancyInfo.setStartAt(new Date(System.currentTimeMillis() - 100000L));
        pregnancyInfo.setEndAt(new Date(System.currentTimeMillis() - 50000L));

        // 1682-1683
        Boolean isValid = ReflectionTestUtils.invokeMethod(patientService, "isValidPncMotherEnrichmentInput",
                request, List.of(pregnancyInfo));
        Assertions.assertTrue(isValid);

        // 1689-1690
        Map<String, PregnancyInfo> byMemberEpisode = new java.util.HashMap<>();
        Map<String, PregnancyInfo> latestByMember = new java.util.HashMap<>();
        ReflectionTestUtils.invokeMethod(patientService, "indexPregnancyInfosByMemberAndEpisode",
                List.of(pregnancyInfo), byMemberEpisode, latestByMember);
        Assertions.assertFalse(byMemberEpisode.isEmpty());
        Assertions.assertFalse(latestByMember.isEmpty());

        Encounter encounter = new Encounter();
        encounter.setId("Encounter/enc-1");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue(Constants.PNC_MOTHER);
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL).setValue("ep-1");
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/member-1"));
        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(encounter);

        Observation pncObservation = new Observation();
        pncObservation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL).setValue(Constants.PNC);
        // Batched Observation?encounter=... lookup keys observations by encounter reference id (enc-1).
        pncObservation.setEncounter(new Reference("Encounter/enc-1"));
        Observation.ObservationComponentComponent illness = new Observation.ObservationComponentComponent();
        illness.setCode(new CodeableConcept().setText(Constants.PNC_COMPONENT_PNC_ILLNESS));
        illness.setValue(new StringType("{\"fever\":true}"));
        Observation.ObservationComponentComponent risk = new Observation.ObservationComponentComponent();
        risk.setCode(new CodeableConcept().setText(Constants.PNC_COMPONENT_MOTHER_RISKS));
        risk.setValue(new StringType("{\"htn\":true}"));
        Observation.ObservationComponentComponent gaps = new Observation.ObservationComponentComponent();
        gaps.setCode(new CodeableConcept().setText(Constants.PNC_COMPONENT_PNC_GAPS));
        gaps.setValue(new StringType("[\"missed_visit\"]"));
        pncObservation.setComponent(List.of(illness, risk, gaps));
        Bundle observationBundle = new Bundle();
        observationBundle.addEntry().setResource(pncObservation);

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("Encounter?")) {
                return encounterBundle;
            }
            if (url.startsWith("Observation?encounter=")) {
                // Matches batched URL Observation?encounter=Encounter/enc-1&_count=500 (or comma-separated ids).
                return observationBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/member-1")).thenReturn("member-1");

        // 1704-1705
        Bundle fetchedEncounterBundle = ReflectionTestUtils.invokeMethod(patientService,
                "fetchPncMotherEncountersForMembers", List.of("member-1"), request);
        Assertions.assertNotNull(fetchedEncounterBundle);

        // 1726-1727
        Bundle.BundleEntryComponent encounterEntry = new Bundle.BundleEntryComponent().setResource(encounter);
        Encounter mappedEncounter = ReflectionTestUtils.invokeMethod(patientService, "getPncMotherEncounter", encounterEntry);
        Assertions.assertNotNull(mappedEncounter);

        // 1748-1749
        PregnancyInfo resolved = ReflectionTestUtils.invokeMethod(patientService, "resolvePregnancyInfoTarget",
                encounter, byMemberEpisode, latestByMember);
        Assertions.assertNotNull(resolved);

        // 1791-1792
        String componentCode = ReflectionTestUtils.invokeMethod(patientService, "getPncComponentCode", illness);
        Assertions.assertEquals(Constants.PNC_COMPONENT_PNC_ILLNESS, componentCode);

        // 1816-1817
        String raw = ReflectionTestUtils.invokeMethod(patientService, "getObservationComponentRawValue", illness);
        Assertions.assertNotNull(raw);

        // 1798-1799
        ReflectionTestUtils.invokeMethod(patientService, "applyPncMotherJsonComponentValue",
                Constants.PNC_COMPONENT_PNC_ILLNESS, "{\"key\":\"value\"}", pregnancyInfo);
        Assertions.assertNotNull(pregnancyInfo.getPncIllness());

        // 1781-1782
        ReflectionTestUtils.invokeMethod(patientService, "applyPncMotherJsonComponents", pncObservation, pregnancyInfo);
        Assertions.assertNotNull(pregnancyInfo.getHighRiskMother());
        Assertions.assertNotNull(pregnancyInfo.getGapsInPnc());

        // 1713-1714: processPncMotherEncounters now takes a shared mainPnc cache used by the fallback pass.
        Map<String, Observation> mainPncCache = new java.util.HashMap<>();
        ReflectionTestUtils.invokeMethod(patientService, "processPncMotherEncounters",
                encounterBundle, byMemberEpisode, latestByMember, mainPncCache);
        Assertions.assertFalse(mainPncCache.isEmpty(), "main PNC observation cache should be populated for the encounter");

        // 1668-1669 (entry)
        ReflectionTestUtils.invokeMethod(patientService, "enrichPncMotherJsonFieldsInPregnancyInfos",
                request, List.of(pregnancyInfo));
        Assertions.assertNotNull(pregnancyInfo.getPncIllness());
    }

    @Test
    void getMainPncObservationsByEncounterIds_mapsOneObservationPerEncounterFromBatchResponse() {
        Observation obs1 = new Observation();
        obs1.setEncounter(new Reference("Encounter/e1"));
        obs1.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL).setValue(Constants.PNC);
        Observation obs2 = new Observation();
        obs2.setEncounter(new Reference("Encounter/e2"));
        obs2.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL).setValue(Constants.PNC);
        Bundle batchBundle = new Bundle();
        batchBundle.addEntry().setResource(obs1);
        batchBundle.addEntry().setResource(obs2);

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("Observation?encounter=") && url.contains("Encounter/e1") && url.contains("Encounter/e2")) {
                return batchBundle;
            }
            return new Bundle();
        });

        @SuppressWarnings("unchecked")
        Map<String, Observation> map = ReflectionTestUtils.invokeMethod(patientService,
                "getMainPncObservationsByEncounterIds", List.of("e1", "e2"));
        Assertions.assertEquals(2, map.size());
        Assertions.assertSame(obs1, map.get("e1"));
        Assertions.assertSame(obs2, map.get("e2"));
    }

    /**
     * Regression guard for the UHIS fetch-synced-data timeout introduced by
     * {@link PatientServiceImpl#enrichPncMotherJsonFieldsInPregnancyInfos}: the PNC fallback for
     * members still missing pncIllness / highRiskMother / gapsInPnc after the member-batched
     * PNC_MOTHER encounter pass MUST batch the encounter lookup across members and MUST NOT refetch
     * observations already cached by the main pass. Previously this issued two FHIR calls per missing
     * member (encounter + observation), so a village with hundreds of mothers caused the endpoint
     * to time out.
     */
    @Test
    void fillMissingPncFieldsFromLatestEncounters_batchesEncounterSearchAndReusesObservationCache() {
        PregnancyInfo piMember1 = new PregnancyInfo();
        piMember1.setHouseholdMemberId("mem-1");
        PregnancyInfo piMember2 = new PregnancyInfo();
        piMember2.setHouseholdMemberId("mem-2");
        Map<String, PregnancyInfo> latestByMember = new java.util.HashMap<>();
        latestByMember.put("mem-1", piMember1);
        latestByMember.put("mem-2", piMember2);

        Encounter pncEnc1 = new Encounter();
        pncEnc1.setId("Encounter/pnc-enc-1");
        pncEnc1.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue(Constants.PNC_MOTHER);
        pncEnc1.addParticipant().setIndividual(new Reference("RelatedPerson/mem-1"));
        pncEnc1.setPeriod(new org.hl7.fhir.r4.model.Period().setStart(new Date(2_000_000L)));

        Encounter pncEnc2 = new Encounter();
        pncEnc2.setId("Encounter/pnc-enc-2");
        pncEnc2.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue(Constants.PNC_MOTHER);
        pncEnc2.addParticipant().setIndividual(new Reference("RelatedPerson/mem-2"));
        pncEnc2.setPeriod(new org.hl7.fhir.r4.model.Period().setStart(new Date(3_000_000L)));

        Bundle batchedEncounterBundle = new Bundle();
        batchedEncounterBundle.addEntry().setResource(pncEnc1);
        batchedEncounterBundle.addEntry().setResource(pncEnc2);

        Observation obsForEnc2 = new Observation();
        obsForEnc2.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL).setValue(Constants.PNC);
        obsForEnc2.setEncounter(new Reference("Encounter/pnc-enc-2"));
        Observation.ObservationComponentComponent illness = new Observation.ObservationComponentComponent();
        illness.setCode(new CodeableConcept().setText(Constants.PNC_COMPONENT_PNC_ILLNESS));
        illness.setValue(new StringType("{\"fever\":true}"));
        obsForEnc2.setComponent(List.of(illness));
        Bundle obsBundle = new Bundle();
        obsBundle.addEntry().setResource(obsForEnc2);

        // Cache already holds the observation for pnc-enc-1 (from the main processPncMotherEncounters pass).
        Observation cachedForEnc1 = new Observation();
        Observation.ObservationComponentComponent gaps = new Observation.ObservationComponentComponent();
        gaps.setCode(new CodeableConcept().setText(Constants.PNC_COMPONENT_PNC_GAPS));
        gaps.setValue(new StringType("[\"missed\"]"));
        cachedForEnc1.setComponent(List.of(gaps));
        Map<String, Observation> mainPncCache = new java.util.HashMap<>();
        mainPncCache.put("pnc-enc-1", cachedForEnc1);

        when(fhirUtils.getIdFromReference(anyString())).thenAnswer(invocation -> {
            String ref = invocation.getArgument(0);
            int slash = ref.lastIndexOf('/');
            return slash >= 0 ? ref.substring(slash + 1) : ref;
        });
        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("Encounter?") && url.contains("RelatedPerson/mem-1") && url.contains("RelatedPerson/mem-2")) {
                return batchedEncounterBundle;
            }
            if (url.startsWith("Observation?encounter=") && url.contains("Encounter/pnc-enc-2")) {
                return obsBundle;
            }
            return new Bundle();
        });

        ReflectionTestUtils.invokeMethod(patientService, "fillMissingPncFieldsFromLatestEncounters",
                latestByMember, mainPncCache);

        // Cached observation for mem-1 should have been reused (gapsInPnc applied).
        Assertions.assertEquals("[\"missed\"]", piMember1.getGapsInPnc());
        // Newly fetched observation for mem-2 populates pncIllness.
        Assertions.assertEquals("{\"fever\":true}", piMember2.getPncIllness());

        // Exactly ONE batched encounter search for both members (no per-member loop).
        verify(restApiUtil, times(1)).getBatchRequestForCurrentUser(argThat(url -> url != null && url.startsWith("Encounter?")
                && url.contains("RelatedPerson/mem-1") && url.contains("RelatedPerson/mem-2")));
        // No per-member encounter searches.
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(argThat(url -> url != null && url.startsWith("Encounter?")
                && url.contains("RelatedPerson/mem-1") && !url.contains("RelatedPerson/mem-2")));
        // Observation lookup only for encounters NOT already in the cache (walked via getAllPages).
        verify(restApiUtil, times(1)).getAllPagesForCurrentUser(argThat(url -> url != null && url.startsWith("Observation?encounter=")
                && url.contains("Encounter/pnc-enc-2") && !url.contains("Encounter/pnc-enc-1")));
    }

    /**
     * Regression: PNC enrichment must search PNC_MOTHER encounters by the members already in
     * pregnancyInfos (chunked participant list), never the village-wide Encounter query that
     * _revinclude's ServiceRequest and _include's participant for every encounter in the village set.
     */
    @Test
    void enrichPncMotherJsonFieldsInPregnancyInfos_searchesPncMotherByMembersNotVillageWide() {
        RequestDTO request = new RequestDTO();
        request.setVillageIds(List.of("17528", "17517"));
        PregnancyInfo pi = new PregnancyInfo();
        pi.setHouseholdMemberId("mem-a");
        pi.setPregnancyEpisodeId("ep-a");

        Encounter pncEnc = new Encounter();
        pncEnc.setId("Encounter/pnc-a");
        pncEnc.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue(Constants.PNC_MOTHER);
        pncEnc.addIdentifier().setSystem(FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL).setValue("ep-a");
        pncEnc.addParticipant().setIndividual(new Reference("RelatedPerson/mem-a"));
        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(pncEnc);

        Observation pncObs = new Observation();
        pncObs.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL).setValue(Constants.PNC);
        pncObs.setEncounter(new Reference("Encounter/pnc-a"));
        Observation.ObservationComponentComponent illness = new Observation.ObservationComponentComponent();
        illness.setCode(new CodeableConcept().setText(Constants.PNC_COMPONENT_PNC_ILLNESS));
        illness.setValue(new StringType("{\"fever\":true}"));
        pncObs.setComponent(List.of(illness));
        Bundle obsBundle = new Bundle();
        obsBundle.addEntry().setResource(pncObs);

        when(fhirUtils.getIdFromReference(anyString())).thenAnswer(invocation -> {
            String ref = invocation.getArgument(0);
            int slash = ref.lastIndexOf('/');
            return slash >= 0 ? ref.substring(slash + 1) : ref;
        });
        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("Encounter?") && url.contains(Constants.PNC_MOTHER)
                    && url.contains("RelatedPerson/mem-a")) {
                return encounterBundle;
            }
            if (url.startsWith("Observation?encounter=") && url.contains("Encounter/pnc-a")) {
                return obsBundle;
            }
            return new Bundle();
        });

        ReflectionTestUtils.invokeMethod(patientService, "enrichPncMotherJsonFieldsInPregnancyInfos",
                request, List.of(pi));

        Assertions.assertEquals("{\"fever\":true}", pi.getPncIllness());
        verify(restApiUtil, times(1)).getBatchRequestForCurrentUser(argThat(url -> url != null && url.startsWith("Encounter?")
                && url.contains("RelatedPerson/mem-a") && url.contains(Constants.PNC_MOTHER)));
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(argThat(url -> url != null
                && url.contains("_revinclude=ServiceRequest:encounter")));
    }

    /**
     * Regression: ANC encounter lookup for pregnancyInfos ancWeight must chunk RelatedPerson
     * performers (batch of 25) instead of joining every member into one participant URL.
     */
    @Test
    void fetchAncEncounters_chunksPerformersToBoundUrlLength() {
        List<String> performers = IntStream.range(0, 26)
                .mapToObj(i -> "RelatedPerson/anc-m" + i)
                .toList();
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(new Bundle());

        ReflectionTestUtils.invokeMethod(patientService, "fetchAncEncounters", performers, null);

        String ancIdentifier = FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL + "|" + Constants.ANC;
        verify(restApiUtil, times(2)).getAllPagesForCurrentUser(argThat(url -> url != null
                && url.startsWith("Encounter?identifier=" + ancIdentifier)
                && url.contains("participant=")));
        verify(restApiUtil).getAllPagesForCurrentUser(argThat(url -> url != null
                && url.contains("RelatedPerson/anc-m0")
                && url.contains("RelatedPerson/anc-m24")
                && !url.contains("RelatedPerson/anc-m25")));
        verify(restApiUtil).getAllPagesForCurrentUser(argThat(url -> url != null
                && url.contains("RelatedPerson/anc-m25")
                && !url.contains("RelatedPerson/anc-m0")));
    }

    /**
     * Regression: ANC weight Observation lookup must chunk encounter ids the same way as
     * RMNCH vital observations, and must send an explicit {@code _count} so HAPI's default
     * page size of 10 cannot silently drop weights.
     */
    @Test
    void fetchAncWeightsByEncounterIds_chunksEncounterIdsAndSetsCount() {
        java.util.LinkedHashSet<String> encounterIds = new java.util.LinkedHashSet<>();
        IntStream.range(0, 26).forEach(i -> encounterIds.add("anc-enc-" + i));
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(new Bundle());

        ReflectionTestUtils.invokeMethod(patientService, "fetchAncWeightsByEncounterIds", encounterIds, null);

        verify(restApiUtil, times(2)).getBatchRequestForCurrentUser(argThat(url -> url != null
                && url.contains("identifier=" + FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL
                        + "|" + Constants.ANC_MEDICAL_HISTORY_PHYSICAL_EXAM)
                && url.contains("encounter=")
                && url.contains("_count=")));
        verify(restApiUtil).getBatchRequestForCurrentUser(argThat(url -> url != null
                && url.contains("Encounter/anc-enc-0")
                && url.contains("Encounter/anc-enc-24")
                && !url.contains("Encounter/anc-enc-25")
                && url.contains("_count=25")));
        verify(restApiUtil).getBatchRequestForCurrentUser(argThat(url -> url != null
                && url.contains("Encounter/anc-enc-25")
                && !url.contains("Encounter/anc-enc-0")
                && url.contains("_count=1")));
    }

    @Test
    void fetchAncEncounters_emptyOrNullPerformersReturnsEmptyBundle() {
        Bundle empty = ReflectionTestUtils.invokeMethod(patientService, "fetchAncEncounters", List.of(), null);
        Assertions.assertNotNull(empty);
        Assertions.assertFalse(empty.hasEntry());

        Bundle fromNull = ReflectionTestUtils.invokeMethod(patientService, "fetchAncEncounters",
                new Object[] { null, null });
        Assertions.assertNotNull(fromNull);
        Assertions.assertFalse(fromNull.hasEntry());
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(anyString());
    }

    @Test
    void fetchAncWeightsByEncounterIds_emptySetReturnsEmptyMap() {
        @SuppressWarnings("unchecked")
        Map<String, Double> result = ReflectionTestUtils.invokeMethod(patientService,
                "fetchAncWeightsByEncounterIds", Set.of(), null);
        Assertions.assertTrue(result.isEmpty());
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(anyString());
    }

    @Test
    void fetchAncWeightsByEncounterIds_extractsWeightFromObservationComponents() {
        Observation weightObs = new Observation();
        weightObs.setEncounter(new Reference("Encounter/anc-enc-w"));
        Observation.ObservationComponentComponent weightComponent = new Observation.ObservationComponentComponent();
        weightComponent.setCode(new CodeableConcept().setText(Constants.WEIGHT));
        weightComponent.setValue(new Quantity().setValue(62.5));
        weightObs.addComponent(weightComponent);
        Bundle obsBundle = new Bundle();
        obsBundle.addEntry().setResource(weightObs);

        when(restApiUtil.getBatchRequest(anyString())).thenReturn(obsBundle);

        @SuppressWarnings("unchecked")
        Map<String, Double> result = ReflectionTestUtils.invokeMethod(patientService,
                "fetchAncWeightsByEncounterIds", Set.of("anc-enc-w"), null);

        Assertions.assertEquals(62.5, result.get("anc-enc-w"));
    }

    @Test
    void fetchPncMotherEncountersForMembers_emptyMembersReturnsEmptyBundle() {
        RequestDTO request = new RequestDTO();
        request.setLastSyncTime(new Date());
        request.setCurrentSyncTime(new Date());
        Bundle empty = ReflectionTestUtils.invokeMethod(patientService,
                "fetchPncMotherEncountersForMembers", List.of(), request);
        Assertions.assertNotNull(empty);
        Assertions.assertFalse(empty.hasEntry());
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(anyString());
    }

    @Test
    void fetchPncMotherEncountersForMembers_chunksMembersAndAppliesSyncFilters() {
        List<String> memberIds = IntStream.range(0, 26).mapToObj(i -> "pnc-m" + i).toList();
        RequestDTO request = new RequestDTO();
        request.setLastSyncTime(new Date(1_000_000L));
        request.setCurrentSyncTime(new Date(2_000_000L));

        Encounter enc = new Encounter();
        enc.setId("Encounter/pnc-chunk");
        Bundle page = new Bundle();
        page.addEntry().setResource(enc);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(page);

        Bundle result = ReflectionTestUtils.invokeMethod(patientService,
                "fetchPncMotherEncountersForMembers", memberIds, request);

        Assertions.assertEquals(2, result.getEntry().size());
        verify(restApiUtil, times(2)).getBatchRequestForCurrentUser(argThat(url -> url != null
                && url.contains(Constants.PNC_MOTHER)
                && url.contains("_lastUpdated=")));
        verify(restApiUtil).getBatchRequestForCurrentUser(argThat(url -> url != null
                && url.contains("RelatedPerson/pnc-m0")
                && url.contains("RelatedPerson/pnc-m24")
                && !url.contains("RelatedPerson/pnc-m25")));
        verify(restApiUtil).getBatchRequestForCurrentUser(argThat(url -> url != null
                && url.contains("RelatedPerson/pnc-m25")
                && !url.contains("RelatedPerson/pnc-m0")));
        verify(restApiUtil, times(2)).getNextPage(any());
    }

    @Test
    void fetchPncMotherEncountersForMembers_followsNextLinkUntilWindowExhausted() {
        RequestDTO request = new RequestDTO();
        request.setLastSyncTime(new Date(1_000_000L));
        request.setCurrentSyncTime(new Date(2_000_000L));

        Encounter first = new Encounter();
        first.setId("Encounter/pnc-page-1");
        Bundle page1 = new Bundle();
        page1.addEntry().setResource(first);

        Encounter second = new Encounter();
        second.setId("Encounter/pnc-page-2");
        Bundle page2 = new Bundle();
        page2.addEntry().setResource(second);

        when(restApiUtil.getBatchRequest(anyString())).thenReturn(page1);
        when(restApiUtil.getNextPage(page1)).thenReturn(page2);
        when(restApiUtil.getNextPage(page2)).thenReturn(null);

        Bundle result = ReflectionTestUtils.invokeMethod(patientService,
                "fetchPncMotherEncountersForMembers", List.of("member-busy"), request);

        Assertions.assertEquals(2, result.getEntry().size());
        Assertions.assertEquals("Encounter/pnc-page-1", result.getEntry().get(0).getResource().getId());
        Assertions.assertEquals("Encounter/pnc-page-2", result.getEntry().get(1).getResource().getId());
        verify(restApiUtil, times(1)).getBatchRequestForCurrentUser(anyString());
        verify(restApiUtil).getNextPage(page1);
        verify(restApiUtil).getNextPage(page2);
    }

    @Test
    void fetchAncEncounters_skipsNullBatchResponse() {
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(null);
        Bundle result = ReflectionTestUtils.invokeMethod(patientService,
                "fetchAncEncounters", List.of("RelatedPerson/m1"), null);
        Assertions.assertNotNull(result);
        Assertions.assertFalse(result.hasEntry());
    }

    @Test
    void handlePatientDeath() {
        //given
        String assessmentType = TestConstants.ASSESSMENT;
        Bundle bundle = new Bundle();
        String memberId = TestConstants.TWO_STR;
        String encounterId = TestConstants.STRING_THREE;
        ProvenanceDTO provenance = TestDataProvider.getProvenance();

        //when
        when(restApiUtil.getBatchRequest(any())).thenReturn(new Bundle());
        when(restApiUtil.getBatchRequest(any(), any())).thenReturn(new Bundle());

        //then
        patientService.handlePatientDeath(assessmentType, bundle, memberId, encounterId, provenance);
        verify(fhirAssessmentMapper, atLeastOnce()).updateVitalObservationsStatus(any(), any(), any(), any());
    }

    @Test
    void searchPatientsContainTotalCount() {
        //given
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        patientRequestDTO.setSearchText(TestConstants.TWO_STR);

        //when
        when(restApiUtil.getBatchRequest(any())).thenReturn(new Bundle());

        //then
        Map<String, Object> result = patientService.searchPatients(patientRequestDTO);
        Assertions.assertNotNull(result);
    }

    @Test
    void searchPatients() {
        //given
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        patientRequestDTO.setSearchText(TestConstants.TWO_STR);
        patientRequestDTO.setSkip(TestConstants.INT_ONE);
        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(TestDataProvider.getRelatedPerson());

        //when
        when(restApiUtil.getBatchRequest(any())).thenReturn(new Bundle());
        when(restApiUtil.getBatchRequest("RelatedPerson?active=true&national-id-virtual-id-phone-search:contains=2&_sort=-_lastUpdated&_count=10&_getpagesoffset=1")).thenReturn(bundle);

        //then
        Map<String, Object> result = patientService.searchPatients(patientRequestDTO);
        Assertions.assertNotNull(result);
    }

    @Test
    void getPatientDetailsByVillageIds() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        requestDTO.setVillageIds(List.of(TestConstants.ONE_STR, TestConstants.TWO_STR));
        requestDTO.setCurrentSyncTime(new Date());
        requestDTO.setLastSyncTime(new Date());
        String url = "Observation?identifier=nullobservation-type|vitalsigns&performer=RelatedPerson/abcd-efgh-ijkl-mnop&_sort=-_lastUpdated&_include=Observation:derived-from&_count=1";
        PatientDetailsDTO patientDetailsDTO = new PatientDetailsDTO();
        Bundle bundle = new Bundle();
        Observation observation = TestDataProvider.getHeightObservation();

        bundle.addEntry().setResource(observation);

        //when
        when(restApiUtil.getBatchRequest(any())).thenReturn(TestDataProvider.getRelatedPersonBundle());
        when(restApiUtil.getBatchRequest(url)).thenReturn(bundle);
        when(searchPersonDetailsConverter.constructSearchPersonDetails(any(), anyString())).thenReturn(patientDetailsDTO);

        //then
        List<PatientDetailsDTO> result = patientService.getPatientDetailsByVillageIds(requestDTO);
        Assertions.assertNotNull(result);
    }

    @Test
    void createPregnancyDetails() {
        //given
        PregnancyDetailsDTO pregnancyDetailsDTO = TestDataProvider.getPregnancyDetailsDTO();
        NcdPatientStatus ncdPatientStatus = new NcdPatientStatus();
        ncdPatientStatus.setDiabetesStatus("Known Patient");
        ncdPatientStatus.setHypertensionStatus("Known Patient");
        pregnancyDetailsDTO.setPatientReference(TestConstants.PATIENT_REFERENCE);
        pregnancyDetailsDTO.setNcdPatientStatus(ncdPatientStatus);
        pregnancyDetailsDTO.setActualDeliveryDate(new Date());
        pregnancyDetailsDTO.setProvenance(TestDataProvider.getProvenance());
        Patient patient = TestDataProvider.getPatient();
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(relatedPerson);
        Condition condition = new Condition();
        condition.setIdentifier(List.of(new Identifier().setValue("Diabetes").setSystem(FhirIdentifierConstants.PATIENT_DIAGNOSIS_NCD_IDENTIFIER_SYSTEM_URL)));
        Condition hypertensionCondition = new Condition();
        hypertensionCondition.setIdentifier(List.of(new Identifier().setValue("Hypertension").setSystem(FhirIdentifierConstants.PATIENT_DIAGNOSIS_NCD_IDENTIFIER_SYSTEM_URL)));
        Bundle conditionBundle = new Bundle();
        conditionBundle.addEntry().setResource(condition);
        conditionBundle.addEntry().setResource(hypertensionCondition);
        Encounter encounter = TestDataProvider.getEncounter();

        //when
        when(restApiUtil.getBatchRequest("RelatedPerson?_id=null")).thenReturn(bundle);
        when(restApiUtil.getPatientById("nullPatient/Patient/urn:uuid:null")).thenReturn(patient);
        when(restApiUtil.getBatchRequest("Condition?subject=Patient/Patient/urn:uuid:null&verification-status:code=confirmed&_count=500")).thenReturn(conditionBundle);
        when(restApiUtil.getBatchRequest("Condition?subject=Patient/Patient/urn:uuid:null&identifier=Hypertension,Diabetes,Substance Disorder,Mental Health Status")).thenReturn(conditionBundle);
        when(encounterConverter.createEncounter((Patient) any(), any(), any(), any(), any())).thenReturn(encounter);
        when(restApiUtil.getBatchRequest("Observation?code:text=pregnancy&status=preliminary&performer=RelatedPerson/null&_sort=-date&_count=1")).thenReturn(TestDataProvider.getObservationBundle());
        when(restApiUtil.getBatchRequest("Condition?identifier=Pregnancy&asserter=RelatedPerson/null")).thenReturn(conditionBundle);

        //then
        PregnancyDetailsDTO result = patientService.createPregnancyDetails(pregnancyDetailsDTO);
        Assertions.assertNotNull(result);
    }

    /**
     * UHIS-2484 regression: multiple ANC_VISIT_NUMBER observations for one episode must not merge
     * last-processed-wins. Feeding them out of chronological order must still leave the most
     * recently-dated visit's number, not whichever was applied last.
     */
    @Test
    void applyAncVisitNumberObservation_outOfOrderArrival_keepsMostRecentlyDatedValue() {
        //given
        PregnancyInfo pregnancyInfo = new PregnancyInfo();
        Observation visit1 = new Observation();
        visit1.setCode(new CodeableConcept().setText(Constants.ANC_VISIT_NUMBER));
        visit1.setValue(new IntegerType(1));
        visit1.getEffectiveDateTimeType().setValue(new Date(1_000_000L));

        Observation visit2 = new Observation();
        visit2.setCode(new CodeableConcept().setText(Constants.ANC_VISIT_NUMBER));
        visit2.setValue(new IntegerType(2));
        visit2.getEffectiveDateTimeType().setValue(new Date(2_000_000L));

        Observation visit3 = new Observation();
        visit3.setCode(new CodeableConcept().setText(Constants.ANC_VISIT_NUMBER));
        visit3.setValue(new IntegerType(3));
        visit3.getEffectiveDateTimeType().setValue(new Date(3_000_000L));

        Observation visit4 = new Observation();
        visit4.setCode(new CodeableConcept().setText(Constants.ANC_VISIT_NUMBER));
        visit4.setValue(new IntegerType(4));
        visit4.getEffectiveDateTimeType().setValue(new Date(4_000_000L));

        //when - FHIR fetch carries no _sort, so simulate a scan order that returns the
        //chronologically-latest observation (visit4) before an earlier one (visit2)
        ReflectionTestUtils.invokeMethod(patientService, "applyAncVisitNumberObservation", visit1, pregnancyInfo);
        ReflectionTestUtils.invokeMethod(patientService, "applyAncVisitNumberObservation", visit3, pregnancyInfo);
        ReflectionTestUtils.invokeMethod(patientService, "applyAncVisitNumberObservation", visit4, pregnancyInfo);
        ReflectionTestUtils.invokeMethod(patientService, "applyAncVisitNumberObservation", visit2, pregnancyInfo);

        //then - visit4 is the latest by date and must win regardless of visit2 being applied last
        Assertions.assertEquals(4, pregnancyInfo.getAncVisitNo());
        Assertions.assertEquals(new Date(4_000_000L), pregnancyInfo.getAncVisitDate());
    }

    /**
     * A single observation with no effective date (and no episode start/end fallback) must still
     * populate ancVisitNo on first application - the date-based gate only rejects overwrites once
     * a value already exists.
     */
    @Test
    void applyAncVisitNumberObservation_firstObservationWithNoDate_stillSetsValue() {
        //given
        PregnancyInfo pregnancyInfo = new PregnancyInfo();
        Observation visit = new Observation();
        visit.setCode(new CodeableConcept().setText(Constants.ANC_VISIT_NUMBER));
        visit.setValue(new IntegerType(10));

        //when
        ReflectionTestUtils.invokeMethod(patientService, "applyAncVisitNumberObservation", visit, pregnancyInfo);

        //then
        Assertions.assertEquals(10, pregnancyInfo.getAncVisitNo());
    }

    /**
     * An earlier-dated observation arriving after a later-dated one must not clobber the
     * already-applied later value.
     */
    @Test
    void applyAncVisitNumberObservation_earlierObservationAfterLater_doesNotOverwrite() {
        //given
        PregnancyInfo pregnancyInfo = new PregnancyInfo();
        Observation later = new Observation();
        later.setCode(new CodeableConcept().setText(Constants.ANC_VISIT_NUMBER));
        later.setValue(new IntegerType(3));
        later.getEffectiveDateTimeType().setValue(new Date(3_000_000L));

        Observation earlier = new Observation();
        earlier.setCode(new CodeableConcept().setText(Constants.ANC_VISIT_NUMBER));
        earlier.setValue(new IntegerType(1));
        earlier.getEffectiveDateTimeType().setValue(new Date(1_000_000L));

        //when
        ReflectionTestUtils.invokeMethod(patientService, "applyAncVisitNumberObservation", later, pregnancyInfo);
        ReflectionTestUtils.invokeMethod(patientService, "applyAncVisitNumberObservation", earlier, pregnancyInfo);

        //then
        Assertions.assertEquals(3, pregnancyInfo.getAncVisitNo());
        Assertions.assertEquals(new Date(3_000_000L), pregnancyInfo.getAncVisitDate());
    }

    @Test
    void fillMissingAncVisitNoFromFinalObservations_skipsWhenAncVisitNoAlreadySet() {
        //given
        PregnancyInfo pregnancyInfo = new PregnancyInfo();
        pregnancyInfo.setAncVisitNo(3);
        Map<String, Map<String, PregnancyInfo>> memberEpisodeMap = new java.util.HashMap<>();
        memberEpisodeMap.put("member1", new java.util.HashMap<>(Map.of("episode1", pregnancyInfo)));

        //when
        ReflectionTestUtils.invokeMethod(patientService, "fillMissingAncVisitNoFromFinalObservations", memberEpisodeMap, null);

        //then
        Assertions.assertEquals(3, pregnancyInfo.getAncVisitNo());
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(anyString());
    }

    @Test
    void fillMissingAncVisitNoFromFinalObservations_queriesFinalObservationWhenAncVisitNoIsNull() {
        //given
        PregnancyInfo pregnancyInfo = new PregnancyInfo();
        pregnancyInfo.setPregnancyEpisodeId("ep-123");
        String memberId = "member-abc";
        Map<String, Map<String, PregnancyInfo>> memberEpisodeMap = new java.util.HashMap<>();
        memberEpisodeMap.put(memberId, new java.util.HashMap<>(Map.of("ep-123", pregnancyInfo)));

        Observation finalObs = new Observation();
        finalObs.setCode(new CodeableConcept().setText(Constants.ANC_VISIT_NUMBER));
        finalObs.setValue(new IntegerType(5));
        finalObs.setStatus(Observation.ObservationStatus.FINAL);
        finalObs.getEffectiveDateTimeType().setValue(new Date());
        finalObs.addPerformer().setReference("RelatedPerson/" + memberId);
        finalObs.addIdentifier().setSystem(FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL).setValue("ep-123");

        Bundle finalBundle = new Bundle();
        finalBundle.addEntry().setResource(finalObs);

        // Batched backfill sizes _count by chunk.size() * ANC_FINAL_OBSERVATIONS_PER_MEMBER(=10).
        String expectedUrl = String.format(Constants.PATIENT_BASIC_DETAILS_FINAL_PARAMS,
                FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL,
                Constants.PATIENT_VITAL_INFORMATION,
                Constants.ANC_VISIT_NUMBER,
                "RelatedPerson/" + memberId) + "&_count=10";

        //when
        when(restApiUtil.getBatchRequest(expectedUrl)).thenReturn(finalBundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/" + memberId)).thenReturn(memberId);
        ReflectionTestUtils.invokeMethod(patientService, "fillMissingAncVisitNoFromFinalObservations", memberEpisodeMap, null);

        //then
        Assertions.assertEquals(5, pregnancyInfo.getAncVisitNo());
        Assertions.assertNotNull(pregnancyInfo.getAncVisitDate());
    }

    @Test
    void fillMissingAncVisitNoFromFinalObservations_remainsNullWhenNoFinalObservationExists() {
        //given
        PregnancyInfo pregnancyInfo = new PregnancyInfo();
        pregnancyInfo.setPregnancyEpisodeId("ep-456");
        String memberId = "member-xyz";
        Map<String, Map<String, PregnancyInfo>> memberEpisodeMap = new java.util.HashMap<>();
        memberEpisodeMap.put(memberId, new java.util.HashMap<>(Map.of("ep-456", pregnancyInfo)));

        Bundle emptyBundle = new Bundle();

        //when
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(emptyBundle);
        ReflectionTestUtils.invokeMethod(patientService, "fillMissingAncVisitNoFromFinalObservations", memberEpisodeMap, null);

        //then
        Assertions.assertNull(pregnancyInfo.getAncVisitNo());
    }

    @Test
    void fillMissingAncVisitNoFromFinalObservations_handlesBlankEpisodeId() {
        //given
        PregnancyInfo pregnancyInfo = new PregnancyInfo();
        String memberId = "member-no-ep";
        Map<String, Map<String, PregnancyInfo>> memberEpisodeMap = new java.util.HashMap<>();
        memberEpisodeMap.put(memberId, new java.util.HashMap<>(Map.of("", pregnancyInfo)));

        Observation finalObs = new Observation();
        finalObs.setCode(new CodeableConcept().setText(Constants.ANC_VISIT_NUMBER));
        finalObs.setValue(new IntegerType(2));
        finalObs.setStatus(Observation.ObservationStatus.FINAL);
        finalObs.addPerformer().setReference("RelatedPerson/" + memberId);

        Bundle finalBundle = new Bundle();
        finalBundle.addEntry().setResource(finalObs);

        String expectedUrl = String.format(Constants.PATIENT_BASIC_DETAILS_FINAL_PARAMS,
                FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL,
                Constants.PATIENT_VITAL_INFORMATION,
                Constants.ANC_VISIT_NUMBER,
                "RelatedPerson/" + memberId) + "&_count=10";

        //when
        when(restApiUtil.getBatchRequest(expectedUrl)).thenReturn(finalBundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/" + memberId)).thenReturn(memberId);
        ReflectionTestUtils.invokeMethod(patientService, "fillMissingAncVisitNoFromFinalObservations", memberEpisodeMap, null);

        //then
        Assertions.assertEquals(2, pregnancyInfo.getAncVisitNo());
    }

    @Test
    void fillMissingAncVisitNoFromFinalObservations_handlesMultipleMembersAndEpisodes() {
        //given
        PregnancyInfo piWithValue = new PregnancyInfo();
        piWithValue.setAncVisitNo(4);
        piWithValue.setPregnancyEpisodeId("ep-has-value");

        PregnancyInfo piMissing = new PregnancyInfo();
        piMissing.setPregnancyEpisodeId("ep-missing");

        Map<String, Map<String, PregnancyInfo>> memberEpisodeMap = new java.util.HashMap<>();
        Map<String, PregnancyInfo> member1Episodes = new java.util.HashMap<>();
        member1Episodes.put("ep-has-value", piWithValue);
        member1Episodes.put("ep-missing", piMissing);
        memberEpisodeMap.put("m1", member1Episodes);

        Observation finalObs = new Observation();
        finalObs.setCode(new CodeableConcept().setText(Constants.ANC_VISIT_NUMBER));
        finalObs.setValue(new IntegerType(7));
        finalObs.setStatus(Observation.ObservationStatus.FINAL);
        finalObs.addPerformer().setReference("RelatedPerson/m1");
        finalObs.addIdentifier().setSystem(FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL).setValue("ep-missing");

        Bundle finalBundle = new Bundle();
        finalBundle.addEntry().setResource(finalObs);

        //when
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(finalBundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/m1")).thenReturn("m1");
        ReflectionTestUtils.invokeMethod(patientService, "fillMissingAncVisitNoFromFinalObservations", memberEpisodeMap, null);

        //then
        Assertions.assertEquals(4, piWithValue.getAncVisitNo());
        Assertions.assertEquals(7, piMissing.getAncVisitNo());
    }

    @Test
    void fillMissingAncVisitNoFromFinalObservations_oneFhirCallPerMemberWhenMultipleEpisodesMissing() {
        PregnancyInfo piA = new PregnancyInfo();
        piA.setPregnancyEpisodeId("ea");
        PregnancyInfo piB = new PregnancyInfo();
        piB.setPregnancyEpisodeId("eb");
        String memberId = "mem-multi";
        Map<String, Map<String, PregnancyInfo>> memberEpisodeMap = new java.util.HashMap<>();
        Map<String, PregnancyInfo> episodes = new java.util.HashMap<>();
        episodes.put("ea", piA);
        episodes.put("eb", piB);
        memberEpisodeMap.put(memberId, episodes);

        Observation obsA = new Observation();
        obsA.setCode(new CodeableConcept().setText(Constants.ANC_VISIT_NUMBER));
        obsA.setValue(new IntegerType(1));
        obsA.setStatus(Observation.ObservationStatus.FINAL);
        obsA.getEffectiveDateTimeType().setValue(new Date(1_000_000L));
        obsA.addPerformer().setReference("RelatedPerson/" + memberId);
        obsA.addIdentifier().setSystem(FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL).setValue("ea");

        Observation obsB = new Observation();
        obsB.setCode(new CodeableConcept().setText(Constants.ANC_VISIT_NUMBER));
        obsB.setValue(new IntegerType(2));
        obsB.setStatus(Observation.ObservationStatus.FINAL);
        obsB.getEffectiveDateTimeType().setValue(new Date(2_000_000L));
        obsB.addPerformer().setReference("RelatedPerson/" + memberId);
        obsB.addIdentifier().setSystem(FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL).setValue("eb");

        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(obsA);
        bundle.addEntry().setResource(obsB);

        when(restApiUtil.getBatchRequest(argThat(url -> url.contains("RelatedPerson/" + memberId) && url.contains("_count=10"))))
                .thenReturn(bundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/" + memberId)).thenReturn(memberId);

        ReflectionTestUtils.invokeMethod(patientService, "fillMissingAncVisitNoFromFinalObservations", memberEpisodeMap, null);

        Assertions.assertEquals(1, piA.getAncVisitNo());
        Assertions.assertEquals(2, piB.getAncVisitNo());
        verify(restApiUtil, times(1)).getBatchRequestForCurrentUser(argThat(url -> url.contains("RelatedPerson/" + memberId)));
    }

    /**
     * Regression guard for UHIS read-timeout on bulk pregnancy vitals. The FINAL ANC_VISIT_NUMBER backfill
     * is now batched across members (chunked {@code performer=RelatedPerson/a,RelatedPerson/b,...} search)
     * so {@link PatientServiceImpl#getPregnancyInfoFromPatientVitals} issues a SINGLE FHIR call for the
     * whole batch regardless of member/episode count, not one per member.
     */
    @Test
    void getPregnancyInfoFromPatientVitals_issuesSingleBatchedFinalAncSearchAcrossAllMembers_timeoutRegression() {
        String m1 = "bulk-preg-m1";
        String m2 = "bulk-preg-m2";
        when(fhirUtils.getIdFromReference(anyString())).thenAnswer(invocation -> {
            String ref = invocation.getArgument(0);
            int slash = ref.lastIndexOf('/');
            return slash >= 0 ? ref.substring(slash + 1) : ref;
        });

        Observation lmpM1a = new Observation();
        lmpM1a.setStatus(Observation.ObservationStatus.PRELIMINARY);
        lmpM1a.setCode(new CodeableConcept().setText(Constants.LAST_MENSTRUAL_PERIOD));
        lmpM1a.setValue(new DateTimeType(new Date(100_000L)));
        lmpM1a.addPerformer().setReference("RelatedPerson/" + m1);
        lmpM1a.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.PATIENT_VITAL_INFORMATION);
        lmpM1a.addIdentifier().setSystem(FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL).setValue("ep-m1-a");

        Observation lmpM1b = new Observation();
        lmpM1b.setStatus(Observation.ObservationStatus.PRELIMINARY);
        lmpM1b.setCode(new CodeableConcept().setText(Constants.LAST_MENSTRUAL_PERIOD));
        lmpM1b.setValue(new DateTimeType(new Date(200_000L)));
        lmpM1b.addPerformer().setReference("RelatedPerson/" + m1);
        lmpM1b.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.PATIENT_VITAL_INFORMATION);
        lmpM1b.addIdentifier().setSystem(FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL).setValue("ep-m1-b");

        Observation lmpM2a = new Observation();
        lmpM2a.setStatus(Observation.ObservationStatus.PRELIMINARY);
        lmpM2a.setCode(new CodeableConcept().setText(Constants.LAST_MENSTRUAL_PERIOD));
        lmpM2a.setValue(new DateTimeType(new Date(300_000L)));
        lmpM2a.addPerformer().setReference("RelatedPerson/" + m2);
        lmpM2a.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.PATIENT_VITAL_INFORMATION);
        lmpM2a.addIdentifier().setSystem(FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL).setValue("ep-m2-a");

        Observation lmpM2b = new Observation();
        lmpM2b.setStatus(Observation.ObservationStatus.PRELIMINARY);
        lmpM2b.setCode(new CodeableConcept().setText(Constants.LAST_MENSTRUAL_PERIOD));
        lmpM2b.setValue(new DateTimeType(new Date(400_000L)));
        lmpM2b.addPerformer().setReference("RelatedPerson/" + m2);
        lmpM2b.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.PATIENT_VITAL_INFORMATION);
        lmpM2b.addIdentifier().setSystem(FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL).setValue("ep-m2-b");

        Bundle vitalBundle = new Bundle();
        vitalBundle.addEntry().setResource(lmpM1a);
        vitalBundle.addEntry().setResource(lmpM1b);
        vitalBundle.addEntry().setResource(lmpM2a);
        vitalBundle.addEntry().setResource(lmpM2b);

        String performers = "RelatedPerson/" + m1 + ",RelatedPerson/" + m2;
        String encounterUrl = String.format(Constants.ANC_ENCOUNTER_QUERY,
                FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL,
                Constants.ANC,
                performers);

        // Base pull is now two steps: resolve the members' RMNCH encounters, then fetch
        // PatientVitalInformation observations scoped to just those encounters.
        String rmnchEncM1Id = "rmnch-enc-" + m1;
        String rmnchEncM2Id = "rmnch-enc-" + m2;
        Encounter rmnchEncM1 = new Encounter();
        rmnchEncM1.setId("Encounter/" + rmnchEncM1Id);
        Encounter rmnchEncM2 = new Encounter();
        rmnchEncM2.setId("Encounter/" + rmnchEncM2Id);
        Bundle rmnchEncounterBundle = new Bundle();
        rmnchEncounterBundle.addEntry().setResource(rmnchEncM1);
        rmnchEncounterBundle.addEntry().setResource(rmnchEncM2);

        when(restApiUtil.getBatchRequest(argThat(url -> url != null
                && url.startsWith("Encounter?identifier=")
                && url.contains(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL + "|" + Constants.ANC)
                && url.contains("participant=" + performers))))
                .thenReturn(rmnchEncounterBundle);
        when(restApiUtil.getBatchRequest(argThat(url -> url != null
                && url.startsWith("Observation?identifier=" + FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL
                        + "|" + Constants.PATIENT_VITAL_INFORMATION)
                && url.contains("encounter=")
                && url.contains(rmnchEncM1Id)
                && url.contains(rmnchEncM2Id))))
                .thenReturn(vitalBundle);

        // Single batched FINAL backfill URL: performers list + _count = chunkSize(=2) * 10.
        // Iteration order over the internal HashMap of members is not insertion-order guaranteed, so
        // match both possible orderings ("a,b" or "b,a") instead of requiring an exact URL string.
        String batchedFinalUrlBody = String.format(Constants.PATIENT_BASIC_DETAILS_FINAL_PARAMS,
                FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL,
                Constants.PATIENT_VITAL_INFORMATION,
                Constants.ANC_VISIT_NUMBER,
                "") + "&_count=20";

        Observation finalM1a = new Observation();
        finalM1a.setCode(new CodeableConcept().setText(Constants.ANC_VISIT_NUMBER));
        finalM1a.setValue(new IntegerType(101));
        finalM1a.setStatus(Observation.ObservationStatus.FINAL);
        finalM1a.getEffectiveDateTimeType().setValue(new Date(500_000L));
        finalM1a.addPerformer().setReference("RelatedPerson/" + m1);
        finalM1a.addIdentifier().setSystem(FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL).setValue("ep-m1-a");

        Observation finalM1b = new Observation();
        finalM1b.setCode(new CodeableConcept().setText(Constants.ANC_VISIT_NUMBER));
        finalM1b.setValue(new IntegerType(102));
        finalM1b.setStatus(Observation.ObservationStatus.FINAL);
        finalM1b.getEffectiveDateTimeType().setValue(new Date(600_000L));
        finalM1b.addPerformer().setReference("RelatedPerson/" + m1);
        finalM1b.addIdentifier().setSystem(FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL).setValue("ep-m1-b");

        Observation finalM2a = new Observation();
        finalM2a.setCode(new CodeableConcept().setText(Constants.ANC_VISIT_NUMBER));
        finalM2a.setValue(new IntegerType(201));
        finalM2a.setStatus(Observation.ObservationStatus.FINAL);
        finalM2a.getEffectiveDateTimeType().setValue(new Date(700_000L));
        finalM2a.addPerformer().setReference("RelatedPerson/" + m2);
        finalM2a.addIdentifier().setSystem(FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL).setValue("ep-m2-a");

        Observation finalM2b = new Observation();
        finalM2b.setCode(new CodeableConcept().setText(Constants.ANC_VISIT_NUMBER));
        finalM2b.setValue(new IntegerType(202));
        finalM2b.setStatus(Observation.ObservationStatus.FINAL);
        finalM2b.getEffectiveDateTimeType().setValue(new Date(800_000L));
        finalM2b.addPerformer().setReference("RelatedPerson/" + m2);
        finalM2b.addIdentifier().setSystem(FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL).setValue("ep-m2-b");

        Bundle batchedFinalBundle = new Bundle();
        batchedFinalBundle.addEntry().setResource(finalM1a);
        batchedFinalBundle.addEntry().setResource(finalM1b);
        batchedFinalBundle.addEntry().setResource(finalM2a);
        batchedFinalBundle.addEntry().setResource(finalM2b);

        when(restApiUtil.getBatchRequest(encounterUrl)).thenReturn(new Bundle());
        when(restApiUtil.getBatchRequest(argThat(url -> url != null
                && url.contains("code:text=" + Constants.ANC_VISIT_NUMBER)
                && url.contains("status=final")
                && url.contains("RelatedPerson/" + m1)
                && url.contains("RelatedPerson/" + m2)
                && url.contains("&_count=20"))))
                .thenReturn(batchedFinalBundle);

        Map<String, List<PregnancyInfo>> result = patientService.getPregnancyInfoFromPatientVitals(List.of(m1, m2));

        PregnancyInfo piM1a = null;
        PregnancyInfo piM1b = null;
        PregnancyInfo piM2a = null;
        PregnancyInfo piM2b = null;
        for (PregnancyInfo pi : result.get(m1)) {
            if ("ep-m1-a".equals(pi.getPregnancyEpisodeId())) {
                piM1a = pi;
            } else if ("ep-m1-b".equals(pi.getPregnancyEpisodeId())) {
                piM1b = pi;
            }
        }
        for (PregnancyInfo pi : result.get(m2)) {
            if ("ep-m2-a".equals(pi.getPregnancyEpisodeId())) {
                piM2a = pi;
            } else if ("ep-m2-b".equals(pi.getPregnancyEpisodeId())) {
                piM2b = pi;
            }
        }
        Assertions.assertNotNull(piM1a);
        Assertions.assertNotNull(piM1b);
        Assertions.assertNotNull(piM2a);
        Assertions.assertNotNull(piM2b);
        Assertions.assertEquals(101, piM1a.getAncVisitNo());
        Assertions.assertEquals(102, piM1b.getAncVisitNo());
        Assertions.assertEquals(201, piM2a.getAncVisitNo());
        Assertions.assertEquals(202, piM2b.getAncVisitNo());

        // Exactly ONE batched FINAL backfill request for both members combined, carrying
        // both performer refs in a single URL (batchedFinalUrlBody is retained for readability of
        // the expected URL shape even though the exact performer ordering is matched via argThat).
        Assertions.assertNotNull(batchedFinalUrlBody);
        verify(restApiUtil, times(1)).getBatchRequestForCurrentUser(argThat(url ->
                url.contains("status=final")
                        && url.contains("code:text=" + Constants.ANC_VISIT_NUMBER)
                        && url.contains("RelatedPerson/" + m1)
                        && url.contains("RelatedPerson/" + m2)));
    }

    /**
     * More than one encounter chunk (&gt;25 RMNCH encounters) drives
     * {@code getRmnchPatientVitalObservations} down its bounded-concurrency parallel wave - the
     * single-chunk fast path is already covered by
     * {@link #getPregnancyInfoFromPatientVitals_issuesSingleBatchedFinalAncSearchAcrossAllMembers_timeoutRegression()}.
     * Also asserts the client-side {@code isPreliminaryObservation} filter keeps only preliminary vitals
     * (the non-preliminary observation below is dropped).
     */
    @Test
    void getPregnancyInfoFromPatientVitals_parallelFetchAcrossMultipleEncounterChunks() {
        String m1 = "parallel-preg-m1";
        when(fhirUtils.getIdFromReference(anyString())).thenAnswer(invocation -> {
            String ref = invocation.getArgument(0);
            int slash = ref.lastIndexOf('/');
            return slash >= 0 ? ref.substring(slash + 1) : ref;
        });

        // Default empty FHIR responses; encounter and vitals stubs below override matching URLs.
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(new Bundle());

        // 26 RMNCH encounters -> 2 chunks (25 + 1) -> exercises the parallel wave, not the size==1 fast path.
        Bundle rmnchEncounterBundle = new Bundle();
        for (int i = 0; i < 26; i++) {
            Encounter enc = new Encounter();
            enc.setId("Encounter/rmnch-enc-" + i);
            rmnchEncounterBundle.addEntry().setResource(enc);
        }
        when(restApiUtil.getBatchRequest(argThat(url -> url != null
                && url.startsWith("Encounter?identifier=")
                && url.contains("participant=RelatedPerson/" + m1))))
                .thenReturn(rmnchEncounterBundle);

        Observation lmp = new Observation();
        lmp.setStatus(Observation.ObservationStatus.PRELIMINARY);
        lmp.setCode(new CodeableConcept().setText(Constants.LAST_MENSTRUAL_PERIOD));
        lmp.setValue(new DateTimeType(new Date(100_000L)));
        lmp.addPerformer().setReference("RelatedPerson/" + m1);
        lmp.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.PATIENT_VITAL_INFORMATION);
        lmp.addIdentifier().setSystem(FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL).setValue("ep-1");
        Observation nonPreliminary = new Observation();
        nonPreliminary.setStatus(Observation.ObservationStatus.FINAL);
        nonPreliminary.setCode(new CodeableConcept().setText(Constants.LAST_MENSTRUAL_PERIOD));
        nonPreliminary.addPerformer().setReference("RelatedPerson/" + m1);
        nonPreliminary.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.PATIENT_VITAL_INFORMATION);
        Bundle vitalBundle = new Bundle();
        vitalBundle.addEntry().setResource(lmp);
        vitalBundle.addEntry().setResource(nonPreliminary);
        when(restApiUtil.getBatchRequest(argThat(url -> url != null
                && url.startsWith("Observation?identifier=" + FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL
                        + "|" + Constants.PATIENT_VITAL_INFORMATION)
                && url.contains("encounter="))))
                .thenReturn(vitalBundle);

        Map<String, List<PregnancyInfo>> result = patientService.getPregnancyInfoFromPatientVitals(List.of(m1));

        Assertions.assertNotNull(result.get(m1));
        Assertions.assertEquals(1, result.get(m1).size());
        Assertions.assertEquals("ep-1", result.get(m1).getFirst().getPregnancyEpisodeId());
    }

    @Test
    void validateIdentifier() {
        Bundle bundle = new Bundle();
        bundle.setTotal(1);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);

        Assertions.assertTrue(patientService.validateIdentifier("http://mdtlabs.com/patient-qr-code", "QR-123"));
        Assertions.assertFalse(patientService.validateIdentifier(null, "QR-123"));
        Assertions.assertFalse(patientService.validateIdentifier("http://mdtlabs.com/patient-qr-code", " "));
    }

    private static final String NUDGE_NATIONAL_ID = "0231512034931";

    private RelatedPerson nudgeMember(String id, String nationalId, String registered) {
        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.setId(id);
        relatedPerson.setActive(true);
        relatedPerson.addName().setText("Tetrra Rao");
        relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID).setValue(nationalId);
        if (Objects.nonNull(registered)) {
            relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_REGISTERED_SYSTEM_URL).setValue(registered);
        }
        return relatedPerson;
    }

    private Bundle nudgeBundle(RelatedPerson... relatedPersons) {
        Bundle bundle = new Bundle();
        for (RelatedPerson relatedPerson : relatedPersons) {
            bundle.addEntry().setResource(relatedPerson);
        }
        return bundle;
    }

    private BioDataDTO nudgeBioData(String nationalId) {
        BioDataDTO bioData = new BioDataDTO();
        bioData.setFullName("Tetrra Rao");
        bioData.setPhoneNumber("01349434694");
        bioData.setIdentityValue(nationalId);
        return bioData;
    }

    private void stubNudgeConverter() {
        when(searchPersonDetailsConverter.convertToPatientDetails(any(RelatedPerson.class), any(PatientDetailsDTO.class)))
                .thenAnswer(invocation -> {
                    PatientDetailsDTO details = new PatientDetailsDTO();
                    details.setId(invocation.<RelatedPerson>getArgument(0).getIdPart());
                    return details;
                });
    }

    @Test
    void validateDuplicateNudge_searchesNationalIdInCurrentDistrictOnly() {
        doReturn(new Bundle()).when(restApiUtil).getBatchRequestForCurrentUser(anyString());

        Assertions.assertNull(patientService.validateDuplicateNudge(nudgeBioData(" " + NUDGE_NATIONAL_ID + " "), null));
        verify(restApiUtil).getBatchRequestForCurrentUser(String.format(Constants.GET_RELATED_PERSON_BY_IDENTIFIER_COUNT,
                FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID, NUDGE_NATIONAL_ID));
        // name + phone are no longer matched, so there is no phone lookup
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(
                "RelatedPerson?phone-search:exact=01349434694&active=true&_count=50");
        // UHIS-3529: never the cross-partition (_ALL) read
        verify(restApiUtil, never()).getBatchRequest(anyString());
    }

    @Test
    void validateDuplicateNudge_whenReferredMemberMatches_returnsIt() {
        doReturn(nudgeBundle(nudgeMember("11", NUDGE_NATIONAL_ID, null)))
                .when(restApiUtil).getBatchRequestForCurrentUser(anyString());
        stubNudgeConverter();

        PatientDetailsDTO result = patientService.validateDuplicateNudge(nudgeBioData(NUDGE_NATIONAL_ID), "99");

        Assertions.assertNotNull(result);
        Assertions.assertEquals("11", result.getId());
    }

    @Test
    void validateDuplicateNudge_whenEnrolledAndReferredMatch_returnsEnrolled() {
        doReturn(nudgeBundle(
                nudgeMember("11", NUDGE_NATIONAL_ID, "false"),
                nudgeMember("12", NUDGE_NATIONAL_ID, null),
                nudgeMember("13", NUDGE_NATIONAL_ID, "true")))
                .when(restApiUtil).getBatchRequestForCurrentUser(anyString());
        stubNudgeConverter();

        PatientDetailsDTO result = patientService.validateDuplicateNudge(nudgeBioData(NUDGE_NATIONAL_ID), "99");

        Assertions.assertEquals("13", result.getId());
    }

    @Test
    void validateDuplicateNudge_whenOnlyReferredMatch_returnsFirstReferred() {
        doReturn(nudgeBundle(
                nudgeMember("11", NUDGE_NATIONAL_ID, null),
                nudgeMember("12", NUDGE_NATIONAL_ID, "false")))
                .when(restApiUtil).getBatchRequestForCurrentUser(anyString());
        stubNudgeConverter();

        PatientDetailsDTO result = patientService.validateDuplicateNudge(nudgeBioData(NUDGE_NATIONAL_ID), "99");

        Assertions.assertEquals("11", result.getId());
    }

    @Test
    void validateDuplicateNudge_skipsTheMemberBeingRegistered() {
        doReturn(nudgeBundle(
                nudgeMember("13", NUDGE_NATIONAL_ID, "true"),
                nudgeMember("11", NUDGE_NATIONAL_ID, null)))
                .when(restApiUtil).getBatchRequestForCurrentUser(anyString());
        stubNudgeConverter();

        Assertions.assertEquals("11",
                patientService.validateDuplicateNudge(nudgeBioData(NUDGE_NATIONAL_ID), "13").getId());
    }

    @Test
    void validateDuplicateNudge_whenOnlyTheMemberItselfMatches_returnsNull() {
        doReturn(nudgeBundle(nudgeMember("11", NUDGE_NATIONAL_ID, "true")))
                .when(restApiUtil).getBatchRequestForCurrentUser(anyString());

        Assertions.assertNull(patientService.validateDuplicateNudge(nudgeBioData(NUDGE_NATIONAL_ID), "11"));
    }

    @Test
    void validateDuplicateNudge_whenNameAndPhoneMatchWithoutNationalId_returnsNull() {
        RelatedPerson samePhone = nudgeMember("11", "9999999999", "true");
        samePhone.addTelecom().setValue("01349434694");
        doReturn(nudgeBundle(samePhone)).when(restApiUtil).getBatchRequestForCurrentUser(anyString());

        Assertions.assertNull(patientService.validateDuplicateNudge(nudgeBioData(NUDGE_NATIONAL_ID), null));
        Assertions.assertNull(patientService.validateDuplicateNudge(nudgeBioData(null), null));
    }

    @Test
    void validateDuplicateNudge_whenInactive_returnsNull() {
        RelatedPerson inactive = nudgeMember("11", NUDGE_NATIONAL_ID, "true");
        inactive.setActive(false);
        doReturn(nudgeBundle(inactive)).when(restApiUtil).getBatchRequestForCurrentUser(anyString());

        Assertions.assertNull(patientService.validateDuplicateNudge(nudgeBioData(NUDGE_NATIONAL_ID), null));
    }

    @Test
    void validateDuplicateNudge_whenNationalIdBlank_returnsNullWithoutSearch() {
        Assertions.assertNull(patientService.validateDuplicateNudge(nudgeBioData(" "), "11"));
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(anyString());
    }

    @Test
    void validateDuplicateNudge_whenBioDataNull_Throws_Exception() {
        Assertions.assertThrows(DataNotAcceptableException.class, () -> patientService.validateDuplicateNudge(null, "11"));
        verify(restApiUtil, never()).getBatchRequest(anyString());
    }

    @Test
    void appendEnrollmentFilter_returnsUrlWhenFilterRequestIsNull() {
        String baseUrl = "RelatedPerson?active=true";

        String result = ReflectionTestUtils.invokeMethod(patientService, "appendEnrollmentFilter", baseUrl, null);

        Assertions.assertEquals(baseUrl, result);
    }

    @Test
    void appendEnrollmentFilter_returnsUrlWhenRegistrationDateIsUnknown() {
        PatientFilterRequestDTO filterRequest = new PatientFilterRequestDTO();
        filterRequest.setRegistrationDate("invalid-range");
        String baseUrl = "RelatedPerson?active=true";

        String result = ReflectionTestUtils.invokeMethod(patientService, "appendEnrollmentFilter", baseUrl, filterRequest);

        Assertions.assertEquals(baseUrl, result);
    }

    @Test
    void appendEnrollmentFilter_appendsTodayEnrollmentRange() {
        PatientFilterRequestDTO filterRequest = new PatientFilterRequestDTO();
        filterRequest.setRegistrationDate(Constants.TODAY);
        String baseUrl = "RelatedPerson?active=true";
        LocalDate today = OffsetDateTime.now(ZoneOffset.UTC).toLocalDate();

        String result = ReflectionTestUtils.invokeMethod(patientService, "appendEnrollmentFilter", baseUrl, filterRequest);

        Assertions.assertTrue(result.contains(Constants.PATIENT_ENROLLMENT_AT + "ge" + today));
        Assertions.assertTrue(result.contains(Constants.PATIENT_ENROLLMENT_AT + "le" + today));
    }

    @Test
    void appendEnrollmentFilter_appendsCustomRegistrationDateRange() {
        PatientFilterRequestDTO filterRequest = new PatientFilterRequestDTO();
        Map<String, Date> customRegistrationDate = new HashMap<>();
        customRegistrationDate.put(Constants.START_DATE,
                Date.from(LocalDate.of(2024, 1, 1).atStartOfDay(ZoneOffset.UTC).toInstant()));
        customRegistrationDate.put(Constants.END_DATE,
                Date.from(LocalDate.of(2024, 1, 31).atStartOfDay(ZoneOffset.UTC).toInstant()));
        filterRequest.setCustomRegistrationDate(customRegistrationDate);
        String baseUrl = "RelatedPerson?active=true";

        String result = ReflectionTestUtils.invokeMethod(patientService, "appendEnrollmentFilter", baseUrl, filterRequest);

        Assertions.assertTrue(result.contains(Constants.PATIENT_ENROLLMENT_AT + "ge2024-01-01"));
        Assertions.assertTrue(result.contains(Constants.PATIENT_ENROLLMENT_AT + "le2024-01-31"));
    }

    @Test
    void appendEnrollmentFilter_returnsUrlWhenCustomRegistrationDateIsIncomplete() {
        PatientFilterRequestDTO filterRequest = new PatientFilterRequestDTO();
        filterRequest.setCustomRegistrationDate(new HashMap<>());
        String baseUrl = "RelatedPerson?active=true";

        String result = ReflectionTestUtils.invokeMethod(patientService, "appendEnrollmentFilter", baseUrl, filterRequest);

        Assertions.assertEquals(baseUrl, result);
    }

    @Test
    void appendHealthConditionFilter_returnsUrlWhenFilterRequestIsNull() {
        String baseUrl = "RelatedPerson?active=true";

        String result = ReflectionTestUtils.invokeMethod(patientService, "appendHealthConditionFilter", baseUrl, null);

        Assertions.assertEquals(baseUrl, result);
    }

    @Test
    void appendHealthConditionFilter_returnsUrlWhenHealthConditionIsNull() {
        PatientFilterRequestDTO filterRequest = new PatientFilterRequestDTO();
        String baseUrl = "RelatedPerson?active=true";

        String result = ReflectionTestUtils.invokeMethod(patientService, "appendHealthConditionFilter", baseUrl, filterRequest);

        Assertions.assertEquals(baseUrl, result);
    }

    @Test
    void appendHealthConditionFilter_returnsUrlWhenHealthConditionIsUnknown() {
        PatientFilterRequestDTO filterRequest = new PatientFilterRequestDTO();
        filterRequest.setHealthCondition("unknown");
        String baseUrl = "RelatedPerson?active=true";

        String result = ReflectionTestUtils.invokeMethod(patientService, "appendHealthConditionFilter", baseUrl, filterRequest);

        Assertions.assertEquals(baseUrl, result);
    }

    @Test
    void appendHealthConditionFilter_appendsDiabetesActiveDiagnosisClause() {
        PatientFilterRequestDTO filterRequest = new PatientFilterRequestDTO();
        filterRequest.setHealthCondition(Constants.DIABETES_LOWERCASE);
        String baseUrl = "RelatedPerson?active=true";

        String result = ReflectionTestUtils.invokeMethod(patientService, "appendHealthConditionFilter", baseUrl, filterRequest);

        Assertions.assertEquals(baseUrl + Constants.HAS_CONDITION_ACTIVE_DIAGNOSIS
                + FhirIdentifierConstants.PATIENT_STATUS_DIAGNOSIS_SYSTEM_URL
                + Constants.VERTICAL_BAR + Constants.DIABETES, result);
    }

    @Test
    void appendHealthConditionFilter_appendsHypertensionActiveDiagnosisClause() {
        PatientFilterRequestDTO filterRequest = new PatientFilterRequestDTO();
        filterRequest.setHealthCondition(Constants.HYPERTENSION_LOWERCASE);
        String baseUrl = "RelatedPerson?active=true";

        String result = ReflectionTestUtils.invokeMethod(patientService, "appendHealthConditionFilter", baseUrl, filterRequest);

        Assertions.assertEquals(baseUrl + Constants.HAS_CONDITION_ACTIVE_DIAGNOSIS
                + FhirIdentifierConstants.PATIENT_STATUS_DIAGNOSIS_SYSTEM_URL
                + Constants.VERTICAL_BAR + Constants.HYPERTENSION, result);
    }

    @Test
    void appendHealthConditionFilter_appendsBothActiveDiagnosisClauses() {
        PatientFilterRequestDTO filterRequest = new PatientFilterRequestDTO();
        filterRequest.setHealthCondition(Constants.BOTH_LOWERCASE);
        String baseUrl = "RelatedPerson?active=true";

        String result = ReflectionTestUtils.invokeMethod(patientService, "appendHealthConditionFilter", baseUrl, filterRequest);

        Assertions.assertTrue(result.contains(Constants.HAS_CONDITION_ACTIVE_DIAGNOSIS
                + FhirIdentifierConstants.PATIENT_STATUS_DIAGNOSIS_SYSTEM_URL
                + Constants.VERTICAL_BAR + Constants.DIABETES));
        Assertions.assertTrue(result.contains(Constants.HAS_CONDITION_ACTIVE_DIAGNOSIS
                + FhirIdentifierConstants.PATIENT_STATUS_DIAGNOSIS_SYSTEM_URL
                + Constants.VERTICAL_BAR + Constants.HYPERTENSION));
    }

    @Test
    void getPatientList_appliesActiveDiagnosisHasClauseForHealthCondition() {
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        PatientFilterRequestDTO filterRequest = new PatientFilterRequestDTO();
        filterRequest.setHealthCondition(Constants.HYPERTENSION_LOWERCASE);
        patientRequestDTO.setPatientFilter(filterRequest);

        Patient patient = TestDataProvider.getPatient();
        Bundle patientBundle = new Bundle();
        patientBundle.addEntry().setResource(patient);
        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.contains(
                Constants.HAS_CONDITION_ACTIVE_DIAGNOSIS + FhirIdentifierConstants.PATIENT_STATUS_DIAGNOSIS_SYSTEM_URL
                        + Constants.VERTICAL_BAR + Constants.HYPERTENSION))))
                .thenReturn(patientBundle);
        when(fhirMapper.toPatient(any(), any())).thenReturn(TestDataProvider.getPatientDTO());

        Map<String, Object> response = patientService.getPatientList(patientRequestDTO);

        List<PatientDTO> patientList = (List<PatientDTO>) response.get(Constants.PATIENT_LIST);
        Assertions.assertEquals(1, patientList.size());
    }

    @Test
    void buildLightweightAssessmentHistory_buildsBaseItemFieldsWithoutAnyFhirCall() {
        org.mockito.Mockito.lenient().when(fhirUtils.getIdFromReference(anyString()))
                .thenAnswer(invocation -> ((String) invocation.getArgument(0)).substring(
                        ((String) invocation.getArgument(0)).lastIndexOf('/') + 1));
        Date visitDate = new Date();
        Encounter encounter = new Encounter();
        encounter.setId("Encounter/900");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue("ncd");
        encounter.setPeriod(new Period().setStart(visitDate));
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/rp1"));
        encounter.addParticipant().setIndividual(new Reference("Practitioner/po1"));
        encounter.addExtension(FhirIdentifierConstants.ASSESSMENT_CUSTOM_STATUS_EXTENSION_URL,
                new StringType("GLASSES_SOLD"));
        ServiceRequest activeReferral = new ServiceRequest();
        activeReferral.setStatus(ServiceRequest.ServiceRequestStatus.ACTIVE);
        activeReferral.setEncounter(new Reference("Encounter/900"));
        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(encounter);
        bundle.addEntry().setResource(activeReferral);

        List<AssessmentHistoryItemDTO> items = patientService.buildLightweightAssessmentHistory(bundle);

        Assertions.assertEquals(1, items.size());
        AssessmentHistoryItemDTO item = items.getFirst();
        Assertions.assertEquals("900", item.getEncounterId());
        Assertions.assertEquals("rp1", item.getHouseholdMemberId());
        Assertions.assertEquals("po1", item.getPractitionerId());
        Assertions.assertEquals("ncd", item.getServiceProvided());
        Assertions.assertEquals(visitDate, item.getVisitDate());
        Assertions.assertEquals(List.of("GLASSES_SOLD"), item.getCustomStatus());
        Assertions.assertEquals(Constants.REFERRED, item.getReferralStatus());
        // None of the per-page enrichment (observations/conditions, facilities, follow-ups, immunizations)
        // may run: that is the whole point of the lightweight variant.
        org.mockito.Mockito.verifyNoInteractions(restApiUtil);
    }

    @Test
    void buildLightweightAssessmentHistory_nullOrEmptyBundle_returnsEmpty() {
        Assertions.assertTrue(patientService.buildLightweightAssessmentHistory(null).isEmpty());
        Assertions.assertTrue(patientService.buildLightweightAssessmentHistory(new Bundle()).isEmpty());
    }

    @Test
    void getMemberAssessmentHistory_byVillageIdsAndPractitionerId_includesPractitionerParticipantInUrl() {
        RequestDTO request = new RequestDTO();
        request.setVillageIds(List.of("312"));
        request.setPractitionerId("496426");
        request.setSkip(0);
        request.setLimit(10);

        ArgumentCaptor<String> urlCaptor = ArgumentCaptor.forClass(String.class);
        when(restApiUtil.getBatchRequest(urlCaptor.capture())).thenReturn(new Bundle());

        patientService.getMemberAssessmentHistory(request);

        String url = urlCaptor.getValue();
        Assertions.assertTrue(url.contains("identifier="));
        Assertions.assertTrue(url.contains("village-id"));
        Assertions.assertTrue(url.contains("312"));
        Assertions.assertTrue(url.contains("participant=Practitioner/496426"));
    }

    @Test
    void getMemberAssessmentHistory_practitionerIdOnly_usesPractitionerBaseQuery() {
        RequestDTO request = new RequestDTO();
        request.setPractitionerId("496426");
        request.setSkip(0);
        request.setLimit(10);

        ArgumentCaptor<String> urlCaptor = ArgumentCaptor.forClass(String.class);
        when(restApiUtil.getBatchRequest(urlCaptor.capture())).thenReturn(new Bundle());

        patientService.getMemberAssessmentHistory(request);

        String url = urlCaptor.getValue();
        Assertions.assertTrue(url.startsWith("Encounter?participant=Practitioner/496426"));
        Assertions.assertFalse(url.contains("RelatedPerson/"));
    }

    @Test
    void getMemberAssessmentHistory_byMemberIds_buildsMultiParticipantUrl() {
        RequestDTO request = new RequestDTO();
        request.setMemberIds(List.of("1001", "1002"));
        request.setSkip(0);
        request.setLimit(10);

        ArgumentCaptor<String> urlCaptor = ArgumentCaptor.forClass(String.class);
        when(restApiUtil.getBatchRequest(urlCaptor.capture())).thenReturn(new Bundle());

        patientService.getMemberAssessmentHistory(request);

        String url = urlCaptor.getValue();
        Assertions.assertTrue(url.contains("participant=RelatedPerson/1001,RelatedPerson/1002"));
        Assertions.assertFalse(url.contains("identifier="));
    }

    @Test
    void getMemberAssessmentHistory_appendsServiceProviderIncludeButNotObservationRevinclude() {
        RequestDTO request = new RequestDTO();
        request.setMemberIds(List.of("1001"));
        request.setSkip(0);
        request.setLimit(10);

        ArgumentCaptor<String> urlCaptor = ArgumentCaptor.forClass(String.class);
        when(restApiUtil.getBatchRequest(urlCaptor.capture())).thenReturn(new Bundle());

        patientService.getMemberAssessmentHistory(request);

        String url = urlCaptor.getValue();
        Assertions.assertTrue(url.contains("_include=Encounter:service-provider"));
        Assertions.assertFalse(url.contains("_revinclude=Observation:encounter"),
            "Observation revinclude was removed (UHIS-2428) since HAPI silently truncates it under load; "
                + "Observations must come from the dedicated backfill fetch instead.");
    }

    @Test
    void getMemberAssessmentHistory_memberIdsTakesPrecedenceOverVillageIds() {
        RequestDTO request = new RequestDTO();
        request.setMemberIds(List.of("2001"));
        request.setVillageIds(List.of("312"));
        request.setSkip(0);
        request.setLimit(10);

        ArgumentCaptor<String> urlCaptor = ArgumentCaptor.forClass(String.class);
        when(restApiUtil.getBatchRequest(urlCaptor.capture())).thenReturn(new Bundle());

        patientService.getMemberAssessmentHistory(request);

        String url = urlCaptor.getValue();
        Assertions.assertTrue(url.contains("RelatedPerson/2001"));
        Assertions.assertFalse(url.contains("village-id"));
    }

    @Test
    void getMemberAssessmentHistory_memberIdTakesPrecedenceOverMemberIds() {
        RequestDTO request = new RequestDTO();
        request.setMemberId("3001");
        request.setMemberIds(List.of("3002", "3003"));
        request.setSkip(0);
        request.setLimit(10);

        ArgumentCaptor<String> urlCaptor = ArgumentCaptor.forClass(String.class);
        when(restApiUtil.getBatchRequest(urlCaptor.capture())).thenReturn(new Bundle());

        patientService.getMemberAssessmentHistory(request);

        String url = urlCaptor.getValue();
        Assertions.assertTrue(url.contains("participant=RelatedPerson/3001"));
        Assertions.assertFalse(url.contains("RelatedPerson/3002"));
    }

    @Test
    void getMemberAssessmentHistory_shortPageDoesNotSkipConfirmingFhirCall() {
        // 26 memberIds > MEMBER_ASSESSMENT_MEMBER_BATCH_SIZE (25), so this splits into two
        // outer chunks (25 + 1) each independently paginated via fetchAllAssessmentHistoryPagesForParticipants.
        List<String> memberIds = IntStream.rangeClosed(1, 26)
                .mapToObj(i -> "40" + i)
                .toList();
        RequestDTO request = new RequestDTO();
        request.setMemberIds(memberIds);
        request.setSkip(0);
        request.setLimit(5);

        Encounter encounter1 = new Encounter();
        encounter1.setId("Encounter/700001");
        encounter1.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue("SCREENING");
        encounter1.addParticipant().setIndividual(new Reference("RelatedPerson/401"));

        Encounter encounter2 = new Encounter();
        encounter2.setId("Encounter/700002");
        encounter2.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue("SCREENING");
        encounter2.addParticipant().setIndividual(new Reference("RelatedPerson/402"));

        Bundle shortPageBundle = new Bundle();
        shortPageBundle.addEntry().setResource(encounter1);
        shortPageBundle.addEntry().setResource(encounter2);

        when(restApiUtil.getBatchRequest(anyString())).thenReturn(shortPageBundle, new Bundle());
        when(fhirUtils.getIdFromReference(anyString()))
                .thenAnswer(invocation -> {
                    String reference = invocation.getArgument(0);
                    return reference.substring(reference.lastIndexOf('/') + 1);
                });

        List<AssessmentHistoryItemDTO> result = patientService.getMemberAssessmentHistory(request);

        Assertions.assertEquals(2, result.size());
        // First chunk's page returns 2 items — fewer than pageLimit (5) — which does NOT prove
        // there's nothing after it (FHIR _count is a hint), so the loop must issue a confirming
        // skip=5 fetch, which comes back empty and stops it. The second chunk (1 leftover
        // memberId) gets the next stubbed (empty) response and stops immediately. 3 total calls:
        // 2 for the first chunk (short page + empty confirming page) + 1 for the second chunk.
        verify(restApiUtil, times(3)).getBatchRequestForCurrentUser(anyString());
    }

    @Test
    void getMemberAssessmentHistory_noScopeKeys_returnsEmptyWithoutFhirCall() {
        List<?> result = patientService.getMemberAssessmentHistory(new RequestDTO());
        Assertions.assertTrue(result.isEmpty());
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(anyString());
    }

    @Test
    void getMemberAssessmentHistory_mapsPractitionerIdFromEncounterParticipant() {
        RequestDTO request = new RequestDTO();
        request.setVillageIds(List.of("35"));
        request.setSkip(0);
        request.setLimit(10);

        Encounter encounter = new Encounter();
        encounter.setId("Encounter/500562");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue("CATARACT");
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/500556"));
        encounter.addParticipant().setIndividual(new Reference("Practitioner/496426"));

        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(encounter);

        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/500556")).thenReturn("500556");
        when(fhirUtils.getIdFromReference("Practitioner/496426")).thenReturn("496426");

        List<AssessmentHistoryItemDTO> result = patientService.getMemberAssessmentHistory(request);

        Assertions.assertEquals(1, result.size());
        Assertions.assertEquals("500556", result.get(0).getHouseholdMemberId());
        Assertions.assertEquals("496426", result.get(0).getPractitionerId());
    }

    @Test
    void getMemberAssessmentHistory_mapsShasthyaShebikaIdFromEncounterIdentifier() {
        // UHIS-2557: return the SS (Shasthya Shebika) tagged on the Encounter at creation (UHIS-2556).
        RequestDTO request = new RequestDTO();
        request.setVillageIds(List.of("35"));
        request.setSkip(0);
        request.setLimit(10);

        Encounter encounter = new Encounter();
        encounter.setId("Encounter/500562");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue("CATARACT");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ASSESSMENT_SHASTHYA_SHEBIKA_ID_SYSTEM_URL).setValue("123");
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/500556"));

        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(encounter);

        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/500556")).thenReturn("500556");

        List<AssessmentHistoryItemDTO> result = patientService.getMemberAssessmentHistory(request);

        Assertions.assertEquals(1, result.size());
        Assertions.assertEquals("123", result.get(0).getShasthyaShebikaId());
    }

    @Test
    void getMemberAssessmentHistory_omitsShasthyaShebikaIdWhenEncounterHasNone() {
        // Backward compatibility: older assessments (or ones not created under a tagged SS) must
        // not surface a stale/fabricated value.
        RequestDTO request = new RequestDTO();
        request.setVillageIds(List.of("35"));
        request.setSkip(0);
        request.setLimit(10);

        Encounter encounter = new Encounter();
        encounter.setId("Encounter/500562");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue("CATARACT");
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/500556"));

        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(encounter);

        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/500556")).thenReturn("500556");

        List<AssessmentHistoryItemDTO> result = patientService.getMemberAssessmentHistory(request);

        Assertions.assertEquals(1, result.size());
        Assertions.assertNull(result.get(0).getShasthyaShebikaId());
    }

    @Test
    void getMemberAssessmentHistory_populatesObservationsForNcdEncounter() {
        RequestDTO request = new RequestDTO();
        request.setMemberId("500160");
        request.setSkip(0);
        request.setLimit(10);

        Encounter encounter = new Encounter();
        encounter.setId("Encounter/500175");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue(Constants.NCD);
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/500160"));
        encounter.addParticipant().setIndividual(new Reference("Practitioner/201675"));

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(encounter);
        encounterBundle.addEntry().setResource(buildBpObservation("500175", 190, 90));
        encounterBundle.addEntry().setResource(buildBgObservation("500175", 89, MetaCodeConstants.FBS));
        encounterBundle.addEntry().setResource(
                buildQuantityVitalObservation("500175", Constants.OBSERVATION_HEIGHT, 155));
        encounterBundle.addEntry().setResource(
                buildQuantityVitalObservation("500175", Constants.OBSERVATION_WEIGHT, 76));

        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Encounter?"))))
                .thenReturn(encounterBundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/500160")).thenReturn("500160");
        when(fhirUtils.getIdFromReference("Practitioner/201675")).thenReturn("201675");
        when(fhirUtils.getIdFromReference(argThat(ref -> ref != null && ref.contains("Encounter/500175")))).thenReturn("500175");
        stubSpiceConverterForVitals();

        List<AssessmentHistoryItemDTO> result = patientService.getMemberAssessmentHistory(request);

        Assertions.assertEquals(1, result.size());
        Map<String, String> observations = result.get(0).getObservations();
        Assertions.assertNotNull(observations);
        Assertions.assertEquals("190/90", observations.get(Constants.BP));
        Assertions.assertEquals("89", observations.get(Constants.BG));
        Assertions.assertEquals(MetaCodeConstants.FBS, observations.get(Constants.BG_TYPE));
        Assertions.assertEquals("155", observations.get(Constants.HEIGHT));
        Assertions.assertEquals("76", observations.get(Constants.WEIGHT));
        verify(restApiUtil, times(1)).getBatchRequestForCurrentUser(anyString());
    }

    @Test
    void getMemberAssessmentHistory_populatesSymptomsForNcdEncounterWithSignsObservation() {
        RequestDTO request = new RequestDTO();
        request.setMemberId("500160");
        request.setSkip(0);
        request.setLimit(10);

        Encounter encounter = new Encounter();
        encounter.setId("Encounter/500175");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue(Constants.NCD);
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/500160"));

        Observation signsObservation = new Observation();
        signsObservation.setStatus(Observation.ObservationStatus.FINAL);
        signsObservation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.SIGNS);
        signsObservation.setEncounter(new Reference("Encounter/500175"));
        Observation.ObservationComponentComponent headache = signsObservation.addComponent();
        headache.getCode().setText("unableToSpeakSlurredSpeech");
        Observation.ObservationComponentComponent dizziness = signsObservation.addComponent();
        dizziness.getCode().setText("palpitations");

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(encounter);
        encounterBundle.addEntry().setResource(buildBpObservation("500175", 190, 90));
        encounterBundle.addEntry().setResource(signsObservation);

        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Encounter?"))))
                .thenReturn(encounterBundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/500160")).thenReturn("500160");
        when(fhirUtils.getIdFromReference("Practitioner/201675")).thenReturn("201675");
        when(fhirUtils.getIdFromReference(argThat(ref -> ref != null && ref.contains("Encounter/500175")))).thenReturn("500175");
        when(symptomConverter.resolveSymptomDisplayName("unableToSpeakSlurredSpeech"))
                .thenReturn("Unable to speak, Slurred speech");
        when(symptomConverter.resolveSymptomDisplayName("palpitations"))
                .thenReturn("Palpitations (heart racing)");
        stubSpiceConverterForVitals();

        List<AssessmentHistoryItemDTO> result = patientService.getMemberAssessmentHistory(request);

        Assertions.assertEquals(1, result.size());
        Map<String, String> observations = result.get(0).getObservations();
        Assertions.assertNotNull(observations);
        Assertions.assertEquals("Unable to speak, Slurred speech, Palpitations (heart racing)",
                observations.get(Constants.ASSESSMENT_HISTORY_SYMPTOMS));
    }

    @Test
    void getMemberAssessmentHistory_populatesImmunizationForChildImmunizationEncounter() {
        RequestDTO request = new RequestDTO();
        request.setMemberId("500712");
        request.setSkip(0);
        request.setLimit(10);

        Encounter encounter = new Encounter();
        encounter.setId("Encounter/823151");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL)
                .setValue(Constants.CHILD_IMMUNIZATION);
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/500712"));
        encounter.addParticipant().setIndividual(new Reference("Practitioner/496426"));

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(encounter);

        Date vaccinatedDate = new Date();
        Immunization vaccinated = new Immunization();
        vaccinated.setId("Immunization/1");
        vaccinated.setStatus(Immunization.ImmunizationStatus.COMPLETED);
        vaccinated.setVaccineCode(new CodeableConcept().addCoding(new Coding().setCode("BCG")));
        vaccinated.setOccurrence(new DateTimeType(vaccinatedDate));
        vaccinated.setEncounter(new Reference("Encounter/823151"));

        Immunization missed = new Immunization();
        missed.setId("Immunization/2");
        missed.setStatus(Immunization.ImmunizationStatus.ENTEREDINERROR);
        missed.setVaccineCode(new CodeableConcept().addCoding(new Coding().setCode("OPV-1")));
        missed.setStatusReason(new CodeableConcept().addCoding(new Coding().setCode("Child was sick")));
        missed.setEncounter(new Reference("Encounter/823151"));

        Bundle immunizationBundle = new Bundle();
        immunizationBundle.addEntry().setResource(vaccinated);
        immunizationBundle.addEntry().setResource(missed);

        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Encounter?"))))
                .thenReturn(encounterBundle);
        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Immunization?encounter="))))
                .thenReturn(immunizationBundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/500712")).thenReturn("500712");
        when(fhirUtils.getIdFromReference("Practitioner/496426")).thenReturn("496426");
        when(fhirUtils.getIdFromReference(argThat(ref -> ref != null && ref.contains("Encounter/823151"))))
                .thenReturn("823151");

        List<AssessmentHistoryItemDTO> result = patientService.getMemberAssessmentHistory(request);

        Assertions.assertEquals(1, result.size());
        AssessmentHistoryItemDTO item = result.get(0);
        Assertions.assertNull(item.getObservations());
        Assertions.assertNotNull(item.getImmunization());
        Assertions.assertEquals(2, item.getImmunization().size());

        ChildVaccinationDTO vaccinatedEntry = item.getImmunization().stream()
                .filter(v -> "BCG".equals(v.getVaccineName())).findFirst().orElseThrow();
        Assertions.assertEquals(Constants.VACCINATED, vaccinatedEntry.getStatus());
        Assertions.assertEquals(vaccinatedDate, vaccinatedEntry.getVaccinatedDate());
        Assertions.assertNull(vaccinatedEntry.getReason());

        ChildVaccinationDTO missedEntry = item.getImmunization().stream()
                .filter(v -> "OPV-1".equals(v.getVaccineName())).findFirst().orElseThrow();
        Assertions.assertEquals(Constants.MISSED, missedEntry.getStatus());
        Assertions.assertNull(missedEntry.getVaccinatedDate());
        Assertions.assertEquals("Child was sick", missedEntry.getReason());

        verify(restApiUtil).getBatchRequestForCurrentUser(anyString());
        verify(restApiUtil).getAllPagesForCurrentUser(argThat(url -> url != null && url.startsWith("Immunization?encounter=")));
    }

    @Test
    void getMemberAssessmentHistory_populatesObservationsForCataractEncounter() {
        RequestDTO request = new RequestDTO();
        request.setMemberId("500160");
        request.setSkip(0);
        request.setLimit(10);

        Encounter encounter = new Encounter();
        encounter.setId("Encounter/500190");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL)
                .setValue(Constants.CATARACT);
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/500160"));
        encounter.addParticipant().setIndividual(new Reference("Practitioner/201675"));

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(encounter);
        encounterBundle.addEntry().setResource(buildBpObservation("500190", 120, 80));
        encounterBundle.addEntry().setResource(buildBgObservation("500190", 92));
        encounterBundle.addEntry().setResource(
                buildQuantityVitalObservation("500190", Constants.OBSERVATION_HEIGHT, 162));
        encounterBundle.addEntry().setResource(
                buildQuantityVitalObservation("500190", Constants.OBSERVATION_WEIGHT, 68));

        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Encounter?"))))
                .thenReturn(encounterBundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/500160")).thenReturn("500160");
        when(fhirUtils.getIdFromReference("Practitioner/201675")).thenReturn("201675");
        when(fhirUtils.getIdFromReference(argThat(ref -> ref != null && ref.contains("Encounter/500190"))))
                .thenReturn("500190");
        stubSpiceConverterForVitals();

        List<AssessmentHistoryItemDTO> result = patientService.getMemberAssessmentHistory(request);

        Assertions.assertEquals(1, result.size());
        Map<String, String> observations = result.get(0).getObservations();
        Assertions.assertNotNull(observations);
        Assertions.assertEquals("120/80", observations.get(Constants.BP));
        Assertions.assertEquals("92", observations.get(Constants.BG));
        Assertions.assertEquals("162", observations.get(Constants.HEIGHT));
        Assertions.assertEquals("68", observations.get(Constants.WEIGHT));
        verify(restApiUtil, times(1)).getBatchRequestForCurrentUser(anyString());
    }

    @Test
    void getMemberAssessmentHistory_populatesObservationsForNcdMedicalReviewEncounter() {
        RequestDTO request = new RequestDTO();
        request.setMemberId("500160");

        Encounter encounter = new Encounter();
        encounter.setId("Encounter/500180");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL)
                .setValue(Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE);
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/500160"));

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(encounter);
        encounterBundle.addEntry().setResource(buildBpObservation("500180", 140, 90));

        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Encounter?"))))
                .thenReturn(encounterBundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/500160")).thenReturn("500160");
        when(fhirUtils.getIdFromReference("Encounter/500180")).thenReturn("500180");
        stubSpiceConverterForVitals();

        List<AssessmentHistoryItemDTO> result = patientService.getMemberAssessmentHistory(request);

        Assertions.assertEquals("140/90", result.get(0).getObservations().get(Constants.BP));
    }

    @Test
    void getMemberAssessmentHistory_populatesFacilityNameFromIncludedOrganization() {
        RequestDTO request = new RequestDTO();
        request.setMemberId("500160");

        Encounter encounter = new Encounter();
        encounter.setId("Encounter/500181");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL)
                .setValue(Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE);
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/500160"));
        encounter.setServiceProvider(new Reference("Organization/14"));

        Organization organization = new Organization();
        organization.setId("Organization/14");
        organization.setName("Test Health Facility");

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(encounter);
        encounterBundle.addEntry().setResource(buildBpObservation("500181", 140, 90));
        encounterBundle.addEntry().setResource(organization);

        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Encounter?"))))
                .thenReturn(encounterBundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/500160")).thenReturn("500160");
        when(fhirUtils.getIdFromReference("Encounter/500181")).thenReturn("500181");
        when(fhirUtils.getIdFromReference("Organization/14")).thenReturn("14");
        stubSpiceConverterForVitals();

        List<AssessmentHistoryItemDTO> result = patientService.getMemberAssessmentHistory(request);

        Assertions.assertEquals("Test Health Facility", result.get(0).getFacilityName());
        // 2, not 3: the Encounter search alone now also carries Observations + Organization (was 3
        // separate calls before this change); the 2nd remaining call is the unrelated
        // next-follow-up-date Appointment lookup that NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE items trigger.
        verify(restApiUtil, times(2)).getBatchRequestForCurrentUser(anyString());
    }

    @Test
    void getMemberAssessmentHistory_populatesObservationsFromVitalsTypeIdentifiers() {
        RequestDTO request = new RequestDTO();
        request.setMemberId("500160");

        Encounter encounter = new Encounter();
        encounter.setId("Encounter/500175");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue(Constants.NCD);
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/500160"));

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(encounter);

        Observation bpObs = new Observation();
        bpObs.addIdentifier().setSystem(FhirIdentifierConstants.VITALS_TYPE_SYSTEM_URL).setValue(Constants.BP);
        bpObs.setEncounter(new Reference("Encounter/500175"));
        Observation.ObservationComponentComponent sys = bpObs.addComponent();
        sys.getCode().setText(MetaCodeConstants.AVERAGE_SYSTOLIC_BLOOD_PRESSURE);
        sys.setValue(new Quantity().setValue(BigDecimal.valueOf(120)));
        Observation.ObservationComponentComponent dia = bpObs.addComponent();
        dia.getCode().setText(MetaCodeConstants.AVERAGE_DIASTOLIC_BLOOD_PRESSURE);
        dia.setValue(new Quantity().setValue(BigDecimal.valueOf(80)));

        Observation heightObs = new Observation();
        heightObs.addIdentifier().setSystem(FhirIdentifierConstants.VITALS_TYPE_SYSTEM_URL).setValue(Constants.HEIGHT);
        heightObs.setEncounter(new Reference("Encounter/500175"));
        heightObs.setValue(new Quantity().setValue(BigDecimal.valueOf(160)));

        encounterBundle.addEntry().setResource(bpObs);
        encounterBundle.addEntry().setResource(heightObs);

        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Encounter?"))))
                .thenReturn(encounterBundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/500160")).thenReturn("500160");
        when(fhirUtils.getIdFromReference("Encounter/500175")).thenReturn("500175");
        stubSpiceConverterForVitals();

        List<AssessmentHistoryItemDTO> result = patientService.getMemberAssessmentHistory(request);

        Assertions.assertEquals("120/80", result.get(0).getObservations().get(Constants.BP));
        Assertions.assertEquals("160", result.get(0).getObservations().get(Constants.HEIGHT));
    }

    @Test
    void getMemberAssessmentHistory_populatesObservationsForMixedCommunityAndNonCommunityEncounters() {
        RequestDTO request = new RequestDTO();
        request.setMemberId("500160");

        Encounter communityEncounter = new Encounter();
        communityEncounter.setId("Encounter/500175");
        communityEncounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL)
                .setValue(Constants.NCD);
        communityEncounter.addParticipant().setIndividual(new Reference("RelatedPerson/500160"));

        Encounter nonCommunityEncounter = new Encounter();
        nonCommunityEncounter.setId("Encounter/500176");
        nonCommunityEncounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL)
                .setValue(Constants.NCD);
        nonCommunityEncounter.addParticipant().setIndividual(new Reference("RelatedPerson/500160"));

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(communityEncounter);
        encounterBundle.addEntry().setResource(nonCommunityEncounter);

        Observation communityBp = new Observation();
        communityBp.addIdentifier().setSystem(FhirIdentifierConstants.VITALS_TYPE_SYSTEM_URL).setValue(Constants.BP);
        communityBp.setEncounter(new Reference("Encounter/500175"));
        Observation.ObservationComponentComponent communitySys = communityBp.addComponent();
        communitySys.getCode().setText(MetaCodeConstants.SYSTOLIC_BLOOD_PRESSURE + " 1");
        communitySys.setValue(new Quantity().setValue(BigDecimal.valueOf(118)));
        Observation.ObservationComponentComponent communityDia = communityBp.addComponent();
        communityDia.getCode().setText(MetaCodeConstants.DIASTOLIC_BLOOD_PRESSURE + " 1");
        communityDia.setValue(new Quantity().setValue(BigDecimal.valueOf(78)));

        encounterBundle.addEntry().setResource(communityBp);
        encounterBundle.addEntry().setResource(buildBpObservation("500176", 130, 85));
        encounterBundle.addEntry().setResource(buildBgObservation("500176", 95));

        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Encounter?"))))
                .thenReturn(encounterBundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/500160")).thenReturn("500160");
        when(fhirUtils.getIdFromReference("Encounter/500175")).thenReturn("500175");
        when(fhirUtils.getIdFromReference("Encounter/500176")).thenReturn("500176");
        stubSpiceConverterForVitals();

        List<AssessmentHistoryItemDTO> result = patientService.getMemberAssessmentHistory(request);

        Assertions.assertEquals(2, result.size());
        Map<String, String> communityObs = result.stream()
                .filter(item -> "500175".equals(item.getEncounterId()))
                .findFirst().orElseThrow().getObservations();
        Map<String, String> nonCommunityObs = result.stream()
                .filter(item -> "500176".equals(item.getEncounterId()))
                .findFirst().orElseThrow().getObservations();
        Assertions.assertEquals("118/78", communityObs.get(Constants.BP));
        Assertions.assertEquals("130/85", nonCommunityObs.get(Constants.BP));
        Assertions.assertEquals("95", nonCommunityObs.get(Constants.BG));
    }

    @Test
    void getMemberAssessmentHistory_populatesObservationsForAncEncounter() {
        RequestDTO request = new RequestDTO();
        request.setMemberId("500160");

        Encounter encounter = new Encounter();
        encounter.setId("Encounter/500175");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue(Constants.ANC);
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL)
                .setValue("episode-anc-1");
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/500160"));

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(encounter);

        Observation visitNumber = buildCodeTextVitalObservation("500175", Constants.ANC_VISIT_NUMBER, "3");
        Observation medicalHistory = buildComponentObservation("500175", Constants.ANC_MEDICAL_HISTORY_PHYSICAL_EXAM,
                Constants.WEIGHT, "58");
        Observation.ObservationComponentComponent bmi = medicalHistory.addComponent();
        bmi.getCode().setText(Constants.BMI);
        bmi.setValue(new Quantity().setValue(BigDecimal.valueOf(23.88)).setUnit(Constants.KGM2));
        Observation.ObservationComponentComponent fundalHeight = medicalHistory.addComponent();
        fundalHeight.getCode().setText(Constants.FUNDAL_HEIGHT);
        fundalHeight.setValue(new Quantity().setValue(BigDecimal.valueOf(24)));
        Observation pointOfCare = buildComponentObservation("500175", Constants.ANC_POINT_OF_CARE_INVESTIGATIONS,
                Constants.HEMOGLOBIN, "11.2");

        Observation existingIllness = new Observation();
        existingIllness.getCode().setText(Constants.PREGNANT_WOMAN_EXISTING_ILLNESS);
        existingIllness.setEncounter(new Reference("Encounter/500175"));
        existingIllness.setValue(new CodeableConcept()
                .addCoding(new Coding().setDisplay("Anemia"))
                .addCoding(new Coding().setDisplay("Diabetes")));

        Observation highRiskPregnantWoman = buildCodeTextVitalObservation("500175",
                Constants.HIGH_RISK_PREGNANT_WOMAN, "[\"shortStature\"]");
        Observation gapsInAnc = buildCodeTextVitalObservation("500175", Constants.GAPS_IN_ANC, "[\"lateBooking\"]");

        encounterBundle.addEntry().setResource(visitNumber);
        encounterBundle.addEntry().setResource(medicalHistory);
        encounterBundle.addEntry().setResource(pointOfCare);
        encounterBundle.addEntry().setResource(existingIllness);
        encounterBundle.addEntry().setResource(highRiskPregnantWoman);
        encounterBundle.addEntry().setResource(gapsInAnc);

        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Encounter?"))))
                .thenReturn(encounterBundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/500160")).thenReturn("500160");
        when(fhirUtils.getIdFromReference("Encounter/500175")).thenReturn("500175");

        List<AssessmentHistoryItemDTO> result = patientService.getMemberAssessmentHistory(request);

        Assertions.assertEquals(1, result.size());
        Map<String, String> observations = result.get(0).getObservations();
        Assertions.assertNotNull(observations);
        Assertions.assertEquals("3", observations.get(Constants.ANC_VISIT_NUMBER));
        Assertions.assertEquals("58", observations.get(Constants.WEIGHT));
        Assertions.assertEquals("23.88", observations.get(Constants.BMI));
        Assertions.assertEquals("24", observations.get(Constants.FUNDAL_HEIGHT));
        Assertions.assertEquals("11.2", observations.get(Constants.HEMOGLOBIN));
        Assertions.assertEquals("[\"Anemia\",\"Diabetes\"]", observations.get(Constants.PREGNANT_WOMAN_EXISTING_ILLNESS));
        Assertions.assertEquals("[\"shortStature\"]", observations.get(Constants.HIGH_RISK_PREGNANT_WOMAN));
        Assertions.assertEquals("[\"lateBooking\"]", observations.get(Constants.GAPS_IN_ANC));
        Assertions.assertEquals("episode-anc-1", observations.get(Constants.PREGNANCY_EPISODE_ID));
        verify(restApiUtil, times(1)).getBatchRequestForCurrentUser(anyString());
    }

    @Test
    void getMemberAssessmentHistory_populatesObservationsForPwProfileEncounter() {
        RequestDTO request = new RequestDTO();
        request.setMemberId("500160");

        Encounter encounter = new Encounter();
        encounter.setId("Encounter/500175");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL)
                .setValue(Constants.PWPROFILE);
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL)
                .setValue("episode-pw-1");
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/500160"));

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(encounter);
        encounterBundle.addEntry().setResource(buildCodeTextVitalObservation("500175", Constants.GRAVIDA, "2"));
        encounterBundle.addEntry().setResource(buildCodeTextVitalObservation("500175", Constants.PARITY, "1"));
        encounterBundle.addEntry().setResource(
                buildCodeTextVitalObservation("500175", Constants.NUMBER_OF_LIVING_CHILDREN, "3"));

        Observation lastMenstrualPeriod = new Observation();
        lastMenstrualPeriod.getCode().setText(Constants.LAST_MENSTRUAL_PERIOD);
        lastMenstrualPeriod.setEncounter(new Reference("Encounter/500175"));
        lastMenstrualPeriod.setValue(new DateTimeType(new Date(1_600_000_000_000L)));
        encounterBundle.addEntry().setResource(lastMenstrualPeriod);

        Observation estimatedDeliveryDate = new Observation();
        estimatedDeliveryDate.getCode().setText(Constants.ESTIMATED_DELIVERY_DATE);
        estimatedDeliveryDate.setEncounter(new Reference("Encounter/500175"));
        estimatedDeliveryDate.setValue(new DateTimeType(new Date(1_700_000_000_000L)));
        encounterBundle.addEntry().setResource(estimatedDeliveryDate);

        Observation ageOfLastChild = new Observation();
        ageOfLastChild.getCode().setText(Constants.AGE_OF_LAST_CHILD);
        ageOfLastChild.setEncounter(new Reference("Encounter/500175"));
        ageOfLastChild.setValue(new DateTimeType(new Date(1_500_000_000_000L)));
        encounterBundle.addEntry().setResource(ageOfLastChild);

        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Encounter?"))))
                .thenReturn(encounterBundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/500160")).thenReturn("500160");
        when(fhirUtils.getIdFromReference("Encounter/500175")).thenReturn("500175");

        List<AssessmentHistoryItemDTO> result = patientService.getMemberAssessmentHistory(request);

        Map<String, String> observations = result.get(0).getObservations();
        Assertions.assertEquals("2", observations.get(Constants.GRAVIDA));
        Assertions.assertEquals("1", observations.get(Constants.PARITY));
        Assertions.assertEquals("3", observations.get(Constants.NUMBER_OF_LIVING_CHILDREN));
        Assertions.assertEquals(new DateTimeType(new Date(1_600_000_000_000L)).getValueAsString(),
                observations.get(Constants.LAST_MENSTRUAL_PERIOD));
        Assertions.assertEquals(new DateTimeType(new Date(1_700_000_000_000L)).getValueAsString(),
                observations.get(Constants.ESTIMATED_DELIVERY_DATE));
        Assertions.assertEquals(new DateTimeType(new Date(1_500_000_000_000L)).getValueAsString(),
                observations.get(Constants.AGE_OF_LAST_CHILD));
        Assertions.assertEquals("episode-pw-1", observations.get(Constants.PREGNANCY_EPISODE_ID));
    }

    @Test
    void getMemberAssessmentHistory_populatesObservationsForPregnancyOutcomeEncounter() {
        RequestDTO request = new RequestDTO();
        request.setMemberId("500160");

        Encounter encounter = new Encounter();
        encounter.setId("Encounter/500175");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL)
                .setValue(Constants.PREGNANCYOUTCOME);
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL)
                .setValue("episode-po-1");
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/500160"));

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(encounter);

        Observation delivery = buildComponentObservation("500175", Constants.PREGNANCY_OUTCOME_DELIVERY,
                Constants.MODE_OF_DELIVERY, "normalDelivery");
        Observation.ObservationComponentComponent complicationsFlag = delivery.addComponent();
        complicationsFlag.getCode().setText(Constants.ANY_COMPLICATIONS_DURING_DELIVERY);
        complicationsFlag.setValue(new CodeableConcept().setText("No"));
        Observation.ObservationComponentComponent liveBirths = delivery.addComponent();
        liveBirths.getCode().setText(Constants.LIVE_BIRTH_NUMBERS);
        liveBirths.setValue(new IntegerType(2));
        Observation.ObservationComponentComponent stillBirths = delivery.addComponent();
        stillBirths.getCode().setText(Constants.STILL_BIRTH_NUMBERS);
        stillBirths.setValue(new IntegerType(1));

        Observation newbornAlive = buildComponentObservation("500175", Constants.PREGNANCY_OUTCOME_NEWBORN,
                Constants.IS_BABY_ALIVE, "Yes");
        Observation newbornDead = buildComponentObservation("500175", Constants.PREGNANCY_OUTCOME_NEWBORN,
                Constants.IS_BABY_ALIVE, "No");
        Observation birthPreparedness = buildComponentObservation("500175", Constants.ANC_SERVICES_BIRTH_PREPAREDNESS,
                Constants.ANC_VISITS_OTHER_PROVIDERS, "3");

        Observation dateOfDelivery = new Observation();
        dateOfDelivery.getCode().setText(Constants.DATE_OF_DELIVERY);
        dateOfDelivery.setEncounter(new Reference("Encounter/500175"));
        dateOfDelivery.setValue(new DateTimeType(new Date(1_700_000_000_000L)));

        encounterBundle.addEntry().setResource(delivery);
        encounterBundle.addEntry().setResource(newbornAlive);
        encounterBundle.addEntry().setResource(newbornDead);
        encounterBundle.addEntry().setResource(birthPreparedness);
        encounterBundle.addEntry().setResource(dateOfDelivery);

        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Encounter?"))))
                .thenReturn(encounterBundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/500160")).thenReturn("500160");
        when(fhirUtils.getIdFromReference("Encounter/500175")).thenReturn("500175");

        List<AssessmentHistoryItemDTO> result = patientService.getMemberAssessmentHistory(request);

        AssessmentHistoryItemDTO item = result.get(0);
        Map<String, String> observations = item.getObservations();
        Assertions.assertEquals("normalDelivery", observations.get(Constants.MODE_OF_DELIVERY));
        Assertions.assertEquals("No", observations.get(Constants.ANY_COMPLICATIONS_DURING_DELIVERY));
        Assertions.assertEquals("2", observations.get(Constants.LIVE_BIRTH_NUMBERS));
        Assertions.assertEquals("1", observations.get(Constants.STILL_BIRTH_NUMBERS));
        Assertions.assertEquals(Constants.NO, observations.get(Constants.MATERNAL_DEATH));
        Assertions.assertEquals(Constants.NO, observations.get(Constants.ABORTION));
        Assertions.assertEquals("1", observations.get(Constants.NEWBORN_DEATH_NUMBERS));
        Assertions.assertEquals("episode-po-1", observations.get(Constants.PREGNANCY_EPISODE_ID));
        Assertions.assertEquals("3", observations.get(Constants.ANC_VISITS_OTHER_PROVIDERS));
        Assertions.assertEquals(new DateTimeType(new Date(1_700_000_000_000L)).getValueAsString(),
                observations.get(Constants.DATE_OF_DELIVERY));
    }

    @Test
    void getMemberAssessmentHistory_populatesObservationsForPregnancyOutcomeAbortionAndMaternalDeath() {
        RequestDTO request = new RequestDTO();
        request.setMemberId("500160");

        Encounter encounter = new Encounter();
        encounter.setId("Encounter/500176");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL)
                .setValue(Constants.PREGNANCYOUTCOME);
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/500160"));

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(encounter);

        Observation abortion = buildComponentObservation("500176", Constants.PREGNANCY_OUTCOME_ABORTION,
                Constants.TYPE_OF_ABORTION, "spontaneous");
        Observation maternalDeath = buildComponentObservation("500176", Constants.PREGNANCY_OUTCOME_MATERNAL_DEATH,
                Constants.TIME_OF_DEATH, "duringLabour");

        encounterBundle.addEntry().setResource(abortion);
        encounterBundle.addEntry().setResource(maternalDeath);

        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Encounter?"))))
                .thenReturn(encounterBundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/500160")).thenReturn("500160");
        when(fhirUtils.getIdFromReference("Encounter/500176")).thenReturn("500176");

        List<AssessmentHistoryItemDTO> result = patientService.getMemberAssessmentHistory(request);

        Map<String, String> observations = result.get(0).getObservations();
        Assertions.assertEquals(Constants.YES, observations.get(Constants.ABORTION));
        Assertions.assertEquals("spontaneous", observations.get(Constants.TYPE_OF_ABORTION));
        Assertions.assertEquals(Constants.YES, observations.get(Constants.MATERNAL_DEATH));
        Assertions.assertEquals("0", observations.get(Constants.NEWBORN_DEATH_NUMBERS));
    }

    @Test
    void getMemberAssessmentHistory_populatesObservationsForPncMotherEncounter() {
        RequestDTO request = new RequestDTO();
        request.setMemberId("500160");

        Encounter encounter = new Encounter();
        encounter.setId("Encounter/500175");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL)
                .setValue(Constants.PNC_MOTHER);
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL)
                .setValue("episode-pnc-1");
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/500160"));

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(encounter);

        Observation visitNumber = buildCodeTextVitalObservation("500175", Constants.PNC_VISIT_NUMBER, "2");
        Observation parity = buildCodeTextVitalObservation("500175", Constants.PARITY, "2");
        Observation numberOfLivingChildren = buildCodeTextVitalObservation("500175",
                Constants.NUMBER_OF_LIVING_CHILDREN, "1");
        Observation maternalHealth = buildComponentObservation("500175", Constants.PNC_MOTHER_MEDICAL_REVIEW,
                Constants.HEMOGLOBIN, "10.5");

        Observation pnc = buildComponentObservation("500175", Constants.PNC,
                Constants.PNC_COMPONENT_PNC_ILLNESS, null);
        pnc.getComponentFirstRep().setValue(new StringType("[\"fever\"]"));
        Observation.ObservationComponentComponent motherRisks = pnc.addComponent();
        motherRisks.getCode().setText(Constants.PNC_COMPONENT_MOTHER_RISKS);
        motherRisks.setValue(new StringType("[\"pph\"]"));
        Observation.ObservationComponentComponent pncGaps = pnc.addComponent();
        pncGaps.getCode().setText(Constants.PNC_COMPONENT_PNC_GAPS);
        pncGaps.setValue(new StringType("[\"lateVisit\"]"));

        encounterBundle.addEntry().setResource(visitNumber);
        encounterBundle.addEntry().setResource(parity);
        encounterBundle.addEntry().setResource(numberOfLivingChildren);
        encounterBundle.addEntry().setResource(maternalHealth);
        encounterBundle.addEntry().setResource(pnc);

        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Encounter?"))))
                .thenReturn(encounterBundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/500160")).thenReturn("500160");
        when(fhirUtils.getIdFromReference("Encounter/500175")).thenReturn("500175");

        List<AssessmentHistoryItemDTO> result = patientService.getMemberAssessmentHistory(request);

        Map<String, String> observations = result.get(0).getObservations();
        Assertions.assertEquals("2", observations.get(Constants.PNC_VISIT_NUMBER));
        Assertions.assertEquals("2", observations.get(Constants.PARITY));
        Assertions.assertEquals("1", observations.get(Constants.NUMBER_OF_LIVING_CHILDREN));
        Assertions.assertEquals("10.5", observations.get(Constants.HEMOGLOBIN));
        Assertions.assertEquals("[\"fever\"]", observations.get(Constants.PNC_COMPONENT_PNC_ILLNESS));
        Assertions.assertEquals("[\"pph\"]", observations.get(Constants.HIGH_RISK_MOTHER));
        Assertions.assertEquals("[\"lateVisit\"]", observations.get(Constants.GAPS_IN_PNC));
        Assertions.assertEquals("episode-pnc-1", observations.get(Constants.PREGNANCY_EPISODE_ID));
    }

    @Test
    void getMemberAssessmentHistory_populatesObservationsForChildhoodVisitEncounter() {
        RequestDTO request = new RequestDTO();
        request.setMemberId("500160");

        Encounter encounter = new Encounter();
        encounter.setId("Encounter/500175");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL)
                .setValue(Constants.CHILDHOOD_VISIT);
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.PREGNANCY_EPISODE_ID_SYSTEM_URL)
                .setValue("episode-childhood-1");
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/500160"));

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(encounter);

        Observation childhood = buildComponentObservation("500175", Constants.CHILDHOOD,
                Constants.CONGENITAL_DEFECT, Constants.YES);
        Observation.ObservationComponentComponent visitNo = childhood.addComponent();
        visitNo.getCode().setText(Constants.VISIT_NO);
        visitNo.setValue(new Quantity().setValue(BigDecimal.valueOf(1)));

        encounterBundle.addEntry().setResource(childhood);

        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Encounter?"))))
                .thenReturn(encounterBundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/500160")).thenReturn("500160");
        when(fhirUtils.getIdFromReference("Encounter/500175")).thenReturn("500175");

        List<AssessmentHistoryItemDTO> result = patientService.getMemberAssessmentHistory(request);

        Map<String, String> observations = result.get(0).getObservations();
        Assertions.assertEquals("1", observations.get(Constants.CHILD_VISIT_NO));
        Assertions.assertEquals(Constants.YES, observations.get(Constants.CHILD_CONGENITAL_DEFECT));
        Assertions.assertEquals("episode-childhood-1", observations.get(Constants.PREGNANCY_EPISODE_ID));
    }

    @Test
    void getMemberAssessmentHistory_populatesObservationsForFamilyPlanningEncounter() {
        RequestDTO request = new RequestDTO();
        request.setMemberId("500160");

        Encounter encounter = new Encounter();
        encounter.setId("Encounter/500175");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL)
                .setValue(Constants.FAMILY_PLANNING);
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/500160"));

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(encounter);

        Observation familyPlanning = buildFamilyPlanningMainObservation("500175");
        Observation familyPlanningMethods = buildFamilyPlanningMethodsObservation("500175", "pills", "condoms");

        encounterBundle.addEntry().setResource(familyPlanning);
        encounterBundle.addEntry().setResource(familyPlanningMethods);

        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Encounter?"))))
                .thenReturn(encounterBundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/500160")).thenReturn("500160");
        when(fhirUtils.getIdFromReference("Encounter/500175")).thenReturn("500175");

        List<AssessmentHistoryItemDTO> result = patientService.getMemberAssessmentHistory(request);

        Map<String, String> observations = result.get(0).getObservations();
        Assertions.assertEquals("pills,condoms", observations.get(Constants.FAMILY_PLANNING_METHODS));
        Assertions.assertEquals("yesWithin2Yrs", observations.get(Constants.DESIRE_FOR_CHILDREN_IN_FUTURE));
        Assertions.assertEquals("2", observations.get(Constants.NUMBER_OF_LIVING_CHILDREN));
    }

    @Test
    void getMemberAssessmentHistory_populatesObservationsForFamilyPlanningEncounter_legacyMethodOnMainObservation() {
        RequestDTO request = new RequestDTO();
        request.setMemberId("500160");

        Encounter encounter = new Encounter();
        encounter.setId("Encounter/500175");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL)
                .setValue(Constants.FAMILY_PLANNING);
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/500160"));

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(encounter);

        Observation familyPlanning = buildComponentObservation("500175", Constants.FAMILY_PLANNING,
                Constants.FAMILY_PLANNING_METHODS, "pills");

        encounterBundle.addEntry().setResource(familyPlanning);

        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Encounter?"))))
                .thenReturn(encounterBundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/500160")).thenReturn("500160");
        when(fhirUtils.getIdFromReference("Encounter/500175")).thenReturn("500175");

        List<AssessmentHistoryItemDTO> result = patientService.getMemberAssessmentHistory(request);

        Assertions.assertEquals("pills", result.get(0).getObservations().get(Constants.FAMILY_PLANNING_METHODS));
    }

    @Test
    void getMemberAssessmentHistory_populatesObservationsForOtherServicesEncounter() {
        RequestDTO request = new RequestDTO();
        request.setMemberId("500160");

        Encounter encounter = new Encounter();
        encounter.setId("Encounter/500175");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL)
                .setValue(Constants.OTHER_SERVICES);
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/500160"));

        Observation otherServices = new Observation();
        otherServices.getCode().setText(Constants.OTHER_SERVICES);
        otherServices.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.OTHER_SERVICES);
        otherServices.setEncounter(new Reference("Encounter/500175"));
        Observation.ObservationComponentComponent fever = otherServices.addComponent();
        fever.getCode().setText("osQ1Fever");
        fever.setValue(new CodeableConcept().setText("yes"));
        Observation.ObservationComponentComponent others = otherServices.addComponent();
        others.getCode().setText("osQ14Others");
        others.setValue(new CodeableConcept().setText("yes"));
        Observation.ObservationComponentComponent description = otherServices.addComponent();
        description.getCode().setText(Constants.OTHER_SERVICES_OTHERS_DESCRIPTION);
        description.setValue(new CodeableConcept().setText("Sample Description"));

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(encounter);
        encounterBundle.addEntry().setResource(otherServices);

        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Encounter?"))))
                .thenReturn(encounterBundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/500160")).thenReturn("500160");
        when(fhirUtils.getIdFromReference("Encounter/500175")).thenReturn("500175");

        List<AssessmentHistoryItemDTO> result = patientService.getMemberAssessmentHistory(request);

        Map<String, String> observations = result.get(0).getObservations();
        Assertions.assertEquals(1, observations.size());
        Assertions.assertEquals("Sample Description",
                observations.get(Constants.OTHER_SERVICES_OTHERS_DESCRIPTION));
        Assertions.assertNull(observations.get("osQ1Fever"));
        Assertions.assertNull(observations.get("osQ14Others"));
    }

    @Test
    void getMemberAssessmentHistory_populatesBpAndFastingBgForAncEncounter() {
        RequestDTO request = new RequestDTO();
        request.setMemberId("500160");

        Encounter encounter = new Encounter();
        encounter.setId("Encounter/500175");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue(Constants.ANC);
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/500160"));

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(encounter);
        encounterBundle.addEntry().setResource(buildComponentObservation("500175",
                Constants.ANC_MEDICAL_HISTORY_PHYSICAL_EXAM, Constants.SYSTOLIC, "128"));
        encounterBundle.addEntry().setResource(buildComponentObservation("500175",
                Constants.ANC_MEDICAL_HISTORY_PHYSICAL_EXAM, Constants.DIASTOLIC, "82"));
        encounterBundle.addEntry().setResource(buildComponentObservation("500175",
                Constants.ANC_POINT_OF_CARE_INVESTIGATIONS, Constants.BLOOD_SUGAR_FASTING, "92"));
        encounterBundle.addEntry().setResource(buildComponentObservation("500175",
                Constants.ANC_POINT_OF_CARE_INVESTIGATIONS, Constants.BLOOD_SUGAR_RANDOM, "140"));

        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Encounter?"))))
                .thenReturn(encounterBundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/500160")).thenReturn("500160");
        when(fhirUtils.getIdFromReference("Encounter/500175")).thenReturn("500175");

        List<AssessmentHistoryItemDTO> result = patientService.getMemberAssessmentHistory(request);

        Map<String, String> observations = result.get(0).getObservations();
        Assertions.assertEquals("128/82", observations.get(Constants.BP));
        Assertions.assertEquals("92", observations.get(Constants.BG));
        Assertions.assertEquals("Fasting", observations.get(Constants.BG_TYPE));
    }

    @Test
    void getMemberAssessmentHistory_populatesRandomBgForAncEncounterWhenFastingAbsent() {
        RequestDTO request = new RequestDTO();
        request.setMemberId("500160");

        Encounter encounter = new Encounter();
        encounter.setId("Encounter/500175");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue(Constants.ANC);
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/500160"));

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(encounter);
        encounterBundle.addEntry().setResource(buildComponentObservation("500175",
                Constants.ANC_POINT_OF_CARE_INVESTIGATIONS, Constants.BLOOD_SUGAR_RANDOM, "145"));

        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Encounter?"))))
                .thenReturn(encounterBundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/500160")).thenReturn("500160");
        when(fhirUtils.getIdFromReference("Encounter/500175")).thenReturn("500175");

        List<AssessmentHistoryItemDTO> result = patientService.getMemberAssessmentHistory(request);

        Map<String, String> observations = result.get(0).getObservations();
        Assertions.assertEquals("145", observations.get(Constants.BG));
        Assertions.assertEquals("Random", observations.get(Constants.BG_TYPE));
        Assertions.assertFalse(observations.containsKey(Constants.BP));
    }

    @Test
    void getMemberAssessmentHistory_omitsBpAndBgForAncEncounterWithoutVitalComponents() {
        RequestDTO request = new RequestDTO();
        request.setMemberId("500160");

        Encounter encounter = new Encounter();
        encounter.setId("Encounter/500175");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue(Constants.ANC);
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/500160"));

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(encounter);
        encounterBundle.addEntry().setResource(
                buildCodeTextVitalObservation("500175", Constants.ANC_VISIT_NUMBER, "2"));

        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Encounter?"))))
                .thenReturn(encounterBundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/500160")).thenReturn("500160");
        when(fhirUtils.getIdFromReference("Encounter/500175")).thenReturn("500175");

        List<AssessmentHistoryItemDTO> result = patientService.getMemberAssessmentHistory(request);

        Map<String, String> observations = result.get(0).getObservations();
        Assertions.assertEquals("2", observations.get(Constants.ANC_VISIT_NUMBER));
        Assertions.assertFalse(observations.containsKey(Constants.BP));
        Assertions.assertFalse(observations.containsKey(Constants.BG));
        Assertions.assertFalse(observations.containsKey(Constants.BG_TYPE));
    }

    @Test
    void getMemberAssessmentHistory_omitsBmiForAncEncounterWithoutBmiComponent() {
        RequestDTO request = new RequestDTO();
        request.setMemberId("500160");

        Encounter encounter = new Encounter();
        encounter.setId("Encounter/500175");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue(Constants.ANC);
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/500160"));

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(encounter);
        encounterBundle.addEntry().setResource(buildComponentObservation("500175",
                Constants.ANC_MEDICAL_HISTORY_PHYSICAL_EXAM, Constants.WEIGHT, "58"));

        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Encounter?"))))
                .thenReturn(encounterBundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/500160")).thenReturn("500160");
        when(fhirUtils.getIdFromReference("Encounter/500175")).thenReturn("500175");

        List<AssessmentHistoryItemDTO> result = patientService.getMemberAssessmentHistory(request);

        Map<String, String> observations = result.get(0).getObservations();
        Assertions.assertEquals("58", observations.get(Constants.WEIGHT));
        Assertions.assertFalse(observations.containsKey(Constants.BMI));
    }

    @Test
    void getMemberAssessmentHistory_populatesHealthHistoryAndDiagnosisForEnrollmentEncounter() {
        RequestDTO request = new RequestDTO();
        request.setMemberId("500160");

        Encounter encounter = new Encounter();
        encounter.setId("Encounter/500175");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL)
                .setValue(Constants.ENROLLMENT);
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/500160"));
        encounter.setSubject(new Reference("Patient/500180"));

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(encounter);

        Condition heartAttack = new Condition();
        heartAttack.setSubject(new Reference("Patient/500180"));
        heartAttack.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_HEALTH_HISTORY_SYSTEM_URL)
                .setValue(MetaCodeConstants.HEART_ATTACK);
        heartAttack.setClinicalStatus(new CodeableConcept().setText(FhirConstants.ACTIVE));

        Condition stroke = new Condition();
        stroke.setSubject(new Reference("Patient/500180"));
        stroke.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_HEALTH_HISTORY_SYSTEM_URL)
                .setValue(MetaCodeConstants.STROKE);
        stroke.setClinicalStatus(new CodeableConcept().setText(FhirConstants.INACTIVE));

        Condition diagnosis = new Condition();
        diagnosis.setSubject(new Reference("Patient/500180"));
        diagnosis.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_DIAGNOSIS_SYSTEM_URL)
                .setValue(Constants.HYPERTENSION);
        diagnosis.setClinicalStatus(new CodeableConcept().setText(FhirConstants.ACTIVE));

        Bundle conditionBundle = new Bundle();
        conditionBundle.addEntry().setResource(heartAttack);
        conditionBundle.addEntry().setResource(stroke);
        conditionBundle.addEntry().setResource(diagnosis);

        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Encounter?"))))
                .thenReturn(encounterBundle);
        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Condition?"))))
                .thenReturn(conditionBundle);
        when(fhirUtils.getIdFromReference("RelatedPerson/500160")).thenReturn("500160");
        when(fhirUtils.getIdFromReference("Patient/500180")).thenReturn("500180");

        List<AssessmentHistoryItemDTO> result = patientService.getMemberAssessmentHistory(request);

        Assertions.assertEquals(1, result.size());
        Map<String, String> observations = result.get(0).getObservations();
        Assertions.assertNotNull(observations);
        Assertions.assertEquals(FhirConstants.YES, observations.get(MetaCodeConstants.HEART_ATTACK));
        Assertions.assertEquals(FhirConstants.NO, observations.get(MetaCodeConstants.STROKE));
        Assertions.assertEquals(Constants.HYPERTENSION, observations.get(Constants.CONFIRM_DIAGNOSIS));
    }

    @Test
    void getMemberAssessmentHistory_enrollmentEncounterWithNoConditions_leavesObservationsUnset() {
        RequestDTO request = new RequestDTO();
        request.setMemberId("500160");

        Encounter encounter = new Encounter();
        encounter.setId("Encounter/500175");
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL)
                .setValue(Constants.ENROLLMENT);
        encounter.addParticipant().setIndividual(new Reference("RelatedPerson/500160"));
        encounter.setSubject(new Reference("Patient/500180"));

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(encounter);

        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Encounter?"))))
                .thenReturn(encounterBundle);
        when(restApiUtil.getBatchRequest(argThat(url -> url != null && url.startsWith("Condition?"))))
                .thenReturn(new Bundle());
        when(fhirUtils.getIdFromReference("RelatedPerson/500160")).thenReturn("500160");
        when(fhirUtils.getIdFromReference("Patient/500180")).thenReturn("500180");

        List<AssessmentHistoryItemDTO> result = patientService.getMemberAssessmentHistory(request);

        Assertions.assertEquals(1, result.size());
        Assertions.assertNull(result.get(0).getObservations());
    }

    private void stubSpiceConverterForVitals() {
        doAnswer(invocation -> {
            BpLogDTO dto = invocation.getArgument(1);
            Observation observation = invocation.getArgument(0);
            observation.getComponent().forEach(component -> {
                if (MetaCodeConstants.AVERAGE_SYSTOLIC_BLOOD_PRESSURE.equals(component.getCode().getText())
                        && component.hasValueQuantity()) {
                    dto.setAvgSystolic(component.getValueQuantity().getValue().doubleValue());
                }
                if (MetaCodeConstants.AVERAGE_DIASTOLIC_BLOOD_PRESSURE.equals(component.getCode().getText())
                        && component.hasValueQuantity()) {
                    dto.setAvgDiastolic(component.getValueQuantity().getValue().doubleValue());
                }
            });
            return null;
        }).when(spiceConverter).setBpLogDTO(any(Observation.class), any(BpLogDTO.class));

        doAnswer(invocation -> {
            GlucoseLogDTO dto = invocation.getArgument(1);
            Observation observation = invocation.getArgument(0);
            if (observation.hasValueQuantity() && observation.getValueQuantity().hasValue()) {
                dto.setGlucoseValue(observation.getValueQuantity().getValue().doubleValue());
            }
            observation.getComponent().forEach(component -> {
                if (component.hasCode()
                        && (MetaCodeConstants.FBS.equalsIgnoreCase(component.getCode().getText())
                        || MetaCodeConstants.RBS.equalsIgnoreCase(component.getCode().getText()))) {
                    dto.setGlucoseType(component.getCode().getText());
                }
            });
            return null;
        }).when(spiceConverter).setGlucoseLogDTO(any(Observation.class), any(GlucoseLogDTO.class));
    }

    private Observation buildBpObservation(String encounterId, int systolic, int diastolic) {
        Observation observation = new Observation();
        observation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.OBSERVATION_BLOOD_PRESSURE);
        observation.setEncounter(new Reference("Encounter/" + encounterId));
        Observation.ObservationComponentComponent sys = observation.addComponent();
        sys.getCode().setText(MetaCodeConstants.AVERAGE_SYSTOLIC_BLOOD_PRESSURE);
        sys.setValue(new Quantity().setValue(BigDecimal.valueOf(systolic)));
        Observation.ObservationComponentComponent dia = observation.addComponent();
        dia.getCode().setText(MetaCodeConstants.AVERAGE_DIASTOLIC_BLOOD_PRESSURE);
        dia.setValue(new Quantity().setValue(BigDecimal.valueOf(diastolic)));
        return observation;
    }

    private Observation buildBgObservation(String encounterId, int glucose) {
        return buildBgObservation(encounterId, glucose, null);
    }

    private Observation buildBgObservation(String encounterId, int glucose, String glucoseType) {
        return buildBgObservation(encounterId, BigDecimal.valueOf(glucose), glucoseType);
    }

    private Observation buildBgObservation(String encounterId, double glucose, String glucoseType) {
        return buildBgObservation(encounterId, BigDecimal.valueOf(glucose), glucoseType);
    }

    private Observation buildBgObservation(String encounterId, BigDecimal glucose, String glucoseType) {
        Observation observation = new Observation();
        observation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.OBSERVATION_BLOOD_GLUCOSE);
        observation.setEncounter(new Reference("Encounter/" + encounterId));
        observation.setValue(new Quantity().setValue(glucose));
        if (glucoseType != null && !glucoseType.isBlank()) {
            Observation.ObservationComponentComponent typeComponent = observation.addComponent();
            typeComponent.getCode().setText(glucoseType);
        }
        return observation;
    }

    private Observation buildFamilyPlanningMainObservation(String encounterId) {
        Observation observation = new Observation();
        observation.getCode().setText(Constants.FAMILY_PLANNING);
        observation.setEncounter(new Reference("Encounter/" + encounterId));
        Observation.ObservationComponentComponent desire = observation.addComponent();
        desire.getCode().setText(Constants.DESIRE_FOR_CHILDREN_IN_FUTURE);
        desire.setValue(new CodeableConcept().setText("yesWithin2Yrs"));
        Observation.ObservationComponentComponent children = observation.addComponent();
        children.getCode().setText(Constants.NUMBER_OF_LIVING_CHILDREN);
        children.setValue(new CodeableConcept().setText("2"));
        return observation;
    }

    private Observation buildFamilyPlanningMethodsObservation(String encounterId, String... methods) {
        Observation observation = new Observation();
        observation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.FAMILY_PLANNING_METHODS);
        observation.getCode().setText(Constants.FAMILY_PLANNING_METHODS);
        observation.setEncounter(new Reference("Encounter/" + encounterId));
        for (String method : methods) {
            Observation.ObservationComponentComponent component = observation.addComponent();
            component.getCode().setText(Constants.FAMILY_PLANNING_METHODS);
            component.setValue(new CodeableConcept().setText(method));
        }
        return observation;
    }

    private Observation buildQuantityVitalObservation(String encounterId, String type, int value) {
        Observation observation = new Observation();
        observation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL).setValue(type);
        observation.setEncounter(new Reference("Encounter/" + encounterId));
        observation.setValue(new Quantity().setValue(BigDecimal.valueOf(value)));
        return observation;
    }

    private Observation buildCodeTextVitalObservation(String encounterId, String codeText, String value) {
        Observation observation = new Observation();
        observation.getCode().setText(codeText);
        observation.setEncounter(new Reference("Encounter/" + encounterId));
        observation.setValue(new StringType(value));
        return observation;
    }

    private Observation buildComponentObservation(String encounterId, String observationCodeText,
            String componentCode, String componentValue) {
        Observation observation = new Observation();
        observation.getCode().setText(observationCodeText);
        observation.setEncounter(new Reference("Encounter/" + encounterId));
        Observation.ObservationComponentComponent component = observation.addComponent();
        component.getCode().setText(componentCode);
        component.setValue(new CodeableConcept().setText(componentValue));
        return observation;
    }

    @Test
    void getFollowUpListByUnionIds_throwsBadRequestWhenUnionIdIsMissing() {
        PatientRequestDTO request = new PatientRequestDTO();
        request.setFollowUpType(Constants.REFERRED);

        Assertions.assertThrows(BadRequestException.class,
                () -> patientService.getFollowUpListByUnionIds(request));

        request.setUnionId(Collections.emptyList());
        Assertions.assertThrows(BadRequestException.class,
                () -> patientService.getFollowUpListByUnionIds(request));
    }

    @Test
    void getFollowUpListByUnionIds_throwsBadRequestWhenSiteIdIsMissingForTeleSupport() {
        PatientRequestDTO request = new PatientRequestDTO();
        request.setFollowUpType(Constants.OVERDUE);

        Assertions.assertThrows(BadRequestException.class,
                () -> patientService.getFollowUpListByUnionIds(request));

        request.setSiteId("   ");
        Assertions.assertThrows(BadRequestException.class,
                () -> patientService.getFollowUpListByUnionIds(request));
    }

    @Test
    void getFollowUpListByUnionIds_returnsEmptyListWhenNoRelatedPersonsFound() {
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), "REFERRED");
        Bundle emptyBundle = new Bundle();
        emptyBundle.setTotal(0);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(emptyBundle);

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertNotNull(response);
        Assertions.assertEquals(0L, response.getTotalCount());
        Assertions.assertTrue(response.getData().isEmpty());
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(argThat(url -> url.startsWith("ServiceRequest")));
    }

    @Test
    void getFollowUpListByUnionIds_mapsRelatedPersonAndEnrichesReferralData() {
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), Constants.REFERRED);
        RelatedPerson relatedPerson = buildFollowUpRelatedPerson("498764", "Tia", "0550008870029");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(relatedPerson);

        ServiceRequest serviceRequest = buildFollowUpServiceRequest("498807", "498764", "498779", "14",
                Constants.REFERRED, "High risk pregnant woman, Gaps in ANC - ANC Visit  1");
        Bundle serviceRequestBundle = new Bundle();
        serviceRequestBundle.addEntry().setResource(serviceRequest);

        Organization organization = new Organization();
        organization.setId("14");
        organization.setName("NCD Upazila");
        Bundle organizationBundle = new Bundle();
        organizationBundle.addEntry().setResource(organization);

        Patient patient = new Patient();
        patient.setId("patient-resource");
        Bundle patientBundle = new Bundle();
        patientBundle.addEntry().setResource(patient);

        PatientDetailsDTO patientDetails = new PatientDetailsDTO();
        patientDetails.setIsReferred(true);

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("ServiceRequest")) {
                return serviceRequestBundle;
            }
            if (url.startsWith("Organization")) {
                return organizationBundle;
            }
            if (url.startsWith("Patient?")) {
                return patientBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("Encounter/498779")).thenReturn("498779");
        when(patientConverter.convertToPatientDetails(any(Patient.class), any(PatientDetailsDTO.class)))
                .thenReturn(patientDetails);

        List<ILoggingEvent> logs = new ArrayList<>();
        ResponseListDTO<FollowUpListDTO> response = captureCommonLogs(logs,
                () -> patientService.getFollowUpListByUnionIds(request));

        // UHIS-3144: the RelatedPerson/ServiceRequest rows are logged by id at DEBUG, never as JSON.
        assertLogged(logs, Level.DEBUG, "[getFollowUpListByUnionIds] RelatedPerson id=498764");
        assertLogged(logs, Level.DEBUG, "[getFollowUpListByUnionIds] ServiceRequest id=498807 memberId=498764");
        assertNoPersonalDataLogged(logs, "Tia", "0550008870029", TestConstants.PHONE_NUMBER, "json=",
                "\"resourceType\"");

        // With DEBUG off (the prod default) the per-row lines are not written at all.
        List<ILoggingEvent> infoLogs = new ArrayList<>();
        captureCommonLogs(infoLogs, Level.INFO, () -> patientService.getFollowUpListByUnionIds(request));
        assertNoPersonalDataLogged(infoLogs, "[getFollowUpListByUnionIds] RelatedPerson id=",
                "[getFollowUpListByUnionIds] ServiceRequest id=", "json=");

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals(1, response.getData().size());
        FollowUpListDTO followUp = response.getData().get(0);
        Assertions.assertEquals(498764L, followUp.getId());
        Assertions.assertEquals("498764", followUp.getMemberId());
        Assertions.assertEquals("Tia", followUp.getFirstName());
        Assertions.assertEquals("0550008870029", followUp.getPatientId());
        Assertions.assertEquals("498807", followUp.getServiceRequestId());
        Assertions.assertEquals("498779", followUp.getEncounterId());
        Assertions.assertEquals(498779L, followUp.getScreeningLogId());
        Assertions.assertEquals("NCD Upazila", followUp.getReferredSite());
        Assertions.assertEquals(List.of("High risk pregnant woman, Gaps in ANC - ANC Visit  1"),
                followUp.getReferredReasons());
        Assertions.assertTrue(followUp.getReferAssessment());
        // No BP/glucose observations → normal (null vitals are treated as normal)
        Assertions.assertEquals(Constants.RISK_STATUS_NORMAL, followUp.getRiskStatus());
        Assertions.assertEquals(FhirConstants.NATIONAL_ID, followUp.getIdentityType());
        Assertions.assertEquals(TestConstants.NATIONAL_ID, followUp.getIdentityValue());
        Assertions.assertEquals(TestConstants.NATIONAL_ID, followUp.getNationalId());
    }

    @Test
    void getFollowUpListByUnionIds_appliesNurseFollowUpFilters() {
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), Constants.REFERRED);
        request.setReferredSite(Constants.REFERRED_SITE_UHC);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setCvdRisk(Constants.CVD_RISK_HIGH);
        patientFilter.setDiagnosisType(Constants.DIAGNOSIS_TYPE_BOTH);
        patientFilter.setRiskStatus(Constants.RISK_STATUS_HIGH);
        request.setPatientFilter(patientFilter);

        RelatedPerson matchingMember = buildFollowUpRelatedPerson("1", "Match", "p1");
        RelatedPerson nonMatchingMember = buildFollowUpRelatedPerson("2", "Skip", "p2");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(2);
        relatedPersonBundle.addEntry().setResource(matchingMember);
        relatedPersonBundle.addEntry().setResource(nonMatchingMember);

        ServiceRequest matchingRequest = buildFollowUpServiceRequest("10", "1", "100", "14",
                Constants.REFERRED, "Symptoms, High BP, High BG");
        matchingRequest.addIdentifier().setSystem(FhirIdentifierConstants.REFERRAL_FACILITY_TYPE_SYSTEM_URL)
                .setValue(Constants.UPAZILA_HEALTH_COMPLEX);
        ServiceRequest nonMatchingRequest = buildFollowUpServiceRequest("20", "2", "200", "14",
                Constants.REFERRED, "High BG");
        nonMatchingRequest.addIdentifier().setSystem(FhirIdentifierConstants.REFERRAL_FACILITY_TYPE_SYSTEM_URL)
                .setValue(Constants.COMMUNITY_CLINIC);

        Bundle serviceRequestBundle = new Bundle();
        serviceRequestBundle.addEntry().setResource(matchingRequest);
        serviceRequestBundle.addEntry().setResource(nonMatchingRequest);

        Observation cvdScoreObservation = new Observation();
        cvdScoreObservation.setEncounter(new Reference("Encounter/100"));
        cvdScoreObservation.addIdentifier().setSystem(FhirIdentifierConstants.VITALS_TYPE_SYSTEM_URL)
                .setValue(Constants.CVD_RISK_SCORE);
        cvdScoreObservation.setValue(new IntegerType(22));
        Observation cvdLevelObservation = new Observation();
        cvdLevelObservation.setEncounter(new Reference("Encounter/100"));
        cvdLevelObservation.addIdentifier().setSystem(FhirIdentifierConstants.VITALS_TYPE_SYSTEM_URL)
                .setValue(Constants.CVD_RISK_LEVEL);
        cvdLevelObservation.setValue(new StringType("High risk"));
        Observation highRiskBpObservation = buildBpObservation("100", 165, 105);
        Bundle observationBundle = new Bundle();
        observationBundle.addEntry().setResource(cvdScoreObservation);
        observationBundle.addEntry().setResource(cvdLevelObservation);
        observationBundle.addEntry().setResource(highRiskBpObservation);

        Patient patient = new Patient();
        patient.setId("patient-resource");
        Bundle patientBundle = new Bundle();
        patientBundle.addEntry().setResource(patient);

        PatientDetailsDTO matchingDetails = new PatientDetailsDTO();
        matchingDetails.setCvdRiskScore("22");
        matchingDetails.setCvdRiskLevel("High risk");

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("ServiceRequest")) {
                return serviceRequestBundle;
            }
            if (url.startsWith("Observation")) {
                return observationBundle;
            }
            if (url.startsWith("Patient?")) {
                return patientBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("Encounter/100")).thenReturn("100");
        when(fhirUtils.getIdFromReference("Encounter/200")).thenReturn("200");
        when(patientConverter.convertToPatientDetails(any(Patient.class), any(PatientDetailsDTO.class)))
                .thenReturn(matchingDetails);

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertEquals(1L, response.getTotalCount());
        FollowUpListDTO followUp = response.getData().get(0);
        Assertions.assertEquals("1", followUp.getMemberId());
        Assertions.assertEquals(Constants.UPAZILA_HEALTH_COMPLEX, followUp.getReferredSite());
        Assertions.assertEquals("22", followUp.getCvdRiskScore());
        Assertions.assertEquals(Constants.RISK_STATUS_HIGH, followUp.getRiskStatus());
    }

    @Test
    void getFollowUpListByUnionIds_filtersReferredListByDiagnosisTypeHypertensionOnly() {
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), Constants.REFERRED);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setDiagnosisType(Constants.DIAGNOSIS_TYPE_HYPERTENSION);
        request.setPatientFilter(patientFilter);

        RelatedPerson bothMember = buildFollowUpRelatedPerson("1", "Both", "p1");
        RelatedPerson hypertensionOnlyMember = buildFollowUpRelatedPerson("2", "HtnOnly", "p2");
        RelatedPerson diabetesOnlyMember = buildFollowUpRelatedPerson("3", "DiabetesOnly", "p3");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(3);
        relatedPersonBundle.addEntry().setResource(bothMember);
        relatedPersonBundle.addEntry().setResource(hypertensionOnlyMember);
        relatedPersonBundle.addEntry().setResource(diabetesOnlyMember);

        ServiceRequest bothRequest = buildFollowUpServiceRequest("10", "1", "100", "14",
                Constants.REFERRED, "Symptoms, High BP, High BG");
        ServiceRequest hypertensionRequest = buildFollowUpServiceRequest("20", "2", "200", "14",
                Constants.REFERRED, "Symptoms, High BP");
        ServiceRequest diabetesRequest = buildFollowUpServiceRequest("30", "3", "300", "14",
                Constants.REFERRED, "Symptoms, High BG");

        Bundle serviceRequestBundle = new Bundle();
        serviceRequestBundle.addEntry().setResource(bothRequest);
        serviceRequestBundle.addEntry().setResource(hypertensionRequest);
        serviceRequestBundle.addEntry().setResource(diabetesRequest);

        Patient patient = new Patient();
        patient.setId("patient-resource");
        Bundle patientBundle = new Bundle();
        patientBundle.addEntry().setResource(patient);

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("ServiceRequest")) {
                return serviceRequestBundle;
            }
            if (url.startsWith("Patient?")) {
                return patientBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("Encounter/100")).thenReturn("100");
        when(fhirUtils.getIdFromReference("Encounter/200")).thenReturn("200");
        when(fhirUtils.getIdFromReference("Encounter/300")).thenReturn("300");
        when(patientConverter.convertToPatientDetails(any(Patient.class), any(PatientDetailsDTO.class)))
                .thenAnswer(invocation -> invocation.getArgument(1));

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertEquals("2", response.getData().get(0).getMemberId());
    }

    @Test
    void getFollowUpListByUnionIds_filtersReferredListByDiagnosisTypeDiabetesOnly() {
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), Constants.REFERRED);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setDiagnosisType(Constants.DIAGNOSIS_TYPE_DIABETES);
        request.setPatientFilter(patientFilter);

        RelatedPerson bothMember = buildFollowUpRelatedPerson("1", "Both", "p1");
        RelatedPerson hypertensionOnlyMember = buildFollowUpRelatedPerson("2", "HtnOnly", "p2");
        RelatedPerson diabetesOnlyMember = buildFollowUpRelatedPerson("3", "DiabetesOnly", "p3");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(3);
        relatedPersonBundle.addEntry().setResource(bothMember);
        relatedPersonBundle.addEntry().setResource(hypertensionOnlyMember);
        relatedPersonBundle.addEntry().setResource(diabetesOnlyMember);

        ServiceRequest bothRequest = buildFollowUpServiceRequest("10", "1", "100", "14",
                Constants.REFERRED, "Symptoms, High BP, High BG");
        ServiceRequest hypertensionRequest = buildFollowUpServiceRequest("20", "2", "200", "14",
                Constants.REFERRED, "Symptoms, High BP");
        ServiceRequest diabetesRequest = buildFollowUpServiceRequest("30", "3", "300", "14",
                Constants.REFERRED, "Symptoms, High BG");

        Bundle serviceRequestBundle = new Bundle();
        serviceRequestBundle.addEntry().setResource(bothRequest);
        serviceRequestBundle.addEntry().setResource(hypertensionRequest);
        serviceRequestBundle.addEntry().setResource(diabetesRequest);

        Patient patient = new Patient();
        patient.setId("patient-resource");
        Bundle patientBundle = new Bundle();
        patientBundle.addEntry().setResource(patient);

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("ServiceRequest")) {
                return serviceRequestBundle;
            }
            if (url.startsWith("Patient?")) {
                return patientBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("Encounter/100")).thenReturn("100");
        when(fhirUtils.getIdFromReference("Encounter/200")).thenReturn("200");
        when(fhirUtils.getIdFromReference("Encounter/300")).thenReturn("300");
        when(patientConverter.convertToPatientDetails(any(Patient.class), any(PatientDetailsDTO.class)))
                .thenAnswer(invocation -> invocation.getArgument(1));

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertEquals("3", response.getData().get(0).getMemberId());
    }

    @Test
    void getFollowUpListByUnionIds_filtersByComputedBpGlucoseRiskStatus() {
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), Constants.REFERRED);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setRiskStatus(Constants.RISK_STATUS_LOW);
        request.setPatientFilter(patientFilter);

        RelatedPerson highMember = buildFollowUpRelatedPerson("1", "High", "p1");
        RelatedPerson lowMember = buildFollowUpRelatedPerson("2", "Low", "p2");
        RelatedPerson normalMember = buildFollowUpRelatedPerson("3", "None", "p3");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(3);
        relatedPersonBundle.addEntry().setResource(highMember);
        relatedPersonBundle.addEntry().setResource(lowMember);
        relatedPersonBundle.addEntry().setResource(normalMember);

        Bundle serviceRequestBundle = new Bundle();
        serviceRequestBundle.addEntry().setResource(
                buildFollowUpServiceRequest("10", "1", "100", "14", Constants.REFERRED, "High BP"));
        serviceRequestBundle.addEntry().setResource(
                buildFollowUpServiceRequest("20", "2", "200", "14", Constants.REFERRED, "High BP"));
        serviceRequestBundle.addEntry().setResource(
                buildFollowUpServiceRequest("30", "3", "300", "14", Constants.REFERRED, "Symptoms"));

        Bundle observationBundle = new Bundle();
        observationBundle.addEntry().setResource(buildBpObservation("100", 165, 105));
        observationBundle.addEntry().setResource(buildBpObservation("200", 145, 92));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("ServiceRequest")) {
                return serviceRequestBundle;
            }
            if (url.startsWith("Observation")) {
                return observationBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("Encounter/100")).thenReturn("100");
        when(fhirUtils.getIdFromReference("Encounter/200")).thenReturn("200");
        when(fhirUtils.getIdFromReference("Encounter/300")).thenReturn("300");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertEquals("2", response.getData().get(0).getMemberId());
        Assertions.assertEquals(Constants.RISK_STATUS_LOW, response.getData().get(0).getRiskStatus());
    }

    @Test
    void getFollowUpListByUnionIds_prefersServiceRequestMatchingFollowUpType() {
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), Constants.REFERRED);
        RelatedPerson relatedPerson = buildFollowUpRelatedPerson("498764", "Tia", "0550008870029");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(relatedPerson);

        ServiceRequest screenedRequest = buildFollowUpServiceRequest("100", "498764", "111", "14",
                FhirConstants.SCREENED, "Screened reason");
        screenedRequest.setAuthoredOn(new Date(System.currentTimeMillis() - 86_400_000L));

        ServiceRequest referredRequest = buildFollowUpServiceRequest("200", "498764", "222", "14",
                Constants.REFERRED, "Referred reason");
        referredRequest.setAuthoredOn(new Date());

        Bundle serviceRequestBundle = new Bundle();
        serviceRequestBundle.addEntry().setResource(screenedRequest);
        serviceRequestBundle.addEntry().setResource(referredRequest);

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("ServiceRequest")) {
                return serviceRequestBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("Encounter/222")).thenReturn("222");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        FollowUpListDTO followUp = response.getData().get(0);
        Assertions.assertEquals("200", followUp.getServiceRequestId());
        Assertions.assertEquals("222", followUp.getEncounterId());
    }

    @Test
    void getFollowUpListByUnionIds_screenedFollowUpType_excludesRegisteredMembersInFhirQuery() {
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), FhirConstants.SCREENED);
        Bundle emptyBundle = new Bundle();
        emptyBundle.setTotal(0);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(emptyBundle);

        patientService.getFollowUpListByUnionIds(request);

        verify(restApiUtil).getBatchRequestForCurrentUser(argThat(url -> url.startsWith("RelatedPerson")
                && url.contains(String.format(Constants.IDENTIFIER_NOT,
                        FhirIdentifierConstants.PATIENT_REGISTERED_SYSTEM_URL, Constants.STRING_TRUE))
                && !url.contains(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL + Constants.VERTICAL_BAR
                        + FhirConstants.SCREENED)
                && !url.contains(Constants.SP_PATIENT_STATUS + Constants.EQUAL_SYMBOL)));
    }

    @Test
    void getFollowUpListByUnionIds_referredFollowUpType_excludesRegisteredMembersInFhirQuery() {
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), Constants.REFERRED);
        Bundle emptyBundle = new Bundle();
        emptyBundle.setTotal(0);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(emptyBundle);

        patientService.getFollowUpListByUnionIds(request);

        verify(restApiUtil).getBatchRequestForCurrentUser(argThat(url -> url.startsWith("RelatedPerson")
                && url.contains(String.format(Constants.IDENTIFIER_NOT,
                        FhirIdentifierConstants.PATIENT_REGISTERED_SYSTEM_URL, Constants.STRING_TRUE))));
    }

    @Test
    void getFollowUpListByUnionIds_referredFollowUpType_excludesCompletedServiceRequest() {
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), Constants.REFERRED);
        RelatedPerson relatedPerson = buildFollowUpRelatedPerson("498764", "Tia", "0550008870029");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(relatedPerson);

        ServiceRequest serviceRequest = buildFollowUpServiceRequest("498807", "498764", "498779", "14",
                Constants.REFERRED, "High BG");
        serviceRequest.setStatus(ServiceRequest.ServiceRequestStatus.COMPLETED);
        Bundle serviceRequestBundle = new Bundle();
        serviceRequestBundle.addEntry().setResource(serviceRequest);

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("ServiceRequest")) {
                return serviceRequestBundle;
            }
            return new Bundle();
        });

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(0L, response.getTotalCount());
        Assertions.assertTrue(response.getData().isEmpty());
    }

    @Test
    void getFollowUpListByUnionIds_screenedFollowUpType_returnsUnregisteredAssessedMember() {
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), FhirConstants.SCREENED);
        RelatedPerson relatedPerson = buildFollowUpRelatedPerson("498764", "Tia", "0550008870029");
        relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
                .setValue(FhirConstants.ASSESSED);

        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(relatedPerson);

        ServiceRequest serviceRequest = buildFollowUpServiceRequest("498807", "498764", "498779", "14",
                FhirConstants.ASSESSED, "Assessment follow-up");
        // Past grace period: eligible from day 6 onward
        serviceRequest.setAuthoredOn(Date.from(Instant.now().minus(6, ChronoUnit.DAYS)));
        Bundle serviceRequestBundle = new Bundle();
        serviceRequestBundle.addEntry().setResource(serviceRequest);

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("ServiceRequest")) {
                return serviceRequestBundle;
            }
            if (url.startsWith("Patient?")) {
                Bundle patientBundle = new Bundle();
                patientBundle.addEntry().setResource(new Patient());
                return patientBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("Encounter/498779")).thenReturn("498779");
        when(patientConverter.convertToPatientDetails(any(Patient.class), any(PatientDetailsDTO.class)))
                .thenReturn(new PatientDetailsDTO());

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertEquals("498764", response.getData().get(0).getMemberId());
    }

    @Test
    void getFollowUpListByUnionIds_screenedFollowUpType_excludesWithinGracePeriod() {
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), FhirConstants.SCREENED);
        RelatedPerson relatedPerson = buildFollowUpRelatedPerson("498764", "Tia", "0550008870029");

        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(relatedPerson);

        ServiceRequest serviceRequest = buildFollowUpServiceRequest("498807", "498764", "498779", "14",
                FhirConstants.SCREENED, "Screened reason");
        // Exactly 5 complete days elapsed — still within grace period
        serviceRequest.setAuthoredOn(Date.from(Instant.now().minus(5, ChronoUnit.DAYS)));
        Bundle serviceRequestBundle = new Bundle();
        serviceRequestBundle.addEntry().setResource(serviceRequest);

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("ServiceRequest")) {
                return serviceRequestBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("Encounter/498779")).thenReturn("498779");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(0L, response.getTotalCount());
        Assertions.assertTrue(response.getData().isEmpty());
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(argThat(url -> url.startsWith("Patient?")));
    }

    @Test
    void getFollowUpListByUnionIds_screenedFollowUpType_excludesScreenedToday() {
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), FhirConstants.SCREENED);
        RelatedPerson relatedPerson = buildFollowUpRelatedPerson("498764", "Tia", "0550008870029");

        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(relatedPerson);

        ServiceRequest serviceRequest = buildFollowUpServiceRequest("498807", "498764", "498779", "14",
                FhirConstants.SCREENED, "Screened reason");
        serviceRequest.setAuthoredOn(new Date());
        Bundle serviceRequestBundle = new Bundle();
        serviceRequestBundle.addEntry().setResource(serviceRequest);

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("ServiceRequest")) {
                return serviceRequestBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("Encounter/498779")).thenReturn("498779");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(0L, response.getTotalCount());
        Assertions.assertTrue(response.getData().isEmpty());
    }

    @Test
    void getFollowUpListByUnionIds_screenedFollowUpType_excludesWhenNoServiceRequestDate() {
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), FhirConstants.SCREENED);
        RelatedPerson relatedPerson = buildFollowUpRelatedPerson("498764", "Tia", "0550008870029");

        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(relatedPerson);

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("ServiceRequest")) {
                return new Bundle();
            }
            return new Bundle();
        });

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(0L, response.getTotalCount());
        Assertions.assertTrue(response.getData().isEmpty());
    }

    @Test
    void getFollowUpListByUnionIds_screenedFollowUpType_backfillsPastIneligibleFirstPage() {
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), FhirConstants.SCREENED);
        int pageSize = Constants.FOLLOW_UP_BACKFILL_PAGE_SIZE;

        Bundle firstPage = new Bundle();
        Bundle serviceRequestBundle = new Bundle();
        for (int i = 0; i < pageSize; i++) {
            String memberId = "ineligible-" + i;
            firstPage.addEntry().setResource(buildFollowUpRelatedPerson(memberId, "Recent" + i, "p" + i));
            ServiceRequest recentSr = buildFollowUpServiceRequest("sr-in-" + i, memberId, "enc-in-" + i, "14",
                    FhirConstants.SCREENED, "Screened recently");
            recentSr.setAuthoredOn(new Date());
            serviceRequestBundle.addEntry().setResource(recentSr);
        }
        firstPage.setTotal(pageSize + 1);

        RelatedPerson eligibleMember = buildFollowUpRelatedPerson("345248", "Mahamuda", "0550008870030");
        Bundle secondPage = new Bundle();
        secondPage.setTotal(pageSize + 1);
        secondPage.addEntry().setResource(eligibleMember);

        ServiceRequest eligibleSr = buildFollowUpServiceRequest("sr-eligible", "345248", "enc-eligible", "14",
                FhirConstants.SCREENED, "Screened past grace");
        eligibleSr.setAuthoredOn(Date.from(Instant.now().minus(6, ChronoUnit.DAYS)));
        serviceRequestBundle.addEntry().setResource(eligibleSr);

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                if (url.contains("_getpagesoffset=0")) {
                    return firstPage;
                }
                return new Bundle();
            }
            if (url.startsWith("ServiceRequest")) {
                return serviceRequestBundle;
            }
            if (url.startsWith("Patient?")) {
                Bundle patientBundle = new Bundle();
                patientBundle.addEntry().setResource(new Patient());
                return patientBundle;
            }
            return new Bundle();
        });
        when(restApiUtil.getNextPage(firstPage)).thenReturn(secondPage);
        when(fhirUtils.getIdFromReference(anyString())).thenAnswer(invocation -> {
            String reference = invocation.getArgument(0);
            return reference.contains("/") ? reference.substring(reference.indexOf('/') + 1) : reference;
        });
        when(patientConverter.convertToPatientDetails(any(Patient.class), any(PatientDetailsDTO.class)))
                .thenReturn(new PatientDetailsDTO());

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertEquals("345248", response.getData().get(0).getMemberId());
        verify(restApiUtil, atLeastOnce()).getNextPage(firstPage);
    }

    @Test
    void getFollowUpListByUnionIds_nonScreenedFollowUpType_doesNotApplyGracePeriodFilter() {
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), Constants.REFERRED);
        RelatedPerson relatedPerson = buildFollowUpRelatedPerson("498764", "Tia", "0550008870029");

        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(relatedPerson);

        ServiceRequest serviceRequest = buildFollowUpServiceRequest("498807", "498764", "498779", "14",
                Constants.REFERRED, "Referred reason");
        // Screened today — would be excluded for SCREENED, but REFERRED must still return
        serviceRequest.setAuthoredOn(new Date());
        Bundle serviceRequestBundle = new Bundle();
        serviceRequestBundle.addEntry().setResource(serviceRequest);

        Organization organization = new Organization();
        organization.setId("14");
        organization.setName("Test Clinic");
        Bundle organizationBundle = new Bundle();
        organizationBundle.addEntry().setResource(organization);

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("ServiceRequest")) {
                return serviceRequestBundle;
            }
            if (url.startsWith("Organization")) {
                return organizationBundle;
            }
            if (url.startsWith("Patient?")) {
                Bundle patientBundle = new Bundle();
                patientBundle.addEntry().setResource(new Patient());
                return patientBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("Encounter/498779")).thenReturn("498779");
        when(patientConverter.convertToPatientDetails(any(Patient.class), any(PatientDetailsDTO.class)))
                .thenReturn(new PatientDetailsDTO());

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertEquals("498764", response.getData().get(0).getMemberId());
    }

    @Test
    void getFollowUpListByUnionIds_overdueFollowUpType_requiresRegisteredMembersInFhirQuery() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        Bundle emptyBundle = new Bundle();
        emptyBundle.setTotal(0);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(emptyBundle);

        patientService.getFollowUpListByUnionIds(request);

        verify(restApiUtil).getBatchRequestForCurrentUser(argThat(url -> url.startsWith("RelatedPerson")
                && url.contains(StringUtil.concatString(FhirIdentifierConstants.ORGANIZATION_ID_SYSTEM_URL,
                        Constants.VERTICAL_BAR, "14"))
                && !url.contains(FhirIdentifierConstants.UNION_SYSTEM_URL)
                && url.contains(StringUtil.concatString(FhirIdentifierConstants.PATIENT_REGISTERED_SYSTEM_URL,
                        Constants.VERTICAL_BAR, Constants.STRING_TRUE))));
    }

    @Test
    void getFollowUpListByUnionIds_overdueFollowUpType_returnsMemberWithOverdueMedicalReviewAppointment() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        RelatedPerson relatedPerson = buildRegisteredFollowUpRelatedPerson("498764", "Tia", "0550008870029");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(relatedPerson);

        Appointment medicalReviewAppointment = buildFollowUpAppointment("appt-1", "498764",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(1, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(medicalReviewAppointment);

        Bundle encounterBundle = buildNcdMedicalReviewEncounterBundle("498764");

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/498764")).thenReturn("498764");

        List<ILoggingEvent> logs = new ArrayList<>();
        ResponseListDTO<FollowUpListDTO> response = captureCommonLogs(logs,
                () -> patientService.getFollowUpListByUnionIds(request));

        assertNoPersonalDataLogged(logs, "Tia", "0550008870029", TestConstants.PHONE_NUMBER, "json=",
                "\"resourceType\"");

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertNotNull(response.getData().get(0).getNextMedicalReviewDate());
        Assertions.assertNotNull(response.getData().get(0).getLastReviewDate());
        Assertions.assertEquals(Constants.REFERRED_SITE_UHC, response.getData().get(0).getReferredSite());
    }

    @Test
    void getFollowUpListByUnionIds_overdueFollowUpType_marksCcWhenPrescribedFacilityUpdateIsAfterLastReview() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        stubOverdueFollowUpListFhir(bundleOf(
                buildPrescribedFacilityUpdateRequest("sr-cc", "498764", daysAgo(5))), "498764");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertEquals(Constants.REFERRED_SITE_CC, response.getData().get(0).getReferredSite());
    }

    @Test
    void getFollowUpListByUnionIds_overdueFollowUpType_staysUhcWhenPrescribedFacilityUpdateIsBeforeLastReview() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        stubOverdueFollowUpListFhir(bundleOf(
                buildPrescribedFacilityUpdateRequest("sr-uhc", "498764", daysAgo(40))), "498764");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertEquals(Constants.REFERRED_SITE_UHC, response.getData().get(0).getReferredSite());
    }

    @Test
    void getFollowUpListByUnionIds_overdueFollowUpType_ignoresNonPrescribedFacilityServiceRequest() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        ServiceRequest otherRequest = buildFollowUpServiceRequest("sr-other", "498764", "enc-other", "14",
                Constants.REFERRED, "High BP");
        otherRequest.setAuthoredOn(daysAgo(5));
        stubOverdueFollowUpListFhir(bundleOf(otherRequest), "498764");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertEquals(Constants.REFERRED_SITE_UHC, response.getData().get(0).getReferredSite());
    }

    @Test
    void getFollowUpListByUnionIds_overdueFollowUpType_usesEarliestPrescribedFacilityUpdate() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        // Earliest update is before last review (30d); a later one after last review must not flip to CC.
        stubOverdueFollowUpListFhir(bundleOf(
                buildPrescribedFacilityUpdateRequest("sr-later", "498764", daysAgo(5)),
                buildPrescribedFacilityUpdateRequest("sr-earliest", "498764", daysAgo(40))), "498764");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertEquals(Constants.REFERRED_SITE_UHC, response.getData().get(0).getReferredSite());
    }

    @Test
    void getFollowUpListByUnionIds_overdueFollowUpType_filtersByReferredSiteUhc() {
        PatientRequestDTO request = buildOverdueReferredSiteFilterRequest(Constants.REFERRED_SITE_UHC);
        stubOverdueUhcAndCcMembers();

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertEquals("uhc-member", response.getData().get(0).getMemberId());
        Assertions.assertEquals(Constants.REFERRED_SITE_UHC, response.getData().get(0).getReferredSite());
    }

    @Test
    void getFollowUpListByUnionIds_overdueFollowUpType_filtersByReferredSiteCc() {
        PatientRequestDTO request = buildOverdueReferredSiteFilterRequest(Constants.REFERRED_SITE_CC);
        stubOverdueUhcAndCcMembers();

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertEquals("cc-member", response.getData().get(0).getMemberId());
        Assertions.assertEquals(Constants.REFERRED_SITE_CC, response.getData().get(0).getReferredSite());
    }

    @Test
    void getFollowUpListByUnionIds_overdueFollowUpType_filtersByReferredSiteUhcFullNameAlias() {
        PatientRequestDTO request = buildOverdueReferredSiteFilterRequest(Constants.UPAZILA_HEALTH_COMPLEX);
        stubOverdueUhcAndCcMembers();

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertEquals("uhc-member", response.getData().get(0).getMemberId());
    }

    @Test
    void getFollowUpListByUnionIds_overdueFollowUpType_filtersByReferredSiteCcFullNameAlias() {
        PatientRequestDTO request = buildOverdueReferredSiteFilterRequest(Constants.COMMUNITY_CLINIC);
        stubOverdueUhcAndCcMembers();

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertEquals("cc-member", response.getData().get(0).getMemberId());
    }

    @Test
    void getFollowUpListByUnionIds_overdueFollowUpType_blankReferredSiteKeepsUhcAndCcMembers() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        stubOverdueUhcAndCcMembers();

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(2L, response.getTotalCount());
        Set<String> memberIds = response.getData().stream()
                .map(FollowUpListDTO::getMemberId)
                .collect(Collectors.toSet());
        Assertions.assertEquals(Set.of("uhc-member", "cc-member"), memberIds);
    }

    @Test
    void getFollowUpListByUnionIds_overdueFollowUpType_setsEncounterIdFromLatestNcdMedicalReviewEncounter() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        RelatedPerson relatedPerson = buildRegisteredFollowUpRelatedPerson("498764", "Tia", "0550008870029");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(relatedPerson);

        Appointment medicalReviewAppointment = buildFollowUpAppointment("appt-1", "498764",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(1, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(medicalReviewAppointment);

        Encounter ncdMedicalReviewEncounter = buildNcdMedicalReviewEncounter("ncd-enc-99", "498764", null);
        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(ncdMedicalReviewEncounter);

        // patientType is now threshold-computed from BP/BG Observations, not the NCD status stamp.
        Bundle observationBundle = new Bundle();
        observationBundle.addEntry().setResource(buildBpObservation("ncd-enc-99", 120, 80));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            if (url.startsWith("Observation")) {
                return observationBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/498764")).thenReturn("498764");
        when(fhirUtils.getIdFromReference("Encounter/ncd-enc-99")).thenReturn("ncd-enc-99");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertEquals("ncd-enc-99", response.getData().get(0).getEncounterId());
        Assertions.assertEquals(Constants.PATIENT_TYPE_CONTROLLED, response.getData().get(0).getPatientType());
    }

    @Test
    void getFollowUpListByUnionIds_overdueFollowUpType_setsPatientTypeWithoutFilter() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        RelatedPerson relatedPerson = buildRegisteredFollowUpRelatedPerson("498764", "Tia", "0550008870029");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(relatedPerson);

        Appointment medicalReviewAppointment = buildFollowUpAppointment("appt-1", "498764",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(1, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(medicalReviewAppointment);

        Encounter ncdMedicalReviewEncounter = buildNcdMedicalReviewEncounter("ncd-enc-1", "498764", null);
        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(ncdMedicalReviewEncounter);

        // Uncontrolled BP on the latest vitals Encounter, captured with no role/user restriction.
        Bundle observationBundle = new Bundle();
        observationBundle.addEntry().setResource(buildBpObservation("ncd-enc-1", 165, 105));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            if (url.startsWith("Observation")) {
                return observationBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/498764")).thenReturn("498764");
        when(fhirUtils.getIdFromReference("Encounter/ncd-enc-1")).thenReturn("ncd-enc-1");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertEquals(Constants.PATIENT_TYPE_UNCONTROLLED, response.getData().get(0).getPatientType());
    }

    @Test
    void getFollowUpListByUnionIds_overdueFollowUpType_excludesFutureMedicalReviewAppointment() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        RelatedPerson relatedPerson = buildRegisteredFollowUpRelatedPerson("498764", "Tia", "0550008870029");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(relatedPerson);

        Appointment medicalReviewAppointment = buildFollowUpAppointment("appt-1", "498764",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().plus(2, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(medicalReviewAppointment);

        // Last review is in OVERDUE range, so only the not-yet-missed next visit can exclude here.
        Bundle encounterBundle = buildNcdMedicalReviewEncounterBundle("498764");

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/498764")).thenReturn("498764");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(0L, response.getTotalCount());
        Assertions.assertTrue(response.getData().isEmpty());
    }

    @Test
    void getFollowUpListByUnionIds_overdueFollowUpType_excludesMissedVisitRange() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        RelatedPerson relatedPerson = buildRegisteredFollowUpRelatedPerson("498764", "Tia", "0550008870029");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(relatedPerson);

        Appointment medicalReviewAppointment = buildFollowUpAppointment("appt-1", "498764",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(90, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(medicalReviewAppointment);

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(buildNcdMedicalReviewEncounter("ncd-enc-1", "498764",
                Constants.PATIENT_STATUS_CONTROLLED, daysAgo(90)));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/498764")).thenReturn("498764");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(0L, response.getTotalCount());
        Assertions.assertTrue(response.getData().isEmpty());
    }

    @Test
    void getFollowUpListByUnionIds_missedVisitFollowUpType_returnsMemberWithDueMedicalReviewAppointment() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.MISSED_VISIT);
        RelatedPerson relatedPerson = buildRegisteredFollowUpRelatedPerson("498764", "Tia", "0550008870029");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(relatedPerson);

        Appointment medicalReviewAppointment = buildFollowUpAppointment("appt-2", "498764",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(90, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(medicalReviewAppointment);

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(buildNcdMedicalReviewEncounter("ncd-enc-1", "498764",
                Constants.PATIENT_STATUS_CONTROLLED, daysAgo(90)));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/498764")).thenReturn("498764");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertNotNull(response.getData().get(0).getNextMedicalReviewDate());
    }

    @Test
    void getFollowUpListByUnionIds_missedVisitFollowUpType_excludesOverdueRange() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.MISSED_VISIT);
        RelatedPerson relatedPerson = buildRegisteredFollowUpRelatedPerson("498764", "Tia", "0550008870029");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(relatedPerson);

        Appointment medicalReviewAppointment = buildFollowUpAppointment("appt-2", "498764",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(89, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(medicalReviewAppointment);

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(buildNcdMedicalReviewEncounter("ncd-enc-1", "498764",
                Constants.PATIENT_STATUS_CONTROLLED, daysAgo(89)));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/498764")).thenReturn("498764");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(0L, response.getTotalCount());
        Assertions.assertTrue(response.getData().isEmpty());
    }

    @Test
    void getFollowUpListByUnionIds_ltfFollowUpType_returnsMemberOverdueThreeSixtySixDays() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.LTF);
        RelatedPerson relatedPerson = buildRegisteredFollowUpRelatedPerson("498764", "Tia", "0550008870029");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(relatedPerson);

        Appointment medicalReviewAppointment = buildFollowUpAppointment("appt-3", "498764",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE,
                Date.from(Instant.now().minus(366, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(medicalReviewAppointment);

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(buildNcdMedicalReviewEncounter("ncd-enc-1", "498764",
                Constants.PATIENT_STATUS_CONTROLLED, daysAgo(366)));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/498764")).thenReturn("498764");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertNotNull(response.getData().get(0).getNextMedicalReviewDate());
    }

    @Test
    void getFollowUpListByUnionIds_ltfFollowUpType_excludesMissedVisitRange() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.LTF);
        RelatedPerson relatedPerson = buildRegisteredFollowUpRelatedPerson("498764", "Tia", "0550008870029");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(relatedPerson);

        Appointment medicalReviewAppointment = buildFollowUpAppointment("appt-4", "498764",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE,
                Date.from(Instant.now().minus(365, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(medicalReviewAppointment);

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(buildNcdMedicalReviewEncounter("ncd-enc-1", "498764",
                Constants.PATIENT_STATUS_CONTROLLED, daysAgo(365)));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/498764")).thenReturn("498764");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(0L, response.getTotalCount());
        Assertions.assertTrue(response.getData().isEmpty());
    }

    /**
     * A member reviewed 110 days ago whose next visit was scheduled 80 days ago is 80 days past the
     * appointment but 110 days past the last visit, so the last visit date puts them in
     * MISSED_VISIT even though the next visit date alone would have said OVERDUE.
     */
    @Test
    void getFollowUpListByUnionIds_overdueFollowUpType_excludesMemberWhoseLastReviewIsInMissedVisitRange() {
        ResponseListDTO<FollowUpListDTO> response = executeTeleSupportCategorization(Constants.OVERDUE,
                daysAgo(80), daysAgo(110));

        Assertions.assertEquals(0L, response.getTotalCount());
        Assertions.assertTrue(response.getData().isEmpty());
    }

    @Test
    void getFollowUpListByUnionIds_missedVisitFollowUpType_includesMemberWhoseLastReviewIsInMissedVisitRange() {
        ResponseListDTO<FollowUpListDTO> response = executeTeleSupportCategorization(Constants.MISSED_VISIT,
                daysAgo(80), daysAgo(110));

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals("498764", response.getData().get(0).getMemberId());
    }

    @Test
    void getFollowUpListByUnionIds_ltfFollowUpType_includesMemberWhoseLastReviewIsPastThreeSixtyFiveDays() {
        ResponseListDTO<FollowUpListDTO> response = executeTeleSupportCategorization(Constants.LTF,
                daysAgo(355), daysAgo(385));

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals("498764", response.getData().get(0).getMemberId());
    }

    @Test
    void getFollowUpListByUnionIds_missedVisitFollowUpType_excludesMemberWithUpcomingNextVisit() {
        ResponseListDTO<FollowUpListDTO> response = executeTeleSupportCategorization(Constants.MISSED_VISIT,
                Date.from(Instant.now().plus(5, ChronoUnit.DAYS)), daysAgo(200));

        Assertions.assertEquals(0L, response.getTotalCount());
        Assertions.assertTrue(response.getData().isEmpty());
    }

    /**
     * When FHIR returns ncdmedicalreview Encounters with the older first follow-up before the newer
     * one (sort drift), Tele Support must still use the latest period.start so a second Nurse
     * Follow-up at 70 days ago moves the member out of MISSED_VISIT into OVERDUE.
     */
    @Test
    void getFollowUpListByUnionIds_picksLatestLastReviewDateWhenEncounterBundleOrderIsOldestFirst() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry()
                .setResource(buildRegisteredFollowUpRelatedPerson("498764", "Tia", "0550008870029"));

        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(buildFollowUpAppointment("appt-1", "498764",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, daysAgo(10)));

        Date firstFollowUp = daysAgo(90);
        Date secondFollowUp = daysAgo(70);
        Bundle encounterBundle = new Bundle();
        // Deliberately oldest-first — the opposite of _sort=-date — to prove client-side max wins.
        encounterBundle.addEntry().setResource(buildNcdMedicalReviewEncounter("ncd-enc-old", "498764",
                Constants.PATIENT_STATUS_CONTROLLED, firstFollowUp));
        encounterBundle.addEntry().setResource(buildNcdMedicalReviewEncounter("ncd-enc-new", "498764",
                Constants.PATIENT_STATUS_CONTROLLED, secondFollowUp));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/498764")).thenReturn("498764");

        ResponseListDTO<FollowUpListDTO> overdue = patientService.getFollowUpListByUnionIds(request);
        Assertions.assertEquals(1L, overdue.getTotalCount());
        Assertions.assertEquals("ncd-enc-new", overdue.getData().get(0).getEncounterId());
        Assertions.assertEquals(secondFollowUp, overdue.getData().get(0).getLastReviewDate());

        request.setFollowUpType(Constants.MISSED_VISIT);
        ResponseListDTO<FollowUpListDTO> missedVisit = patientService.getFollowUpListByUnionIds(request);
        Assertions.assertEquals(0L, missedVisit.getTotalCount());
        Assertions.assertTrue(missedVisit.getData().isEmpty());
    }

    @Test
    void getFollowUpListByUnionIds_overdueFollowUpType_excludesMemberWithoutNcdMedicalReviewEncounter() {
        ResponseListDTO<FollowUpListDTO> response = executeTeleSupportCategorization(Constants.OVERDUE,
                daysAgo(5), null);

        Assertions.assertEquals(0L, response.getTotalCount());
        Assertions.assertTrue(response.getData().isEmpty());
    }

    /**
     * Runs the tele-support follow-up list for a single member with the given next visit date
     * (Appointment.start) and last visit date (latest ncdmedicalreview Encounter.period.start).
     * A null {@code lastReviewDate} stands for a member with no NCD medical review on record.
     */
    private ResponseListDTO<FollowUpListDTO> executeTeleSupportCategorization(String followUpType,
            Date nextVisitDate, Date lastReviewDate) {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", followUpType);
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry()
                .setResource(buildRegisteredFollowUpRelatedPerson("498764", "Tia", "0550008870029"));

        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(buildFollowUpAppointment("appt-1", "498764",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, nextVisitDate));

        Bundle encounterBundle = new Bundle();
        if (Objects.nonNull(lastReviewDate)) {
            encounterBundle.addEntry().setResource(buildNcdMedicalReviewEncounter("ncd-enc-1", "498764",
                    Constants.PATIENT_STATUS_CONTROLLED, lastReviewDate));
        }

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/498764")).thenReturn("498764");

        return patientService.getFollowUpListByUnionIds(request);
    }

    @Test
    void getFollowUpListByUnionIds_filtersByPatientTypeControlled() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setPatientType(Constants.PATIENT_TYPE_CONTROLLED);
        request.setPatientFilter(patientFilter);

        RelatedPerson controlledMember = buildRegisteredFollowUpRelatedPerson("1", "Controlled", "p1");
        RelatedPerson uncontrolledMember = buildRegisteredFollowUpRelatedPerson("2", "Uncontrolled", "p2");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(2);
        relatedPersonBundle.addEntry().setResource(controlledMember);
        relatedPersonBundle.addEntry().setResource(uncontrolledMember);

        Appointment controlledAppointment = buildFollowUpAppointment("appt-1", "1",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(5, ChronoUnit.DAYS)));
        Appointment uncontrolledAppointment = buildFollowUpAppointment("appt-2", "2",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(5, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(controlledAppointment);
        appointmentBundle.addEntry().setResource(uncontrolledAppointment);

        // patientType is now threshold-computed from BP/BG Observations on each member's latest
        // vitals Encounter, captured by any user — not from the NCD patientStatus extension.
        Encounter controlledEncounter = buildNcdMedicalReviewEncounter("enc-1", "1", null);
        Encounter uncontrolledEncounter = buildNcdMedicalReviewEncounter("enc-2", "2", null);
        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(controlledEncounter);
        encounterBundle.addEntry().setResource(uncontrolledEncounter);

        Bundle observationBundle = new Bundle();
        observationBundle.addEntry().setResource(buildBpObservation("enc-1", 120, 80));
        observationBundle.addEntry().setResource(buildBpObservation("enc-2", 165, 105));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            if (url.startsWith("Observation")) {
                return observationBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/1")).thenReturn("1");
        when(fhirUtils.getIdFromReference("RelatedPerson/2")).thenReturn("2");
        when(fhirUtils.getIdFromReference("Encounter/enc-1")).thenReturn("enc-1");
        when(fhirUtils.getIdFromReference("Encounter/enc-2")).thenReturn("enc-2");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertEquals("1", response.getData().get(0).getMemberId());
        Assertions.assertEquals(Constants.PATIENT_TYPE_CONTROLLED, response.getData().get(0).getPatientType());
    }

    @Test
    void getFollowUpListByUnionIds_filtersByPatientTypeUncontrolled() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setPatientType(Constants.PATIENT_TYPE_UNCONTROLLED);
        request.setPatientFilter(patientFilter);

        RelatedPerson member = buildRegisteredFollowUpRelatedPerson("1", "Uncontrolled", "p1");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(member);

        Appointment appointment = buildFollowUpAppointment("appt-1", "1",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(5, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(appointment);

        Encounter encounter = buildNcdMedicalReviewEncounter("enc-1", "1", null);
        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(encounter);

        // Uncontrolled via glucose this time (RBS >= 11.1), captured with no role restriction.
        Bundle observationBundle = new Bundle();
        observationBundle.addEntry().setResource(buildBgObservation("enc-1", 12, Constants.RBS));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            if (url.startsWith("Observation")) {
                return observationBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/1")).thenReturn("1");
        when(fhirUtils.getIdFromReference("Encounter/enc-1")).thenReturn("enc-1");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals(Constants.PATIENT_TYPE_UNCONTROLLED, response.getData().get(0).getPatientType());
    }

    @Test
    void getFollowUpListByUnionIds_patientTypeFilter_excludesWhenNoNcdStatus() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setPatientType(Constants.PATIENT_TYPE_CONTROLLED);
        request.setPatientFilter(patientFilter);

        RelatedPerson member = buildRegisteredFollowUpRelatedPerson("1", "NoStatus", "p1");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(member);

        Appointment appointment = buildFollowUpAppointment("appt-1", "1",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(5, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(appointment);

        // Reviewed within the OVERDUE window, but no BP/BG Observation exists on that Encounter —
        // patientType stays null (no recent reading), so the Controlled filter excludes the member.
        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(buildNcdMedicalReviewEncounter("ncd-enc-1", "1", null));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/1")).thenReturn("1");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(0L, response.getTotalCount());
        Assertions.assertTrue(response.getData().isEmpty());
    }

    @Test
    void getFollowUpListByUnionIds_patientType_classifiesUncontrolledFromNonNcdAssessmentEncounter() {
        // The member's ncdmedicalreview Encounter (which drives OVERDUE eligibility via
        // lastReviewDate) has no useful status, but a MORE RECENT plain "assessment" encounter
        // (not ncdmedicalreview) carries the BP — patientType must be computed from that reading
        // since it's the latest one, regardless of visit type or who captured it.
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setPatientType(Constants.PATIENT_TYPE_UNCONTROLLED);
        request.setPatientFilter(patientFilter);

        RelatedPerson member = buildRegisteredFollowUpRelatedPerson("1", "AssessmentOnly", "p1");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(member);

        Appointment appointment = buildFollowUpAppointment("appt-1", "1",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(5, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(appointment);

        Bundle medicalReviewBundle = new Bundle();
        medicalReviewBundle.addEntry().setResource(buildNcdMedicalReviewEncounter("ncd-enc-1", "1", null,
                daysAgo(10)));

        // More recent than the ncdmedicalreview encounter above.
        Bundle assessmentBundle = new Bundle();
        assessmentBundle.addEntry().setResource(buildAssessmentEncounter("assess-1", "1", daysAgo(2)));

        Bundle observationBundle = new Bundle();
        observationBundle.addEntry().setResource(buildBpObservation("assess-1", 150, 95));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (isEncounterTypeQuery(url, Constants.ASSESSMENT)) {
                return assessmentBundle;
            }
            if (isEncounterTypeQuery(url, Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE)) {
                return medicalReviewBundle;
            }
            if (url.startsWith("Observation")) {
                return observationBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/1")).thenReturn("1");
        when(fhirUtils.getIdFromReference("Encounter/assess-1")).thenReturn("assess-1");
        when(fhirUtils.getIdFromReference("Encounter/ncd-enc-1")).thenReturn("ncd-enc-1");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals(Constants.PATIENT_TYPE_UNCONTROLLED, response.getData().get(0).getPatientType());
    }

    @Test
    void getFollowUpListByUnionIds_patientType_classifiesUncontrolledWithoutRecencyGate() {
        // MISSED_VISIT members may have last readings older than 3 months — patientType must still
        // classify from that latest reading with no recency gate.
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.MISSED_VISIT);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setPatientType(Constants.PATIENT_TYPE_UNCONTROLLED);
        request.setPatientFilter(patientFilter);

        RelatedPerson member = buildRegisteredFollowUpRelatedPerson("1", "Stale", "p1");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(member);

        Appointment appointment = buildFollowUpAppointment("appt-1", "1",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(100, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(appointment);

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(buildNcdMedicalReviewEncounter("enc-1", "1", null, monthsAgo(6)));

        Bundle observationBundle = new Bundle();
        observationBundle.addEntry().setResource(buildBpObservation("enc-1", 150, 95));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            if (url.startsWith("Observation")) {
                return observationBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/1")).thenReturn("1");
        when(fhirUtils.getIdFromReference("Encounter/enc-1")).thenReturn("enc-1");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals(Constants.PATIENT_TYPE_UNCONTROLLED, response.getData().get(0).getPatientType());
    }

    @Test
    void getFollowUpListByUnionIds_patientType_classifiesControlledWithoutRecencyGate() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.MISSED_VISIT);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setPatientType(Constants.PATIENT_TYPE_CONTROLLED);
        request.setPatientFilter(patientFilter);

        RelatedPerson member = buildRegisteredFollowUpRelatedPerson("1", "ControlledStale", "p1");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(member);

        Appointment appointment = buildFollowUpAppointment("appt-1", "1",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(100, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(appointment);

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(buildNcdMedicalReviewEncounter("enc-1", "1", null, monthsAgo(6)));

        Bundle observationBundle = new Bundle();
        observationBundle.addEntry().setResource(buildBpObservation("enc-1", 130, 80));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            if (url.startsWith("Observation")) {
                return observationBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/1")).thenReturn("1");
        when(fhirUtils.getIdFromReference("Encounter/enc-1")).thenReturn("enc-1");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals(Constants.PATIENT_TYPE_CONTROLLED, response.getData().get(0).getPatientType());
    }

    @Test
    void getFollowUpListByUnionIds_patientType_uncontrolledAtExactBoundaryValues() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setPatientType(Constants.PATIENT_TYPE_UNCONTROLLED);
        request.setPatientFilter(patientFilter);

        RelatedPerson sbpBoundary = buildRegisteredFollowUpRelatedPerson("1", "SbpBoundary", "p1");
        RelatedPerson rbsBoundary = buildRegisteredFollowUpRelatedPerson("2", "RbsBoundary", "p2");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(2);
        relatedPersonBundle.addEntry().setResource(sbpBoundary);
        relatedPersonBundle.addEntry().setResource(rbsBoundary);

        Appointment appt1 = buildFollowUpAppointment("appt-1", "1",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(5, ChronoUnit.DAYS)));
        Appointment appt2 = buildFollowUpAppointment("appt-2", "2",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(5, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(appt1);
        appointmentBundle.addEntry().setResource(appt2);

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(buildNcdMedicalReviewEncounter("enc-1", "1", null));
        encounterBundle.addEntry().setResource(buildNcdMedicalReviewEncounter("enc-2", "2", null));

        // Exactly at the SBP >= 140 boundary (diastolic kept well below its own 90 boundary), and
        // exactly at the RBS >= 11.1 boundary — both must classify as Uncontrolled ("at or above").
        Bundle observationBundle = new Bundle();
        observationBundle.addEntry().setResource(buildBpObservation("enc-1", 140, 80));
        observationBundle.addEntry().setResource(buildBgObservation("enc-2", 11.1, Constants.RBS));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            if (url.startsWith("Observation")) {
                return observationBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/1")).thenReturn("1");
        when(fhirUtils.getIdFromReference("RelatedPerson/2")).thenReturn("2");
        when(fhirUtils.getIdFromReference("Encounter/enc-1")).thenReturn("enc-1");
        when(fhirUtils.getIdFromReference("Encounter/enc-2")).thenReturn("enc-2");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(2L, response.getTotalCount());
        Assertions.assertTrue(response.getData().stream()
                .allMatch(followUp -> Constants.PATIENT_TYPE_UNCONTROLLED.equals(followUp.getPatientType())));
    }

    @Test
    void getFollowUpListByUnionIds_patientType_noBpOrGlucoseObservationYieldsNullPatientType() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        RelatedPerson member = buildRegisteredFollowUpRelatedPerson("1", "NoVitals", "p1");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(member);

        Appointment appointment = buildFollowUpAppointment("appt-1", "1",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(5, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(appointment);

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(buildNcdMedicalReviewEncounter("enc-1", "1", null));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/1")).thenReturn("1");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertNull(response.getData().get(0).getPatientType());
    }

    @Test
    void getFollowUpListByUnionIds_redRiskOverdue_extremeReadingFromNonNcdEncounterIsRedRisk() {
        // Overdue Red Risk must depend solely on the latest reading, captured by any user on any
        // visit type — no CVD/symptom/follow-up/tenure dependency.
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setPatientType(Constants.PATIENT_TYPE_RED_RISK);
        request.setPatientFilter(patientFilter);

        RelatedPerson member = buildRegisteredFollowUpRelatedPerson("1", "ExtremeAssessment", "p1");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(member);

        Appointment appointment = buildFollowUpAppointment("appt-1", "1",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(5, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(appointment);

        // An older ncdmedicalreview Encounter only establishes lastReviewDate for OVERDUE-window
        // eligibility; no follow-up count / CVD / symptom enrichment happens for OVERDUE at all.
        Bundle medicalReviewBundle = new Bundle();
        medicalReviewBundle.addEntry().setResource(buildNcdMedicalReviewEncounter("ncd-enc-1", "1", null,
                daysAgo(10)));

        // More recent than the ncdmedicalreview encounter — carries the extreme reading.
        Bundle assessmentBundle = new Bundle();
        assessmentBundle.addEntry().setResource(buildAssessmentEncounter("assess-1", "1", daysAgo(2)));

        Bundle observationBundle = new Bundle();
        observationBundle.addEntry().setResource(buildBpObservation("assess-1", 170, 115));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (isEncounterTypeQuery(url, Constants.ASSESSMENT)) {
                return assessmentBundle;
            }
            if (isEncounterTypeQuery(url, Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE)) {
                return medicalReviewBundle;
            }
            if (url.startsWith("Observation")) {
                return observationBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/1")).thenReturn("1");
        when(fhirUtils.getIdFromReference("Encounter/assess-1")).thenReturn("assess-1");
        when(fhirUtils.getIdFromReference("Encounter/ncd-enc-1")).thenReturn("ncd-enc-1");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertTrue(response.getData().get(0).getCrisisLastReading());
        // OVERDUE skips follow-up-count/tenure/CVD/symptom enrichment entirely — never populated.
        Assertions.assertNull(response.getData().get(0).getNcdMedicalReviewCount());
    }

    @Test
    void getFollowUpListByUnionIds_redRiskOverdue_includesCrisisBpOrGlucoseOnly() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setPatientType(Constants.PATIENT_TYPE_RED_RISK);
        request.setPatientFilter(patientFilter);

        RelatedPerson crisisMember = buildRegisteredFollowUpRelatedPerson("1", "Crisis", "p1");
        RelatedPerson normalMember = buildRegisteredFollowUpRelatedPerson("2", "Normal", "p2");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(2);
        relatedPersonBundle.addEntry().setResource(crisisMember);
        relatedPersonBundle.addEntry().setResource(normalMember);

        Appointment crisisAppointment = buildFollowUpAppointment("appt-1", "1",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(5, ChronoUnit.DAYS)));
        Appointment normalAppointment = buildFollowUpAppointment("appt-2", "2",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(5, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(crisisAppointment);
        appointmentBundle.addEntry().setResource(normalAppointment);

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(buildNcdMedicalReviewEncounter("enc-1", "1",
                Constants.PATIENT_STATUS_CONTROLLED, daysAgo(30)));
        encounterBundle.addEntry().setResource(buildNcdMedicalReviewEncounter("enc-2", "2",
                Constants.PATIENT_STATUS_UNCONTROLLED, daysAgo(30)));

        Bundle observationBundle = new Bundle();
        // SBP alone at crisis threshold qualifies (OR logic).
        observationBundle.addEntry().setResource(buildBpObservation("enc-1", 165, 80));
        observationBundle.addEntry().setResource(buildBpObservation("enc-2", 130, 85));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            if (url.startsWith("Observation")) {
                return observationBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/1")).thenReturn("1");
        when(fhirUtils.getIdFromReference("RelatedPerson/2")).thenReturn("2");
        when(fhirUtils.getIdFromReference("Encounter/enc-1")).thenReturn("enc-1");
        when(fhirUtils.getIdFromReference("Encounter/enc-2")).thenReturn("enc-2");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals("1", response.getData().get(0).getMemberId());
        Assertions.assertTrue(response.getData().get(0).getCrisisLastReading());
    }

    @Test
    void getFollowUpListByUnionIds_redRiskOverdue_includesWhenDiastolicAloneIs110() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setPatientType(Constants.PATIENT_TYPE_RED_RISK);
        request.setPatientFilter(patientFilter);

        RelatedPerson member = buildRegisteredFollowUpRelatedPerson("1", "DbpCrisis", "p1");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(member);

        Appointment appointment = buildFollowUpAppointment("appt-1", "1",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(5, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(appointment);

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(buildNcdMedicalReviewEncounter("enc-1", "1",
                Constants.PATIENT_STATUS_CONTROLLED, daysAgo(30)));

        Bundle observationBundle = new Bundle();
        observationBundle.addEntry().setResource(buildBpObservation("enc-1", 120, 110));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            if (url.startsWith("Observation")) {
                return observationBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/1")).thenReturn("1");
        when(fhirUtils.getIdFromReference("Encounter/enc-1")).thenReturn("enc-1");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertTrue(response.getData().get(0).getCrisisLastReading());
    }

    @Test
    void getFollowUpListByUnionIds_redRiskMissedVisit_includesCompoundUncontrolledPath() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.MISSED_VISIT);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setPatientType(Constants.PATIENT_TYPE_RED_RISK);
        request.setPatientFilter(patientFilter);

        RelatedPerson member = buildRegisteredFollowUpRelatedPerson("1", "Compound", "p1");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(member);

        Appointment appointment = buildFollowUpAppointment("appt-1", "1",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(100, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(appointment);

        // Latest first (sort -date), then earlier visit ≥ 4 months ago for tenure.
        Encounter latest = buildNcdMedicalReviewEncounter("enc-latest", "1",
                Constants.PATIENT_STATUS_UNCONTROLLED, daysAgo(100), false);
        Encounter earlier = buildNcdMedicalReviewEncounter("enc-earlier", "1",
                Constants.PATIENT_STATUS_UNCONTROLLED, monthsAgo(4), false);
        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(latest);
        encounterBundle.addEntry().setResource(earlier);

        // No crisis vitals; BP crosses the 140/90 Uncontrolled threshold; compound path relies on
        // CVD > 10. Uncontrolled is threshold-derived from this BP reading, any user, any visit type.
        Bundle observationBundle = new Bundle();
        observationBundle.addEntry().setResource(buildCvdScoreObservation("1", 15));
        observationBundle.addEntry().setResource(buildBpObservation("enc-latest", 145, 92));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            if (url.startsWith("Observation")) {
                return observationBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/1")).thenReturn("1");
        when(fhirUtils.getIdFromReference("Encounter/enc-latest")).thenReturn("enc-latest");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals("1", response.getData().get(0).getMemberId());
        Assertions.assertTrue(response.getData().get(0).getUncontrolledFromLatestReading());
        Assertions.assertEquals(Constants.PATIENT_TYPE_UNCONTROLLED, response.getData().get(0).getPatientType());
        Assertions.assertEquals(2, response.getData().get(0).getNcdMedicalReviewCount());
    }

    @Test
    void getFollowUpListByUnionIds_redRiskMissedVisit_includesWhenSymptomsWithoutHighCvd() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.MISSED_VISIT);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setPatientType(Constants.PATIENT_TYPE_RED_RISK);
        request.setPatientFilter(patientFilter);

        RelatedPerson member = buildRegisteredFollowUpRelatedPerson("1", "Symptoms", "p1");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(member);

        Appointment appointment = buildFollowUpAppointment("appt-1", "1",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(100, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(appointment);

        Encounter latest = buildNcdMedicalReviewEncounter("enc-latest", "1",
                Constants.PATIENT_STATUS_UNCONTROLLED, daysAgo(100), true);
        Encounter earlier = buildNcdMedicalReviewEncounter("enc-earlier", "1",
                Constants.PATIENT_STATUS_UNCONTROLLED, monthsAgo(5), true);
        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(latest);
        encounterBundle.addEntry().setResource(earlier);

        // BP crosses the 140/90 Uncontrolled threshold; CVD stays <= 10, so this only qualifies
        // via the symptom leg of condition 5.
        Bundle observationBundle = new Bundle();
        observationBundle.addEntry().setResource(buildCvdScoreObservation("1", 5));
        observationBundle.addEntry().setResource(buildBpObservation("enc-latest", 145, 92));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            if (url.startsWith("Observation")) {
                return observationBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/1")).thenReturn("1");
        when(fhirUtils.getIdFromReference("Encounter/enc-latest")).thenReturn("enc-latest");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertTrue(response.getData().get(0).getHasSymptoms());
        Assertions.assertTrue(response.getData().get(0).getUncontrolledFromLatestReading());
    }

    @Test
    void getFollowUpListByUnionIds_redRiskMissedVisit_excludesUncontrolledWithoutCvdOrSymptomsOrCrisis() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.MISSED_VISIT);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setPatientType(Constants.PATIENT_TYPE_RED_RISK);
        request.setPatientFilter(patientFilter);

        RelatedPerson member = buildRegisteredFollowUpRelatedPerson("1", "NotRed", "p1");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(member);

        Appointment appointment = buildFollowUpAppointment("appt-1", "1",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(100, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(appointment);

        Encounter latest = buildNcdMedicalReviewEncounter("enc-latest", "1",
                Constants.PATIENT_STATUS_UNCONTROLLED, daysAgo(100), false);
        Encounter earlier = buildNcdMedicalReviewEncounter("enc-earlier", "1",
                Constants.PATIENT_STATUS_UNCONTROLLED, monthsAgo(4), false);
        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(latest);
        encounterBundle.addEntry().setResource(earlier);

        // BP crosses the 140/90 Uncontrolled threshold (so condition 1 is genuinely satisfied),
        // but CVD stays <= 10 and there are no symptoms/crisis — condition 5 fails, so still excluded.
        Bundle observationBundle = new Bundle();
        observationBundle.addEntry().setResource(buildCvdScoreObservation("1", 8));
        observationBundle.addEntry().setResource(buildBpObservation("enc-latest", 145, 92));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            if (url.startsWith("Observation")) {
                return observationBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/1")).thenReturn("1");
        when(fhirUtils.getIdFromReference("Encounter/enc-latest")).thenReturn("enc-latest");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(0L, response.getTotalCount());
        Assertions.assertTrue(response.getData().isEmpty());
    }

    @Test
    void getFollowUpListByUnionIds_redRiskMissedVisit_includesCrisisEvenWhenControlled() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.MISSED_VISIT);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setPatientType(Constants.PATIENT_TYPE_RED_RISK);
        request.setPatientFilter(patientFilter);

        RelatedPerson member = buildRegisteredFollowUpRelatedPerson("1", "CrisisOnly", "p1");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(member);

        Appointment appointment = buildFollowUpAppointment("appt-1", "1",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(100, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(appointment);

        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(buildNcdMedicalReviewEncounter("enc-1", "1",
                Constants.PATIENT_STATUS_CONTROLLED, daysAgo(100), false));

        Bundle observationBundle = new Bundle();
        observationBundle.addEntry().setResource(buildBgObservation("enc-1", 16, Constants.RBS));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            if (url.startsWith("Observation")) {
                return observationBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/1")).thenReturn("1");
        when(fhirUtils.getIdFromReference("Encounter/enc-1")).thenReturn("enc-1");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertTrue(response.getData().get(0).getCrisisLastReading());
    }

    @Test
    void getFollowUpListByUnionIds_filtersByCvdRiskFromLatestAssessment() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setCvdRisk(Constants.CVD_RISK_HIGH);
        request.setPatientFilter(patientFilter);

        RelatedPerson highRiskMember = buildRegisteredFollowUpRelatedPerson("1", "HighRisk", "p1");
        RelatedPerson lowRiskMember = buildRegisteredFollowUpRelatedPerson("2", "LowRisk", "p2");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(2);
        relatedPersonBundle.addEntry().setResource(highRiskMember);
        relatedPersonBundle.addEntry().setResource(lowRiskMember);

        Appointment highRiskAppointment = buildFollowUpAppointment("appt-1", "1",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(5, ChronoUnit.DAYS)));
        Appointment lowRiskAppointment = buildFollowUpAppointment("appt-2", "2",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(5, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(highRiskAppointment);
        appointmentBundle.addEntry().setResource(lowRiskAppointment);

        Observation highRiskCvd = buildCvdScoreObservation("1", 22);
        Observation lowRiskCvd = buildCvdScoreObservation("2", 7);
        Bundle observationBundle = new Bundle();
        observationBundle.addEntry().setResource(highRiskCvd);
        observationBundle.addEntry().setResource(lowRiskCvd);

        Bundle encounterBundle = buildNcdMedicalReviewEncounterBundle("1", "2");

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            if (url.startsWith("Observation")) {
                return observationBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/1")).thenReturn("1");
        when(fhirUtils.getIdFromReference("RelatedPerson/2")).thenReturn("2");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertEquals("1", response.getData().get(0).getMemberId());
        Assertions.assertEquals("22", response.getData().get(0).getCvdRiskScore());
    }

    @Test
    void getFollowUpListByUnionIds_filtersByConfirmDiagnosisTypeBoth() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setDiagnosisType(Constants.DIAGNOSIS_TYPE_BOTH);
        request.setPatientFilter(patientFilter);

        RelatedPerson bothMember = buildRegisteredFollowUpRelatedPerson("1", "Both", "p1");
        RelatedPerson diabetesOnlyMember = buildRegisteredFollowUpRelatedPerson("2", "DiabetesOnly", "p2");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(2);
        relatedPersonBundle.addEntry().setResource(bothMember);
        relatedPersonBundle.addEntry().setResource(diabetesOnlyMember);

        Appointment bothAppointment = buildFollowUpAppointment("appt-1", "1",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(5, ChronoUnit.DAYS)));
        Appointment diabetesAppointment = buildFollowUpAppointment("appt-2", "2",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(5, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(bothAppointment);
        appointmentBundle.addEntry().setResource(diabetesAppointment);

        Patient patientBoth = new Patient();
        patientBoth.setId("fhir-1");
        patientBoth.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL).setValue("p1");
        Patient patientDiabetes = new Patient();
        patientDiabetes.setId("fhir-2");
        patientDiabetes.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL).setValue("p2");

        Condition hypertension = buildActiveDiagnosisCondition("fhir-1", Constants.HYPERTENSION);
        Condition diabetesBoth = buildActiveDiagnosisCondition("fhir-1", Constants.DIABETES);
        Condition diabetesOnly = buildActiveDiagnosisCondition("fhir-2", Constants.DIABETES);
        Bundle conditionBundle = new Bundle();
        conditionBundle.addEntry().setResource(hypertension);
        conditionBundle.addEntry().setResource(diabetesBoth);
        conditionBundle.addEntry().setResource(diabetesOnly);

        Bundle encounterBundle = buildNcdMedicalReviewEncounterBundle("1", "2");

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            if (url.startsWith("Patient?")) {
                Bundle patientBundle = new Bundle();
                if (url.contains("|p1")) {
                    patientBundle.addEntry().setResource(patientBoth);
                }
                if (url.contains("|p2")) {
                    patientBundle.addEntry().setResource(patientDiabetes);
                }
                return patientBundle;
            }
            if (url.startsWith("Condition")) {
                return conditionBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/1")).thenReturn("1");
        when(fhirUtils.getIdFromReference("RelatedPerson/2")).thenReturn("2");
        when(fhirUtils.getIdFromReference("Patient/fhir-1")).thenReturn("fhir-1");
        when(fhirUtils.getIdFromReference("Patient/fhir-2")).thenReturn("fhir-2");
        when(patientConverter.convertToPatientDetails(any(Patient.class), any(PatientDetailsDTO.class)))
                .thenAnswer(invocation -> invocation.getArgument(1));

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertEquals("1", response.getData().get(0).getMemberId());
        Assertions.assertTrue(response.getData().get(0).getHasDiabetes());
        Assertions.assertTrue(response.getData().get(0).getHasHypertension());
    }

    @Test
    void getFollowUpListByUnionIds_filtersByConfirmDiagnosisTypeHypertensionOnly() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setDiagnosisType(Constants.DIAGNOSIS_TYPE_HYPERTENSION);
        request.setPatientFilter(patientFilter);

        RelatedPerson bothMember = buildRegisteredFollowUpRelatedPerson("1", "Both", "p1");
        RelatedPerson hypertensionOnlyMember = buildRegisteredFollowUpRelatedPerson("2", "HtnOnly", "p2");
        RelatedPerson diabetesOnlyMember = buildRegisteredFollowUpRelatedPerson("3", "DiabetesOnly", "p3");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(3);
        relatedPersonBundle.addEntry().setResource(bothMember);
        relatedPersonBundle.addEntry().setResource(hypertensionOnlyMember);
        relatedPersonBundle.addEntry().setResource(diabetesOnlyMember);

        Appointment bothAppointment = buildFollowUpAppointment("appt-1", "1",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(5, ChronoUnit.DAYS)));
        Appointment hypertensionAppointment = buildFollowUpAppointment("appt-2", "2",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(5, ChronoUnit.DAYS)));
        Appointment diabetesAppointment = buildFollowUpAppointment("appt-3", "3",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(5, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(bothAppointment);
        appointmentBundle.addEntry().setResource(hypertensionAppointment);
        appointmentBundle.addEntry().setResource(diabetesAppointment);

        Patient patientBoth = new Patient();
        patientBoth.setId("fhir-1");
        patientBoth.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL).setValue("p1");
        Patient patientHypertension = new Patient();
        patientHypertension.setId("fhir-2");
        patientHypertension.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL).setValue("p2");
        Patient patientDiabetes = new Patient();
        patientDiabetes.setId("fhir-3");
        patientDiabetes.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL).setValue("p3");

        Condition hypertensionBoth = buildActiveDiagnosisCondition("fhir-1", Constants.HYPERTENSION);
        Condition diabetesBoth = buildActiveDiagnosisCondition("fhir-1", Constants.DIABETES);
        Condition hypertensionOnly = buildActiveDiagnosisCondition("fhir-2", Constants.HYPERTENSION);
        Condition diabetesOnly = buildActiveDiagnosisCondition("fhir-3", Constants.DIABETES);
        Bundle conditionBundle = new Bundle();
        conditionBundle.addEntry().setResource(hypertensionBoth);
        conditionBundle.addEntry().setResource(diabetesBoth);
        conditionBundle.addEntry().setResource(hypertensionOnly);
        conditionBundle.addEntry().setResource(diabetesOnly);

        Bundle encounterBundle = buildNcdMedicalReviewEncounterBundle("1", "2", "3");

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            if (url.startsWith("Patient?")) {
                Bundle patientBundle = new Bundle();
                if (url.contains("|p1")) {
                    patientBundle.addEntry().setResource(patientBoth);
                }
                if (url.contains("|p2")) {
                    patientBundle.addEntry().setResource(patientHypertension);
                }
                if (url.contains("|p3")) {
                    patientBundle.addEntry().setResource(patientDiabetes);
                }
                return patientBundle;
            }
            if (url.startsWith("Condition")) {
                return conditionBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/1")).thenReturn("1");
        when(fhirUtils.getIdFromReference("RelatedPerson/2")).thenReturn("2");
        when(fhirUtils.getIdFromReference("RelatedPerson/3")).thenReturn("3");
        when(fhirUtils.getIdFromReference("Patient/fhir-1")).thenReturn("fhir-1");
        when(fhirUtils.getIdFromReference("Patient/fhir-2")).thenReturn("fhir-2");
        when(fhirUtils.getIdFromReference("Patient/fhir-3")).thenReturn("fhir-3");
        when(patientConverter.convertToPatientDetails(any(Patient.class), any(PatientDetailsDTO.class)))
                .thenAnswer(invocation -> invocation.getArgument(1));

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertEquals("2", response.getData().get(0).getMemberId());
        Assertions.assertTrue(response.getData().get(0).getHasHypertension());
        Assertions.assertFalse(response.getData().get(0).getHasDiabetes());
    }

    @Test
    void getFollowUpListByUnionIds_filtersByConfirmDiagnosisTypeDiabetesOnly() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setDiagnosisType(Constants.DIAGNOSIS_TYPE_DIABETES);
        request.setPatientFilter(patientFilter);

        RelatedPerson bothMember = buildRegisteredFollowUpRelatedPerson("1", "Both", "p1");
        RelatedPerson hypertensionOnlyMember = buildRegisteredFollowUpRelatedPerson("2", "HtnOnly", "p2");
        RelatedPerson diabetesOnlyMember = buildRegisteredFollowUpRelatedPerson("3", "DiabetesOnly", "p3");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(3);
        relatedPersonBundle.addEntry().setResource(bothMember);
        relatedPersonBundle.addEntry().setResource(hypertensionOnlyMember);
        relatedPersonBundle.addEntry().setResource(diabetesOnlyMember);

        Appointment bothAppointment = buildFollowUpAppointment("appt-1", "1",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(5, ChronoUnit.DAYS)));
        Appointment hypertensionAppointment = buildFollowUpAppointment("appt-2", "2",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(5, ChronoUnit.DAYS)));
        Appointment diabetesAppointment = buildFollowUpAppointment("appt-3", "3",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(5, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(bothAppointment);
        appointmentBundle.addEntry().setResource(hypertensionAppointment);
        appointmentBundle.addEntry().setResource(diabetesAppointment);

        Patient patientBoth = new Patient();
        patientBoth.setId("fhir-1");
        patientBoth.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL).setValue("p1");
        Patient patientHypertension = new Patient();
        patientHypertension.setId("fhir-2");
        patientHypertension.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL).setValue("p2");
        Patient patientDiabetes = new Patient();
        patientDiabetes.setId("fhir-3");
        patientDiabetes.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL).setValue("p3");

        Condition hypertensionBoth = buildActiveDiagnosisCondition("fhir-1", Constants.HYPERTENSION);
        Condition diabetesBoth = buildActiveDiagnosisCondition("fhir-1", Constants.DIABETES);
        Condition hypertensionOnly = buildActiveDiagnosisCondition("fhir-2", Constants.HYPERTENSION);
        Condition diabetesOnly = buildActiveDiagnosisCondition("fhir-3", Constants.DIABETES);
        Bundle conditionBundle = new Bundle();
        conditionBundle.addEntry().setResource(hypertensionBoth);
        conditionBundle.addEntry().setResource(diabetesBoth);
        conditionBundle.addEntry().setResource(hypertensionOnly);
        conditionBundle.addEntry().setResource(diabetesOnly);

        Bundle encounterBundle = buildNcdMedicalReviewEncounterBundle("1", "2", "3");

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            if (url.startsWith("Patient?")) {
                Bundle patientBundle = new Bundle();
                if (url.contains("|p1")) {
                    patientBundle.addEntry().setResource(patientBoth);
                }
                if (url.contains("|p2")) {
                    patientBundle.addEntry().setResource(patientHypertension);
                }
                if (url.contains("|p3")) {
                    patientBundle.addEntry().setResource(patientDiabetes);
                }
                return patientBundle;
            }
            if (url.startsWith("Condition")) {
                return conditionBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/1")).thenReturn("1");
        when(fhirUtils.getIdFromReference("RelatedPerson/2")).thenReturn("2");
        when(fhirUtils.getIdFromReference("RelatedPerson/3")).thenReturn("3");
        when(fhirUtils.getIdFromReference("Patient/fhir-1")).thenReturn("fhir-1");
        when(fhirUtils.getIdFromReference("Patient/fhir-2")).thenReturn("fhir-2");
        when(fhirUtils.getIdFromReference("Patient/fhir-3")).thenReturn("fhir-3");
        when(patientConverter.convertToPatientDetails(any(Patient.class), any(PatientDetailsDTO.class)))
                .thenAnswer(invocation -> invocation.getArgument(1));

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertEquals("3", response.getData().get(0).getMemberId());
        Assertions.assertTrue(response.getData().get(0).getHasDiabetes());
        Assertions.assertFalse(response.getData().get(0).getHasHypertension());
    }

    @Test
    void getFollowUpListByUnionIds_confirmDiagnosisFilter_excludesWhenNoActiveCondition() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setDiagnosisType(Constants.DIAGNOSIS_TYPE_HYPERTENSION);
        request.setPatientFilter(patientFilter);

        RelatedPerson member = buildRegisteredFollowUpRelatedPerson("1", "NoDx", "p1");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(member);

        Appointment appointment = buildFollowUpAppointment("appt-1", "1",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(5, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(appointment);

        Patient patient = new Patient();
        patient.setId("fhir-1");
        Bundle patientBundle = new Bundle();
        patientBundle.addEntry().setResource(patient);

        Bundle encounterBundle = buildNcdMedicalReviewEncounterBundle("1");

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            if (url.startsWith("Patient?")) {
                return patientBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/1")).thenReturn("1");
        when(patientConverter.convertToPatientDetails(any(Patient.class), any(PatientDetailsDTO.class)))
                .thenAnswer(invocation -> invocation.getArgument(1));

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(0L, response.getTotalCount());
        Assertions.assertTrue(response.getData().isEmpty());
    }

    @Test
    void getFollowUpListByUnionIds_overdueFollowUpType_appliesSearchTextToRelatedPersonQuery() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        request.setSearchText("0550008870029");
        Bundle emptyBundle = new Bundle();
        emptyBundle.setTotal(0);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(emptyBundle);

        patientService.getFollowUpListByUnionIds(request);

        verify(restApiUtil, atLeastOnce()).getBatchRequestForCurrentUser(argThat(url -> url.startsWith("RelatedPerson")
                && url.contains(String.format(Constants.PATIENT_PARAMS_NATIONAL_ID, "0550008870029"))));
        verify(restApiUtil, atLeastOnce()).getBatchRequestForCurrentUser(argThat(url -> url.startsWith("RelatedPerson")
                && url.contains(String.format(Constants.PATIENT_PARAMS_TELECOM, "0550008870029"))));
    }

    @Test
    void getFollowUpListByUnionIds_overdueFollowUpType_weeklyDateRangeExcludesOlderAppointments() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        request.setDateRange(Constants.FOLLOWUP_WEEKLY);
        RelatedPerson member = buildRegisteredFollowUpRelatedPerson("1", "Older", "p1");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(member);

        Appointment olderAppointment = buildFollowUpAppointment("appt-1", "1",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(40, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(olderAppointment);

        Bundle encounterBundle = buildNcdMedicalReviewEncounterBundle("1");

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/1")).thenReturn("1");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(0L, response.getTotalCount());
        Assertions.assertTrue(response.getData().isEmpty());
    }

    @Test
    void getFollowUpListByUnionIds_overdueFollowUpType_dailyDateRangeKeepsYesterdayAppointmentsOnly() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        request.setDateRange(Constants.FOLLOWUP_DAILY);

        RelatedPerson yesterdayMember = buildRegisteredFollowUpRelatedPerson("1", "Yesterday", "p1");
        RelatedPerson olderMember = buildRegisteredFollowUpRelatedPerson("2", "Older", "p2");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(2);
        relatedPersonBundle.addEntry().setResource(yesterdayMember);
        relatedPersonBundle.addEntry().setResource(olderMember);

        // Use the same daily window resolution as production (BD timezone yesterday), not
        // Instant.now()-1 day, which drifts outside the window depending on CI clock/TZ.
        Date yesterdayAppointmentDate = midPointOfFollowUpDailyWindow();
        Date olderAppointmentDate = Date.from(yesterdayAppointmentDate.toInstant().minus(5, ChronoUnit.DAYS));

        Appointment yesterdayAppointment = buildFollowUpAppointment("appt-1", "1",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, yesterdayAppointmentDate);
        Appointment olderAppointment = buildFollowUpAppointment("appt-2", "2",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, olderAppointmentDate);
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(yesterdayAppointment);
        appointmentBundle.addEntry().setResource(olderAppointment);

        Bundle encounterBundle = buildNcdMedicalReviewEncounterBundle("1", "2");

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/1")).thenReturn("1");
        when(fhirUtils.getIdFromReference("RelatedPerson/2")).thenReturn("2");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertEquals("1", response.getData().get(0).getMemberId());
    }

    @Test
    void getFollowUpListByUnionIds_overdueFollowUpType_filtersByCustomDateRange() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        request.setDateRange(Constants.FOLLOWUP_CUSTOM);
        Date start = Date.from(Instant.now().minus(10, ChronoUnit.DAYS));
        Date end = Date.from(Instant.now().minus(1, ChronoUnit.DAYS));
        request.setCustomDate(Map.of(Constants.START_DATE, start, Constants.END_DATE, end));

        RelatedPerson inRangeMember = buildRegisteredFollowUpRelatedPerson("1", "InRange", "p1");
        RelatedPerson outOfRangeMember = buildRegisteredFollowUpRelatedPerson("2", "OutOfRange", "p2");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(2);
        relatedPersonBundle.addEntry().setResource(inRangeMember);
        relatedPersonBundle.addEntry().setResource(outOfRangeMember);

        Appointment inRangeAppointment = buildFollowUpAppointment("appt-1", "1",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(5, ChronoUnit.DAYS)));
        Appointment outOfRangeAppointment = buildFollowUpAppointment("appt-2", "2",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(20, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(inRangeAppointment);
        appointmentBundle.addEntry().setResource(outOfRangeAppointment);

        Bundle encounterBundle = buildNcdMedicalReviewEncounterBundle("1", "2");

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/1")).thenReturn("1");
        when(fhirUtils.getIdFromReference("RelatedPerson/2")).thenReturn("2");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals(1, response.getData().size());
        Assertions.assertEquals("1", response.getData().get(0).getMemberId());
    }

    @Test
    void getFollowUpListByUnionIds_screened_usesLatestAssessmentForRiskStatusAndCvd() {
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), FhirConstants.SCREENED);
        RelatedPerson relatedPerson = buildFollowUpRelatedPerson("1", "LatestAssessment", "p1");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(relatedPerson);

        ServiceRequest serviceRequest = buildFollowUpServiceRequest("sr-1", "1", "ticket-enc", "14",
                FhirConstants.SCREENED, "Screened reason");
        serviceRequest.setAuthoredOn(Date.from(Instant.now().minus(10, ChronoUnit.DAYS)));
        Bundle serviceRequestBundle = new Bundle();
        serviceRequestBundle.addEntry().setResource(serviceRequest);

        Bundle assessmentBundle = new Bundle();
        assessmentBundle.addEntry().setResource(
                buildAssessmentEncounter("latest-assessment", "1", daysAgo(2)));

        Bundle observationBundle = new Bundle();
        // Ticket encounter vitals (stale) — must not win.
        observationBundle.addEntry().setResource(buildBpObservation("ticket-enc", 165, 105));
        observationBundle.addEntry().setResource(buildCvdScoreObservationForEncounter("ticket-enc", 25));
        // Latest assessment vitals.
        observationBundle.addEntry().setResource(buildBpObservation("latest-assessment", 145, 92));
        observationBundle.addEntry().setResource(buildCvdScoreObservationForEncounter("latest-assessment", 8));
        observationBundle.addEntry().setResource(
                buildCvdLevelObservationForEncounter("latest-assessment", "Low risk"));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("ServiceRequest")) {
                return serviceRequestBundle;
            }
            if (isEncounterTypeQuery(url, Constants.ASSESSMENT)) {
                return assessmentBundle;
            }
            if (url.startsWith("Observation")) {
                return observationBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/1")).thenReturn("1");
        when(fhirUtils.getIdFromReference("Encounter/ticket-enc")).thenReturn("ticket-enc");
        when(fhirUtils.getIdFromReference("Encounter/latest-assessment")).thenReturn("latest-assessment");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1, response.getData().size());
        FollowUpListDTO followUp = response.getData().get(0);
        Assertions.assertEquals("ticket-enc", followUp.getEncounterId());
        Assertions.assertEquals(Constants.RISK_STATUS_LOW, followUp.getRiskStatus());
        Assertions.assertEquals("8", followUp.getCvdRiskScore());
        Assertions.assertEquals("Low risk", followUp.getCvdRiskLevel());
    }

    @Test
    void getFollowUpListByUnionIds_referred_prefersLaterMedicalReviewOverAssessmentForRiskAndCvd() {
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), Constants.REFERRED);
        RelatedPerson relatedPerson = buildFollowUpRelatedPerson("1", "LaterMr", "p1");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(relatedPerson);

        ServiceRequest serviceRequest = buildFollowUpServiceRequest("sr-1", "1", "ticket-enc", "14",
                Constants.REFERRED, "High BP");
        Bundle serviceRequestBundle = new Bundle();
        serviceRequestBundle.addEntry().setResource(serviceRequest);

        Bundle assessmentBundle = new Bundle();
        assessmentBundle.addEntry().setResource(
                buildAssessmentEncounter("older-assessment", "1", daysAgo(20)));

        Bundle medicalReviewBundle = new Bundle();
        medicalReviewBundle.addEntry().setResource(
                buildNcdMedicalReviewEncounter("newer-mr", "1", Constants.PATIENT_STATUS_CONTROLLED, daysAgo(3)));

        Bundle observationBundle = new Bundle();
        observationBundle.addEntry().setResource(buildBpObservation("older-assessment", 165, 105));
        observationBundle.addEntry().setResource(buildCvdScoreObservationForEncounter("older-assessment", 25));
        observationBundle.addEntry().setResource(buildBpObservation("newer-mr", 145, 92));
        observationBundle.addEntry().setResource(buildCvdScoreObservationForEncounter("newer-mr", 7));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("ServiceRequest")) {
                return serviceRequestBundle;
            }
            if (isEncounterTypeQuery(url, Constants.ASSESSMENT)) {
                return assessmentBundle;
            }
            if (isEncounterTypeQuery(url, Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE)) {
                return medicalReviewBundle;
            }
            if (url.startsWith("Observation")) {
                return observationBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/1")).thenReturn("1");
        when(fhirUtils.getIdFromReference("Encounter/ticket-enc")).thenReturn("ticket-enc");
        when(fhirUtils.getIdFromReference("Encounter/older-assessment")).thenReturn("older-assessment");
        when(fhirUtils.getIdFromReference("Encounter/newer-mr")).thenReturn("newer-mr");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1, response.getData().size());
        FollowUpListDTO followUp = response.getData().get(0);
        Assertions.assertEquals("ticket-enc", followUp.getEncounterId());
        Assertions.assertEquals(Constants.RISK_STATUS_LOW, followUp.getRiskStatus());
        Assertions.assertEquals("7", followUp.getCvdRiskScore());
    }

    @Test
    void getFollowUpListByUnionIds_overdue_prefersLaterAssessmentOverMedicalReviewForRiskAndCvd() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        RelatedPerson relatedPerson = buildRegisteredFollowUpRelatedPerson("1", "LaterAssessment", "p1");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(relatedPerson);

        Appointment appointment = buildFollowUpAppointment("appt-1", "1",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(5, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(appointment);

        Bundle assessmentBundle = new Bundle();
        assessmentBundle.addEntry().setResource(
                buildAssessmentEncounter("newer-assessment", "1", daysAgo(2)));

        Bundle medicalReviewBundle = new Bundle();
        medicalReviewBundle.addEntry().setResource(
                buildNcdMedicalReviewEncounter("older-mr", "1", Constants.PATIENT_STATUS_CONTROLLED, daysAgo(30)));

        Bundle observationBundle = new Bundle();
        observationBundle.addEntry().setResource(buildBpObservation("older-mr", 120, 80));
        observationBundle.addEntry().setResource(buildCvdScoreObservationForEncounter("older-mr", 5));
        observationBundle.addEntry().setResource(buildBpObservation("newer-assessment", 165, 105));
        observationBundle.addEntry().setResource(buildCvdScoreObservationForEncounter("newer-assessment", 22));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (isEncounterTypeQuery(url, Constants.ASSESSMENT)) {
                return assessmentBundle;
            }
            if (isEncounterTypeQuery(url, Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE)) {
                return medicalReviewBundle;
            }
            if (url.startsWith("Observation")) {
                return observationBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/1")).thenReturn("1");
        when(fhirUtils.getIdFromReference("Encounter/older-mr")).thenReturn("older-mr");
        when(fhirUtils.getIdFromReference("Encounter/newer-assessment")).thenReturn("newer-assessment");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1, response.getData().size());
        FollowUpListDTO followUp = response.getData().get(0);
        Assertions.assertEquals("older-mr", followUp.getEncounterId());
        Assertions.assertEquals(Constants.RISK_STATUS_HIGH, followUp.getRiskStatus());
        Assertions.assertEquals("22", followUp.getCvdRiskScore());
    }

    @Test
    void getFollowUpListByUnionIds_overdue_prefersLaterCommunityNcdAssessmentOverMedicalReview() {
        // Community offline sync stamps encounter-type NCD (not assessment) — must drive riskStatus.
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setRiskStatus(Constants.RISK_STATUS_HIGH);
        request.setPatientFilter(patientFilter);

        RelatedPerson relatedPerson = buildRegisteredFollowUpRelatedPerson("843442", "Kiara", "p1");
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(1);
        relatedPersonBundle.addEntry().setResource(relatedPerson);

        Appointment appointment = buildFollowUpAppointment("appt-1", "843442",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, Date.from(Instant.now().minus(5, ChronoUnit.DAYS)));
        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(appointment);

        Bundle communityNcdBundle = new Bundle();
        communityNcdBundle.addEntry().setResource(
                buildTypedEncounter("community-ncd", "843442", Constants.NCD, daysAgo(2)));

        Bundle medicalReviewBundle = new Bundle();
        medicalReviewBundle.addEntry().setResource(
                buildNcdMedicalReviewEncounter("older-mr", "843442", Constants.PATIENT_STATUS_UNCONTROLLED,
                        daysAgo(30)));

        Bundle observationBundle = new Bundle();
        // Older MR vitals → low risk if incorrectly selected.
        observationBundle.addEntry().setResource(buildBpObservation("older-mr", 130, 95));
        // Community NCD assessment: BP alone is low-band, glucose 29 → high.
        observationBundle.addEntry().setResource(buildBpObservation("community-ncd", 142, 87));
        observationBundle.addEntry().setResource(buildBgObservation("community-ncd", 29, Constants.FBS));
        observationBundle.addEntry().setResource(buildCvdScoreObservationForEncounter("community-ncd", 20));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (isEncounterTypeQuery(url, Constants.NCD)) {
                return communityNcdBundle;
            }
            if (isEncounterTypeQuery(url, Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE)) {
                return medicalReviewBundle;
            }
            if (url.startsWith("Observation")) {
                return observationBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference("RelatedPerson/843442")).thenReturn("843442");
        when(fhirUtils.getIdFromReference("Encounter/older-mr")).thenReturn("older-mr");
        when(fhirUtils.getIdFromReference("Encounter/community-ncd")).thenReturn("community-ncd");

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1, response.getData().size());
        FollowUpListDTO followUp = response.getData().get(0);
        Assertions.assertEquals("843442", followUp.getMemberId());
        Assertions.assertEquals("older-mr", followUp.getEncounterId());
        Assertions.assertEquals(Constants.RISK_STATUS_HIGH, followUp.getRiskStatus());
        Assertions.assertTrue(followUp.getCrisisLastReading());
        Assertions.assertEquals("20", followUp.getCvdRiskScore());
    }

    @Test
    void getFollowUpListByUnionIds_sortsScreenedByScreeningDueDateDescending() {
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), FhirConstants.SCREENED);
        request.setPatientSort(sortBy(PatientSortRequestDTO::setIsScreeningDueDate, Boolean.TRUE));

        mockScreenedSortFixture(List.of(
                Map.entry("member-40d", 40), Map.entry("member-30d", 30),
                Map.entry("member-20d", 20), Map.entry("member-10d", 10)));

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(4, response.getData().size());
        assertMemberOrder(response, "member-10d", "member-20d", "member-30d", "member-40d");
    }

    @Test
    void getFollowUpListByUnionIds_sortsScreenedByScreeningDueDateAscending() {
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), FhirConstants.SCREENED);
        request.setPatientSort(sortBy(PatientSortRequestDTO::setIsScreeningDueDate, Boolean.FALSE));

        mockScreenedSortFixture(List.of(
                Map.entry("member-40d", 40), Map.entry("member-30d", 30),
                Map.entry("member-20d", 20), Map.entry("member-10d", 10)));

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(4, response.getData().size());
        assertMemberOrder(response, "member-40d", "member-30d", "member-20d", "member-10d");
    }

    @Test
    void getFollowUpListByUnionIds_overdueFollowUpType_sortsByLastReviewDateDescending() {
        assertTeleSupportSortOrder(Constants.OVERDUE, PatientSortRequestDTO::setIsLastReviewDate, Boolean.TRUE,
                "member-10d", "member-30d", "member-60d");
    }

    @Test
    void getFollowUpListByUnionIds_missedVisitFollowUpType_sortsByLastReviewDateDescending() {
        assertTeleSupportSortOrder(Constants.MISSED_VISIT, PatientSortRequestDTO::setIsLastReviewDate, Boolean.TRUE,
                "member-100d", "member-200d", "member-300d");
    }

    @Test
    void getFollowUpListByUnionIds_missedVisitFollowUpType_sortsByLastReviewDateAscending() {
        assertTeleSupportSortOrder(Constants.MISSED_VISIT, PatientSortRequestDTO::setIsLastReviewDate, Boolean.FALSE,
                "member-300d", "member-200d", "member-100d");
    }

    @Test
    void getFollowUpListByUnionIds_ltfFollowUpType_sortsByLastReviewDateDescending() {
        assertTeleSupportSortOrder(Constants.LTF, PatientSortRequestDTO::setIsLastReviewDate, Boolean.TRUE,
                "member-370d", "member-500d", "member-700d");
    }

    @Test
    void getFollowUpListByUnionIds_overdueFollowUpType_sortsByNextReviewDateAscending() {
        // lastReviewDate kept constant (all inside the OVERDUE bucket); only the Appointment-derived
        // nextMedicalReviewDate varies across members, proving the comparator reads the right field.
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        request.setPatientSort(sortBy(PatientSortRequestDTO::setIsNextReviewDate, Boolean.FALSE));

        List<String> memberIds = List.of("member-5d", "member-15d", "member-25d");
        Map<String, Integer> nextReviewDaysAgo = Map.of("member-5d", 5, "member-15d", 15, "member-25d", 25);
        mockTeleSupportSortFixture(memberIds, nextReviewDaysAgo,
                memberIds.stream().collect(Collectors.toMap(m -> m, m -> 30)));

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(3, response.getData().size());
        assertMemberOrder(response, "member-25d", "member-15d", "member-5d");
    }

    @Test
    void getFollowUpListByUnionIds_sortSuppliedButNoDateFlags_fallsBackToStableMemberIdOrder() {
        // isCVDRisk alone (no date-sort flag) must stay inert — same arrival-order-derived behavior
        // as before this change, just routed through the tiebreak-only comparator branch.
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), FhirConstants.SCREENED);
        PatientSortRequestDTO patientSort = new PatientSortRequestDTO();
        patientSort.setCVDRisk(true);
        request.setPatientSort(patientSort);

        mockScreenedSortFixture(List.of(Map.entry("b-member", 10), Map.entry("a-member", 20)));

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(2, response.getData().size());
        // isCVDRisk alone must not trigger the comparator at all — order stays exactly the
        // RelatedPerson arrival order (b-member was inserted first), not a memberId tiebreak.
        assertMemberOrder(response, "b-member", "a-member");
    }

    @Test
    void getFollowUpListByUnionIds_sortedPagination_sortsOnlyScannedRowsWithLookaheadCount() {
        // 4 eligible members split across two RelatedPerson pages of 2. The scan needs skip+limit+1
        // rows, so limit=2 reads page 2 as well; the date sort orders the rows scanned, and
        // totalCount is a lookahead (skip + rows + 1 when more exist), not the full total.
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), FhirConstants.SCREENED);
        request.setLimit(2);
        request.setPatientSort(sortBy(PatientSortRequestDTO::setIsScreeningDueDate, Boolean.TRUE));

        Bundle firstPage = new Bundle();
        firstPage.addEntry().setResource(buildFollowUpRelatedPerson("member-40d", "A", "p-40"));
        firstPage.addEntry().setResource(buildFollowUpRelatedPerson("member-30d", "B", "p-30"));

        Bundle secondPage = new Bundle();
        secondPage.addEntry().setResource(buildFollowUpRelatedPerson("member-20d", "C", "p-20"));
        secondPage.addEntry().setResource(buildFollowUpRelatedPerson("member-10d", "D", "p-10"));

        Bundle serviceRequestBundle = new Bundle();
        Map.of("member-40d", 40, "member-30d", 30, "member-20d", 20, "member-10d", 10)
                .forEach((memberId, daysAgo) -> {
                    ServiceRequest sr = buildFollowUpServiceRequest("sr-" + memberId, memberId,
                            "enc-" + memberId, "14", FhirConstants.SCREENED, "Screened reason");
                    sr.setAuthoredOn(daysAgo(daysAgo));
                    serviceRequestBundle.addEntry().setResource(sr);
                });

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return firstPage;
            }
            if (url.startsWith("ServiceRequest")) {
                return serviceRequestBundle;
            }
            if (url.startsWith("Patient?")) {
                Bundle patientBundle = new Bundle();
                patientBundle.addEntry().setResource(new Patient());
                return patientBundle;
            }
            return new Bundle();
        });
        when(restApiUtil.getNextPage(firstPage)).thenReturn(secondPage);
        when(fhirUtils.getIdFromReference(anyString())).thenAnswer(invocation -> {
            String reference = invocation.getArgument(0);
            return reference.contains("/") ? reference.substring(reference.indexOf('/') + 1) : reference;
        });
        when(patientConverter.convertToPatientDetails(any(Patient.class), any(PatientDetailsDTO.class)))
                .thenReturn(new PatientDetailsDTO());

        ResponseListDTO<FollowUpListDTO> firstResponse = patientService.getFollowUpListByUnionIds(request);
        Assertions.assertEquals(3L, firstResponse.getTotalCount());
        assertMemberOrder(firstResponse, "member-10d", "member-20d");

        request.setSkip(2);
        ResponseListDTO<FollowUpListDTO> secondResponse = patientService.getFollowUpListByUnionIds(request);
        Assertions.assertEquals(4L, secondResponse.getTotalCount());
        assertMemberOrder(secondResponse, "member-30d", "member-40d");
        verify(restApiUtil, atLeastOnce()).getNextPage(firstPage);
    }

    @Test
    void getFollowUpListByUnionIds_noSortRequested_readsNextPageOnlyForLookaheadRow() {
        // Page 1 fills skip + limit (=2) but not the lookahead row, so page 2 is read for it.
        // totalCount = skip + rows + 1 tells mobile another page exists.
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), FhirConstants.SCREENED);
        request.setLimit(2);

        Bundle firstPage = new Bundle();
        firstPage.addEntry().setResource(buildFollowUpRelatedPerson("member-a", "A", "p-a"));
        firstPage.addEntry().setResource(buildFollowUpRelatedPerson("member-b", "B", "p-b"));

        Bundle serviceRequestBundle = new Bundle();
        Map.of("member-a", 10, "member-b", 20, "member-c", 30).forEach((memberId, daysAgo) -> {
            ServiceRequest sr = buildFollowUpServiceRequest("sr-" + memberId, memberId,
                    "enc-" + memberId, "14", FhirConstants.SCREENED, "Screened reason");
            sr.setAuthoredOn(daysAgo(daysAgo));
            serviceRequestBundle.addEntry().setResource(sr);
        });

        Bundle secondPage = new Bundle();
        secondPage.addEntry().setResource(buildFollowUpRelatedPerson("member-c", "C", "p-c"));

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return firstPage;
            }
            if (url.startsWith("ServiceRequest")) {
                return serviceRequestBundle;
            }
            if (url.startsWith("Patient?")) {
                Bundle patientBundle = new Bundle();
                patientBundle.addEntry().setResource(new Patient());
                return patientBundle;
            }
            return new Bundle();
        });
        when(restApiUtil.getNextPage(firstPage)).thenReturn(secondPage);
        when(fhirUtils.getIdFromReference(anyString())).thenAnswer(invocation -> {
            String reference = invocation.getArgument(0);
            return reference.contains("/") ? reference.substring(reference.indexOf('/') + 1) : reference;
        });
        when(patientConverter.convertToPatientDetails(any(Patient.class), any(PatientDetailsDTO.class)))
                .thenReturn(new PatientDetailsDTO());

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(3L, response.getTotalCount());
        Assertions.assertEquals(2, response.getData().size());
        verify(restApiUtil).getNextPage(firstPage);
    }

    @Test
    void getFollowUpListByUnionIds_stopsScanOnceLookaheadRowFound() {
        // Page 1 already holds skip + limit + 1 eligible members, so the next page is never fetched.
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), FhirConstants.SCREENED);
        request.setLimit(2);

        Bundle firstPage = new Bundle();
        firstPage.addEntry().setResource(buildFollowUpRelatedPerson("member-a", "A", "p-a"));
        firstPage.addEntry().setResource(buildFollowUpRelatedPerson("member-b", "B", "p-b"));
        firstPage.addEntry().setResource(buildFollowUpRelatedPerson("member-c", "C", "p-c"));

        Bundle serviceRequestBundle = new Bundle();
        Map.of("member-a", 10, "member-b", 20, "member-c", 30).forEach((memberId, daysAgo) -> {
            ServiceRequest sr = buildFollowUpServiceRequest("sr-" + memberId, memberId,
                    "enc-" + memberId, "14", FhirConstants.SCREENED, "Screened reason");
            sr.setAuthoredOn(daysAgo(daysAgo));
            serviceRequestBundle.addEntry().setResource(sr);
        });

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return firstPage;
            }
            if (url.startsWith("ServiceRequest")) {
                return serviceRequestBundle;
            }
            if (url.startsWith("Patient?")) {
                Bundle patientBundle = new Bundle();
                patientBundle.addEntry().setResource(new Patient());
                return patientBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference(anyString())).thenAnswer(invocation -> {
            String reference = invocation.getArgument(0);
            return reference.contains("/") ? reference.substring(reference.indexOf('/') + 1) : reference;
        });
        when(patientConverter.convertToPatientDetails(any(Patient.class), any(PatientDetailsDTO.class)))
                .thenReturn(new PatientDetailsDTO());

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(2, response.getData().size());
        Assertions.assertEquals(3L, response.getTotalCount());
        verify(restApiUtil, never()).getNextPage(any(Bundle.class));

        request.setSkip(2);
        ResponseListDTO<FollowUpListDTO> lastPage = patientService.getFollowUpListByUnionIds(request);
        Assertions.assertEquals(1, lastPage.getData().size());
        Assertions.assertEquals(3L, lastPage.getTotalCount());
    }

    @Test
    void buildFollowUpComparator_nullDatesSortLastRegardlessOfDirection() {
        // Business eligibility rules already require screeningDateTime/lastReviewDate/
        // nextMedicalReviewDate to be non-null for a row to qualify (see isEligibleForScreenedFollowUp /
        // isEligibleForTeleSupportFollowUp), so this null path can't occur through the public API today.
        // Testing the comparator directly guards the defensive nulls-last behavior in case that
        // eligibility guarantee is ever relaxed.
        PatientSortRequestDTO patientSort = sortBy(PatientSortRequestDTO::setIsLastReviewDate, Boolean.TRUE);

        FollowUpListDTO withDate = new FollowUpListDTO();
        withDate.setMemberId("has-date");
        withDate.setLastReviewDate(daysAgo(10));
        FollowUpListDTO withoutDate = new FollowUpListDTO();
        withoutDate.setMemberId("no-date");

        for (boolean descending : List.of(true, false)) {
            patientSort.setIsLastReviewDate(descending);
            List<FollowUpListDTO> rows = new ArrayList<>(List.of(withoutDate, withDate));
            Comparator<FollowUpListDTO> comparator = ReflectionTestUtils.invokeMethod(
                    patientService, "buildFollowUpComparator", patientSort, FollowUpType.OVERDUE);
            rows.sort(comparator);
            Assertions.assertEquals("has-date", rows.get(0).getMemberId(),
                    "null lastReviewDate must sort last when descending=" + descending);
            Assertions.assertEquals("no-date", rows.get(1).getMemberId());
        }
    }

    @Test
    void buildFollowUpComparator_stableTiebreakOnEqualDates() {
        PatientSortRequestDTO patientSort = sortBy(PatientSortRequestDTO::setIsScreeningDueDate, Boolean.TRUE);
        Date sameDate = daysAgo(10);
        FollowUpListDTO memberB = new FollowUpListDTO();
        memberB.setMemberId("member-b");
        memberB.setScreeningDateTime(sameDate);
        FollowUpListDTO memberA = new FollowUpListDTO();
        memberA.setMemberId("member-a");
        memberA.setScreeningDateTime(sameDate);

        List<FollowUpListDTO> rows = new ArrayList<>(List.of(memberB, memberA));
        Comparator<FollowUpListDTO> comparator = ReflectionTestUtils.invokeMethod(
                patientService, "buildFollowUpComparator", patientSort, FollowUpType.SCREENED);
        rows.sort(comparator);

        Assertions.assertEquals("member-a", rows.get(0).getMemberId());
        Assertions.assertEquals("member-b", rows.get(1).getMemberId());
    }

    private <T> PatientSortRequestDTO sortBy(java.util.function.BiConsumer<PatientSortRequestDTO, T> setter,
            T value) {
        PatientSortRequestDTO patientSort = new PatientSortRequestDTO();
        setter.accept(patientSort, value);
        return patientSort;
    }

    private void assertMemberOrder(ResponseListDTO<FollowUpListDTO> response, String... expectedMemberIdsInOrder) {
        List<String> actual = response.getData().stream().map(FollowUpListDTO::getMemberId).toList();
        Assertions.assertEquals(List.of(expectedMemberIdsInOrder), actual);
    }

    /** Builds a single-page SCREENED fixture where each member's ServiceRequest.authoredOn is
     *  {@code daysAgo} in the past (all past the 5-day grace period), and wires the default mocks. */
    private void mockScreenedSortFixture(List<Map.Entry<String, Integer>> membersDaysAgo) {
        Bundle relatedPersonBundle = new Bundle();
        Bundle serviceRequestBundle = new Bundle();
        for (Map.Entry<String, Integer> entry : membersDaysAgo) {
            String memberId = entry.getKey();
            relatedPersonBundle.addEntry().setResource(buildFollowUpRelatedPerson(memberId, memberId, "p-" + memberId));
            ServiceRequest sr = buildFollowUpServiceRequest("sr-" + memberId, memberId, "enc-" + memberId, "14",
                    FhirConstants.SCREENED, "Screened reason");
            sr.setAuthoredOn(daysAgo(entry.getValue()));
            serviceRequestBundle.addEntry().setResource(sr);
        }

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("ServiceRequest")) {
                return serviceRequestBundle;
            }
            if (url.startsWith("Patient?")) {
                Bundle patientBundle = new Bundle();
                patientBundle.addEntry().setResource(new Patient());
                return patientBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference(anyString())).thenAnswer(invocation -> {
            String reference = invocation.getArgument(0);
            return reference.contains("/") ? reference.substring(reference.indexOf('/') + 1) : reference;
        });
        when(patientConverter.convertToPatientDetails(any(Patient.class), any(PatientDetailsDTO.class)))
                .thenReturn(new PatientDetailsDTO());
    }

    /** Builds a tele-support fixture: every member gets a medicalreview Appointment (start
     *  {@code nextReviewDaysAgo} in the past) and an ncdmedicalreview Encounter (period.start
     *  {@code lastReviewDaysAgo} in the past), and wires the default mocks. */
    private void mockTeleSupportSortFixture(List<String> memberIds, Map<String, Integer> nextReviewDaysAgo,
            Map<String, Integer> lastReviewDaysAgo) {
        Bundle relatedPersonBundle = new Bundle();
        Bundle appointmentBundle = new Bundle();
        Bundle encounterBundle = new Bundle();
        for (String memberId : memberIds) {
            relatedPersonBundle.addEntry().setResource(
                    buildRegisteredFollowUpRelatedPerson(memberId, memberId, "p-" + memberId));
            appointmentBundle.addEntry().setResource(buildFollowUpAppointment("appt-" + memberId, memberId,
                    Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, daysAgo(nextReviewDaysAgo.get(memberId))));
            encounterBundle.addEntry().setResource(buildNcdMedicalReviewEncounter("ncd-" + memberId, memberId,
                    Constants.PATIENT_STATUS_CONTROLLED, daysAgo(lastReviewDaysAgo.get(memberId))));
        }

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference(anyString())).thenAnswer(invocation -> {
            String reference = invocation.getArgument(0);
            return reference.contains("/") ? reference.substring(reference.indexOf('/') + 1) : reference;
        });
    }

    private void assertTeleSupportSortOrder(String followUpType,
            java.util.function.BiConsumer<PatientSortRequestDTO, Boolean> setter, Boolean direction,
            String... expectedMemberIdsInOrder) {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", followUpType);
        request.setPatientSort(sortBy(setter, direction));

        List<String> memberIds = Arrays.asList(expectedMemberIdsInOrder);
        Map<String, Integer> lastReviewDaysAgo = memberIds.stream()
                .collect(Collectors.toMap(m -> m, m -> Integer.parseInt(m.replaceAll("[^0-9]", ""))));
        Map<String, Integer> nextReviewDaysAgo = memberIds.stream().collect(Collectors.toMap(m -> m, m -> 1));
        mockTeleSupportSortFixture(memberIds, nextReviewDaysAgo, lastReviewDaysAgo);

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(expectedMemberIdsInOrder.length, response.getData().size());
        assertMemberOrder(response, expectedMemberIdsInOrder);
    }

    @Test
    void getFollowUpListByUnionIds_optimizedScreened_usesServiceRequestFirstQuery() {
        ReflectionTestUtils.setField(patientService, "followUpOptimizedQueryEnabled", true);
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), FhirConstants.SCREENED);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(new Bundle());

        patientService.getFollowUpListByUnionIds(request);

        verify(restApiUtil).getBatchRequestForCurrentUser(argThat(url -> url.startsWith("ServiceRequest")
                && url.contains("performer:RelatedPerson.active=true")
                && url.contains("_include=ServiceRequest:performer")
                && url.contains("performer:RelatedPerson.identifier=")
                && url.contains(FhirIdentifierConstants.UNION_SYSTEM_URL + Constants.VERTICAL_BAR + "41")
                && url.contains("performer:RelatedPerson.identifier:not="
                        + FhirIdentifierConstants.PATIENT_REGISTERED_SYSTEM_URL + Constants.VERTICAL_BAR
                        + Constants.STRING_TRUE)
                && !url.contains(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)));
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(argThat(url -> url.startsWith("RelatedPerson")));
    }

    @Test
    void getFollowUpListByUnionIds_optimizedOverdue_usesAppointmentFirstQuery() {
        ReflectionTestUtils.setField(patientService, "followUpOptimizedQueryEnabled", true);
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(new Bundle());

        patientService.getFollowUpListByUnionIds(request);

        verify(restApiUtil).getBatchRequestForCurrentUser(argThat(url -> url.startsWith("Appointment")
                && url.contains("actor:RelatedPerson.active=true")
                && url.contains("_include=Appointment:actor")
                && url.contains(FhirIdentifierConstants.APPOINTMENT_TYPE_SYSTEM_URL + Constants.VERTICAL_BAR
                        + Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE)
                && url.contains(FhirIdentifierConstants.ORGANIZATION_ID_SYSTEM_URL + Constants.VERTICAL_BAR + "14")
                && url.contains(FhirIdentifierConstants.PATIENT_REGISTERED_SYSTEM_URL + Constants.VERTICAL_BAR
                        + Constants.STRING_TRUE)));
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(argThat(url -> url.startsWith("RelatedPerson")));
    }

    @Test
    void getFollowUpListByUnionIds_optimizedDisabled_keepsRelatedPersonFirst() {
        ReflectionTestUtils.setField(patientService, "followUpOptimizedQueryEnabled", false);
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), FhirConstants.SCREENED);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(new Bundle());

        patientService.getFollowUpListByUnionIds(request);

        verify(restApiUtil).getBatchRequestForCurrentUser(argThat(url -> url.startsWith("RelatedPerson")));
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(argThat(url ->
                url.startsWith("ServiceRequest") && url.contains("performer:RelatedPerson")));
    }

    @Test
    void getFollowUpListByUnionIds_optimizedWithSearchText_keepsRelatedPersonFirst() {
        ReflectionTestUtils.setField(patientService, "followUpOptimizedQueryEnabled", true);
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), FhirConstants.SCREENED);
        request.setSearchText("Tia");
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(new Bundle());

        patientService.getFollowUpListByUnionIds(request);

        verify(restApiUtil, atLeastOnce()).getBatchRequestForCurrentUser(argThat(url -> url.startsWith("RelatedPerson")));
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(argThat(url ->
                url.startsWith("ServiceRequest") && url.contains("performer:RelatedPerson")));
    }

    @Test
    void getFollowUpListByUnionIds_scopesFhirReadsToCurrentUserDistrict() {
        ReflectionTestUtils.setField(patientService, "followUpOptimizedQueryEnabled", true);
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(new Bundle());

        patientService.getFollowUpListByUnionIds(request);

        verify(restApiUtil).getBatchRequestForCurrentUser(argThat(url -> url.startsWith("Appointment")));
        verify(restApiUtil, never()).getAllPages(anyString());
    }

    @Test
    void getFollowUpListByUnionIds_optimizedScreened_returnsEligibleMemberAndSkipsPerformerBatch() {
        ReflectionTestUtils.setField(patientService, "followUpOptimizedQueryEnabled", true);
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), FhirConstants.SCREENED);

        RelatedPerson relatedPerson = buildFollowUpRelatedPerson("498764", "Tia", "0550008870029");
        ServiceRequest serviceRequest = buildFollowUpServiceRequest("498807", "498764", "498779", "14",
                FhirConstants.SCREENED, "Screened reason");
        serviceRequest.setAuthoredOn(Date.from(Instant.now().minus(6, ChronoUnit.DAYS)));

        Bundle primaryBundle = new Bundle();
        primaryBundle.addEntry().setResource(serviceRequest);
        primaryBundle.addEntry().setResource(relatedPerson);

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("ServiceRequest") && url.contains("performer:RelatedPerson")) {
                return primaryBundle;
            }
            if (url.startsWith("ServiceRequest") && url.contains("performer=RelatedPerson/")) {
                Assertions.fail("Optimized SCREENED path must not re-fetch ServiceRequest by performer ids");
            }
            if (url.startsWith("Patient?")) {
                Bundle patientBundle = new Bundle();
                patientBundle.addEntry().setResource(new Patient());
                return patientBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference(anyString())).thenAnswer(invocation -> {
            String reference = invocation.getArgument(0);
            return reference.contains("/") ? reference.substring(reference.indexOf('/') + 1) : reference;
        });
        when(patientConverter.convertToPatientDetails(any(Patient.class), any(PatientDetailsDTO.class)))
                .thenReturn(new PatientDetailsDTO());

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals("498764", response.getData().get(0).getMemberId());
        Assertions.assertEquals("498807", response.getData().get(0).getServiceRequestId());
    }

    @Test
    void getFollowUpListByUnionIds_optimizedScreened_excludesWithinGracePeriod() {
        ReflectionTestUtils.setField(patientService, "followUpOptimizedQueryEnabled", true);
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), FhirConstants.SCREENED);

        RelatedPerson relatedPerson = buildFollowUpRelatedPerson("498764", "Tia", "0550008870029");
        ServiceRequest serviceRequest = buildFollowUpServiceRequest("498807", "498764", "498779", "14",
                FhirConstants.SCREENED, "Screened reason");
        serviceRequest.setAuthoredOn(Date.from(Instant.now().minus(3, ChronoUnit.DAYS)));

        Bundle primaryBundle = new Bundle();
        primaryBundle.addEntry().setResource(serviceRequest);
        primaryBundle.addEntry().setResource(relatedPerson);

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("ServiceRequest") && url.contains("performer:RelatedPerson")) {
                return primaryBundle;
            }
            return new Bundle();
        });

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(0L, response.getTotalCount());
        Assertions.assertTrue(response.getData().isEmpty());
    }

    @Test
    void getFollowUpListByUnionIds_optimizedScreened_dedupesMultipleServiceRequests() {
        ReflectionTestUtils.setField(patientService, "followUpOptimizedQueryEnabled", true);
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), FhirConstants.SCREENED);

        RelatedPerson relatedPerson = buildFollowUpRelatedPerson("498764", "Tia", "0550008870029");
        ServiceRequest older = buildFollowUpServiceRequest("sr-old", "498764", "enc-old", "14",
                FhirConstants.SCREENED, "Older");
        older.setAuthoredOn(Date.from(Instant.now().minus(20, ChronoUnit.DAYS)));
        ServiceRequest newer = buildFollowUpServiceRequest("sr-new", "498764", "enc-new", "14",
                FhirConstants.SCREENED, "Newer");
        newer.setAuthoredOn(Date.from(Instant.now().minus(10, ChronoUnit.DAYS)));

        Bundle primaryBundle = new Bundle();
        primaryBundle.addEntry().setResource(older);
        primaryBundle.addEntry().setResource(newer);
        primaryBundle.addEntry().setResource(relatedPerson);

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("ServiceRequest") && url.contains("performer:RelatedPerson")) {
                return primaryBundle;
            }
            if (url.startsWith("Patient?")) {
                Bundle patientBundle = new Bundle();
                patientBundle.addEntry().setResource(new Patient());
                return patientBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference(anyString())).thenAnswer(invocation -> {
            String reference = invocation.getArgument(0);
            return reference.contains("/") ? reference.substring(reference.indexOf('/') + 1) : reference;
        });
        when(patientConverter.convertToPatientDetails(any(Patient.class), any(PatientDetailsDTO.class)))
                .thenReturn(new PatientDetailsDTO());

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        Assertions.assertEquals("sr-new", response.getData().get(0).getServiceRequestId());
    }

    @Test
    void getFollowUpListByUnionIds_optimizedOverdue_returnsEligibleMemberAndKeepsEncounter() {
        ReflectionTestUtils.setField(patientService, "followUpOptimizedQueryEnabled", true);
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);

        RelatedPerson relatedPerson = buildRegisteredFollowUpRelatedPerson("mem-1", "Ada", "p-1");
        Appointment appointment = buildFollowUpAppointment("appt-1", "mem-1",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, daysAgo(5));
        Encounter encounter = buildNcdMedicalReviewEncounter("ncd-1", "mem-1",
                Constants.PATIENT_STATUS_CONTROLLED, daysAgo(30));

        Bundle appointmentBundle = new Bundle();
        appointmentBundle.addEntry().setResource(appointment);
        appointmentBundle.addEntry().setResource(relatedPerson);
        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(encounter);

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("Appointment") && url.contains("actor:RelatedPerson")) {
                return appointmentBundle;
            }
            if (url.startsWith("Appointment") && url.contains("actor=RelatedPerson/")) {
                Assertions.fail("Optimized tele-support path must not re-fetch Appointment by actor ids");
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference(anyString())).thenAnswer(invocation -> {
            String reference = invocation.getArgument(0);
            return reference.contains("/") ? reference.substring(reference.indexOf('/') + 1) : reference;
        });

        ResponseListDTO<FollowUpListDTO> response = patientService.getFollowUpListByUnionIds(request);

        Assertions.assertEquals(1L, response.getTotalCount());
        FollowUpListDTO followUp = response.getData().get(0);
        Assertions.assertEquals("mem-1", followUp.getMemberId());
        Assertions.assertEquals("ncd-1", followUp.getEncounterId());
        Assertions.assertNotNull(followUp.getNextMedicalReviewDate());
        Assertions.assertNotNull(followUp.getLastReviewDate());
    }

    @Test
    void getFollowUpListByUnionIds_optimizedVsLegacy_sameMemberIdsForScreened() {
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), FhirConstants.SCREENED);
        RelatedPerson relatedPerson = buildFollowUpRelatedPerson("498764", "Tia", "0550008870029");
        ServiceRequest serviceRequest = buildFollowUpServiceRequest("498807", "498764", "498779", "14",
                FhirConstants.SCREENED, "Screened reason");
        serviceRequest.setAuthoredOn(Date.from(Instant.now().minus(6, ChronoUnit.DAYS)));

        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.addEntry().setResource(relatedPerson);
        Bundle serviceRequestBundle = new Bundle();
        serviceRequestBundle.addEntry().setResource(serviceRequest);
        Bundle optimizedBundle = new Bundle();
        optimizedBundle.addEntry().setResource(serviceRequest);
        optimizedBundle.addEntry().setResource(relatedPerson);

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("ServiceRequest") && url.contains("performer:RelatedPerson")) {
                return optimizedBundle;
            }
            if (url.startsWith("ServiceRequest")) {
                return serviceRequestBundle;
            }
            if (url.startsWith("Patient?")) {
                Bundle patientBundle = new Bundle();
                patientBundle.addEntry().setResource(new Patient());
                return patientBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference(anyString())).thenAnswer(invocation -> {
            String reference = invocation.getArgument(0);
            return reference.contains("/") ? reference.substring(reference.indexOf('/') + 1) : reference;
        });
        when(patientConverter.convertToPatientDetails(any(Patient.class), any(PatientDetailsDTO.class)))
                .thenReturn(new PatientDetailsDTO());

        ReflectionTestUtils.setField(patientService, "followUpOptimizedQueryEnabled", false);
        Set<String> legacyIds = patientService.getFollowUpListByUnionIds(request).getData().stream()
                .map(FollowUpListDTO::getMemberId)
                .collect(Collectors.toSet());

        ReflectionTestUtils.setField(patientService, "followUpOptimizedQueryEnabled", true);
        Set<String> optimizedIds = patientService.getFollowUpListByUnionIds(request).getData().stream()
                .map(FollowUpListDTO::getMemberId)
                .collect(Collectors.toSet());

        Assertions.assertEquals(legacyIds, optimizedIds);
        Assertions.assertEquals(Set.of("498764"), optimizedIds);
    }

    @Test
    void getFollowUpListByUnionIds_optimizedVsLegacy_sameMemberIdsForOverdue() {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        RelatedPerson relatedPerson = buildRegisteredFollowUpRelatedPerson("mem-1", "Ada", "p-1");
        Appointment appointment = buildFollowUpAppointment("appt-1", "mem-1",
                Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, daysAgo(5));
        Encounter encounter = buildNcdMedicalReviewEncounter("ncd-1", "mem-1",
                Constants.PATIENT_STATUS_CONTROLLED, daysAgo(30));

        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.addEntry().setResource(relatedPerson);
        Bundle appointmentByActorBundle = new Bundle();
        appointmentByActorBundle.addEntry().setResource(appointment);
        Bundle appointmentFirstBundle = new Bundle();
        appointmentFirstBundle.addEntry().setResource(appointment);
        appointmentFirstBundle.addEntry().setResource(relatedPerson);
        Bundle encounterBundle = new Bundle();
        encounterBundle.addEntry().setResource(encounter);

        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment") && url.contains("actor:RelatedPerson")) {
                return appointmentFirstBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentByActorBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference(anyString())).thenAnswer(invocation -> {
            String reference = invocation.getArgument(0);
            return reference.contains("/") ? reference.substring(reference.indexOf('/') + 1) : reference;
        });

        ReflectionTestUtils.setField(patientService, "followUpOptimizedQueryEnabled", false);
        Set<String> legacyIds = patientService.getFollowUpListByUnionIds(request).getData().stream()
                .map(FollowUpListDTO::getMemberId)
                .collect(Collectors.toSet());

        ReflectionTestUtils.setField(patientService, "followUpOptimizedQueryEnabled", true);
        Set<String> optimizedIds = patientService.getFollowUpListByUnionIds(request).getData().stream()
                .map(FollowUpListDTO::getMemberId)
                .collect(Collectors.toSet());

        Assertions.assertEquals(legacyIds, optimizedIds);
        Assertions.assertEquals(Set.of("mem-1"), optimizedIds);
    }

    private PatientRequestDTO buildFollowUpListRequest(List<Long> unionIds, String followUpType) {
        PatientRequestDTO request = new PatientRequestDTO();
        request.setUnionId(unionIds);
        request.setLimit(15);
        request.setSkip(0);
        request.setFollowUpType(followUpType);
        return request;
    }

    private PatientRequestDTO buildTeleSupportFollowUpListRequest(String siteId, String followUpType) {
        PatientRequestDTO request = new PatientRequestDTO();
        request.setSiteId(siteId);
        request.setLimit(15);
        request.setSkip(0);
        request.setFollowUpType(followUpType);
        return request;
    }

    private RelatedPerson buildFollowUpRelatedPerson(String memberId, String firstName, String patientId) {
        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.setId(memberId);
        HumanName name = new HumanName();
        name.setText(firstName);
        relatedPerson.setName(List.of(name));
        relatedPerson.setGender(Enumerations.AdministrativeGender.FEMALE);
        relatedPerson.setBirthDate(new Date());
        ContactPoint contactPoint = new ContactPoint();
        contactPoint.setValue(TestConstants.PHONE_NUMBER);
        relatedPerson.addTelecom(contactPoint);
        relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL).setValue(patientId);
        relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.UNION_SYSTEM_URL).setValue("41");
        relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.VILLAGE_SYSTEM_URL).setValue("269");
        relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.IDENTITY_TYPE_SYSTEM_URL)
                .setValue(FhirConstants.NATIONAL_ID);
        relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID)
                .setValue(TestConstants.NATIONAL_ID);
        relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.VILLAGE_NAME_SYSTEM_URL)
                .setValue("WARD NO. 08");
        relatedPerson.setAddress(List.of(new Address().setCity("GUARDPARA-00")));
        return relatedPerson;
    }

    private RelatedPerson buildRegisteredFollowUpRelatedPerson(String memberId, String firstName, String patientId) {
        RelatedPerson relatedPerson = buildFollowUpRelatedPerson(memberId, firstName, patientId);
        relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_REGISTERED_SYSTEM_URL)
                .setValue(Constants.STRING_TRUE);
        return relatedPerson;
    }

    private Appointment buildFollowUpAppointment(String appointmentId, String memberId, String appointmentType,
            Date startDate) {
        Appointment appointment = new Appointment();
        appointment.setId(appointmentId);
        appointment.setStart(startDate);
        appointment.addIdentifier().setSystem(FhirIdentifierConstants.APPOINTMENT_TYPE_SYSTEM_URL)
                .setValue(appointmentType);
        Appointment.AppointmentParticipantComponent participant = appointment.addParticipant();
        participant.setActor(new Reference("RelatedPerson/" + memberId));
        return appointment;
    }

    private Encounter buildNcdMedicalReviewEncounter(String encounterId, String memberId, String patientStatus) {
        return buildNcdMedicalReviewEncounter(encounterId, memberId, patientStatus,
                daysAgo(DEFAULT_LAST_REVIEW_DAYS_AGO), null);
    }

    /**
     * @param lastReviewDate becomes {@code period.start}, the last visit date the tele-support
     *                       OVERDUE / MISSED_VISIT / LTF categorization buckets on.
     */
    private Encounter buildNcdMedicalReviewEncounter(String encounterId, String memberId, String patientStatus,
            Date lastReviewDate) {
        return buildNcdMedicalReviewEncounter(encounterId, memberId, patientStatus, lastReviewDate, null);
    }

    private Encounter buildNcdMedicalReviewEncounter(String encounterId, String memberId, String patientStatus,
            Date lastReviewDate, Boolean hasSymptoms) {
        Encounter encounter = new Encounter();
        encounter.setId(encounterId);
        encounter.setPeriod(new Period().setStart(lastReviewDate));
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL)
                .setValue(Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE);
        Encounter.EncounterParticipantComponent participant = encounter.addParticipant();
        participant.setIndividual(new Reference("RelatedPerson/" + memberId));
        if (Objects.nonNull(patientStatus)) {
            Extension statusExtension = new Extension();
            statusExtension.setUrl(FhirIdentifierConstants.NCD_PATIENT_STATUS_EXTENSION_URL);
            statusExtension.setValue(new StringType(patientStatus));
            encounter.addExtension(statusExtension);
        }
        if (Objects.nonNull(hasSymptoms)) {
            Extension symptomsExtension = new Extension();
            symptomsExtension.setUrl(FhirIdentifierConstants.NCD_HAS_SYMPTOMS_EXTENSION_URL);
            symptomsExtension.setValue(new StringType(String.valueOf(hasSymptoms)));
            encounter.addExtension(symptomsExtension);
        }
        return encounter;
    }

    private Encounter buildAssessmentEncounter(String encounterId, String memberId, Date assessmentDate) {
        return buildTypedEncounter(encounterId, memberId, Constants.ASSESSMENT, assessmentDate);
    }

    private Encounter buildTypedEncounter(String encounterId, String memberId, String encounterType,
            Date periodStart) {
        Encounter encounter = new Encounter();
        encounter.setId(encounterId);
        encounter.setPeriod(new Period().setStart(periodStart));
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL)
                .setValue(encounterType);
        Encounter.EncounterParticipantComponent participant = encounter.addParticipant();
        participant.setIndividual(new Reference("RelatedPerson/" + memberId));
        return encounter;
    }

    private boolean isEncounterTypeQuery(String url, String encounterType) {
        return url.startsWith("Encounter") && url.contains("|" + encounterType + "&");
    }

    private Observation buildCvdScoreObservationForEncounter(String encounterId, int score) {
        Observation observation = new Observation();
        observation.addIdentifier().setSystem(FhirIdentifierConstants.VITALS_TYPE_SYSTEM_URL)
                .setValue(Constants.CVD_RISK_SCORE);
        observation.setEncounter(new Reference("Encounter/" + encounterId));
        observation.setValue(new IntegerType(score));
        return observation;
    }

    private Observation buildCvdLevelObservationForEncounter(String encounterId, String level) {
        Observation observation = new Observation();
        observation.addIdentifier().setSystem(FhirIdentifierConstants.VITALS_TYPE_SYSTEM_URL)
                .setValue(Constants.CVD_RISK_LEVEL);
        observation.setEncounter(new Reference("Encounter/" + encounterId));
        observation.setValue(new StringType(level));
        return observation;
    }

    private Date monthsAgo(int months) {
        return Date.from(LocalDate.now().minusMonths(months).atStartOfDay(ZoneOffset.UTC).toInstant());
    }

    /**
     * Latest-{@code ncdmedicalreview}-Encounter bundle placing every given member squarely inside
     * the OVERDUE bucket, for tests whose subject is a filter other than the categorization itself.
     */
    private Bundle buildNcdMedicalReviewEncounterBundle(String... memberIds) {
        Bundle bundle = new Bundle();
        for (String memberId : memberIds) {
            bundle.addEntry().setResource(buildNcdMedicalReviewEncounter("ncd-enc-" + memberId, memberId,
                    Constants.PATIENT_STATUS_CONTROLLED));
        }
        return bundle;
    }

    private Date daysAgo(int days) {
        return Date.from(Instant.now().minus(days, ChronoUnit.DAYS));
    }

    /**
     * Midpoint of the same tele-support {@code daily} window that
     * {@code PatientServiceImpl#resolveFollowUpDateFilter} builds (yesterday in BD timezone via
     * {@link DateUtil#getUserTimezoneTime}). Using this avoids flakes from {@code Instant.now()-1 day}.
     */
    private Date midPointOfFollowUpDailyWindow() {
        Date start = DateUtil.formatDate(
                DateUtil.getUserTimezoneTime(Constants.BD_TIMEZONE_OFFSET, Constants.ONE, Boolean.FALSE));
        Date end = DateUtil.formatDate(
                DateUtil.getUserTimezoneTime(Constants.BD_TIMEZONE_OFFSET, Constants.ONE, Boolean.TRUE));
        return new Date((start.getTime() + end.getTime()) / 2);
    }

    private Observation buildCvdScoreObservation(String memberId, int score) {
        Observation observation = new Observation();
        observation.addIdentifier().setSystem(FhirIdentifierConstants.VITALS_TYPE_SYSTEM_URL)
                .setValue(Constants.CVD_RISK_SCORE);
        observation.setValue(new IntegerType(score));
        observation.addPerformer(new Reference("RelatedPerson/" + memberId));
        return observation;
    }

    private Condition buildActiveDiagnosisCondition(String patientFhirId, String diagnosisType) {
        Condition condition = new Condition();
        condition.setSubject(new Reference("Patient/" + patientFhirId));
        condition.setClinicalStatus(new CodeableConcept().setText(FhirConstants.ACTIVE));
        condition.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_DIAGNOSIS_SYSTEM_URL)
                .setValue(diagnosisType);
        return condition;
    }

    private ServiceRequest buildFollowUpServiceRequest(String serviceRequestId, String memberId, String encounterId,
            String organizationId, String patientStatus, String patientInstruction) {
        ServiceRequest serviceRequest = new ServiceRequest();
        serviceRequest.setId(serviceRequestId);
        serviceRequest.setStatus(ServiceRequest.ServiceRequestStatus.ACTIVE);
        serviceRequest.setAuthoredOn(new Date());
        serviceRequest.addPerformer().setReference("RelatedPerson/" + memberId);
        serviceRequest.addPerformer().setReference("Organization/" + organizationId);
        serviceRequest.setEncounter(new Reference("Encounter/" + encounterId));
        serviceRequest.setPatientInstruction(patientInstruction);
        serviceRequest.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
                .setValue(patientStatus);
        if (Constants.REFERRED.equalsIgnoreCase(patientStatus)) {
            serviceRequest.addIdentifier().setSystem(FhirIdentifierConstants.TICKET_CATEGORY_SYSTEM_URL)
                    .setValue(Constants.NCD);
        }
        return serviceRequest;
    }

    @Test
    void enableContactTracingKeepsTBConfirmedMemberWhenRelatedPersonLinkIsNotFirst() {
        // The batched RelatedPerson search returns the household's patients together, so each patient has
        // to be mapped back to its own member id. Patient.link is a list and the RelatedPerson pulled in
        // by _revinclude need not be first - here a seealso link to another Patient precedes it. Reading
        // only the first link filed the TB status under "OTHER", left M2 unmapped, and so treated a
        // TB-confirmed member as unconfirmed and flipped its contact tracing to YES.
        Patient tbConfirmedPatient = new Patient();
        tbConfirmedPatient.addIdentifier().setSystem(FhirIdentifierConstants.TB_CONFIRM_PATIENT)
                .setValue(Constants.YES);
        tbConfirmedPatient.addLink().setOther(new Reference("Patient/OTHER"));
        tbConfirmedPatient.addLink().setOther(new Reference("RelatedPerson/M2"));

        stubContactTracingLookups("HH1", List.of("M1", "M2"), List.of("M2"), tbConfirmedPatient);

        patientService.enableContactTracing("HH1", "M1", new Bundle(), new ProvenanceDTO());

        // M2 is TB-confirmed, so its contact tracing must be left alone. updateTBContactTracingStatus is
        // the only thing that reads a member with the single-id SEARCH_RELATED_PERSON query, so never
        // issuing that query is exactly "M2 was not touched".
        verify(restApiUtil, never())
                .getBatchRequest(eq(String.format(Constants.SEARCH_RELATED_PERSON, "M2")), any());
    }

    @Test
    void enableContactTracingEnablesMemberThatIsNotTBConfirmed() {
        // Positive control for the test above: the same link shape, but no TB-confirmed identifier, must
        // still enable contact tracing - the fix must not suppress the YES path.
        Patient unconfirmedPatient = new Patient();
        unconfirmedPatient.addLink().setOther(new Reference("Patient/OTHER"));
        unconfirmedPatient.addLink().setOther(new Reference("RelatedPerson/M2"));

        stubContactTracingLookups("HH1", List.of("M1", "M2"), List.of("M2"), unconfirmedPatient);

        patientService.enableContactTracing("HH1", "M1", new Bundle(), new ProvenanceDTO());

        verify(restApiUtil).getBatchRequest(eq(String.format(Constants.SEARCH_RELATED_PERSON, "M2")), any());
    }

    @Test
    void enableContactTracingDoesNotAttributeTBStatusAcrossASeeAlsoLink() {
        // seealso means "may be the same person" and can point at a DIFFERENT household member. Treating
        // it as equivalent to the primary link would mark M3 confirmed off M2's identifier and silently
        // suppress M3's contact tracing - a missed TB contact, the worse direction to get wrong.
        Patient tbConfirmedPatient = new Patient();
        tbConfirmedPatient.addIdentifier().setSystem(FhirIdentifierConstants.TB_CONFIRM_PATIENT)
                .setValue(Constants.YES);
        tbConfirmedPatient.addLink().setOther(new Reference("RelatedPerson/M2"));
        tbConfirmedPatient.addLink().setOther(new Reference("RelatedPerson/M3"))
                .setType(Patient.LinkType.SEEALSO);

        stubContactTracingLookups("HH1", List.of("M1", "M2", "M3"), List.of("M2", "M3"), tbConfirmedPatient);

        patientService.enableContactTracing("HH1", "M1", new Bundle(), new ProvenanceDTO());

        // M2 owns the status and is left alone; M3 must still be enabled.
        verify(restApiUtil, never()).getBatchRequest(eq(String.format(Constants.SEARCH_RELATED_PERSON, "M2")), any());
        verify(restApiUtil).getBatchRequest(eq(String.format(Constants.SEARCH_RELATED_PERSON, "M3")), any());
    }

    @Test
    void enableContactTracingUsesASeeAlsoLinkWhenItIsTheOnlyMatch() {
        // Guards the fallback: members whose sole link is seealso must still resolve a TB status, or a
        // confirmed member would be re-flagged on every call - exactly the bug being fixed.
        Patient tbConfirmedPatient = new Patient();
        tbConfirmedPatient.addIdentifier().setSystem(FhirIdentifierConstants.TB_CONFIRM_PATIENT)
                .setValue(Constants.YES);
        tbConfirmedPatient.addLink().setOther(new Reference("RelatedPerson/M2"))
                .setType(Patient.LinkType.SEEALSO);

        stubContactTracingLookups("HH1", List.of("M1", "M2"), List.of("M2"), tbConfirmedPatient);

        patientService.enableContactTracing("HH1", "M1", new Bundle(), new ProvenanceDTO());

        verify(restApiUtil, never()).getBatchRequest(eq(String.format(Constants.SEARCH_RELATED_PERSON, "M2")), any());
    }

    /**
     * Stubs the two reads {@code enableContactTracing} makes - the household Group and the batched
     * RelatedPerson search - plus the per-member read that {@code updateTBContactTracingStatus} issues.
     *
     * @param householdId     household being traced
     * @param allMemberIds    every RelatedPerson id the household Group references
     * @param batchedIds      member ids expected in the batched search, excluding the index member
     * @param revIncludedPatients patients the batched search returns via {@code _revinclude}
     */
    private void stubContactTracingLookups(String householdId, List<String> allMemberIds,
                                           List<String> batchedIds, Patient... revIncludedPatients) {
        Group household = new Group();
        allMemberIds.forEach(memberId -> household.addCharacteristic()
                .setCode(new CodeableConcept().setText("member"))
                .setValue(new Reference("RelatedPerson/" + memberId)));
        Bundle groupBundle = new Bundle();
        groupBundle.addEntry().setResource(household);
        when(restApiUtil.getBatchRequest(eq(String.format(Constants.GET_HOUSEHOLD_PARAMS, householdId, Constants.ONE)), any()))
                .thenReturn(groupBundle);

        Bundle relatedPersonBundle = new Bundle();
        for (Patient patient : revIncludedPatients) {
            relatedPersonBundle.addEntry().setResource(patient);
        }
        when(restApiUtil.getBatchRequest(eq(String.format(Constants.SEARCH_RELATED_PERSON_BATCH,
                String.join(Constants.COMMA, batchedIds), batchedIds.size())), any())).thenReturn(relatedPersonBundle);

        // updateTBContactTracingStatus reads one member at a time; an empty bundle is enough, since the
        // assertions only care whether the read happened.
        allMemberIds.forEach(memberId ->
                when(restApiUtil.getBatchRequest(eq(String.format(Constants.SEARCH_RELATED_PERSON, memberId)), any()))
                        .thenReturn(new Bundle()));

        when(fhirUtils.getIdFromReference(anyString())).thenAnswer(invocation -> {
            String reference = invocation.getArgument(0);
            return reference.substring(reference.lastIndexOf(Constants.FORWARD_SLASH) + 1);
        });
    }

    private PatientRequestDTO buildOverdueReferredSiteFilterRequest(String referredSite) {
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        request.setReferredSite(referredSite);
        request.setIsSearchUserOrgPatient(true);
        PatientFilterRequestDTO patientFilter = new PatientFilterRequestDTO();
        patientFilter.setDefaultPcFilter(true);
        request.setPatientFilter(patientFilter);
        PatientSortRequestDTO patientSort = new PatientSortRequestDTO();
        patientSort.setCVDRisk(true);
        request.setPatientSort(patientSort);
        return request;
    }

    private ServiceRequest buildPrescribedFacilityUpdateRequest(String serviceRequestId, String memberId,
            Date authoredOn) {
        ServiceRequest serviceRequest = new ServiceRequest();
        serviceRequest.setId(serviceRequestId);
        serviceRequest.setAuthoredOn(authoredOn);
        serviceRequest.getCode().setText(Constants.PRESCRIBED_FACILITY_UPDATE);
        serviceRequest.addPerformer().setReference("RelatedPerson/" + memberId);
        return serviceRequest;
    }

    private Bundle bundleOf(Resource... resources) {
        Bundle bundle = new Bundle();
        for (Resource resource : resources) {
            bundle.addEntry().setResource(resource);
        }
        return bundle;
    }

    /**
     * Two overdue members: UHC (no facility reassignment) and CC (prescribed-facility update
     * authored after lastReviewDate).
     */
    private void stubOverdueUhcAndCcMembers() {
        stubOverdueFollowUpListFhir(bundleOf(
                buildPrescribedFacilityUpdateRequest("sr-cc", "cc-member", daysAgo(5))),
                "uhc-member", "cc-member");
    }

    private void stubOverdueFollowUpListFhir(Bundle serviceRequestBundle, String... memberIds) {
        Bundle relatedPersonBundle = new Bundle();
        relatedPersonBundle.setTotal(memberIds.length);
        Bundle appointmentBundle = new Bundle();
        Bundle encounterBundle = new Bundle();
        Date nextVisit = Date.from(Instant.now().minus(5, ChronoUnit.DAYS));
        for (String memberId : memberIds) {
            relatedPersonBundle.addEntry().setResource(
                    buildRegisteredFollowUpRelatedPerson(memberId, "Member-" + memberId, "p-" + memberId));
            appointmentBundle.addEntry().setResource(buildFollowUpAppointment("appt-" + memberId, memberId,
                    Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, nextVisit));
            encounterBundle.addEntry().setResource(
                    buildNcdMedicalReviewEncounter("enc-" + memberId, memberId, null));
            when(fhirUtils.getIdFromReference("RelatedPerson/" + memberId)).thenReturn(memberId);
            when(fhirUtils.getIdFromReference("Encounter/enc-" + memberId)).thenReturn("enc-" + memberId);
        }
        Bundle prescribedFacilityBundle = Objects.nonNull(serviceRequestBundle) ? serviceRequestBundle : new Bundle();
        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (url.startsWith("RelatedPerson")) {
                return relatedPersonBundle;
            }
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                return encounterBundle;
            }
            if (url.startsWith("ServiceRequest")) {
                return prescribedFacilityBundle;
            }
            return new Bundle();
        });
    }

    // ---- Follow-up list: Appointment date bounds + parallel enrichment chunks ----

    private static final int PARALLEL_FIXTURE_MEMBERS = 7;

    /** Fixed "now" so a re-built fixture has identical dates for the serial vs parallel compare. */
    private static final Instant PARALLEL_FIXTURE_NOW = Instant.now().truncatedTo(ChronoUnit.SECONDS);

    private static Date fixtureDaysAgo(int days) {
        return Date.from(PARALLEL_FIXTURE_NOW.minus(days, ChronoUnit.DAYS));
    }

    private static final java.util.regex.Pattern FHIR_CALL_COUNT_PATTERN =
            java.util.regex.Pattern.compile("fhirCallCount=(\\d+)");

    @org.junit.jupiter.api.AfterEach
    void resetFollowUpEnrichment() {
        ReflectionTestUtils.invokeMethod(patientService, "shutdownFollowUpEnrichmentExecutor");
        ReflectionTestUtils.setField(patientService, "followUpEnrichmentExecutor", null);
        ReflectionTestUtils.setField(patientService, "followUpEnrichmentChunkSize", 0);
        ReflectionTestUtils.setField(patientService, "followUpEnrichmentParallelism", 0);
        com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder.clear();
        com.mdtlabs.coreplatform.commonservice.common.contexts.InternalAssertionContextHolder.clear();
    }

    private void enableParallelFollowUpEnrichment(int chunkSize, int parallelism) {
        ReflectionTestUtils.setField(patientService, "followUpEnrichmentChunkSize", chunkSize);
        ReflectionTestUtils.setField(patientService, "followUpEnrichmentParallelism", parallelism);
        ReflectionTestUtils.invokeMethod(patientService, "initFollowUpEnrichmentExecutor");
    }

    /**
     * Optimized OVERDUE fixture: {@link #PARALLEL_FIXTURE_MEMBERS} members, each with its own
     * Appointment and NCD-review Encounter. Encounter searches only return the members named in
     * the URL, so a result applied to the wrong chunk would show up as a wrong field.
     */
    private void stubParallelOverdueFixture(java.util.concurrent.atomic.AtomicInteger fhirCalls,
            java.util.function.Consumer<String> onEncounterCall) {
        ReflectionTestUtils.setField(patientService, "followUpOptimizedQueryEnabled", true);
        Bundle appointmentBundle = new Bundle();
        Map<String, Encounter> encounterByMember = new java.util.LinkedHashMap<>();
        for (int i = 1; i <= PARALLEL_FIXTURE_MEMBERS; i++) {
            String memberId = "mem-" + i;
            appointmentBundle.addEntry().setResource(buildFollowUpAppointment("appt-" + i, memberId,
                    Constants.MEDICAL_REVIEW_APPOINTMENT_TYPE, fixtureDaysAgo(2 + i)));
            appointmentBundle.addEntry().setResource(
                    buildRegisteredFollowUpRelatedPerson(memberId, "Name" + i, "p-" + i));
            encounterByMember.put(memberId, buildNcdMedicalReviewEncounter("ncd-" + i, memberId,
                    Constants.PATIENT_STATUS_CONTROLLED, fixtureDaysAgo(10 + i)));
        }
        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            fhirCalls.incrementAndGet();
            if (url.startsWith("Appointment")) {
                return appointmentBundle;
            }
            if (url.startsWith("Encounter")) {
                onEncounterCall.accept(url);
                Bundle bundle = new Bundle();
                encounterByMember.forEach((memberId, encounter) -> {
                    if (url.matches(".*RelatedPerson/" + memberId + "([,&].*|$)")) {
                        bundle.addEntry().setResource(encounter);
                    }
                });
                return bundle;
            }
            return new Bundle();
        });
        when(fhirUtils.getIdFromReference(anyString())).thenAnswer(invocation -> {
            String reference = invocation.getArgument(0);
            return reference.contains("/") ? reference.substring(reference.indexOf('/') + 1) : reference;
        });
    }

    private static int loggedFhirCallCount(List<ILoggingEvent> logs) {
        return logs.stream()
                .map(ILoggingEvent::getFormattedMessage)
                .filter(message -> message.contains("[getFollowUpListByUnionIds] metrics"))
                .map(FHIR_CALL_COUNT_PATTERN::matcher)
                .filter(java.util.regex.Matcher::find)
                .map(matcher -> Integer.parseInt(matcher.group(1)))
                .findFirst()
                .orElseThrow(() -> new AssertionError("metrics line not logged"));
    }

    private static void pause(long millis) {
        // Holds the simulated FHIR call in flight so the parallel-enrichment tests can observe overlap.
        // LockSupport.parkNanos instead of Thread.sleep (Sonar java:S2925); it can return early, so loop to the deadline.
        long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.MILLISECONDS.toNanos(millis);
        long remaining = deadline - System.nanoTime();
        while (remaining > 0) {
            java.util.concurrent.locks.LockSupport.parkNanos(remaining);
            if (Thread.currentThread().isInterrupted()) {
                throw new IllegalStateException(new InterruptedException("pause interrupted"));
            }
            remaining = deadline - System.nanoTime();
        }
    }

    @Test
    void getFollowUpListByUnionIds_optimizedOverdue_appointmentQueryOnlyAsksForPastAppointments() {
        ReflectionTestUtils.setField(patientService, "followUpOptimizedQueryEnabled", true);
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(new Bundle());

        patientService.getFollowUpListByUnionIds(request);

        verify(restApiUtil).getBatchRequestForCurrentUser(argThat(url -> url.startsWith("Appointment")
                && url.matches(".*&date=lt\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}Z(&.*|$)")
                && !url.contains("date=ge") && !url.contains("date=le")));
    }

    @Test
    void getFollowUpListByUnionIds_optimizedOverdue_customDateWindowAddsOneDayMarginBounds() {
        ReflectionTestUtils.setField(patientService, "followUpOptimizedQueryEnabled", true);
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        Map<String, Date> customDate = new HashMap<>();
        customDate.put(Constants.START_DATE, Date.from(Instant.parse("2026-11-01T00:00:00Z")));
        customDate.put(Constants.END_DATE, Date.from(Instant.parse("2026-11-10T23:59:59Z")));
        request.setCustomDate(customDate);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(new Bundle());

        patientService.getFollowUpListByUnionIds(request);

        verify(restApiUtil).getBatchRequestForCurrentUser(argThat(url -> url.startsWith("Appointment")
                && url.contains("&date=lt")
                && url.contains("&date=ge2026-10-31T00:00:00Z")
                && url.contains("&date=le2026-11-11T23:59:59Z")));
    }

    @Test
    void getFollowUpListByUnionIds_optimizedOverdue_weeklyDateRangeAddsBothBounds() {
        ReflectionTestUtils.setField(patientService, "followUpOptimizedQueryEnabled", true);
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);
        request.setDateRange(Constants.FOLLOWUP_WEEKLY);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(new Bundle());

        patientService.getFollowUpListByUnionIds(request);

        verify(restApiUtil).getBatchRequestForCurrentUser(argThat(url -> url.startsWith("Appointment")
                && url.contains("&date=lt") && url.contains("&date=ge") && url.contains("&date=le")));
    }

    @Test
    void getFollowUpListByUnionIds_optimizedScreened_serviceRequestQueryHasNoDateBound() {
        ReflectionTestUtils.setField(patientService, "followUpOptimizedQueryEnabled", true);
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), FhirConstants.SCREENED);
        request.setDateRange(Constants.FOLLOWUP_WEEKLY);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(new Bundle());

        patientService.getFollowUpListByUnionIds(request);

        verify(restApiUtil).getBatchRequestForCurrentUser(argThat(url -> url.startsWith("ServiceRequest")
                && !url.contains("date=")));
    }

    @Test
    void getFollowUpListByUnionIds_parallelEnrichment_matchesSerialResultAndOverlapsCalls() {
        stubParallelOverdueFixture(new java.util.concurrent.atomic.AtomicInteger(), url -> { });
        ReflectionTestUtils.setField(patientService, "followUpEnrichmentChunkSize", 2);
        List<FollowUpListDTO> serial = patientService.getFollowUpListByUnionIds(
                buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE)).getData();

        java.util.concurrent.atomic.AtomicInteger inFlight = new java.util.concurrent.atomic.AtomicInteger();
        java.util.concurrent.atomic.AtomicInteger maxInFlight = new java.util.concurrent.atomic.AtomicInteger();
        enableParallelFollowUpEnrichment(2, 4);
        stubParallelOverdueFixture(new java.util.concurrent.atomic.AtomicInteger(), url -> {
            maxInFlight.accumulateAndGet(inFlight.incrementAndGet(), Math::max);
            pause(50);
            inFlight.decrementAndGet();
        });
        List<FollowUpListDTO> parallel = patientService.getFollowUpListByUnionIds(
                buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE)).getData();

        Assertions.assertEquals(PARALLEL_FIXTURE_MEMBERS, serial.size());
        Assertions.assertEquals(serial.stream().map(FollowUpListDTO::getMemberId).toList(),
                parallel.stream().map(FollowUpListDTO::getMemberId).toList());
        for (int i = 0; i < serial.size(); i++) {
            FollowUpListDTO expected = serial.get(i);
            FollowUpListDTO actual = parallel.get(i);
            Assertions.assertEquals("ncd-" + expected.getMemberId().substring("mem-".length()),
                    actual.getEncounterId());
            Assertions.assertEquals(expected.getEncounterId(), actual.getEncounterId());
            Assertions.assertEquals(expected.getLastReviewDate(), actual.getLastReviewDate());
            Assertions.assertEquals(expected.getNextMedicalReviewDate(), actual.getNextMedicalReviewDate());
            Assertions.assertEquals(expected.getReferredSite(), actual.getReferredSite());
            Assertions.assertEquals(expected.getRiskStatus(), actual.getRiskStatus());
        }
        assertTrue(maxInFlight.get() > 1, "Encounter chunks should be fetched concurrently");
    }

    @Test
    void getFollowUpListByUnionIds_parallelEnrichment_workersSeeUserContextAndAssertion() {
        com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO user =
                new com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO();
        com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder.setUserDto(user);
        com.mdtlabs.coreplatform.commonservice.common.contexts.InternalAssertionContextHolder.set("test-assertion");
        List<Object> workerUsers = java.util.Collections.synchronizedList(new ArrayList<>());
        List<String> workerAssertions = java.util.Collections.synchronizedList(new ArrayList<>());
        enableParallelFollowUpEnrichment(2, 4);
        stubParallelOverdueFixture(new java.util.concurrent.atomic.AtomicInteger(), url -> {
            if (Thread.currentThread().getName().startsWith("followup-enrich-")) {
                workerUsers.add(com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder.getUserDto());
                workerAssertions.add(
                        com.mdtlabs.coreplatform.commonservice.common.contexts.InternalAssertionContextHolder.get());
            }
        });

        patientService.getFollowUpListByUnionIds(buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE));

        assertFalse(workerUsers.isEmpty(), "Expected enrichment calls on the follow-up pool");
        workerUsers.forEach(seen -> Assertions.assertSame(user, seen));
        workerAssertions.forEach(seen -> Assertions.assertEquals("test-assertion", seen));
    }

    @Test
    void getFollowUpListByUnionIds_parallelEnrichment_failingChunkFailsRequestWithOriginalException() {
        enableParallelFollowUpEnrichment(2, 4);
        stubParallelOverdueFixture(new java.util.concurrent.atomic.AtomicInteger(), url -> {
            if (url.contains("RelatedPerson/mem-5")) {
                throw new IllegalStateException("chunk failed");
            }
        });
        PatientRequestDTO request = buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE);

        IllegalStateException thrown = Assertions.assertThrows(IllegalStateException.class,
                () -> patientService.getFollowUpListByUnionIds(request));

        Assertions.assertEquals("chunk failed", thrown.getMessage());
    }

    @Test
    void getFollowUpListByUnionIds_parallelEnrichment_countsEveryFhirCallInMetrics() {
        java.util.concurrent.atomic.AtomicInteger serialCalls = new java.util.concurrent.atomic.AtomicInteger();
        stubParallelOverdueFixture(serialCalls, url -> { });
        ReflectionTestUtils.setField(patientService, "followUpEnrichmentChunkSize", 2);
        List<ILoggingEvent> serialLogs = new ArrayList<>();
        captureCommonLogs(serialLogs, () -> patientService.getFollowUpListByUnionIds(
                buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE)));
        // Snapshot now: re-stubbing below invokes the previous answer once.
        int serialCallCount = serialCalls.get();

        java.util.concurrent.atomic.AtomicInteger parallelCalls = new java.util.concurrent.atomic.AtomicInteger();
        enableParallelFollowUpEnrichment(2, 4);
        stubParallelOverdueFixture(parallelCalls, url -> { });
        List<ILoggingEvent> parallelLogs = new ArrayList<>();
        captureCommonLogs(parallelLogs, () -> patientService.getFollowUpListByUnionIds(
                buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE)));

        Assertions.assertEquals(serialCallCount, loggedFhirCallCount(serialLogs));
        Assertions.assertEquals(parallelCalls.get(), loggedFhirCallCount(parallelLogs));
        Assertions.assertEquals(loggedFhirCallCount(serialLogs), loggedFhirCallCount(parallelLogs));
    }

    /**
     * Two requests run at once with parallelism 2. Every Encounter chunk waits on a latch that only
     * opens once 4 chunks are in flight together. A pod-wide pool of 2 threads would never get there,
     * so the latch opening shows that one request's chunks do not queue behind the other's. Each
     * request is still capped at 2 chunks in flight. The requests are told apart by their user
     * context, which is propagated to the worker threads.
     */
    @Test
    void getFollowUpListByUnionIds_parallelEnrichment_concurrentRequestsProgressIndependentlyUpToPerRequestCap()
            throws Exception {
        int parallelism = 2;
        java.util.concurrent.CountDownLatch allInFlight = new java.util.concurrent.CountDownLatch(2 * parallelism);
        Map<Object, java.util.concurrent.atomic.AtomicInteger> inFlightByRequest =
                new java.util.concurrent.ConcurrentHashMap<>();
        Map<Object, java.util.concurrent.atomic.AtomicInteger> maxInFlightByRequest =
                new java.util.concurrent.ConcurrentHashMap<>();
        enableParallelFollowUpEnrichment(2, parallelism);
        stubParallelOverdueFixture(new java.util.concurrent.atomic.AtomicInteger(), url -> {
            Object user = com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder.getUserDto();
            if (Objects.isNull(user)) {
                return;
            }
            // Identity, not equals(): both requests carry an empty (equal) UserContextDTO.
            Object requestKey = System.identityHashCode(user);
            java.util.concurrent.atomic.AtomicInteger inFlight = inFlightByRequest.computeIfAbsent(requestKey,
                    key -> new java.util.concurrent.atomic.AtomicInteger());
            maxInFlightByRequest.computeIfAbsent(requestKey, key -> new java.util.concurrent.atomic.AtomicInteger())
                    .accumulateAndGet(inFlight.incrementAndGet(), Math::max);
            try {
                allInFlight.countDown();
                allInFlight.await(2, java.util.concurrent.TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            } finally {
                inFlight.decrementAndGet();
            }
        });

        java.util.concurrent.ExecutorService callers = java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            List<java.util.concurrent.Future<List<FollowUpListDTO>>> results = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                results.add(callers.submit(() -> {
                    com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder.setUserDto(
                            new com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO());
                    try {
                        return patientService.getFollowUpListByUnionIds(
                                buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE)).getData();
                    } finally {
                        com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder.clear();
                    }
                }));
            }
            for (java.util.concurrent.Future<List<FollowUpListDTO>> result : results) {
                Assertions.assertEquals(PARALLEL_FIXTURE_MEMBERS,
                        result.get(30, java.util.concurrent.TimeUnit.SECONDS).size());
            }
        } finally {
            callers.shutdownNow();
        }

        Assertions.assertEquals(0, allInFlight.getCount(),
                "Both requests should have " + parallelism + " chunks in flight at the same time");
        Assertions.assertEquals(2, maxInFlightByRequest.size());
        maxInFlightByRequest.values().forEach(max -> Assertions.assertEquals(parallelism, max.get(),
                "Each request should reach, but never exceed, its own parallelism cap"));
    }

    @Test
    void getFollowUpListByUnionIds_parallelismOne_runsChunksSeriallyOnRequestThread() {
        Thread requestThread = Thread.currentThread();
        java.util.concurrent.atomic.AtomicInteger inFlight = new java.util.concurrent.atomic.AtomicInteger();
        java.util.concurrent.atomic.AtomicInteger maxInFlight = new java.util.concurrent.atomic.AtomicInteger();
        List<Thread> callThreads = java.util.Collections.synchronizedList(new ArrayList<>());
        enableParallelFollowUpEnrichment(2, 1);
        stubParallelOverdueFixture(new java.util.concurrent.atomic.AtomicInteger(), url -> {
            callThreads.add(Thread.currentThread());
            maxInFlight.accumulateAndGet(inFlight.incrementAndGet(), Math::max);
            pause(10);
            inFlight.decrementAndGet();
        });

        List<FollowUpListDTO> result = patientService.getFollowUpListByUnionIds(
                buildTeleSupportFollowUpListRequest("14", Constants.OVERDUE)).getData();

        Assertions.assertEquals(PARALLEL_FIXTURE_MEMBERS, result.size());
        Assertions.assertNull(ReflectionTestUtils.getField(patientService, "followUpEnrichmentExecutor"));
        assertFalse(callThreads.isEmpty(), "Expected Encounter enrichment calls");
        callThreads.forEach(thread -> Assertions.assertSame(requestThread, thread));
        Assertions.assertEquals(1, maxInFlight.get());
    }

    /**
     * Runs the action with DEBUG enabled on PatientServiceImpl's own logger (events are logged under the calling class, UHIS-3151) and collects its events.
     */
    private <T> T captureCommonLogs(List<ILoggingEvent> sink, Supplier<T> action) {
        return captureCommonLogs(sink, Level.DEBUG, action);
    }

    /**
     * Runs the action with PatientServiceImpl's own logger at the given level and collects its events.
     */
    private <T> T captureCommonLogs(List<ILoggingEvent> sink, Level level, Supplier<T> action) {
        ch.qos.logback.classic.Logger logger = (ch.qos.logback.classic.Logger) LoggerFactory.getLogger(
                PatientServiceImpl.class);
        Level previousLevel = logger.getLevel();
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        logger.setLevel(level);
        try {
            return action.get();
        } finally {
            logger.detachAppender(appender);
            logger.setLevel(previousLevel);
            sink.addAll(appender.list);
        }
    }

    private ServiceRequest followUpServiceRequest(String id, String encounterType, String patientStatus,
            Date authoredOn) {
        ServiceRequest serviceRequest = new ServiceRequest();
        serviceRequest.setId(id);
        serviceRequest.setAuthoredOn(authoredOn);
        serviceRequest.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
                .setValue(patientStatus);
        if (encounterType != null) {
            serviceRequest.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL)
                    .setValue(encounterType);
        }
        return serviceRequest;
    }

    @Test
    void screenedFollowUpMatchesOnlyNcdServiceRequests() {
        Date now = new Date();
        for (String status : new String[] {"Screened", "Referred"}) {
            Assertions.assertEquals(Boolean.TRUE, ReflectionTestUtils.invokeMethod(patientService,
                    "isServiceRequestMatchingFollowUpType",
                    followUpServiceRequest("1", "NCD", status, now), "SCREENED"));
            Assertions.assertEquals(Boolean.TRUE, ReflectionTestUtils.invokeMethod(patientService,
                    "isServiceRequestMatchingFollowUpType",
                    followUpServiceRequest("2", "ncd", status, now), "SCREENED"));
            // legacy NCD ticket with no encounter-type is still admitted (same rule as the report ETL)
            Assertions.assertEquals(Boolean.TRUE, ReflectionTestUtils.invokeMethod(patientService,
                    "isServiceRequestMatchingFollowUpType",
                    followUpServiceRequest("3", null, status, now), "SCREENED"));
            for (String other : new String[] {"CATARACT", "CHILDHOOD_VISIT", "ANC", "FAMILY_PLANNING",
                    "PNC_MOTHER", "PREGNANCYOUTCOME", "OTHER_SERVICES"}) {
                Assertions.assertNotEquals(Boolean.TRUE, ReflectionTestUtils.invokeMethod(patientService,
                        "isServiceRequestMatchingFollowUpType",
                        followUpServiceRequest("4", other, status, now), "SCREENED"),
                        other + " must not be a SCREENED NCD follow-up");
            }
        }
    }

    @Test
    void preferredServiceRequestPrefersNcdOverNewerNonNcd() {
        Date older = new Date(System.currentTimeMillis() - 86_400_000L);
        Date newer = new Date();
        ServiceRequest ncd = followUpServiceRequest("10", "NCD", "Screened", older);
        ServiceRequest cataract = followUpServiceRequest("11", "CATARACT", "Referred", newer);

        Assertions.assertNotEquals(Boolean.TRUE, ReflectionTestUtils.invokeMethod(patientService,
                "isPreferredServiceRequest", cataract, ncd, "SCREENED"));
        Assertions.assertEquals(Boolean.TRUE, ReflectionTestUtils.invokeMethod(patientService,
                "isPreferredServiceRequest", ncd, cataract, "SCREENED"));
    }

    @Test
    void screenedFollowUpDropsMembersWhoseOnlyServiceRequestIsNonNcd() {
        Date authored = new Date(System.currentTimeMillis() - 10 * 86_400_000L);
        ServiceRequest cataract = followUpServiceRequest("21", "CATARACT", "Referred", authored);
        cataract.addPerformer().setReference("RelatedPerson/100");
        ServiceRequest childhood = followUpServiceRequest("22", "CHILDHOOD_VISIT", "Screened", authored);
        childhood.addPerformer().setReference("RelatedPerson/200");
        ServiceRequest ncd = followUpServiceRequest("23", "NCD", "Screened", authored);
        ncd.addPerformer().setReference("RelatedPerson/200");
        ServiceRequest ncdOnly = followUpServiceRequest("24", "NCD", "Screened", authored);
        ncdOnly.addPerformer().setReference("RelatedPerson/300");

        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(cataract);
        bundle.addEntry().setResource(childhood);
        bundle.addEntry().setResource(ncd);
        bundle.addEntry().setResource(ncdOnly);

        Map<String, FollowUpListDTO> followUps = new HashMap<>();
        for (String memberId : new String[] {"100", "200", "300"}) {
            followUps.put(memberId, new FollowUpListDTO());
        }
        ReflectionTestUtils.invokeMethod(patientService, "applyPreferredServiceRequests", followUps, bundle,
                "SCREENED");

        // member 100 has only a CATARACT request: no screening request, so it is removed later
        Assertions.assertNull(followUps.get("100").getServiceRequestId());
        Assertions.assertNull(followUps.get("100").getScreeningDateTime());
        // member 200 has CHILDHOOD_VISIT + NCD: the NCD one is used
        Assertions.assertEquals("23", followUps.get("200").getServiceRequestId());
        Assertions.assertEquals("24", followUps.get("300").getServiceRequestId());

        // other follow-up types keep the old behaviour (no programme filter)
        Map<String, FollowUpListDTO> referred = new HashMap<>();
        referred.put("100", new FollowUpListDTO());
        ReflectionTestUtils.invokeMethod(patientService, "applyPreferredServiceRequests", referred, bundle,
                "Referred");
        Assertions.assertEquals("21", referred.get("100").getServiceRequestId());
    }

    @Test
    void screenedServiceRequestFirstUrlIsLimitedToNcdOnly() {
        for (String type : new String[] {"SCREENED", "Screened"}) {
            PatientRequestDTO request = new PatientRequestDTO();
            request.setFollowUpType(type);
            request.setUnionId(List.of(34L, 33L));
            String url = ReflectionTestUtils.invokeMethod(patientService, "buildFollowUpServiceRequestFirstUrl",
                    request, 200);
            assertTrue(url.contains("&identifier=" + FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL + "|NCD"), url);
        }
        PatientRequestDTO referred = new PatientRequestDTO();
        referred.setFollowUpType("Referred");
        referred.setUnionId(List.of(34L));
        String referredUrl = ReflectionTestUtils.invokeMethod(patientService, "buildFollowUpServiceRequestFirstUrl",
                referred, 200);
        assertFalse(referredUrl.contains(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL), referredUrl);
    }

    @Test
    void followUpScanUsesFixedPageSizeEvenWhenLimitIsLarge() {
        ReflectionTestUtils.setField(patientService, "followUpOptimizedQueryEnabled", true);
        PatientRequestDTO request = buildFollowUpListRequest(List.of(41L), "SCREENED");
        request.setLimit(602);
        request.setSkip(0);
        Bundle emptyBundle = new Bundle();
        emptyBundle.setTotal(0);
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(emptyBundle);

        patientService.getFollowUpListByUnionIds(request);

        verify(restApiUtil).getBatchRequestForCurrentUser(argThat(url -> url.startsWith("ServiceRequest?_count=200&")));
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(argThat(url -> url.contains("_count=602")));
    }

    private void assertLogged(List<ILoggingEvent> logs, Level level, String text) {
        assertTrue(logs.stream().anyMatch(event -> event.getLevel() == level
                && event.getFormattedMessage().contains(text)), "Expected " + level + " log containing: " + text);
    }

    private void assertNoPersonalDataLogged(List<ILoggingEvent> logs, String... values) {
        for (ILoggingEvent event : logs) {
            for (String value : values) {
                assertFalse(event.getFormattedMessage().contains(value),
                        "Log must not contain '" + value + "': " + event.getFormattedMessage());
            }
        }
    }
}

