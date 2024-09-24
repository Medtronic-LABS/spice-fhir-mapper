package com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.Validation;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.*;
import com.mdtlabs.coreplatform.fhirmapper.converter.CommonConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PatientStatusConverter;
import com.mdtlabs.coreplatform.fhirmapper.household.service.impl.HouseholdServiceImpl;
import com.mdtlabs.coreplatform.fhirmapper.labtest.service.InvestigationService;
import com.mdtlabs.coreplatform.fhirmapper.prescription.service.PrescriptionRequestService;
import org.hl7.fhir.r4.model.*;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;
import org.springframework.web.client.HttpServerErrorException;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GeneralMedicalReviewServiceImplTest {

    @InjectMocks
    private GeneralMedicalReviewServiceImpl generalMedicalReviewService;

    @Mock
    private FhirAssessmentMapper fhirAssessmentMapper;

    @Mock
    private FhirUtils fhirUtils;

    @Mock
    private RestApiUtil restApiUtil;

    @Mock
    private PatientService patientService;

    @Mock
    private HouseholdServiceImpl householdService;

    @Mock
    private PrescriptionRequestService prescriptionService;

    @Mock
    private InvestigationService investigationService;

    @Mock
    private PatientStatusConverter patientStatusConverter;

    @Mock
    private CommonConverter commonConverter;
    @Test
    void createGeneralMedicalReview() {
        //given
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);

        Reference reference = new Reference();
        reference.setId(TestConstants.TWO_STR);

        CodeableConcept codeableConcept = new CodeableConcept();
        codeableConcept.setText(Constants.SYSTEMIC_EXAMINATIONS);
        Observation observation = new Observation();
        observation.setCode(codeableConcept);
        observation.setPerformer(List.of(reference));

        List<Observation.ObservationComponentComponent> theComponent = new ArrayList<>();
        observation.setComponent(theComponent);

        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(observation);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        GeneralMedicalReviewDTO generalMedicalReviewDTO = new GeneralMedicalReviewDTO();
        generalMedicalReviewDTO.setEncounter(TestDataProvider.getEncounterDetailsData());
        generalMedicalReviewDTO.setClinicalNotes(TestConstants.NAME);
        generalMedicalReviewDTO.getEncounter().setProvenance(TestDataProvider.getProvenance());
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        PregnancyInfo pregnancyInfo = TestDataProvider.getPregnancyInfo();
        RequestDTO request = new RequestDTO();
        request.setMemberId(TestConstants.STRING_VALUE);

        String bundleDto = new String();
        HttpHeaders headers = new HttpHeaders();
        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.Observation),
                householdMemberDTO);
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        responseEntity.getBody().setId(TestConstants.STRING_THREE);
        ReflectionTestUtils.setField(generalMedicalReviewService, "fhirServerUrl", "fhirServerUrl");

        //when
        when(fhirUtils.initiateCodesMap()).thenReturn(new HashMap<>());
        doNothing().when(patientService).setPatientReferenceInEncounterDetails(generalMedicalReviewDTO.getEncounter(),
                bundle);
        when(patientService.createOrUpdateMedicalReviewEncounter(generalMedicalReviewDTO.getId(),
                generalMedicalReviewDTO.getEncounter(), Constants.ABOVE_5_GENERAL_MEDICAL_REVIEW,
                null, bundle)).thenReturn(TestConstants.STRING_VALUE);
        when(fhirAssessmentMapper.createNotes(Constants.CLINICAL_NOTES,
                generalMedicalReviewDTO.getClinicalNotes(), generalMedicalReviewDTO.getEncounter())).thenReturn(observation);
        when(fhirAssessmentMapper.createSignsObservation(generalMedicalReviewDTO.getPresentingComplaints(),
                generalMedicalReviewDTO.getEncounter(), Constants.PRESENTING_COMPLAINTS,
                generalMedicalReviewDTO.getPresentingComplaintsNotes())).thenReturn(observation);
        when(fhirAssessmentMapper.addObservationToBundle(observation, bundle,
                generalMedicalReviewDTO.getEncounter().getProvenance())).thenReturn(TestConstants.STRING_VALUE);
        when(fhirAssessmentMapper.createSignsObservation(generalMedicalReviewDTO.getSystemicExaminations(),
                        generalMedicalReviewDTO.getEncounter(),
                        Constants.SYSTEMIC_EXAMINATIONS, generalMedicalReviewDTO.getSystemicExaminationsNotes()))
                .thenReturn(observation);
        when(householdService.getHouseholdMemberById(generalMedicalReviewDTO.getEncounter().getMemberId()))
                .thenReturn(householdMemberDTO);
        when(patientService.getPatientVitals(request)).thenReturn(pregnancyInfo);
        doNothing().when(fhirUtils).setBundle("",
                "",
                Bundle.HTTPVerb.PUT,
                observation,
                bundle,
                generalMedicalReviewDTO.getEncounter().getProvenance());
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(restApiUtil.postBatchRequest("fhirServerUrl", new HttpEntity<>(bundleDto, headers))).thenReturn(
                responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(responseEntity.getBody())).thenReturn(new HashMap<>());
        when(fhirUtils.getIdFromReference(generalMedicalReviewDTO.getId())).thenReturn(generalMedicalReviewDTO.getEncounter().getId());
        when(fhirUtils.getIdFromReference(generalMedicalReviewDTO.getEncounter().getPatientReference())).thenReturn(generalMedicalReviewDTO.getEncounter().getPatientReference());

        //then
        Map<String, String> response = generalMedicalReviewService.createGeneralMedicalReview(
                generalMedicalReviewDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getGeneralMedicalReviewDetails() {
        //given
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);

        Identifier identifier = new Identifier();
        identifier.setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL);
        identifier.setValue(TestConstants.REFERRED);

        Encounter encounter = new Encounter();
        encounter.setIdentifier(List.of(identifier));

        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(encounter);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        PrescriptionDTO prescriptionDTO = TestDataProvider.getPrescriptionDTO();
        LabTestDTO labTestDTO = TestDataProvider.getLabTestDTO();

        //when
        when(fhirUtils.initiateCodesMap()).thenReturn(new HashMap<>());
        when(fhirAssessmentMapper.getEncounterDetails(TestConstants.STRING_VALUE, Boolean.TRUE)).thenReturn(bundle);
        when(fhirUtils.getIdFromHistoryUrl(TestConstants.STRING_VALUE)).thenReturn(TestConstants.TWO_STR);
        when(prescriptionService.getPrescriptionsByEncounter(TestConstants.STRING_VALUE, TestConstants.STRING_VALUE))
                .thenReturn(List.of(prescriptionDTO));
        when(investigationService.getInvestigationsByEncounter(TestConstants.STRING_VALUE, TestConstants.STRING_VALUE))
                .thenReturn(List.of(labTestDTO));

        //then
        GeneralMedicalReviewSummaryDetailsDTO response = generalMedicalReviewService.getGeneralMedicalReviewDetails(
                TestConstants.STRING_VALUE, TestConstants.STRING_VALUE);
        Assertions.assertNotNull(response);
    }

    @Test
    void getGeneralMedicalReviewDetailsForObservation() {
        //given
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);

        Identifier identifier = new Identifier();
        identifier.setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL);
        identifier.setValue(Constants.CLINICAL_NOTES);

        Reference reference = new Reference();
        reference.setId(TestConstants.TWO_STR);

        CodeableConcept codeableConcept = new CodeableConcept();
        codeableConcept.setText(Constants.SYSTEMIC_EXAMINATIONS);
        Observation observation = new Observation();
        observation.setCode(codeableConcept);
        observation.setPerformer(List.of(reference));
        observation.setIdentifier(List.of(identifier));

        List<Observation.ObservationComponentComponent> theComponent = new ArrayList<>();
        observation.setComponent(theComponent);

        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(observation);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        PrescriptionDTO prescriptionDTO = TestDataProvider.getPrescriptionDTO();
        LabTestDTO labTestDTO = TestDataProvider.getLabTestDTO();

        //when
        when(fhirUtils.initiateCodesMap()).thenReturn(new HashMap<>());
        when(fhirAssessmentMapper.getEncounterDetails(TestConstants.STRING_VALUE, Boolean.TRUE)).thenReturn(bundle);
        when(fhirUtils.getIdFromHistoryUrl(TestConstants.STRING_VALUE)).thenReturn(TestConstants.TWO_STR);
        when(prescriptionService.getPrescriptionsByEncounter(TestConstants.STRING_VALUE, TestConstants.STRING_VALUE))
                .thenReturn(List.of(prescriptionDTO));
        when(investigationService.getInvestigationsByEncounter(TestConstants.STRING_VALUE, TestConstants.STRING_VALUE))
                .thenReturn(List.of(labTestDTO));

        //then
        GeneralMedicalReviewSummaryDetailsDTO response = generalMedicalReviewService.getGeneralMedicalReviewDetails(
                TestConstants.STRING_VALUE, TestConstants.STRING_VALUE);
        Assertions.assertNotNull(response);

        //given
        identifier.setValue(Constants.SYSTEMIC_EXAMINATIONS);
        //then
        response = generalMedicalReviewService.getGeneralMedicalReviewDetails(
                TestConstants.STRING_VALUE, TestConstants.STRING_VALUE);
        Assertions.assertNotNull(response);

        //given
        identifier.setValue(Constants.PRESENTING_COMPLAINTS);
        //then
        response = generalMedicalReviewService.getGeneralMedicalReviewDetails(
                TestConstants.STRING_VALUE, TestConstants.STRING_VALUE);
        Assertions.assertNotNull(response);
    }

    @Test
    void saveSummaryDetails() {
        //given
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        GeneralMedicalReviewSummaryDTO generalMedicalReviewSummaryDTO = TestDataProvider.getGeneralMedicalReviewSummaryDTO();
        generalMedicalReviewSummaryDTO.setId(TestConstants.STRING_VALUE);
        generalMedicalReviewSummaryDTO.setPatientReference(TestConstants.STRING_VALUE);
        generalMedicalReviewSummaryDTO.getEncounter().setId(TestConstants.STRING_VALUE);
        generalMedicalReviewSummaryDTO.getEncounter().setPatientReference(TestConstants.STRING_VALUE);
        generalMedicalReviewSummaryDTO.setCost(TestConstants.STRING_VALUE);
        generalMedicalReviewSummaryDTO.setProvenance(TestDataProvider.getProvenance());
        generalMedicalReviewSummaryDTO.setPatientStatus(Constants.ON_TREATMENT);
        generalMedicalReviewSummaryDTO.setCategory(Constants.RMNCH);

        PaymentNotice paymentNotice = new PaymentNotice();
        Encounter encounter = new Encounter();
        ReferralDetailsDTO referralDetailsDTO = new ReferralDetailsDTO();

        String bundleDto = new String();
        HttpHeaders headers = new HttpHeaders();
        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.Observation),
                generalMedicalReviewSummaryDTO);
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        responseEntity.getBody().setId(TestConstants.STRING_THREE);
        ReflectionTestUtils.setField(generalMedicalReviewService, "fhirServerUrl", "fhirServerUrl");

        //when
        when(fhirUtils.initiateCodesMap()).thenReturn(new HashMap<>());
        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.TWO_STR);
        doNothing().when(fhirUtils).setBundle("",
                StringUtil.concatString(Constants.FHIR_BASE_URL, TestConstants.TWO_STR),
                Bundle.HTTPVerb.POST,
                paymentNotice,
                bundle,
                generalMedicalReviewSummaryDTO.getProvenance());
        when(fhirAssessmentMapper.updateEncounterStatusDetails(generalMedicalReviewSummaryDTO.getId(), generalMedicalReviewSummaryDTO.getProvenance(),
                generalMedicalReviewSummaryDTO.getPatientStatus(), bundle)).thenReturn(encounter);
        doNothing().when(patientService).updateReferralTicketByMemberId(any(), any());
        when(patientService.createReferralTicket(referralDetailsDTO, bundle, Boolean.FALSE,
                Boolean.TRUE, null)).thenReturn(referralDetailsDTO);
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(restApiUtil.postBatchRequest("fhirServerUrl", new HttpEntity<>(bundleDto, headers))).thenReturn(
                responseEntity);

        //then
        GeneralMedicalReviewSummaryDTO reviewSummaryDTO = generalMedicalReviewService.saveSummaryDetails(
                generalMedicalReviewSummaryDTO);
        Assertions.assertNotNull(reviewSummaryDTO);
    }

    @Test
    void updateConfirmDiagnosis() {
        //given
        ConfirmDiagnosisDTO confirmDiagnosisDTO = TestDataProvider.getConfirmDiagnosisDTO();
        DiagnosisDTO diagnosisDTO = TestDataProvider.getDiagnosisDTO();
        diagnosisDTO.setType(Constants.HYPERTENSION);
        diagnosisDTO.setValue(Constants.HYPERTENSION_DIAGNOSIS_VALUE);
        confirmDiagnosisDTO.setConfirmDiagnosis(List.of(diagnosisDTO));
        Condition condition = mock(Condition.class);
        String bundleDto = Constants.EMPTY_STRING;
        HttpHeaders headers = new HttpHeaders();
        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.Condition),
                confirmDiagnosisDTO);
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        ReflectionTestUtils.setField(generalMedicalReviewService, "fhirServerUrl", "fhirServerUrl");

        //when
        when(fhirUtils.initiateCodesMap()).thenReturn(new HashMap<>());
        when(fhirUtils.getUniqueId()).thenReturn(com.mdtlabs.coreplatform.commonservice.common.Constants.STRING_FIVE);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(new Bundle());
        when(patientStatusConverter.updateConfirmedDiagnosis(confirmDiagnosisDTO, null, Constants.HYPERTENSION, List.of(Constants.HYPERTENSION_DIAGNOSIS_VALUE))).thenReturn(condition);
        doNothing().when(patientStatusConverter).setReference(condition, confirmDiagnosisDTO.getPatientReference());
        doNothing().when(commonConverter).setConditionInBundle(new Bundle(),condition, FhirConstants.PATIENT_DIAGNOSIS_IDENTIFIER_URL.concat(com.mdtlabs.coreplatform.commonservice.common.Constants.STRING_FIVE), Boolean.FALSE, confirmDiagnosisDTO.getProvenanceDTO());
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(restApiUtil.postBatchRequest("fhirServerUrl", new HttpEntity<>(bundleDto, headers))).thenReturn(responseEntity);

        //then
        generalMedicalReviewService.updateConfirmDiagnosis(confirmDiagnosisDTO);
        verify(fhirUtils, atLeastOnce()).initiateCodesMap();
    }

    @Test
    void testMedicalReviewCountTest() {
        //given
        RequestDTO request = TestDataProvider.getRequestDTO();
        request.setPatientReference("");
        Bundle bundle = new Bundle();
        bundle.setTotal(TestConstants.INT_ONE);

        //when
        when(investigationService.getLabtestCount(request)).thenReturn(TestConstants.INT_ONE);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        when(prescriptionService.getPrescriptionCount(request)).thenReturn(TestConstants.ZERO.intValue());

        //then
        Map<String, Integer> actualResponse = generalMedicalReviewService.getMedicalReviewCount(request);
        assertNotNull(actualResponse);
        assertEquals(TestConstants.ZERO.intValue(),
                actualResponse.get(TestConstants.PRESCRIPTION_DAYS_COMPLETED_COUNT));
        assertEquals(TestConstants.INT_ONE, actualResponse.get(Constants.COUNT_NON_REVIEWED_TEST));

    }

    @Test
    void testUpdateViewStatus() {
        //given
        RequestDTO request = TestDataProvider.getRequestDTO();
        request.setPatientReference(TestConstants.TWO_STR);
        request.setMenuName(Constants.LIFESTYLE_REVIEW_STATUS);
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);

        Observation observation = new Observation();
        observation.setStatus(Observation.ObservationStatus.AMENDED);

        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(observation);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);
        String bundleDto = new String();
        HttpHeaders headers = new HttpHeaders();
        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.Observation),
                request);
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);

        //when
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(new Bundle());
        doNothing().when(fhirUtils)
                .setBundle("", "", Bundle.HTTPVerb.PUT, observation, bundle, request.getProvenance());
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(restApiUtil.postBatchRequest("fhirServerUrl", new HttpEntity<>(bundleDto, headers))).thenReturn(
                responseEntity);

        //then
        Boolean actualResponse = generalMedicalReviewService.updateViewCount(request);
        assertNotNull(actualResponse);
    }

    @Test
    void testSavePatientPsychology_Success() {
        PsychologyDTO request = new PsychologyDTO();
        request.setPatientVisitId(1L);
        NoteAssessment noteAssessment = new NoteAssessment();
        noteAssessment.setNote("abc");
        request.setNoteAssessments(List.of(noteAssessment));
        request.setProvenanceDTO(new ProvenanceDTO());
        request.setMemberReferenceId(2L);

        Encounter mockEncounter = new Encounter();
        mockEncounter.setId("1");

        when(restApiUtil.getEncounterById(String.valueOf(request.getPatientVisitId())))
                .thenReturn(mockEncounter);
        when(fhirAssessmentMapper.createNoteObservation(any(), any(), anyString(), anyString(), anyString(), anyBoolean(), any()))
                .thenReturn(new Observation());
        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(ResponseEntity.ok(new FhirResponseDTO()));

        PsychologyDTO result = generalMedicalReviewService.savePatientPsychology(request);

        assertNotNull(result);
        assertEquals(request.getMemberReferenceId(), result.getMemberReferenceId());
    }

    @Test
    void testSavePatientPsychology_NullEncounterThrowsBadRequest() {
        PsychologyDTO request = new PsychologyDTO();
        request.setPatientVisitId(1L);
        NoteAssessment noteAssessment = new NoteAssessment();
        noteAssessment.setNote("abc");
        request.setNoteAssessments(List.of(noteAssessment));

        when(restApiUtil.getEncounterById(anyString())).thenReturn(null);

        BadRequestException exception = assertThrows(BadRequestException.class,
                () -> generalMedicalReviewService.savePatientPsychology(request));

        assertEquals(1032, exception.getCode());
    }

    @Test
    void testSavePatientPsychology_EmptyNoteAssessmentsThrowsValidation() {

        PsychologyDTO request = new PsychologyDTO();
        request.setPatientVisitId(1L);
        NoteAssessment noteAssessment = new NoteAssessment();
        noteAssessment.setNote("abc");
        request.setProvenanceDTO(new ProvenanceDTO());
        request.setMemberReferenceId(2L);
        request.setNoteAssessments(null);

        when(restApiUtil.getEncounterById(anyString())).thenReturn(new Encounter());
        Validation exception = assertThrows(Validation.class,
                () -> generalMedicalReviewService.savePatientPsychology(request));

        assertEquals(1037, exception.getCode());
    }

    @Test
    void testSavePatientPsychology_NullResponseBodyThrowsValidation() {

        PsychologyDTO request = new PsychologyDTO();
        request.setPatientVisitId(1L);
        NoteAssessment noteAssessment = new NoteAssessment();
        noteAssessment.setNote("abc");
        request.setNoteAssessments(List.of(noteAssessment));

        when(restApiUtil.getEncounterById(anyString())).thenReturn(new Encounter());
        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(ResponseEntity.ok(null));

        Validation exception = assertThrows(Validation.class,
                () -> generalMedicalReviewService.savePatientPsychology(request));

        assertEquals(1006, exception.getCode());
    }

    @Test
    void testGetPatientPsychologyByRelatedPersonId_Success() {
        PsychologyDTO request = new PsychologyDTO();
        request.setPatientVisitId(1L);
        NoteAssessment noteAssessment = new NoteAssessment();
        noteAssessment.setNote("abc");
        request.setNoteAssessments(List.of(noteAssessment));

        request.setMemberReferenceId(1L);
        ProvenanceDTO provenance = new ProvenanceDTO();
        provenance.setUserId("user123");
        request.setProvenanceDTO(provenance);
        Bundle bundle = new Bundle();
        bundle.addEntry()
                .setFullUrl("123")
                .setResource(getObservationWithClinicalNotes().setIdentifier(List.of(new Identifier().setValue(Constants.PSYCHOLOGY_ASSESSMENT))).setDerivedFrom(List.of(new Reference("Observation/123"))))
                .getRequest()
                .setUrl(String.format(FhirConstants.PATIENT_ID, "123"))
                .setMethod(Bundle.HTTPVerb.PUT);

        bundle.addEntry()
                .setFullUrl("123")
                .setResource(getObservationWithClinicalNotes().setIdentifier(List.of(new Identifier().setValue(Constants.PSYCHOLOGY_NOTES))))
                .getRequest()
                .setUrl(String.format(FhirConstants.PATIENT_ID, "123"))
                .setMethod(Bundle.HTTPVerb.PUT);

        bundle.addEntry()
                .setFullUrl("123")
                .setResource(getObservationWithClinicalNotes().setIdentifier(List.of(new Identifier().setValue(Constants.PSYCHOLOGY_NOTES))))
                .getRequest()
                .setUrl(String.format(FhirConstants.PATIENT_ID, "456"))
                .setMethod(Bundle.HTTPVerb.PUT);

        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);

        PsychologyDTO result = generalMedicalReviewService.getPatientPsychologyByRelatedPersonId(request);

        assertNotNull(result);
        assertNotNull(result.getUserDTO());
    }

    private Observation getObservationWithClinicalNotes() {
        Observation observation = TestDataProvider.getBmiObservation();
        observation.setIdElement(new IdType(null, null, "123", ""));
        observation.setNote(List.of(new Annotation().setText("abc")));
        return observation;
    }

    @Test
    void testGetPatientPsychologyByRelatedPersonId_MissingFieldsThrowsValidation() {
        PsychologyDTO request = new PsychologyDTO();
        request.setPatientVisitId(1L);
        NoteAssessment noteAssessment = new NoteAssessment();
        noteAssessment.setNote("abc");
        request.setNoteAssessments(List.of(noteAssessment));
        request.setMemberReferenceId(null);

        Validation exception = assertThrows(Validation.class,
                () -> generalMedicalReviewService.getPatientPsychologyByRelatedPersonId(request));

        assertEquals(1033, exception.getCode());
    }

    @Test
    void testGetPatientPsychologyByRelatedPersonId_ServerErrorThrowsDataNotFoundException() {
        PsychologyDTO request = new PsychologyDTO();
        request.setPatientVisitId(1L);
        NoteAssessment noteAssessment = new NoteAssessment();
        noteAssessment.setNote("abc");
        request.setNoteAssessments(List.of(noteAssessment));
        request.setMemberReferenceId(1L);
        ProvenanceDTO provenance = new ProvenanceDTO();
        provenance.setUserId("user123");
        request.setProvenanceDTO(provenance);

        when(restApiUtil.getBatchRequest(anyString())).thenThrow(new HttpServerErrorException(HttpStatus.INTERNAL_SERVER_ERROR));

        DataNotFoundException exception = assertThrows(DataNotFoundException.class,
                () -> generalMedicalReviewService.getPatientPsychologyByRelatedPersonId(request));

        assertEquals(1035, exception.getCode());
    }

}