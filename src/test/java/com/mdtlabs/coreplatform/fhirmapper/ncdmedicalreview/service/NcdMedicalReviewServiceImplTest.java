package com.mdtlabs.coreplatform.fhirmapper.ncdmedicalreview.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.parser.IParser;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.MedicationRequest;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.ResourceType;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.CurrentMedicationDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.LifestyleResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewMetaDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.NCDMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.NcdMedicalReviewResponse;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientStatusDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirBundlePoster;
import com.mdtlabs.coreplatform.fhirmapper.converter.PatientConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PatientStatusConverter;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirMapper;
import com.mdtlabs.coreplatform.fhirmapper.ncdmedicalreview.service.impl.NcdMedicalReviewServiceImpl;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;
import com.mdtlabs.coreplatform.fhirmapper.patienttreatmentplan.service.PatientTreatmentPlanService;
import com.mdtlabs.coreplatform.fhirmapper.patientvisit.service.impl.PatientVisitServiceImpl;
import com.mdtlabs.coreplatform.fhirmapper.prescription.service.PrescriptionRequestService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class NcdMedicalReviewServiceImplTest {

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
                .when(restApiUtil).getAllPagesForCurrentUser(anyString());
        lenient().doAnswer(invocation -> restApiUtil.getBatchRequestForCurrentUser(invocation.getArgument(0)))
                .when(restApiUtil).getAllPagesForCurrentUser(anyString());
        lenient().doAnswer(invocation -> restApiUtil.getBatchRequest(invocation.getArgument(0),
                        invocation.getArgument(1)))
                .when(restApiUtil).getAllPages(anyString(), any());
    }

    @InjectMocks
    private NcdMedicalReviewServiceImpl ncdMedicalReviewService;

    @Mock
    private RestApiUtil restApiUtil;

    @Mock
    private FhirBundlePoster fhirBundlePoster;

    @Mock
    private FhirUtils fhirUtils;

    @Mock
    PatientVisitServiceImpl patientVisitService;

    @Mock
    private PatientService patientService;

    @Mock
    private PatientStatusConverter patientStatusConverter;

    @Mock
    private PatientConverter patientConverter;

    @Mock
    private FhirAssessmentMapper fhirAssessmentMapper;

    @Mock
    private PatientTreatmentPlanService patientTreatmentPlanService;

    @Mock
    private FhirMapper fhirMapper;

    @Mock
    private PrescriptionRequestService prescriptionRequestService;

    @Mock
    private NcdMedicalReviewEncounterResolver ncdMedicalReviewEncounterResolver;

    @Test
    void getPatientLifestyleAndResultBundleEmpty() {
        //given
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPatientReference("12345");

        Bundle resultBundle = new Bundle();
        resultBundle.setEntry(new ArrayList<Bundle.BundleEntryComponent>());  // Empty entries

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(resultBundle);

        //then
        List<LifestyleResponseDTO> lifestyleResponses = ncdMedicalReviewService.getPatientLifestyle(requestDTO);
        Assertions.assertTrue(lifestyleResponses.isEmpty(), "The lifestyle responses should be empty when the result bundle is empty.");
    }

    @Test
    void getPatientLifestyleAndObservationIsNull() {
        //given
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPatientReference("12345");

        Bundle resultBundle = new Bundle();
        Bundle.BundleEntryComponent entry = new Bundle.BundleEntryComponent();
        Observation observation = new Observation();
        observation.setComponent(new ArrayList<>());
        entry.setResource(observation);

        resultBundle.setEntry(List.of(entry));

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(resultBundle);

        //then
        List<LifestyleResponseDTO> lifestyleResponses = ncdMedicalReviewService.getPatientLifestyle(requestDTO);
        Assertions.assertNotNull(lifestyleResponses, "The lifestyle responses should not be null.");
        Assertions.assertTrue(lifestyleResponses.isEmpty(), "The lifestyle responses should be empty when the observation has no components.");
    }

    @Test
    void getPatientLifestyleAndValidData() {
        //given
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPatientReference("12345");

        Bundle resultBundle = new Bundle();
        List<Bundle.BundleEntryComponent> entries = new ArrayList<>();
        Bundle.BundleEntryComponent entry = new Bundle.BundleEntryComponent();
        Observation observation = new Observation();

        // Create a mock component for the observation
        Observation.ObservationComponentComponent component = new Observation.ObservationComponentComponent();
        CodeableConcept code = new CodeableConcept();
        code.setText("Smoking");
        component.setCode(code);
        observation.setComponent(List.of(component));

        // Set the entry with the observation
        entry.setResource(observation);
        entries.add(entry);

        resultBundle.setEntry(entries);

        // Mock the fhirUtils call for "Smoking"
        when(fhirUtils.getText("Smoking")).thenReturn("Smoker");

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(resultBundle);

        //then
        List<LifestyleResponseDTO> lifestyleResponses = ncdMedicalReviewService.getPatientLifestyle(requestDTO);
        Assertions.assertNotNull(lifestyleResponses);
        Assertions.assertEquals(1, lifestyleResponses.size(), "There should be one lifestyle response.");
        Assertions.assertEquals("Smoking", lifestyleResponses.get(0).getValue());
        Assertions.assertEquals("Smoker", lifestyleResponses.get(0).getLifestyle());
    }

    @Test
    void createNcdMedicalReviewThrowAnException() {
        Bundle bundle = new Bundle();
        NCDMedicalReviewDTO request = new NCDMedicalReviewDTO();
        request.setMemberReference("dsds");

        when(restApiUtil.getBatchRequestForCurrentUser(String.format("RelatedPerson?_id=%s&_include=RelatedPerson:patient",
                request.getMemberReference()))).thenReturn(bundle);
        assertThrows(NullPointerException.class,()->{
            ncdMedicalReviewService.createNcdMedicalReview(request);
        });
    }

    @Test
    void createNcdMedicalReviewAndValidPatientAndRelatedPerson() {
        //given
        NCDMedicalReviewDTO ncdMedicalReviewDTO = TestDataProvider.getNCDMedicalReviewDTO();
        ncdMedicalReviewDTO.setPatientReference(null);
        ncdMedicalReviewDTO.setEncounterReference(TestConstants.ENCOUNTER_REFERENCE);
        String patientUrl = "RelatedPerson?_id=4313&_include=RelatedPerson:patient";
        Bundle resultBundle = new Bundle();
        resultBundle.addEntry().setResource(TestDataProvider.getCondition());
        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        fhirResponseDTO.setId("12345");
        fhirResponseDTO.setResourceType("Patient");
        List<Object> entryList = new ArrayList<>();
        entryList.add(new Object());
        fhirResponseDTO.setEntry(entryList);
        FhirContext fhirContext = FhirContext.forR4();
        IParser parser = fhirContext.newJsonParser();
        String bundleDto = parser.encodeResourceToString(TestDataProvider.getEncounterBundle());
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> fhirResponse = new HashMap<>();
        fhirResponse.put("Encounter", Arrays.asList("Encounter", "Encounter"));
        fhirResponse.put("Patient", Arrays.asList("Patient", "Patient"));

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(resultBundle);
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(resultBundle);
        when(restApiUtil.getBatchRequestForCurrentUser(patientUrl)).thenReturn(TestDataProvider.getRelatedPersonBundle());
        when(restApiUtil.constructRequestEntity(any())).thenReturn(new HttpEntity<>(bundleDto, new HttpHeaders()));
        when(restApiUtil.postBatchRequest(null, new HttpEntity<>(bundleDto, new HttpHeaders()))).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(responseEntity.getBody())).thenReturn(fhirResponse);
        when(ncdMedicalReviewEncounterResolver.resolveOrBuild(any(), any(), any(), any(), any(), any()))
                .thenReturn(new NcdMedicalReviewEncounterResolver.ResolvedEncounter(new Encounter(), true));
        String matchUrl = "part-of=1&identifier=system|ncdmedicalreview&status:not=cancelled";
        when(ncdMedicalReviewEncounterResolver.getConditionalCreateMatchUrl(any())).thenReturn(matchUrl);
        AtomicReference<Bundle> capturedBundle = new AtomicReference<>();
        doAnswer(invocation -> {
            Bundle target = invocation.getArgument(4);
            org.hl7.fhir.r4.model.Resource resource = invocation.getArgument(3);
            target.addEntry().setResource(resource).getRequest().setMethod(Bundle.HTTPVerb.POST);
            if (resource instanceof Encounter) {
                capturedBundle.set(target);
            }
            return null;
        }).when(fhirUtils).setBundle(any(), any(), any(), any(), any(), any());

        //then
        Map<String, String> response = ncdMedicalReviewService.createNcdMedicalReview(ncdMedicalReviewDTO);
        Assertions.assertNotNull(response);
        Assertions.assertEquals(matchUrl, capturedBundle.get().getEntry().stream()
                .filter(entry -> entry.getResource() instanceof Encounter)
                .findFirst().orElseThrow().getRequest().getIfNoneExist());
    }

    @Test
    void createNcdMedicalReview_WithCvdRisk_CreatesVitalObservations() {
        NCDMedicalReviewDTO ncdMedicalReviewDTO = TestDataProvider.getNCDMedicalReviewDTO();
        ncdMedicalReviewDTO.setPatientReference(TestConstants.PATIENT_REFERENCE);
        ncdMedicalReviewDTO.setEncounterReference(TestConstants.ENCOUNTER_REFERENCE);
        ncdMedicalReviewDTO.setInitialMedicalReview(null);
        ncdMedicalReviewDTO.setContinuousMedicalReview(null);
        ncdMedicalReviewDTO.setCvdRiskLevel("Low risk");
        ncdMedicalReviewDTO.setCvdRiskScore(6);
        ncdMedicalReviewDTO.setCvdRiskScoreDisplay("6% - Low risk");

        Encounter existingEncounter = new Encounter();
        existingEncounter.setId("Encounter/ncd-encounter-1");

        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        fhirResponseDTO.setId("12345");
        fhirResponseDTO.setEntry(List.of(new Object()));
        FhirContext fhirContext = FhirContext.forR4();
        IParser parser = fhirContext.newJsonParser();
        String bundleDto = parser.encodeResourceToString(TestDataProvider.getEncounterBundle());
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> fhirResponse = new HashMap<>();
        fhirResponse.put("Encounter", Arrays.asList("Encounter"));
        fhirResponse.put("Patient", Arrays.asList("Patient"));

        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(TestDataProvider.getRelatedPersonBundle());
        when(restApiUtil.constructRequestEntity(any())).thenReturn(new HttpEntity<>(bundleDto, new HttpHeaders()));
        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(responseEntity.getBody())).thenReturn(fhirResponse);
        when(fhirUtils.getIdFromReference(anyString())).thenReturn("ncd-encounter-1");
        when(ncdMedicalReviewEncounterResolver.resolveOrBuild(any(), any(), any(), any(), any(), any()))
                .thenReturn(new NcdMedicalReviewEncounterResolver.ResolvedEncounter(existingEncounter, false));
        when(patientVisitService.updatePatientVisitStatus(any(), any(Boolean.class), any(Boolean.class),
                any(Boolean.class), any())).thenReturn(new Encounter());

        Map<String, String> response = ncdMedicalReviewService.createNcdMedicalReview(ncdMedicalReviewDTO);

        Assertions.assertNotNull(response);
        verify(fhirAssessmentMapper, times(1)).createVitalObservation(any(Bundle.class),
                any(EncounterDetailsDTO.class), eq(Constants.CVD_RISK_LEVEL), eq("Low risk"), any());
        verify(fhirAssessmentMapper, times(1)).createVitalObservation(any(Bundle.class),
                any(EncounterDetailsDTO.class), eq(Constants.CVD_RISK_SCORE), eq(6), any());
        verify(fhirAssessmentMapper, times(1)).createVitalObservation(any(Bundle.class),
                any(EncounterDetailsDTO.class), eq(FhirConstants.CVD_RISK_SCORE_DISPLAY),
                eq("6% - Low risk"), any());
    }

    @Test
    void createNcdMedicalReview_WithoutCvdRisk_SkipsVitalObservations() {
        NCDMedicalReviewDTO ncdMedicalReviewDTO = TestDataProvider.getNCDMedicalReviewDTO();
        ncdMedicalReviewDTO.setPatientReference(TestConstants.PATIENT_REFERENCE);
        ncdMedicalReviewDTO.setEncounterReference(TestConstants.ENCOUNTER_REFERENCE);
        ncdMedicalReviewDTO.setInitialMedicalReview(null);
        ncdMedicalReviewDTO.setContinuousMedicalReview(null);

        Encounter existingEncounter = new Encounter();
        existingEncounter.setId("Encounter/ncd-encounter-1");

        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        fhirResponseDTO.setId("12345");
        fhirResponseDTO.setEntry(List.of(new Object()));
        FhirContext fhirContext = FhirContext.forR4();
        IParser parser = fhirContext.newJsonParser();
        String bundleDto = parser.encodeResourceToString(TestDataProvider.getEncounterBundle());
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> fhirResponse = new HashMap<>();
        fhirResponse.put("Encounter", Arrays.asList("Encounter"));
        fhirResponse.put("Patient", Arrays.asList("Patient"));

        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(TestDataProvider.getRelatedPersonBundle());
        when(restApiUtil.constructRequestEntity(any())).thenReturn(new HttpEntity<>(bundleDto, new HttpHeaders()));
        when(restApiUtil.postBatchRequest(any(), any())).thenReturn(responseEntity);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(responseEntity.getBody())).thenReturn(fhirResponse);
        when(ncdMedicalReviewEncounterResolver.resolveOrBuild(any(), any(), any(), any(), any(), any()))
                .thenReturn(new NcdMedicalReviewEncounterResolver.ResolvedEncounter(existingEncounter, false));
        when(patientVisitService.updatePatientVisitStatus(any(), any(Boolean.class), any(Boolean.class),
                any(Boolean.class), any())).thenReturn(new Encounter());

        ncdMedicalReviewService.createNcdMedicalReview(ncdMedicalReviewDTO);

        verify(fhirAssessmentMapper, never()).createVitalObservation(any(Bundle.class),
                any(EncounterDetailsDTO.class), eq(Constants.CVD_RISK_LEVEL), anyString(), any());
        verify(fhirAssessmentMapper, never()).createVitalObservation(any(Bundle.class),
                any(EncounterDetailsDTO.class), eq(Constants.CVD_RISK_SCORE), org.mockito.ArgumentMatchers.anyInt(), any());
    }

    @Test
    void addOrUpdateNextVisitDateThrowAnExceptionWhenMedicalReviewDateIsNull() {
        NCDMedicalReviewDTO ncdMedicalReviewDTO = new NCDMedicalReviewDTO();
        ncdMedicalReviewDTO.setNextMedicalReviewDate(null);
        ncdMedicalReviewDTO.setMemberReference("member123");

        assertThrows(DataNotFoundException.class, () -> {
            ncdMedicalReviewService.addOrUpdateNextVisitDate(ncdMedicalReviewDTO);
        });

        ncdMedicalReviewDTO.setNextMedicalReviewDate(new Date());
        ncdMedicalReviewDTO.setMemberReference(null);

        assertThrows(DataNotFoundException.class, () -> {
            ncdMedicalReviewService.addOrUpdateNextVisitDate(ncdMedicalReviewDTO);
        });
    }

    @Test
    public void addOrUpdateNextVisitDateWhenValidDataProvided() {
        NCDMedicalReviewDTO ncdMedicalReviewDTO = new NCDMedicalReviewDTO();
        Date nextVisitDate = new Date();
        ProvenanceDTO provenance = TestDataProvider.getProvenance();
        ncdMedicalReviewDTO.setNextMedicalReviewDate(nextVisitDate);
        ncdMedicalReviewDTO.setMemberReference("member123");
        ncdMedicalReviewDTO.setPatientReference("patient123");
        ncdMedicalReviewDTO.setProvenance(provenance);

        ncdMedicalReviewService.addOrUpdateNextVisitDate(ncdMedicalReviewDTO);
        verify(patientTreatmentPlanService).createOrUpdateAppointment(
                Constants.FREQUENCY_MEDICAL_REVIEW,
                ncdMedicalReviewDTO.getNextMedicalReviewDate(),
                ncdMedicalReviewDTO.getMemberReference(),
                ncdMedicalReviewDTO.getPatientReference(),
                null,
                ncdMedicalReviewDTO.getProvenance(), Boolean.FALSE
        );
        assertEquals(nextVisitDate, ncdMedicalReviewDTO.getNextMedicalReviewDate());
    }

    @Test
    void getEncounterIdsByVisit() {
        String encounterId = "encounter-123";
        Encounter encounter = TestDataProvider.getEncounter();
        encounter.setId("encounter-123");
        Bundle bundle = TestDataProvider.getBundle(encounter);
        when(restApiUtil.getBatchRequestForCurrentUser(String.format(Constants.GET_ENCOUNTER_BY_PART_OF,
                StringUtil.concatString(String.valueOf(ResourceType.Encounter), Constants.FORWARD_SLASH, encounterId)))).thenReturn(bundle);
        List<String> encounterIdsByVisit = ncdMedicalReviewService.getEncounterIdsByVisit(encounterId);
        assertFalse("Should not return empty list",encounterIdsByVisit.isEmpty());
    }

    @Test
    void ncdMedicalReviewSummary() {
        //given
        String batchRequest = "Encounter?_id=3&_revinclude=Observation:encounter&_revinclude=MedicationRequest:encounter&_revinclude=DiagnosticReport:encounter&_count=250";
        MedicalReviewRequestDTO medicalReviewRequestDTO = TestDataProvider.getMedicalReviewRequestDTO();
        medicalReviewRequestDTO.setPatientVisitId(TestConstants.STRING_THREE);
        Patient patient = TestDataProvider.getPatient();
        Condition condition = TestDataProvider.getCondition();
        condition.getIdentifier().getFirst().setValue("comorbidities");
        Observation observation = TestDataProvider.getHeightObservation();
        observation.getCode().setText("physicalExaminations");
        Bundle bundle = new Bundle();
        bundle.addEntry()
                .setResource(patient)
                .getRequest()
                .setMethod(Bundle.HTTPVerb.PUT);
        bundle.addEntry()
                .setResource(condition)
                .getRequest()
                .setMethod(Bundle.HTTPVerb.PUT);
        bundle.addEntry()
                .setResource(observation)
                .getRequest()
                .setMethod(Bundle.HTTPVerb.PUT);
        Bundle medicationRequestBundle = TestDataProvider.getMedicationBundle();
        MedicationRequest medicationRequest = TestDataProvider.getMedicationRequest();
        medicationRequest.setMedication(new CodeableConcept());
        medicationRequest.setStatus(MedicationRequest.MedicationRequestStatus.COMPLETED);
        medicationRequest.hasMedicationCodeableConcept();
        medicationRequestBundle.getEntry().getFirst().setResource(medicationRequest);

        //when
        when(restApiUtil.getBatchRequestForCurrentUser("Encounter?part-of=null&_sort=part-of&status:not=cancelled")).thenReturn(TestDataProvider.getEncounterBundle());
        when(restApiUtil.getBatchRequestForCurrentUser(batchRequest)).thenReturn(medicationRequestBundle);
        when(restApiUtil.getBatchRequestForCurrentUser("Encounter/null/$everything?_count=250")).thenReturn(bundle);
        when(fhirMapper.mapPrescriptionDTO(any())).thenReturn(TestDataProvider.getPrescriptionDTO());

        //then
        NcdMedicalReviewResponse response = ncdMedicalReviewService.ncdMedicalReviewSummary(medicalReviewRequestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void createInitialEncounter() {
        //given
        NCDMedicalReviewDTO ncdMedicalReviewDTO = TestDataProvider.getNCDMedicalReviewDTO();
        ncdMedicalReviewDTO.getInitialMedicalReview().setDiagnosis(new PatientStatusDTO());
        CurrentMedicationDetailsDTO currentMedicationDetailsDTO = new CurrentMedicationDetailsDTO();
        Set<MedicalReviewMetaDTO> medicationSet = new HashSet<>();
        MedicalReviewMetaDTO medicalReviewMetaDTO = new MedicalReviewMetaDTO();
        medicalReviewMetaDTO.setId(TestConstants.ONE);
        medicationSet.add(medicalReviewMetaDTO);
        currentMedicationDetailsDTO.setMedications(medicationSet);
        ncdMedicalReviewDTO.getInitialMedicalReview().setCurrentMedications(currentMedicationDetailsDTO);
        Bundle resultBundle = new Bundle();
        Condition condition = new Condition();
        condition.setId(TestConstants.TWO_STR);
        condition.setIdentifier(Arrays.asList(new Identifier().setValue("Hypertension")));
        resultBundle.addEntry().setResource(condition);
        Condition firstcondition = new Condition();
        firstcondition.setIdentifier(Arrays.asList(new Identifier().setValue("Diabetes")));
        resultBundle.addEntry().setResource(firstcondition);
        Patient patient = new Patient();
        RelatedPerson relatedPerson = new RelatedPerson();

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(resultBundle);
        when(patientStatusConverter.createHypertensionStatus(any(), any())).thenReturn(condition);
        when(patientStatusConverter.createDiabetesStatus(any(), any())).thenReturn(firstcondition);

        //then
        ncdMedicalReviewService.createInitialEncounter(ncdMedicalReviewDTO, resultBundle, patient, relatedPerson);
    }

    @Test
    void createInitialEncounterAndConditionIsNull() {
        //given
        NCDMedicalReviewDTO ncdMedicalReviewDTO = TestDataProvider.getNCDMedicalReviewDTO();
        ncdMedicalReviewDTO.getInitialMedicalReview().setDiagnosis(new PatientStatusDTO());
        CurrentMedicationDetailsDTO currentMedicationDetailsDTO = new CurrentMedicationDetailsDTO();
        Set<MedicalReviewMetaDTO> medicationSet = new HashSet<>();
        MedicalReviewMetaDTO medicalReviewMetaDTO = new MedicalReviewMetaDTO();
        medicalReviewMetaDTO.setId(TestConstants.ONE);
        medicationSet.add(medicalReviewMetaDTO);
        currentMedicationDetailsDTO.setMedications(medicationSet);
        ncdMedicalReviewDTO.getInitialMedicalReview().setCurrentMedications(currentMedicationDetailsDTO);
        Bundle resultBundle = new Bundle();
        resultBundle.addEntry().setResource(null);
        Patient patient = new Patient();
        patient.setId(TestConstants.TWO_STR);
        patient.setIdentifier(List.of(new Identifier().setSystem("nullpatient-status").setValue("SCREENED")));
        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.setIdentifier(List.of(new Identifier().setSystem("nullpatient-status").setValue("SCREENED")));

        //when
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(resultBundle);
        when(patientStatusConverter.createHypertensionStatus(any(), any())).thenReturn(new Condition());
        when(patientStatusConverter.createDiabetesStatus(any(), any())).thenReturn(new Condition());

        //then
        ncdMedicalReviewService.createInitialEncounter(ncdMedicalReviewDTO, resultBundle, patient, relatedPerson);
    }

    @Test
    void createNcdMedicalReviewPutsPatientOnceWhenInitialReviewAlreadyPutsPatient() {
        Patient patient = new Patient();
        patient.setId("patient-1");
        patient.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL).setValue(FhirConstants.SCREENED);
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        Bundle searchBundle = new Bundle();
        searchBundle.addEntry().setResource(patient);
        searchBundle.addEntry().setResource(relatedPerson);

        NCDMedicalReviewDTO request = TestDataProvider.getNCDMedicalReviewDTO();
        request.setPatientReference("Patient/patient-1");
        request.setEncounterReference(TestConstants.ENCOUNTER_REFERENCE);
        request.setContinuousMedicalReview(null);

        stubNcdReviewWrites(searchBundle);
        when(fhirUtils.getIdFromHistoryUrl(anyString())).thenAnswer(invocation -> {
            String value = invocation.getArgument(0);
            int slash = value.lastIndexOf('/');
            return slash < 0 ? value : value.substring(slash + 1);
        });

        ncdMedicalReviewService.createNcdMedicalReview(request);

        Assertions.assertEquals(1, patientPutCount(postedNcdBundle(), "Patient/patient-1"));
        verify(fhirUtils).markLastServiceDate(patient);
    }

    @Test
    void createNcdMedicalReviewSkipsPatientPutWhenPatientIsCreatedInTheBundle() {
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        Bundle searchBundle = new Bundle();
        searchBundle.addEntry().setResource(relatedPerson);

        NCDMedicalReviewDTO request = TestDataProvider.getNCDMedicalReviewDTO();
        request.setPatientReference(null);
        request.setEncounterReference(TestConstants.ENCOUNTER_REFERENCE);
        request.setContinuousMedicalReview(null);
        Patient createdPatient = new Patient();
        when(patientConverter.createPatientFromRelatedPerson(any())).thenReturn(createdPatient);

        stubNcdReviewWrites(searchBundle);

        ncdMedicalReviewService.createNcdMedicalReview(request);

        Bundle posted = postedNcdBundle();
        Assertions.assertEquals(0, patientPutCount(posted));
        Assertions.assertTrue(posted.getEntry().stream().anyMatch(entry -> entry.getResource() == createdPatient
                && entry.getRequest() != null
                && Bundle.HTTPVerb.POST.equals(entry.getRequest().getMethod())));
        verify(fhirUtils, never()).markLastServiceDate(any());
    }

    private void stubNcdReviewWrites(Bundle searchBundle) {
        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        fhirResponseDTO.setId("12345");
        fhirResponseDTO.setEntry(List.of(new Object()));
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponseDTO, HttpStatus.OK);
        Map<String, List<String>> fhirResponse = new HashMap<>();
        fhirResponse.put("Encounter", List.of("Encounter"));
        fhirResponse.put("Patient", List.of("Patient"));

        // Scoped reads are matched per resource search, not with a blanket anyString(): the RelatedPerson
        // (+ included Patient) lookup gets the search bundle, every other search (including the Condition
        // diagnosis lookup) gets an empty bundle, as the unscoped getBatchRequest stub did before UHIS-2819.
        when(restApiUtil.getBatchRequestForCurrentUser(anyString())).thenReturn(new Bundle());
        when(restApiUtil.getBatchRequestForCurrentUser(startsWith(ResourceType.RelatedPerson + "?_id=")))
                .thenReturn(searchBundle);
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(responseEntity.getBody())).thenReturn(fhirResponse);
        when(fhirUtils.getUniqueId()).thenReturn("new-id");
        when(ncdMedicalReviewEncounterResolver.resolveOrBuild(any(), any(), any(), any(), any(), any()))
                .thenReturn(new NcdMedicalReviewEncounterResolver.ResolvedEncounter(new Encounter(), true));
        when(ncdMedicalReviewEncounterResolver.getConditionalCreateMatchUrl(any())).thenReturn("part-of=visit");
        when(patientVisitService.updatePatientVisitStatus(any(), any(Boolean.class), any(Boolean.class),
                any(Boolean.class), any())).thenReturn(new Encounter());
        doAnswer(invocation -> {
            String url = invocation.getArgument(0);
            Bundle.HTTPVerb method = invocation.getArgument(2);
            org.hl7.fhir.r4.model.Resource resource = invocation.getArgument(3);
            Bundle target = invocation.getArgument(4);
            target.addEntry().setResource(resource).getRequest().setMethod(method).setUrl(url);
            return null;
        }).when(fhirUtils).setBundle(any(), any(), any(), any(), any(), any());
    }

    private Bundle postedNcdBundle() {
        ArgumentCaptor<Bundle> bundleCaptor = ArgumentCaptor.forClass(Bundle.class);
        verify(fhirBundlePoster).post(bundleCaptor.capture());
        return bundleCaptor.getValue();
    }

    private long patientPutCount(Bundle bundle, String url) {
        return bundle.getEntry().stream()
                .filter(entry -> entry.getRequest() != null
                        && Bundle.HTTPVerb.PUT.equals(entry.getRequest().getMethod())
                        && url.equals(entry.getRequest().getUrl()))
                .count();
    }

    private long patientPutCount(Bundle bundle) {
        return bundle.getEntry().stream()
                .filter(entry -> entry.getRequest() != null
                        && Bundle.HTTPVerb.PUT.equals(entry.getRequest().getMethod())
                        && entry.getRequest().getUrl() != null
                        && entry.getRequest().getUrl().startsWith(ResourceType.Patient + "/"))
                .count();
    }

}

