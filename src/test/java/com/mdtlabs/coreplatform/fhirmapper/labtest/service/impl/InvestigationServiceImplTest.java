//package com.mdtlabs.coreplatform.fhirmapper.labtest.service.impl;
//
//import java.util.ArrayList;
//import java.util.Date;
//import java.util.HashMap;
//import java.util.List;
//import java.util.Map;
//
//import org.hl7.fhir.r4.model.Bundle;
//import org.hl7.fhir.r4.model.DiagnosticReport;
//import org.hl7.fhir.r4.model.Encounter;
//import org.hl7.fhir.r4.model.HumanName;
//import org.hl7.fhir.r4.model.Identifier;
//import org.hl7.fhir.r4.model.Observation;
//import org.hl7.fhir.r4.model.Period;
//import org.hl7.fhir.r4.model.Practitioner;
//import org.hl7.fhir.r4.model.Reference;
//import org.hl7.fhir.r4.model.ResourceType;
//import org.junit.jupiter.api.Assertions;
//import org.junit.jupiter.api.Test;
//import org.junit.jupiter.api.extension.ExtendWith;
//import org.mockito.InjectMocks;
//import org.mockito.Mock;
//import org.mockito.junit.jupiter.MockitoExtension;
//import org.mockito.junit.jupiter.MockitoSettings;
//import org.mockito.quality.Strictness;
//import org.springframework.http.HttpEntity;
//import org.springframework.http.HttpHeaders;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.test.util.ReflectionTestUtils;
//
//import static org.mockito.ArgumentMatchers.any;
//import static org.mockito.Mockito.doNothing;
//import static org.mockito.Mockito.when;
//
//import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
//import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
//import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
//import com.mdtlabs.coreplatform.fhirmapper.apiinterface.AdminServiceApiInterface;
//import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
//import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
//import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
//import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
//import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
//import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
//import com.mdtlabs.coreplatform.fhirmapper.common.dto.LabTestCustomizationDTO;
//import com.mdtlabs.coreplatform.fhirmapper.common.dto.LabTestDTO;
//import com.mdtlabs.coreplatform.fhirmapper.common.dto.LabTestHistoryDTO;
//import com.mdtlabs.coreplatform.fhirmapper.common.dto.LabTestRequestDTO;
//import com.mdtlabs.coreplatform.fhirmapper.common.dto.LabTestResultDTO;
//import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
//import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
//import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
//import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
//import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
//import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;
//
//@ExtendWith(MockitoExtension.class)
//@MockitoSettings(strictness = Strictness.LENIENT)
//class InvestigationServiceImplTest {
//
//    @InjectMocks
//    private InvestigationServiceImpl investigationService;
//
//    @Mock
//    private PatientService patientService;
//
//    @Mock
//    private FhirAssessmentMapper fhirAssessmentMapper;
//
//    @Mock
//    private RestApiUtil restApiUtil;
//
//    @Mock
//    private FhirUtils fhirUtils;
//
//    @Mock
//    private AdminServiceApiInterface adminServiceApiInterface;
//
//    @Test
//    void createOrUpdateInvestigation() {
//        //given
//        LabTestResultDTO labTestResultDTO = new LabTestResultDTO();
//        labTestResultDTO.setId(TestConstants.STRING_THREE);
//        labTestResultDTO.setPerformedName(TestConstants.NAME);
//        labTestResultDTO.setPerformedBy(TestConstants.NAME);
//        labTestResultDTO.setTestedOn(new Date());
//        labTestResultDTO.setResource(Constants.STRING_NAME);
//        labTestResultDTO.setValue(TestConstants.STRING_VALUE);
//
//        EncounterDetailsDTO encounterDetailsDTO = TestDataProvider.getEncounterDetailsData();
//        encounterDetailsDTO.setProvenance(TestDataProvider.getProvenance());
//
//        LabTestDTO labTestDTO = TestDataProvider.getLabTestDTO();
//        labTestDTO.setPatientId(TestConstants.STRING_THREE);
//        labTestDTO.setId(TestConstants.STRING_THREE);
//        labTestDTO.setLabTestResults(List.of(labTestResultDTO));
//        LabTestRequestDTO labTestRequestDTO = new LabTestRequestDTO();
//        labTestRequestDTO.setLabTests(List.of(labTestDTO));
//        labTestRequestDTO.setEncounter(encounterDetailsDTO);
//
//        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
//
//        DiagnosticReport diagnosticReport = new DiagnosticReport();
//        diagnosticReport.setSubject(new Reference(labTestDTO.getPatientId()));
//
//        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
//        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
//        bundleEntryComponent.setResource(diagnosticReport);
//        entry.add(bundleEntryComponent);
//        bundle.setEntry(entry);
//
//        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
//                String.valueOf(ResourceType.RelatedPerson), TestDataProvider.getHouseholdData());
//        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
//
//        //when
//        doNothing().when(patientService).setPatientReferenceInEncounterDetails(labTestRequestDTO.getEncounter(), bundle);
//        doNothing().when(fhirAssessmentMapper).updateEncounter(labTestRequestDTO.getEncounter(), bundle,
//                null, null);
//        when(restApiUtil.getBatchRequest(String.format(Constants.DIAGNOSTIC_REPORT_QUERY,
//                labTestDTO.getId()))).thenReturn(bundle);
//        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.STRING_THREE);
//        doNothing().when(fhirUtils).setBundle("Observation/urn:uuid:3", StringUtil.concatString(Constants.FHIR_BASE_URL, TestConstants.STRING_THREE),
//                Bundle.HTTPVerb.POST, new Observation(),
//                bundle, encounterDetailsDTO.getProvenance());
//        doNothing().when(fhirUtils).setBundle(Constants.FHIR_RESOURCE_DIAGNOSTIC_REPORT.concat(Constants.FORWARD_SLASH)
//                        .concat(labTestDTO.getId()), Constants.EMPTY_SPACE, Bundle.HTTPVerb.PUT,
//                diagnosticReport, bundle, encounterDetailsDTO.getProvenance());
//
//        when(fhirUtils.getFhirBaseUrl()).thenReturn(TestConstants.URL);
//        when(restApiUtil.constructRequestEntity(bundle)).thenReturn(any());
//        when(restApiUtil.postBatchRequest(TestConstants.URL, any())).thenReturn(responseEntity);
//        when(fhirUtils.getFhirIdsFromResponse(responseEntity.getBody())).thenReturn(new HashMap<>());
//
//        when(fhirUtils.getIdFromReference(labTestRequestDTO.getEncounter().getId())).thenReturn(TestConstants.STRING_VALUE);
//
//        //then
//        Map<String, String> response = investigationService.createOrUpdateInvestigation(labTestRequestDTO);
//        Assertions.assertNotNull(response);
//    }
//
//    @Test
//    void getListOfInvestigatedDetails() {
//        //given
//        TestDataProvider.init();
//        RequestDTO requestDTO = new RequestDTO();
//        requestDTO.setPatientReference(TestConstants.STRING_THREE);
//
//        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
//
//        Identifier identifier = new Identifier();
//        identifier.setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL);
//        identifier.setValue(Constants.APGAR_SCORE_TEN_MINUTE);
//
//        Reference reference = new Reference();
//        reference.setId(TestConstants.TWO_STR);
//
//        DiagnosticReport diagnosticReport = new DiagnosticReport();
//        diagnosticReport.setSubject(new Reference(TestConstants.STRING_THREE));
//
//        diagnosticReport.setIdentifier(List.of(identifier));
//        diagnosticReport.setPerformer(List.of(reference));
//
//        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
//        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
//        bundleEntryComponent.setResource(diagnosticReport);
//        entry.add(bundleEntryComponent);
//        bundle.setEntry(entry);
//
//        Practitioner practitioner = new Practitioner();
//        HumanName name = new HumanName();
//        name.setText(TestConstants.NAME);
//        practitioner.setName(List.of(name));
//
//        bundleEntryComponent.setResource(practitioner);
//        entry.add(bundleEntryComponent);
//        bundle.setEntry(entry);
//
//        //when
//        TestDataProvider.getStaticMock();
//        when(restApiUtil.getBatchRequest(String.format(Constants.DIAGNOSTIC_REPORT_QUERY_WITH_STATUS, FhirIdentifierConstants.LAB_TEST_KEY_NAME_URL,
//                requestDTO.getPatientReference(), String.join(Constants.COMMA,
//                        List.of(Constants.FINAL_STATUS, Constants.REGISTERED_STATUS))))).thenReturn(bundle);
//        when(fhirUtils.getIdFromReference(diagnosticReport.getPerformer().getFirst().getReference())).thenReturn(TestConstants.STRING_THREE);
//        when(fhirUtils.getIdFromReference(diagnosticReport.getSubject().getReference())).thenReturn(TestConstants.STRING_THREE);
//        when(restApiUtil.getBatchRequest(TestConstants.STRING_THREE)).thenReturn(bundle);
//        when(adminServiceApiInterface.getLabTestCustomizationByName(TestConstants.BEARER_TEST, TestConstants.ADMIN, new SearchRequestDTO(diagnosticReport.getIdentifier().getFirst().getValue(),
//                TestConstants.ONE))).thenReturn(new LabTestCustomizationDTO());
//
//        //then
//        List<LabTestDTO> response = investigationService.getListOfInvestigatedDetails(requestDTO);
//        TestDataProvider.cleanUp();
//        Assertions.assertNotNull(response);
//    }
//
//    @Test
//    void removeInvestigation() {
//        //given
//        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
//
//        Identifier identifier = new Identifier();
//        identifier.setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL);
//        identifier.setValue(Constants.APGAR_SCORE_TEN_MINUTE);
//
//        Reference reference = new Reference();
//        reference.setId(TestConstants.TWO_STR);
//
//        DiagnosticReport diagnosticReport = new DiagnosticReport();
//        diagnosticReport.setSubject(new Reference(TestConstants.STRING_THREE));
//        diagnosticReport.setId(TestConstants.STRING_THREE);
//
//        diagnosticReport.setIdentifier(List.of(identifier));
//        diagnosticReport.setPerformer(List.of(reference));
//
//        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
//        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
//        bundleEntryComponent.setResource(diagnosticReport);
//        entry.add(bundleEntryComponent);
//        bundle.setEntry(entry);
//        ProvenanceDTO provenance = TestDataProvider.getProvenance();
//
//
//        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
//                String.valueOf(ResourceType.RelatedPerson),
//                diagnosticReport);
//        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
//        responseEntity.getBody().setId(TestConstants.STRING_THREE);
//        String bundleDto = new String();
//        HttpHeaders headers = new HttpHeaders();
//        ReflectionTestUtils.setField(investigationService, "fhirServerUrl", "fhirServerUrl");
//
//        //when
//        when(restApiUtil.getBatchRequest(String.format(Constants.DIAGNOSTIC_REPORT_QUERY, TestConstants.STRING_THREE)))
//                .thenReturn(bundle);
//        doNothing().when(fhirUtils).setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_DIAGNOSTIC_REPORT,
//                        Constants.FORWARD_SLASH, diagnosticReport.getIdPart()),
//                StringUtil.concatString(Constants.FHIR_BASE_URL, diagnosticReport.getIdPart()),
//                Bundle.HTTPVerb.PUT, diagnosticReport, bundle, provenance);
//        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
//        when(restApiUtil.postBatchRequest("fhirServerUrl", new HttpEntity<>(bundleDto, headers))).thenReturn(responseEntity);
//
//        //then
//        Map<String,String> response = investigationService.removeInvestigation(TestConstants.STRING_THREE, provenance);
//        Assertions.assertNotNull(response);
//    }
//
//    @Test
//    void getInvestigatedDetails() {
//        //given
//        RequestDTO request = new RequestDTO();
//        //then
//        Assertions.assertThrows(SpiceValidation.class, () -> {
//            investigationService.getInvestigatedDetails(request);
//        });
//
//        //given
//        request.setPatientReference(TestConstants.STRING_THREE);
//        request.setEncounterId(TestConstants.STRING_THREE);
//
//        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
//
//        Identifier identifier = new Identifier();
//        identifier.setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL);
//        identifier.setValue(TestConstants.REFERRED);
//
//        Period period = new Period();
//        period.setStart(new Date());
//
//        Encounter encounter = new Encounter();
//        encounter.setIdentifier(List.of(identifier));
//        encounter.setId(TestConstants.STRING_THREE);
//        encounter.setPeriod(period);
//
//        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
//        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
//        bundleEntryComponent.setResource(encounter);
//        entry.add(bundleEntryComponent);
//        bundle.setEntry(entry);
//
//        //when
//        when(restApiUtil.getBatchRequest(String.format(Constants.GET_ENCOUNTER_BY_ID_QUERY, request.getEncounterId())))
//                .thenReturn(bundle);
//        when(restApiUtil.getBatchRequest(String.format(Constants.INVESTIGATION_LIST_PARAMS,
//                FhirIdentifierConstants.LAB_TEST_KEY_NAME_URL, request.getPatientReference(),
//                String.join(Constants.COMMA, List.of(Constants.FINAL_STATUS, Constants.REGISTERED_STATUS))))).thenReturn(bundle);
//
//        //then
//        LabTestHistoryDTO response = investigationService.getInvestigatedDetails(request);
//        Assertions.assertNotNull(response);
//    }
//
//    @Test
//    void getInvestigatedDetailWithoutEncounterId() {
//        //given
//        RequestDTO request = new RequestDTO();
//        request.setPatientReference(TestConstants.STRING_THREE);
//
//        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
//
//        Identifier identifier = new Identifier();
//        identifier.setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL);
//        identifier.setValue(TestConstants.REFERRED);
//
//        Period period = new Period();
//        period.setStart(new Date());
//
//        Encounter encounter = new Encounter();
//        encounter.setIdentifier(List.of(identifier));
//        encounter.setId(TestConstants.STRING_THREE);
//        encounter.setPeriod(period);
//
//        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
//        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
//        bundleEntryComponent.setResource(encounter);
//        entry.add(bundleEntryComponent);
//        bundle.setEntry(entry);
//
//        //when
//        when(restApiUtil.getBatchRequest(String.format(Constants.GET_INVESTIGATION_ENCOUNTER_QUERY, request.getPatientReference(),
//                StringUtil.concatString(FhirIdentifierConstants.INVESTIGATION_STATUS_SYSTEM_URL, Constants.VERTICAL_BAR, Constants.INVESTIGATED))))
//                .thenReturn(bundle);
//        when(restApiUtil.getBatchRequest(String.format(Constants.GET_ENCOUNTER_BY_ID_QUERY, TestConstants.STRING_THREE))).thenReturn(bundle);
//        when(restApiUtil.getBatchRequest(String.format(Constants.INVESTIGATION_LIST_PARAMS,
//                FhirIdentifierConstants.LAB_TEST_KEY_NAME_URL, request.getPatientReference(),
//                String.join(Constants.COMMA, List.of(Constants.FINAL_STATUS, Constants.REGISTERED_STATUS))))).thenReturn(bundle);
//
//        //then
//        LabTestHistoryDTO response = investigationService.getInvestigatedDetails(request);
//        Assertions.assertNotNull(response);
//    }
//
//    @Test
//    void getInvestigationsByEncounter() {
//        //given
//        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
//
//        Identifier identifier = new Identifier();
//        identifier.setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL);
//        identifier.setValue(Constants.APGAR_SCORE_TEN_MINUTE);
//
//        Reference reference = new Reference();
//        reference.setId(TestConstants.TWO_STR);
//
//        DiagnosticReport diagnosticReport = new DiagnosticReport();
//        diagnosticReport.setSubject(new Reference(TestConstants.STRING_THREE));
//        diagnosticReport.setId(TestConstants.STRING_THREE);
//
//        diagnosticReport.setIdentifier(List.of(identifier));
//        diagnosticReport.setPerformer(List.of(reference));
//
//        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
//        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
//        bundleEntryComponent.setResource(diagnosticReport);
//        entry.add(bundleEntryComponent);
//        bundle.setEntry(entry);
//
//        //when
//        when(restApiUtil.getBatchRequest(String.format(Constants.INVESTIGATION_LIST_PARAMS,
//                FhirIdentifierConstants.LAB_TEST_KEY_NAME_URL, TestConstants.PATIENT_REFERENCE,
//                String.join(Constants.COMMA, List.of(Constants.FINAL_STATUS, Constants.REGISTERED_STATUS))))).thenReturn(bundle);
//        when(restApiUtil.getBatchRequest(String.format(Constants.INVESTIGATION_HISTORY, TestConstants.STRING_THREE))).thenReturn(bundle);
//
//        //then
//        List<LabTestDTO> response = investigationService.getInvestigationsByEncounter(TestConstants.STRING_THREE, TestConstants.PATIENT_REFERENCE);
//        Assertions.assertNotNull(response);
//    }
//
//}