package com.mdtlabs.coreplatform.fhirmapper.labtest.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.parser.IParser;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.DiagnosticReport;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.HumanName;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Meta;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Period;
import org.hl7.fhir.r4.model.Practitioner;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.Resource;
import org.hl7.fhir.r4.model.ResourceType;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.Code;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.LabTestCustomizationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.LabTestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.LabTestHistoryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.LabTestRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.LabTestResultDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ScreeningLogRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirBundlePoster;
import com.mdtlabs.coreplatform.fhirmapper.converter.CommonConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PatientConverter;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.ncdmedicalreview.service.NcdMedicalReviewEncounterResolver;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InvestigationServiceImplTest {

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

    private static final Logger log = LoggerFactory.getLogger(InvestigationServiceImplTest.class);
    @InjectMocks
    private InvestigationServiceImpl investigationService;

    @Mock
    private NcdMedicalReviewEncounterResolver ncdMedicalReviewEncounterResolver;

    @Mock
    private PatientConverter patientConverter;

    @Mock
    private CommonConverter commonConverter;

    @Mock
    private PatientService patientService;

    @Mock
    private FhirAssessmentMapper fhirAssessmentMapper;

    @Mock
    private RestApiUtil restApiUtil;

    @Mock
    private FhirBundlePoster fhirBundlePoster;

    @Mock
    private FhirUtils fhirUtils;

    @Mock
    private AdminServiceApiInterface adminServiceApiInterface;

    private final List<DiagnosticReport> fhirDiagnosticReports = new ArrayList<>();

    private final List<Bundle.HTTPVerb> diagnosticReportWrites = new ArrayList<>();

    private MockedStatic<UserContextHolder> userContextHolder;

    private static MockedStatic<CommonUtil> commonUtil;

    @Test
    void createOrUpdateInvestigation() {
        //given
        LabTestResultDTO labTestResultDTO = new LabTestResultDTO();
        labTestResultDTO.setId(TestConstants.STRING_THREE);
        labTestResultDTO.setPerformedName(TestConstants.NAME);
        labTestResultDTO.setPerformedBy(TestConstants.NAME);
        labTestResultDTO.setTestedOn(new Date());
        labTestResultDTO.setResource(Constants.STRING_NAME);
        labTestResultDTO.setValue(TestConstants.STRING_VALUE);
        EncounterDetailsDTO encounterDetailsDTO = TestDataProvider.getEncounterDetailsData();
        encounterDetailsDTO.setProvenance(TestDataProvider.getProvenance());
        LabTestDTO labTestDTO = TestDataProvider.getLabTestDTO();
        labTestDTO.setPatientId(TestConstants.STRING_THREE);
        labTestDTO.setId(TestConstants.STRING_THREE);
        labTestDTO.setLabTestResults(List.of(labTestResultDTO));
        LabTestRequestDTO labTestRequestDTO = new LabTestRequestDTO();
        labTestRequestDTO.setLabTests(List.of(labTestDTO));
        labTestRequestDTO.setEncounter(encounterDetailsDTO);
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        DiagnosticReport diagnosticReport = new DiagnosticReport();
        diagnosticReport.setSubject(new Reference(labTestDTO.getPatientId()));
        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(diagnosticReport);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);
        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.RelatedPerson), TestDataProvider.getHouseholdData());
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        Map<String, List<String>> fhirResponseMap = new HashMap<>();
        fhirResponseMap.put("Encounter", Arrays.asList("Encounter","Encounter"));
        fhirResponseMap.put("Patient", Arrays.asList("Patient","Patient"));

        //when
        doNothing().when(patientService).setPatientReferenceInEncounterDetails(labTestRequestDTO.getEncounter(), bundle);
        doNothing().when(fhirAssessmentMapper).updateEncounter(labTestRequestDTO.getEncounter(), bundle,
                null, null);
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.DIAGNOSTIC_REPORT_QUERY,
                labTestDTO.getId()))).thenReturn(bundle);
        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.STRING_THREE);
        doNothing().when(fhirUtils).setBundle("Observation/urn:uuid:3", StringUtil.concatString(Constants.FHIR_BASE_URL, TestConstants.STRING_THREE),
                Bundle.HTTPVerb.POST, new Observation(),
                bundle, encounterDetailsDTO.getProvenance());
        doNothing().when(fhirUtils).setBundle(Constants.FHIR_RESOURCE_DIAGNOSTIC_REPORT.concat(Constants.FORWARD_SLASH)
                        .concat(labTestDTO.getId()), Constants.EMPTY_SPACE, Bundle.HTTPVerb.PUT,
                diagnosticReport, bundle, encounterDetailsDTO.getProvenance());

        when(fhirUtils.getFhirBaseUrl()).thenReturn(TestConstants.URL);
        when(restApiUtil.constructRequestEntity(bundle)).thenReturn(any());
        when(restApiUtil.postBatchRequest(TestConstants.URL, any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(responseEntity.getBody())).thenReturn(fhirResponseMap);

        when(fhirUtils.getIdFromReference(labTestRequestDTO.getEncounter().getId())).thenReturn(TestConstants.STRING_VALUE);

        //then
        Map<String, String> response = investigationService.createOrUpdateInvestigation(labTestRequestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void createOrUpdateInvestigationException() {
        //given
        LabTestRequestDTO labTestRequestDTO = new LabTestRequestDTO();
        labTestRequestDTO.setLabTests(new ArrayList<>());

        //then
        Assertions.assertThrows(DataNotAcceptableException.class, ()-> investigationService.createOrUpdateInvestigation(labTestRequestDTO));
    }

    @Test
    void getListOfInvestigatedDetails() {
        //given
        TestDataProvider.init();
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPatientReference(TestConstants.STRING_THREE);

        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);

        Identifier identifier = new Identifier();
        identifier.setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL);
        identifier.setValue(Constants.APGAR_SCORE_TEN_MINUTE);

        Reference reference = new Reference();
        reference.setId(TestConstants.TWO_STR);

        DiagnosticReport diagnosticReport = new DiagnosticReport();
        diagnosticReport.setSubject(new Reference(TestConstants.STRING_THREE));

        diagnosticReport.setIdentifier(List.of(identifier));
        diagnosticReport.setPerformer(List.of(reference));

        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(diagnosticReport);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        Practitioner practitioner = new Practitioner();
        HumanName name = new HumanName();
        name.setText(TestConstants.NAME);
        practitioner.setName(List.of(name));

        bundleEntryComponent.setResource(practitioner);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        //when
        TestDataProvider.getStaticMock();
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.DIAGNOSTIC_REPORT_QUERY_WITH_STATUS, FhirIdentifierConstants.LAB_TEST_KEY_NAME_URL,
                requestDTO.getPatientReference(), String.join(Constants.COMMA,
                        List.of(Constants.FINAL_STATUS, Constants.REGISTERED_STATUS))))).thenReturn(bundle);
        when(fhirUtils.getIdFromReference(diagnosticReport.getPerformer().getFirst().getReference())).thenReturn(TestConstants.STRING_THREE);
        when(fhirUtils.getIdFromReference(diagnosticReport.getSubject().getReference())).thenReturn(TestConstants.STRING_THREE);
        when(restApiUtil.getBatchRequestForCurrentUser(TestConstants.STRING_THREE)).thenReturn(bundle);
        when(adminServiceApiInterface.getLabTestCustomizationByName(TestConstants.BEARER_TEST, TestConstants.ADMIN, new SearchRequestDTO(diagnosticReport.getIdentifier().getFirst().getValue(),
                TestConstants.ONE))).thenReturn(new LabTestCustomizationDTO());

        //then
        List<LabTestDTO> response = investigationService.getListOfInvestigatedDetails(requestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertNotNull(response);
    }

    @Test
    void removeInvestigation() {
        //given
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);

        Identifier identifier = new Identifier();
        identifier.setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL);
        identifier.setValue(Constants.APGAR_SCORE_TEN_MINUTE);

        Reference reference = new Reference();
        reference.setId(TestConstants.TWO_STR);

        DiagnosticReport diagnosticReport = new DiagnosticReport();
        diagnosticReport.setSubject(new Reference(TestConstants.STRING_THREE));
        diagnosticReport.setId(TestConstants.STRING_THREE);

        diagnosticReport.setIdentifier(List.of(identifier));
        diagnosticReport.setPerformer(List.of(reference));

        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(diagnosticReport);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);
        ProvenanceDTO provenance = TestDataProvider.getProvenance();
        String url = "DiagnosticReport?encounter=Encounter/null&status:not=cancelled";

        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.RelatedPerson),
                diagnosticReport);
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        responseEntity.getBody().setId(TestConstants.STRING_THREE);
        String bundleDto = new String();
        HttpHeaders headers = new HttpHeaders();

        //when
        when(restApiUtil.getBatchRequest(String.format(Constants.DIAGNOSTIC_REPORT_QUERY, TestConstants.STRING_THREE), null))
                .thenReturn(bundle);
        when(restApiUtil.getBatchRequest(url, null)).thenReturn(TestDataProvider.getEncounterBundle());
        when(restApiUtil.getBatchRequest("Encounter?_id=null", null)).thenReturn(TestDataProvider.getEncounterBundle());
        doNothing().when(fhirUtils).setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_DIAGNOSTIC_REPORT,
                        Constants.FORWARD_SLASH, diagnosticReport.getIdPart()),
                StringUtil.concatString(Constants.FHIR_BASE_URL, diagnosticReport.getIdPart()),
                Bundle.HTTPVerb.PUT, diagnosticReport, bundle, provenance);
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(restApiUtil.postBatchRequest("fhirServerUrl", new HttpEntity<>(bundleDto, headers))).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);

        //then
        Map<String,String> response = investigationService.removeInvestigation(TestConstants.STRING_THREE, provenance);
        Assertions.assertNotNull(response);
    }

    @Test
    void getInvestigatedDetails() {
        //given
        RequestDTO request = new RequestDTO();
        //then
        Assertions.assertThrows(SpiceValidation.class, () -> {
            investigationService.getInvestigatedDetails(request);
        });

        //given
        request.setPatientReference(TestConstants.STRING_THREE);
        request.setEncounterId(TestConstants.STRING_THREE);

        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);

        Identifier identifier = new Identifier();
        identifier.setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL);
        identifier.setValue(TestConstants.REFERRED);

        Period period = new Period();
        period.setStart(new Date());

        Encounter encounter = new Encounter();
        encounter.setIdentifier(List.of(identifier));
        encounter.setId(TestConstants.STRING_THREE);
        encounter.setPeriod(period);

        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(encounter);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_ENCOUNTER_BY_ID_QUERY, request.getEncounterId())))
                .thenReturn(bundle);
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.INVESTIGATION_LIST_PARAMS,
                FhirIdentifierConstants.LAB_TEST_KEY_NAME_URL,
                StringUtil.concatString(ResourceType.Patient.name(), Constants.FORWARD_SLASH, request.getPatientReference()),
                String.join(Constants.COMMA, List.of(Constants.FINAL_STATUS, Constants.REGISTERED_STATUS))))).thenReturn(bundle);

        //then
        LabTestHistoryDTO response = investigationService.getInvestigatedDetails(request);
        Assertions.assertNotNull(response);
    }

    @Test
    void getInvestigatedDetailWithoutEncounterId() {
        //given
        RequestDTO request = new RequestDTO();
        request.setPatientReference(TestConstants.STRING_THREE);

        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);

        Identifier identifier = new Identifier();
        identifier.setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL);
        identifier.setValue(TestConstants.REFERRED);

        Period period = new Period();
        period.setStart(new Date());

        Encounter encounter = new Encounter();
        encounter.setIdentifier(List.of(identifier));
        encounter.setId(TestConstants.STRING_THREE);
        encounter.setPeriod(period);

        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(encounter);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_INVESTIGATION_ENCOUNTER_QUERY, request.getPatientReference(),
                StringUtil.concatString(FhirIdentifierConstants.INVESTIGATION_STATUS_SYSTEM_URL, Constants.VERTICAL_BAR, Constants.INVESTIGATED))))
                .thenReturn(bundle);
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_ENCOUNTER_BY_ID_QUERY, TestConstants.STRING_THREE))).thenReturn(bundle);
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.INVESTIGATION_LIST_PARAMS,
                FhirIdentifierConstants.LAB_TEST_KEY_NAME_URL,
                StringUtil.concatString(ResourceType.Patient.name(), Constants.FORWARD_SLASH, request.getPatientReference()),
                String.join(Constants.COMMA, List.of(Constants.FINAL_STATUS, Constants.REGISTERED_STATUS))))).thenReturn(bundle);

        //then
        LabTestHistoryDTO response = investigationService.getInvestigatedDetails(request);
        Assertions.assertNotNull(response);
    }

    @Test
    void getInvestigationsByEncounter() {
        //given
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);

        Identifier identifier = new Identifier();
        identifier.setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL);
        identifier.setValue(Constants.APGAR_SCORE_TEN_MINUTE);

        Reference reference = new Reference();
        reference.setId(TestConstants.TWO_STR);

        DiagnosticReport diagnosticReport = new DiagnosticReport();
        diagnosticReport.setSubject(new Reference(TestConstants.STRING_THREE));
        diagnosticReport.setId(TestConstants.STRING_THREE);

        diagnosticReport.setIdentifier(List.of(identifier));
        diagnosticReport.setPerformer(List.of(reference));

        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(diagnosticReport);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.INVESTIGATION_LIST_PARAMS,
                FhirIdentifierConstants.LAB_TEST_KEY_NAME_URL,
                StringUtil.concatString(ResourceType.Patient.name(), Constants.FORWARD_SLASH, TestConstants.PATIENT_REFERENCE),
                String.join(Constants.COMMA, List.of(Constants.FINAL_STATUS, Constants.REGISTERED_STATUS))))).thenReturn(bundle);
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.INVESTIGATION_HISTORY, TestConstants.STRING_THREE))).thenReturn(bundle);

        //then
        List<LabTestDTO> response = investigationService.getInvestigationsByEncounter(TestConstants.STRING_THREE, TestConstants.PATIENT_REFERENCE);
        Assertions.assertNotNull(response);
    }

    @Test
    void createOrUpdateNcdInvestigation() {
        //given
        LabTestRequestDTO labTestRequestDTO = new LabTestRequestDTO();
        LabTestDTO labTestDTO = TestDataProvider.getLabTestDTO();
        labTestDTO.setId(TestConstants.STRING_THREE);
        labTestDTO.setRecommendedBy(TestConstants.BLANK_STRING);
        labTestRequestDTO.setLabTests(List.of(labTestDTO));
        labTestRequestDTO.setEncounter(TestDataProvider.getEncounterDTO());
        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        fhirResponseDTO.setId("12345");
        fhirResponseDTO.setResourceType("Patient");
        List<Object> entryList = new ArrayList<>();
        entryList.add(new Object());
        fhirResponseDTO.setEntry(entryList);
        FhirContext fhirContext = FhirContext.forR4();
        IParser parser = fhirContext.newJsonParser();
        String bundleDto = parser.encodeResourceToString(TestDataProvider.getEncounterBundle());
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        Bundle bundle = new Bundle();
        bundle.addEntry()
                .setFullUrl(relatedPerson.getId())
                .setResource(relatedPerson)
                .getRequest()
                .setUrl(String.format(FhirConstants.RELATED_PERSON_ID, relatedPerson.getIdPart()))
                .setMethod(Bundle.HTTPVerb.PUT);

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(bundle);
        when(restApiUtil.getBatchRequestForCurrentUser("DiagnosticReport?_id=3")).thenReturn(TestDataProvider.getDiagnosticReportBundle());
        when(restApiUtil.postBatchRequest(null, new HttpEntity<>(bundleDto, new HttpHeaders()))).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(restApiUtil.constructRequestEntity(any())).thenReturn(new HttpEntity<>(bundleDto, new HttpHeaders()));
        when(ncdMedicalReviewEncounterResolver.resolveOrBuild(any(), any(), any(), any(), any(), any()))
                .thenReturn(new NcdMedicalReviewEncounterResolver.ResolvedEncounter(new Encounter(), true));
        String matchUrl = "part-of=1&identifier=system|ncdmedicalreview&status:not=cancelled";
        when(ncdMedicalReviewEncounterResolver.getConditionalCreateMatchUrl(any())).thenReturn(matchUrl);
        AtomicReference<Bundle> capturedBundle = new AtomicReference<>();
        doAnswer(invocation -> {
            Bundle target = invocation.getArgument(0);
            Encounter enc = invocation.getArgument(1);
            target.addEntry().setResource(enc).getRequest().setMethod(Bundle.HTTPVerb.POST);
            capturedBundle.set(target);
            return null;
        }).when(commonConverter).setEncounterDetailsInBundle(any(), any(), any(), any());

        //then
        Map<String, String> response = investigationService.createOrUpdateNcdInvestigation(labTestRequestDTO);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(matchUrl, capturedBundle.get().getEntry().getLast().getRequest().getIfNoneExist());
    }

    @Test
    void createOrUpdateNcdInvestigationLabTestIsNull() {
        //given
        LabTestRequestDTO labTestRequestDTO = new LabTestRequestDTO();
        LabTestDTO labTestDTO = TestDataProvider.getLabTestDTO();
        labTestRequestDTO.setEncounter(TestDataProvider.getEncounterDTO());
        labTestRequestDTO.getEncounter().setProvenance(TestDataProvider.getProvenance());
        LabTestResultDTO labTestResultDTO = new LabTestResultDTO();
        labTestResultDTO.setPerformedBy(TestConstants.BEARER_TEST);
        Code code = new Code();
        code.setCode(TestConstants.CODE);
        code.setUrl(TestConstants.URL);
        labTestResultDTO.setCodeDetails(code);
        labTestResultDTO.setName(TestConstants.NAME);
        labTestDTO.setLabTestResults(Arrays.asList(labTestResultDTO));
        labTestDTO.setId(null);
        labTestDTO.setRecommendedBy(TestConstants.BLANK_STRING);
        labTestRequestDTO.setLabTests(List.of(labTestDTO));
        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        fhirResponseDTO.setId("12345");
        fhirResponseDTO.setResourceType("Patient");
        List<Object> entryList = new ArrayList<>();
        entryList.add(new Object());
        fhirResponseDTO.setEntry(entryList);
        FhirContext fhirContext = FhirContext.forR4();
        IParser parser = fhirContext.newJsonParser();
        String bundleDto = parser.encodeResourceToString(TestDataProvider.getEncounterBundle());
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        Bundle bundle = new Bundle();
        bundle.addEntry()
                .setFullUrl(relatedPerson.getId())
                .setResource(relatedPerson)
                .getRequest()
                .setUrl(String.format(FhirConstants.RELATED_PERSON_ID, relatedPerson.getIdPart()))
                .setMethod(Bundle.HTTPVerb.PUT);

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(bundle);
        when(restApiUtil.getBatchRequestForCurrentUserWithoutSearchCache(anyString())).thenReturn(new Bundle());
        when(restApiUtil.getBatchRequestForCurrentUser("DiagnosticReport?_id=3")).thenReturn(TestDataProvider.getDiagnosticReportBundle());
        when(restApiUtil.postBatchRequest(null, new HttpEntity<>(bundleDto, new HttpHeaders()))).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(restApiUtil.constructRequestEntity(any())).thenReturn(new HttpEntity<>(bundleDto, new HttpHeaders()));
        when(ncdMedicalReviewEncounterResolver.resolveOrBuild(any(), any(), any(), any(), any(), any()))
                .thenReturn(new NcdMedicalReviewEncounterResolver.ResolvedEncounter(new Encounter(), true));
        doAnswer(invocation -> {
            Bundle target = invocation.getArgument(0);
            Encounter enc = invocation.getArgument(1);
            target.addEntry().setResource(enc).getRequest().setMethod(Bundle.HTTPVerb.POST);
            return null;
        }).when(commonConverter).setEncounterDetailsInBundle(any(), any(), any(), any());

        //then
        Map<String, String> response = investigationService.createOrUpdateNcdInvestigation(labTestRequestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void createOrUpdateNcdInvestigationException() {
        //given
        LabTestRequestDTO labTestRequestDTO = new LabTestRequestDTO();

        //then
        Assertions.assertThrows(DataNotAcceptableException.class, ()-> investigationService.createOrUpdateNcdInvestigation(labTestRequestDTO));
    }

    @Test
    void createOrUpdateNcdInvestigationBadRequestException() {
        //given
        LabTestRequestDTO labTestRequestDTO = new LabTestRequestDTO();
        LabTestDTO labTestDTO = new LabTestDTO();
        labTestRequestDTO.setLabTests(List.of(labTestDTO, labTestDTO));

        //then
        Assertions.assertThrows(BadRequestException.class, ()-> investigationService.createOrUpdateNcdInvestigation(labTestRequestDTO));
    }

    @Test
    void createOrUpdateNcdInvestigationAndPatientReferenceIsNull() {
        //given
        LabTestRequestDTO labTestRequestDTO = new LabTestRequestDTO();
        LabTestDTO labTestDTO = TestDataProvider.getLabTestDTO();
        labTestDTO.setRecommendedBy(TestConstants.BLANK_STRING);
        labTestRequestDTO.setLabTests(List.of(labTestDTO));
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        EncounterDetailsDTO encounter = new EncounterDetailsDTO();
        encounter.setProvenance(TestDataProvider.getProvenance());
        encounter.setMemberId(TestConstants.ONE_STR);
        labTestRequestDTO.setEncounter(encounter);
        Bundle bundle = new Bundle();
        bundle.addEntry()
                .setFullUrl(relatedPerson.getId())
                .setResource(relatedPerson)
                .getRequest()
                .setUrl(String.format(FhirConstants.RELATED_PERSON_ID, relatedPerson.getIdPart()))
                .setMethod(Bundle.HTTPVerb.PUT);
        ScreeningLogRequestDTO screeningLogRequestDTO = TestDataProvider.getScreeningLogRequest();
        FhirContext fhirContext = FhirContext.forR4();
        IParser parser = fhirContext.newJsonParser();
        String bundleDto = parser.encodeResourceToString(TestDataProvider.getEncounterBundle());
        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        fhirResponseDTO.setId("12345");
        fhirResponseDTO.setResourceType("Patient");
        List<Object> entryList = new ArrayList<>();
        entryList.add(new Object());
        fhirResponseDTO.setEntry(entryList);

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(bundle);
        when(commonConverter.setPatientDetails(any(), anyString())).thenReturn(screeningLogRequestDTO);
        when(patientConverter.createPatient(any(), any(), any(),any())).thenReturn(TestDataProvider.getPatient());
        when(restApiUtil.postBatchRequest(null, new HttpEntity<>(bundleDto, new HttpHeaders()))).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(restApiUtil.constructRequestEntity(any())).thenReturn(new HttpEntity<>(bundleDto, new HttpHeaders()));
        when(ncdMedicalReviewEncounterResolver.resolveOrBuild(any(), any(), any(), any(), any(), any()))
                .thenReturn(new NcdMedicalReviewEncounterResolver.ResolvedEncounter(new Encounter(), true));
        doAnswer(invocation -> {
            Bundle target = invocation.getArgument(0);
            Encounter enc = invocation.getArgument(1);
            target.addEntry().setResource(enc).getRequest().setMethod(Bundle.HTTPVerb.POST);
            return null;
        }).when(commonConverter).setEncounterDetailsInBundle(any(), any(), any(), any());

        //then
        Map<String, String> response = investigationService.createOrUpdateNcdInvestigation(labTestRequestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void existingInvestigationIsReusedWhenSentBackAtNextFollowUp() {
        //given
        stubFhirStoreForNcdFollowUps();
        submitFollowUp(prescribed("Lipids", "1", "2026-10-01T09:00:00Z"));
        String lipidsReportId = fhirDiagnosticReports.getFirst().getIdPart();
        diagnosticReportWrites.clear();
        clearInvocations(restApiUtil);

        //when
        submitFollowUp(prescribedAgain(lipidsReportId, "Lipids", "1", "2026-10-03T09:00:00Z"));

        //then
        Assertions.assertTrue(diagnosticReportWrites.isEmpty());
        Assertions.assertEquals(List.of("Lipids"), pendingInvestigationNames());
        Assertions.assertEquals(lipidsReportId, fhirDiagnosticReports.getFirst().getIdPart());
        verify(restApiUtil, never()).getBatchRequestForCurrentUserWithoutSearchCache(contains("status=registered"));
    }

    @Test
    void lookupForExistingInvestigationBypassesTheFhirSearchCache() {
        //given - the plain search stands for a cached result of an earlier identical lookup: it is empty
        //even though Lipids has been pending since the first follow-up
        stubFhirStoreForNcdFollowUps();
        submitFollowUp(prescribed("Lipids", "1", "2026-10-01T09:00:00Z"));
        when(restApiUtil.getBatchRequestForCurrentUser(contains("status=registered"))).thenReturn(new Bundle());
        diagnosticReportWrites.clear();

        //when
        submitFollowUp(prescribed("Lipids", "1", "2026-10-03T09:00:00Z"));

        //then
        Assertions.assertTrue(diagnosticReportWrites.isEmpty());
        Assertions.assertEquals(List.of("Lipids"), pendingInvestigationNames());
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(contains("status=registered"));
    }

    @Test
    void lookupForExistingInvestigationBypassesTheFhirSearchCacheOnCommunityPath() {
        //given
        stubFhirStoreForNcdFollowUps();
        submitVisitFollowUp("869748", prescribed("Lipids", "3", "2026-10-01T09:00:00Z"));
        when(restApiUtil.getBatchRequestForCurrentUser(contains("status=registered"))).thenReturn(new Bundle());
        diagnosticReportWrites.clear();

        //when
        submitVisitFollowUp("869800", prescribed("Lipids", "3", "2026-10-03T09:00:00Z"));

        //then
        Assertions.assertTrue(diagnosticReportWrites.isEmpty());
        Assertions.assertEquals(List.of("Lipids"), pendingInvestigationNames());
    }

    @Test
    void repeatedPrescriptionKeepsOneInvestigationWithFirstDate() {
        //given
        stubFhirStoreForNcdFollowUps();
        submitFollowUp(prescribed("Lipids", "1", "2026-10-01T09:00:00Z"));
        diagnosticReportWrites.clear();

        //when
        submitFollowUp(prescribed("Lipids", "1", "2026-10-03T09:00:00Z"));

        //then
        Assertions.assertTrue(diagnosticReportWrites.isEmpty());
        Assertions.assertEquals(List.of("Lipids"), pendingInvestigationNames());
        Assertions.assertEquals(followUpDate("2026-10-01T09:00:00Z"), fhirDiagnosticReports.getFirst().getIssued());
    }

    @Test
    void repeatedPrescriptionIsMatchedByNameWhenNoLabTestIdIsSent() {
        //given
        stubFhirStoreForNcdFollowUps();
        submitFollowUp(prescribed("Lipids", "1", "2026-10-01T09:00:00Z"));
        diagnosticReportWrites.clear();

        //when
        submitFollowUp(prescribed("lipids", null, "2026-10-03T09:00:00Z"));

        //then
        Assertions.assertTrue(diagnosticReportWrites.isEmpty());
        Assertions.assertEquals(List.of("Lipids"), pendingInvestigationNames());
    }

    @Test
    void threeRepeatedPrescriptionsKeepOneInvestigationWithFirstDate() {
        //given
        stubFhirStoreForNcdFollowUps();
        submitFollowUp(prescribed("Lipids", "1", "2026-10-01T09:00:00Z"));
        String lipidsReportId = fhirDiagnosticReports.getFirst().getIdPart();

        //when
        submitFollowUp(prescribed("Lipids", "1", "2026-10-03T09:00:00Z"));
        submitFollowUp(prescribedAgain(lipidsReportId, "Lipids", "1", "2026-10-05T09:00:00Z"));

        //then
        Assertions.assertEquals(1, fhirDiagnosticReports.size());
        Assertions.assertEquals(List.of("Lipids"), pendingInvestigationNames());
        Assertions.assertEquals(followUpDate("2026-10-01T09:00:00Z"), fhirDiagnosticReports.getFirst().getIssued());
    }

    @Test
    void differentInvestigationTypesAreKeptIndependently() {
        //given
        stubFhirStoreForNcdFollowUps();
        submitFollowUp(prescribed("Lipids", "1", "2026-10-01T09:00:00Z"));

        //when
        submitFollowUp(prescribed("HbA1c", "2", "2026-10-03T09:00:00Z"));
        submitFollowUp(prescribed("Lipids", "1", "2026-10-05T09:00:00Z"));

        //then
        Assertions.assertEquals(List.of("Lipids", "HbA1c"), pendingInvestigationNames());
        Assertions.assertEquals(followUpDate("2026-10-01T09:00:00Z"), fhirDiagnosticReports.get(0).getIssued());
        Assertions.assertEquals(followUpDate("2026-10-03T09:00:00Z"), fhirDiagnosticReports.get(1).getIssued());
    }

    @Test
    void removedInvestigationsDoNotReappearAtNextFollowUp() {
        //given
        stubFhirStoreForNcdFollowUps();
        submitFollowUp(prescribed("Lipids", "1", "2026-10-01T09:00:00Z"),
                prescribed("HbA1c", "2", "2026-10-01T09:00:00Z"),
                prescribed("Investigation C", "3", "2026-10-01T09:00:00Z"));
        String lipidsReportId = fhirDiagnosticReports.getFirst().getIdPart();
        removeInvestigation("HbA1c");
        removeInvestigation("Investigation C");
        Assertions.assertEquals(List.of("Lipids"), pendingInvestigationNames());
        diagnosticReportWrites.clear();

        //when
        submitFollowUp(prescribedAgain(lipidsReportId, "Lipids", "1", "2026-10-03T09:00:00Z"));

        //then
        Assertions.assertTrue(diagnosticReportWrites.isEmpty());
        Assertions.assertEquals(List.of("Lipids"), pendingInvestigationNames());
    }

    @Test
    void removedInvestigationCanBePrescribedAgainAsNewInvestigation() {
        //given
        stubFhirStoreForNcdFollowUps();
        submitFollowUp(prescribed("HbA1c", "2", "2026-10-01T09:00:00Z"));
        removeInvestigation("HbA1c");

        //when
        submitFollowUp(prescribed("HbA1c", "2", "2026-10-03T09:00:00Z"));

        //then
        Assertions.assertEquals(List.of("HbA1c"), pendingInvestigationNames());
        Assertions.assertEquals(2, fhirDiagnosticReports.size());
    }

    @Test
    void visitFollowUpOnCommunityPathReusesExistingInvestigationWhenIdIsSentBack() {
        //given
        stubFhirStoreForNcdFollowUps();
        submitVisitFollowUp("869748", prescribed("Lipids", "3", "2026-10-01T09:00:00Z"),
                prescribed("Urine Protein", "13", "2026-10-01T09:00:00Z"));
        String lipidsReportId = fhirDiagnosticReports.getFirst().getIdPart();
        removeInvestigation("Urine Protein");
        diagnosticReportWrites.clear();

        //when
        submitVisitFollowUp("869800", prescribedAgain(lipidsReportId, "Lipids", "3", "2026-10-03T09:00:00Z"));

        //then
        Assertions.assertTrue(diagnosticReportWrites.isEmpty());
        Assertions.assertEquals(List.of("Lipids"), pendingInvestigationNames());
        Assertions.assertEquals(followUpDate("2026-10-01T09:00:00Z"), fhirDiagnosticReports.getFirst().getIssued());
    }

    @Test
    void visitFollowUpOnCommunityPathKeepsOneInvestigationAcrossRepeatedPrescriptions() {
        //given
        stubFhirStoreForNcdFollowUps();
        submitVisitFollowUp("1", prescribed("Lipids", "3", "2026-10-01T09:00:00Z"));

        //when
        submitVisitFollowUp("2", prescribed("Lipids", "3", "2026-10-03T09:00:00Z"));
        submitVisitFollowUp("3", prescribed("Lipids", "3", "2026-10-05T09:00:00Z"),
                prescribed("HbA1c", "6", "2026-10-05T09:00:00Z"));

        //then
        Assertions.assertEquals(List.of("Lipids", "HbA1c"), pendingInvestigationNames());
        Assertions.assertEquals(followUpDate("2026-10-01T09:00:00Z"), fhirDiagnosticReports.get(0).getIssued());
        Assertions.assertEquals(followUpDate("2026-10-05T09:00:00Z"), fhirDiagnosticReports.get(1).getIssued());
    }

    @Test
    void communityRequestWithoutVisitKeepsCreatingInvestigations() {
        //given
        stubFhirStoreForNcdFollowUps();
        submitVisitFollowUp(null, prescribed("Lipids", "3", "2026-10-01T09:00:00Z"));

        //when
        submitVisitFollowUp(null, prescribed("Lipids", "3", "2026-10-03T09:00:00Z"));

        //then
        Assertions.assertEquals(2, fhirDiagnosticReports.size());
    }

    @Test
    void investigationWithResultStillUpdatesExistingReport() {
        //given
        stubFhirStoreForNcdFollowUps();
        submitFollowUp(prescribed("Lipids", "1", "2026-10-01T09:00:00Z"));
        String lipidsReportId = fhirDiagnosticReports.getFirst().getIdPart();
        diagnosticReportWrites.clear();
        LabTestResultDTO labTestResult = new LabTestResultDTO();
        labTestResult.setName("TotalCholesterol");
        labTestResult.setPerformedBy("11");
        labTestResult.setPerformedName(TestConstants.NAME);
        labTestResult.setTestedOn(followUpDate("2026-10-03T09:00:00Z"));
        LabTestDTO withResult = prescribedAgain(lipidsReportId, "Lipids", "1", "2026-10-03T09:00:00Z");
        withResult.setLabTestResults(List.of(labTestResult));

        //when
        submitFollowUp(withResult);

        //then
        Assertions.assertEquals(List.of(Bundle.HTTPVerb.PUT), diagnosticReportWrites);
        Assertions.assertEquals(DiagnosticReport.DiagnosticReportStatus.FINAL,
                fhirDiagnosticReports.getFirst().getStatus());
        Assertions.assertEquals(1, fhirDiagnosticReports.size());
    }

    /**
     * Stands in for the FHIR store of one patient across several Nurse Follow-ups: DiagnosticReports written
     * by {@code createInvestigation} are kept (and given an id), the pending-investigation search returns
     * the {@code registered} ones, and the id search returns the matching report - the same contract the
     * real FHIR server provides to {@code createOrUpdateNcdInvestigation}.
     */
    private void stubFhirStoreForNcdFollowUps() {
        fhirDiagnosticReports.clear();
        diagnosticReportWrites.clear();
        Bundle memberBundle = new Bundle();
        memberBundle.addEntry().setResource(TestDataProvider.getRelatedPerson());
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            if (!url.startsWith("DiagnosticReport?")) {
                return memberBundle;
            }
            Bundle searchResult = new Bundle();
            fhirDiagnosticReports.stream()
                    .filter(report -> url.contains("status=registered")
                            ? DiagnosticReport.DiagnosticReportStatus.REGISTERED.equals(report.getStatus())
                            : url.endsWith("_id=" + report.getIdPart()))
                    .forEach(report -> searchResult.addEntry().setResource(report));
            return searchResult;
        });
        // The pending-investigation lookup must see the live data, so it uses the cache-bypassing search; the
        // plain search above may be answered from the FHIR server's search cache and is not allowed to be used
        // for that lookup (see lookupForExistingInvestigationBypassesTheFhirSearchCache).
        when(restApiUtil.getBatchRequestForCurrentUserWithoutSearchCache(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            Bundle searchResult = new Bundle();
            fhirDiagnosticReports.stream()
                    .filter(report -> url.contains("status=registered")
                            && DiagnosticReport.DiagnosticReportStatus.REGISTERED.equals(report.getStatus()))
                    .forEach(report -> searchResult.addEntry().setResource(report));
            return searchResult;
        });
        when(fhirUtils.getUniqueId()).thenReturn("uuid");
        doAnswer(invocation -> {
            Bundle.HTTPVerb verb = invocation.getArgument(2);
            Resource resource = invocation.getArgument(3);
            Bundle target = invocation.getArgument(4);
            if (resource instanceof DiagnosticReport diagnosticReport) {
                diagnosticReportWrites.add(verb);
                if (Bundle.HTTPVerb.POST.equals(verb)) {
                    diagnosticReport.setId(String.valueOf(fhirDiagnosticReports.size() + 1));
                    fhirDiagnosticReports.add(diagnosticReport);
                }
            }
            target.addEntry().setResource(resource).getRequest().setMethod(verb);
            return null;
        }).when(fhirUtils).setBundle(anyString(), anyString(), any(Bundle.HTTPVerb.class), any(Resource.class),
                any(Bundle.class), any());
        when(ncdMedicalReviewEncounterResolver.resolveOrBuild(any(), any(), any(), any(), any(), any()))
                .thenReturn(new NcdMedicalReviewEncounterResolver.ResolvedEncounter(new Encounter(), true));
        doAnswer(invocation -> {
            Bundle target = invocation.getArgument(0);
            Encounter encounter = invocation.getArgument(1);
            target.addEntry().setResource(encounter).getRequest().setMethod(Bundle.HTTPVerb.POST);
            return null;
        }).when(commonConverter).setEncounterDetailsInBundle(any(), any(), any(), any());
        when(fhirBundlePoster.post(any(Bundle.class)))
                .thenReturn(new ResponseEntity<>(new FhirResponseDTO(), HttpStatus.OK));
        when(fhirUtils.getFhirIdsFromResponse(any())).thenReturn(new HashMap<>());
    }

    private void submitFollowUp(LabTestDTO... labTests) {
        LabTestRequestDTO labTestRequest = new LabTestRequestDTO();
        labTestRequest.setLabTests(List.of(labTests));
        EncounterDetailsDTO encounter = TestDataProvider.getEncounterDTO();
        encounter.setProvenance(TestDataProvider.getProvenance());
        labTestRequest.setEncounter(encounter);
        investigationService.createOrUpdateNcdInvestigation(labTestRequest);
    }

    private void submitVisitFollowUp(String visitId, LabTestDTO... labTests) {
        LabTestRequestDTO labTestRequest = new LabTestRequestDTO();
        labTestRequest.setLabTests(List.of(labTests));
        EncounterDetailsDTO encounter = TestDataProvider.getEncounterDTO();
        encounter.setVisitId(visitId);
        encounter.setProvenance(TestDataProvider.getProvenance());
        labTestRequest.setEncounter(encounter);
        investigationService.createOrUpdateInvestigation(labTestRequest);
    }

    private LabTestDTO prescribed(String testName, String labTestId, String followUpDate) {
        LabTestDTO labTest = new LabTestDTO();
        labTest.setTestName(testName);
        labTest.setLabTestId(labTestId);
        labTest.setRecommendedBy("11");
        labTest.setRecommendedOn(followUpDate(followUpDate));
        return labTest;
    }

    private LabTestDTO prescribedAgain(String reportId, String testName, String labTestId, String followUpDate) {
        LabTestDTO labTest = prescribed(testName, labTestId, followUpDate);
        labTest.setId(reportId);
        return labTest;
    }

    private static Date followUpDate(String isoDateTime) {
        return Date.from(Instant.parse(isoDateTime));
    }

    private List<String> pendingInvestigationNames() {
        return fhirDiagnosticReports.stream()
                .filter(report -> DiagnosticReport.DiagnosticReportStatus.REGISTERED.equals(report.getStatus()))
                .map(report -> report.getCode().getText())
                .toList();
    }

    /**
     * What {@code removeInvestigation} does to the stored report: it is cancelled, not deleted.
     */
    private void removeInvestigation(String testName) {
        fhirDiagnosticReports.stream()
                .filter(report -> testName.equals(report.getCode().getText()))
                .forEach(report -> report.setStatus(DiagnosticReport.DiagnosticReportStatus.CANCELLED));
    }

    @Test
    void getNcdInvestigatedDetailsSpiceValidationException() {
        //given
        RequestDTO requestDTO = new RequestDTO();

        //then
        Assertions.assertThrows(SpiceValidation.class, ()->investigationService.getNcdInvestigatedDetails(requestDTO));
    }

    @Test
    void getNcdInvestigatedDetails() {
        //given
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPatientReference(TestConstants.PATIENT_REFERENCE);
        requestDTO.setPatientVisitId(TestConstants.STRING_THREE);

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(any())).thenReturn(TestDataProvider.getEncounterBundle());

        //then
        LabTestHistoryDTO response = investigationService.getNcdInvestigatedDetails(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getNcdInvestigatedDetailsPatientVisitIsNull() {
        //given
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPatientReference(TestConstants.PATIENT_REFERENCE);
        Bundle bundle = TestDataProvider.getDiagnosticReportBundle();
        Bundle  investigationHistoryBundle = new Bundle();

        //when
        when(restApiUtil.getBatchRequestForCurrentUser("Encounter?_sort=-date&subject=Patient/Patient/urn:uuid:null&identifier=nullinvestigation-status|Investigated&_count=500"))
                .thenReturn(TestDataProvider.getEncounterBundle());
        when(restApiUtil.getBatchRequestForCurrentUser("Encounter?part-of=Encounter/Patient/urn:uuid:null&subject=Patient/Patient/urn:uuid:null&identifier=Investigated&_sort=-_lastUpdated"))
                .thenReturn(TestDataProvider.getEncounterBundle());
        when(restApiUtil.getBatchRequestForCurrentUser("DiagnosticReport?encounter=Encounter/2&_sort=-_id"))
                .thenReturn(bundle);
        when(restApiUtil.getBatchRequestForCurrentUser("Practitioner?_id=Patient/urn:uuid:null")).thenReturn(TestDataProvider.getPractitionerBundle());
        when(fhirUtils.getIdFromReference(any())).thenReturn(TestConstants.PATIENT_REFERENCE);
        when(restApiUtil.getBatchRequestForCurrentUser(any())).thenReturn(investigationHistoryBundle);

        //then
        LabTestHistoryDTO response = investigationService.getNcdInvestigatedDetails(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void updateInvestigationResult() {
        //given
        LabTestRequestDTO labTestRequestDTO = TestDataProvider.getLabTestRequestDTO();
        labTestRequestDTO.setEncounter(TestDataProvider.getEncounterDTO());
        LabTestDTO labTestDTO= TestDataProvider.getLabTestDTO();
        labTestDTO.setId(TestConstants.STRING_THREE);
        labTestRequestDTO.setLabTests(List.of(labTestDTO, labTestDTO));
        Bundle diagnosticReportBundle = TestDataProvider.getDiagnosticReportBundle();
        ((DiagnosticReport) diagnosticReportBundle.getEntry().get(0).getResource()).setId(TestConstants.STRING_THREE);

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(TestDataProvider.getDiagnosticReportBundle());
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(diagnosticReportBundle);

        //then
        investigationService.updateInvestigationResult(labTestRequestDTO);
    }

    @Test
    void updateInvestigationResultException() {
        //given
        LabTestRequestDTO labTestRequestDTO = TestDataProvider.getLabTestRequestDTO();
        labTestRequestDTO.setEncounter(TestDataProvider.getEncounterDTO());
        LabTestDTO labTestDTO= new LabTestDTO();
        labTestRequestDTO.setLabTests(List.of(labTestDTO, labTestDTO));

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(new Bundle());

        //then
        Assertions.assertThrows(DataNotAcceptableException.class ,()->investigationService.updateInvestigationResult(labTestRequestDTO));
    }

    @Test
    void updateInvestigationResultAndLabTestDtoIsNull() {
        //given
        LabTestRequestDTO labTestRequestDTO = TestDataProvider.getLabTestRequestDTO();
        labTestRequestDTO.setEncounter(TestDataProvider.getEncounterDTO());
        labTestRequestDTO.getEncounter().setProvenance(TestDataProvider.getProvenance());
        LabTestDTO labTestDTO= new LabTestDTO();
        labTestDTO.setId(TestConstants.STRING_THREE);
        labTestDTO.setComments(TestConstants.BEARER_TEST);
        LabTestResultDTO labTest = new LabTestResultDTO();
        labTest.setId("1");
        labTest.setName("Blood Test");
        labTest.setValue("5.5");
        labTest.setUnit("mmol/L");
        labTest.setResource("Observation/1");
        labTest.setTestedOn(new Date()); // Current date
        labTest.setPatientId("patient123");
        labTest.setPerformedBy("doctor123");
        labTest.setPerformedName("Dr. John Doe");
        labTestDTO.setLabTestResults(Arrays.asList(labTest, labTest));
        labTestRequestDTO.setLabTests(Arrays.asList(labTestDTO, labTestDTO));
        Bundle diagnosticReportBundle = TestDataProvider.getDiagnosticReportBundle();
        ((DiagnosticReport) diagnosticReportBundle.getEntry().get(0).getResource()).setId(TestConstants.STRING_THREE);

        //when
        // The batched read is keyed by getIdPart(), so the stubbed bundle has to be the one carrying the
        // report id under test - not a fresh bundle whose report keeps its default id.
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(diagnosticReportBundle);

        //then
        investigationService.updateInvestigationResult(labTestRequestDTO);
    }

    @Test
    void reviewInvestigation() {
        //given
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setId(TestConstants.STRING_THREE);

        //when
        when(restApiUtil.getBatchRequestForCurrentUser("DiagnosticReport?_id=3")).thenReturn(TestDataProvider.getDiagnosticReportBundle());

        //then
        investigationService.reviewInvestigation(requestDTO);
    }

    @Test
    void reviewInvestigationBadRequestException() {
        //given
        RequestDTO requestDTO = new RequestDTO();

        //when
        when(restApiUtil.getBatchRequestForCurrentUser("DiagnosticReport?_id=3")).thenReturn(new Bundle());

        //then
        Assertions.assertThrows(BadRequestException.class, ()-> investigationService.reviewInvestigation(requestDTO));
    }

    @Test
    void reviewInvestigationDataNotAcceptableException() {
        //given
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setId(TestConstants.STRING_THREE);

        //when
        when(restApiUtil.getBatchRequestForCurrentUser("DiagnosticReport?_id=3")).thenReturn(new Bundle().setEntry(new ArrayList<>()));

        //then
        Assertions.assertThrows(DataNotAcceptableException.class, ()-> investigationService.reviewInvestigation(requestDTO));
    }

    @Test
    void getInvestigationByNames() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        List<String> names = Arrays.asList("name1","name2");
        Bundle bundle = TestDataProvider.getDiagnosticReportBundle();
        Observation observation = (Observation) TestDataProvider.getObservationBundle().getEntry().getFirst().getResource();
        Reference reference = new Reference();
        reference.setId(TestConstants.ONE_STR);
        List<Reference> references = new ArrayList<>();
        references.add(reference);
        observation.setPerformer(references);
        bundle.addEntry().setResource(observation);
        commonUtil = mockStatic(CommonUtil.class);
        userContextHolder = mockStatic(UserContextHolder.class);
        UserDTO userDTO = new UserDTO();
        Country country = new Country();
        country.setId(1L);
        country.setName("United States");
        userDTO.setCountry(country);
        UserContextDTO userContextDTO = new UserContextDTO();
        userContextDTO.setCountry(country);

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(bundle);
        when(restApiUtil.getBatchRequestForCurrentUser("Practitioner?_id=2")).thenReturn(TestDataProvider.getPractitionerBundle());
        when(fhirUtils.getIdFromReference(any())).thenReturn(TestConstants.TWO_STR);
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);

        //then
        List<LabTestDTO> response = investigationService.getInvestigationByNames(requestDTO, names);
        Assertions.assertNotNull(response);
        commonUtil.close();
        userContextHolder.close();
    }

    @Test
    void getLabtestCount() {
        //given
        RequestDTO requestDTO = new RequestDTO();

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(TestDataProvider.getPractitionerBundle());

        //then
        int response = investigationService.getLabtestCount(requestDTO);
        Assertions.assertEquals(TestDataProvider.getPractitionerBundle().getTotal(), investigationService.getLabtestCount(requestDTO));
    }

    @Test
    void getListOfInvestigatedDetailsAndRoleNameNotNull() {
        //given
        TestDataProvider.init();
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPatientReference(TestConstants.STRING_THREE);
        requestDTO.setRoleName("LAB_TECHNICIAN");

        //when
        TestDataProvider.getStaticMock();
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0, String.class);
            if (url.startsWith("Practitioner?")) {
                return TestDataProvider.getPractitionerBundle();
            }
            return TestDataProvider.getDiagnosticReportBundle();
        });
        when(fhirUtils.getIdFromReference("1")).thenReturn("diag-001");

        //then
        List<LabTestDTO> response = investigationService.getListOfInvestigatedDetails(requestDTO);
        TestDataProvider.cleanUp();
        Assertions.assertNotNull(response);
    }

    @Test
    void getInvestigationsByEncounterSkipsHistoryForFirstVersionReport() {
        // A report on its first version has no earlier encounter for _history to find, so the request is
        // skipped entirely. This is the shortcut that removes most of the per-report _history traffic.
        DiagnosticReport report = investigatedReport("R1", "Encounter/OTHER", "1");
        stubInvestigationSearch(report);

        List<LabTestDTO> response = investigationService.getInvestigationsByEncounter("E1",
                TestConstants.PATIENT_REFERENCE);

        Assertions.assertTrue(response.isEmpty());
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(String.format(Constants.INVESTIGATION_HISTORY, "R1"));
    }

    @Test
    void getInvestigationsByEncounterSkipsHistoryWhenCurrentVersionIsOnTheEncounter() {
        // _history is ordered newest-first, so when the current version already points at the encounter it
        // is exactly the version the history scan would have picked - no request needed.
        DiagnosticReport report = investigatedReport("R2", "Encounter/E1", "7");
        stubInvestigationSearch(report);
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.PRACTIIONER_PARAMS, "P1")))
                .thenReturn(new Bundle());

        List<LabTestDTO> response = investigationService.getInvestigationsByEncounter("E1",
                TestConstants.PATIENT_REFERENCE);

        Assertions.assertEquals(1, response.size());
        Assertions.assertEquals("R2", response.getFirst().getId());
        verify(restApiUtil, never()).getBatchRequestForCurrentUser(String.format(Constants.INVESTIGATION_HISTORY, "R2"));
    }

    @Test
    void getInvestigationsByEncounterReadsHistoryWhenAnEarlierVersionMayMatch() {
        // Contrast to the two shortcuts above: a report that is not on the encounter but has been updated
        // before must still fall through to _history, or a reassigned report would be lost.
        DiagnosticReport report = investigatedReport("R3", "Encounter/OTHER", "4");
        stubInvestigationSearch(report);
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.INVESTIGATION_HISTORY, "R3")))
                .thenReturn(new Bundle());

        investigationService.getInvestigationsByEncounter("E1", TestConstants.PATIENT_REFERENCE);

        verify(restApiUtil).getBatchRequestForCurrentUser(String.format(Constants.INVESTIGATION_HISTORY, "R3"));
    }

    @Test
    void updateInvestigationResultReadsEveryReportInOneBatchedRequest() {
        // The per-report GET is now one _id= search for the whole request. A qualified id is reduced to the
        // bare form the search and the getIdPart-keyed lookup both expect.
        LabTestRequestDTO labTestRequest = TestDataProvider.getLabTestRequestDTO();
        labTestRequest.setEncounter(TestDataProvider.getEncounterDTO());
        LabTestDTO bareId = TestDataProvider.getLabTestDTO();
        bareId.setId("R1");
        bareId.setLabTestResults(null);
        LabTestDTO qualifiedId = TestDataProvider.getLabTestDTO();
        qualifiedId.setId("DiagnosticReport/R2");
        qualifiedId.setLabTestResults(null);
        labTestRequest.setLabTests(List.of(bareId, qualifiedId));

        Bundle reports = new Bundle();
        reports.addEntry().setResource(new DiagnosticReport().setId("R1"));
        reports.addEntry().setResource(new DiagnosticReport().setId("R2"));
        String batchedQuery = String.format(Constants.DIAGNOSIS_REPORT_QUERY_WITH_ID, "R1,R2");
        when(restApiUtil.getBatchRequestForCurrentUser(batchedQuery)).thenReturn(reports);

        investigationService.updateInvestigationResult(labTestRequest);

        // One request for both reports, and neither id fell through to a 1014.
        verify(restApiUtil).getBatchRequestForCurrentUser(batchedQuery);
    }

    @Test
    void updateInvestigationResultSplitsIdsAcrossRequestsAtTheBatchSize() {
        // 26 ids exceed DIAGNOSTIC_REPORT_BATCH_SIZE (25), so the read must split into two requests -
        // 25 then 1 - rather than one oversized _id= list that the server would reject or truncate.
        LabTestRequestDTO labTestRequest = TestDataProvider.getLabTestRequestDTO();
        labTestRequest.setEncounter(TestDataProvider.getEncounterDTO());
        List<LabTestDTO> labTests = new ArrayList<>();
        List<String> firstChunk = new ArrayList<>();
        for (int index = 1; index <= 26; index++) {
            String reportId = "R" + index;
            LabTestDTO labTestDTO = TestDataProvider.getLabTestDTO();
            labTestDTO.setId(reportId);
            labTestDTO.setLabTestResults(null);
            labTests.add(labTestDTO);
            if (index <= 25) {
                firstChunk.add(reportId);
            }
        }
        labTestRequest.setLabTests(labTests);

        String firstQuery = String.format(Constants.DIAGNOSIS_REPORT_QUERY_WITH_ID,
                String.join(Constants.COMMA, firstChunk));
        String secondQuery = String.format(Constants.DIAGNOSIS_REPORT_QUERY_WITH_ID, "R26");
        Bundle firstBundle = new Bundle();
        firstChunk.forEach(reportId -> firstBundle.addEntry().setResource(new DiagnosticReport().setId(reportId)));
        Bundle secondBundle = new Bundle();
        secondBundle.addEntry().setResource(new DiagnosticReport().setId("R26"));
        when(restApiUtil.getBatchRequestForCurrentUser(firstQuery)).thenReturn(firstBundle);
        when(restApiUtil.getBatchRequestForCurrentUser(secondQuery)).thenReturn(secondBundle);

        investigationService.updateInvestigationResult(labTestRequest);

        // Exactly two reads, and every id resolved - no 1014 from an id stranded outside a chunk.
        verify(restApiUtil).getBatchRequestForCurrentUser(firstQuery);
        verify(restApiUtil).getBatchRequestForCurrentUser(secondQuery);
    }

    /**
     * Builds a report as the investigation search returns it - current version, with the encounter it
     * currently points at and the {@code meta.versionId} that decides whether {@code _history} is read.
     *
     * @param reportId           bare DiagnosticReport id
     * @param encounterReference encounter the current version points at
     * @param versionId          value of {@code meta.versionId}
     * @return the report
     */
    private DiagnosticReport investigatedReport(String reportId, String encounterReference, String versionId) {
        DiagnosticReport report = new DiagnosticReport();
        report.setId(reportId);
        report.setMeta(new Meta().setVersionId(versionId));
        report.setEncounter(new Reference(encounterReference));
        report.setStatus(DiagnosticReport.DiagnosticReportStatus.FINAL);
        report.setSubject(new Reference("Patient/PAT1"));
        report.setPerformer(List.of(new Reference("Practitioner/P1")));
        report.setIdentifier(List.of(new Identifier()
                .setSystem(FhirIdentifierConstants.LAB_TEST_KEY_NAME_URL).setValue("Blood Test")));
        report.setEffective(new DateTimeType(new Date()));
        return report;
    }

    /**
     * Stubs the investigation search that {@code getInvestigationsByEncounter} issues, and makes the mocked
     * {@code fhirUtils} resolve references the way the real one does so encounter matching is exercised.
     *
     * @param reports reports the search returns
     */
    private void stubInvestigationSearch(DiagnosticReport... reports) {
        Bundle searchResult = new Bundle();
        for (DiagnosticReport report : reports) {
            searchResult.addEntry().setResource(report);
        }
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.INVESTIGATION_LIST_PARAMS,
                FhirIdentifierConstants.LAB_TEST_KEY_NAME_URL,
                StringUtil.concatString(ResourceType.Patient.name(), Constants.FORWARD_SLASH,
                        TestConstants.PATIENT_REFERENCE),
                String.join(Constants.COMMA, List.of(Constants.FINAL_STATUS, Constants.REGISTERED_STATUS)))))
                .thenReturn(searchResult);
        when(fhirUtils.getIdFromReference(anyString())).thenAnswer(invocation -> {
            String reference = invocation.getArgument(0);
            return reference.substring(reference.lastIndexOf(Constants.FORWARD_SLASH) + 1);
        });
    }

}