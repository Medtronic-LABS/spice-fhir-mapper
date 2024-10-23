package com.mdtlabs.coreplatform.fhirmapper.assessment.service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.gclient.ICriterion;
import ca.uhn.fhir.rest.gclient.IQuery;
import ca.uhn.fhir.rest.gclient.IUntypedQuery;
import org.hl7.fhir.instance.model.api.IBaseBundle;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.DiagnosticReport;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.MedicationDispense;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.ResourceType;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.internal.stubbing.defaultanswers.ReturnsDeepStubs;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.fhirmapper.assessment.service.impl.AssessmentServiceImpl;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyInfo;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.household.service.HouseholdService;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.impl.PatientServiceImpl;

/**
 * <p>
 * AssessmentServiceImplTest class used to test all possible positive
 * and negative cases for all methods and conditions used in AssessmentServiceImpl class.
 * </p>
 *
 * @author Nandhakumar
 * @since Feb 8, 2023
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class AssessmentServiceImplTest {

    @InjectMocks
    AssessmentServiceImpl assessmentService;

    @Mock
    private FhirAssessmentMapper fhirAssessmentMapper;

    @Mock
    private PatientServiceImpl patientService;

    @Mock
    private FhirUtils fhirUtils;

    @Mock
    private RestApiUtil restApiUtil;

    @Mock
    private HouseholdService householdService;

    /**
     * Creates new Assessment  Unit Test case
     */
    @Test
    void createAssessment() {
        TestDataProvider.init();
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        Observation observation = TestDataProvider.getHeightObservation();
        assessmentDTO.getEncounter().setPatientReference(TestConstants.PATIENT_REFERENCE);
        assessmentDTO.setId(TestConstants.ENCOUNTER_REFERENCE);
        ReflectionTestUtils.setField(assessmentService, TestConstants.FHIR_SERVER_URL, TestConstants.URL);

        // Mock the behavior of the client search
        IGenericClient client = mock(IGenericClient.class, new ReturnsDeepStubs());
        Bundle bundle = new Bundle();
        bundle.setEntry(new ArrayList<>());
        String bundleDto = "";
        HttpHeaders headers = new HttpHeaders();
        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.RelatedPerson), TestDataProvider.getHouseholdData());
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        IUntypedQuery<IBaseBundle> mockClient = client.search();
        IQuery<RelatedPerson> resource = mockClient.forResource(any(Class.class));

        assessmentDTO.getEncounter().setId(TestConstants.TWO_STR);
        assessmentDTO.getEncounter().setMemberId(TestConstants.TWO_STR);
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId(TestConstants.TWO_STR);
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setDateOfBirth(new Date());
        PregnancyInfo pregnancyInfo = TestDataProvider.getPregnancyInfo();
        DiagnosticReport diagnosticReport = new DiagnosticReport();
        MedicationDispense medicationDispense = new MedicationDispense();
        medicationDispense.getMedicationCodeableConcept().setText("ORSAssessmentDTO");
        medicationDispense.getMedicationCodeableConcept().setCoding(List.of(new Coding().setCode("ORSAssessmentDTO")));
        medicationDispense.setStatus(MedicationDispense.MedicationDispenseStatus.COMPLETED);

        //When
        TestDataProvider.getStaticMock();
        when(patientService.getPatientVitals(requestDTO)).thenReturn(pregnancyInfo);
        when(fhirAssessmentMapper.createEncounter(assessmentDTO.getEncounter(), bundle, assessmentDTO.getAssessmentType(), null)).thenReturn(TestConstants.TWO_STR);
        doNothing().when(patientService).setPatientReferenceInEncounterDetails(assessmentDTO.getEncounter(), bundle);
        when(householdService.getHouseholdMemberById(assessmentDTO.getEncounter().getMemberId())).thenReturn(householdMemberDTO);
        when(client.search()).thenReturn((mockClient));
        when(mockClient.forResource(any(Class.class))).thenReturn(resource);
        when(resource.where(any(ICriterion.class))).thenReturn(resource);
        when(resource.returnBundle(any(Class.class)).execute()).thenReturn(bundle);
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.DIARRHOEA,
                Constants.DIARRHOEA)).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.FEVER,
                Constants.FEVER)).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.COUGH,
                Constants.COUGH)).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.SUMMARY, null)).thenReturn(
                new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.HAS_FEVER, Constants.FEVER)).thenReturn(
                new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.HAS_COUGH, Constants.COUGH)).thenReturn(
                new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.HAS_DIARRHOEA, Constants.DIARRHOEA)).thenReturn(
                new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.COUGH_OR_DIFFICULT_BREATHING, Constants.COUGH)).thenReturn(
                new Observation());
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(fhirUtils.getClient(TestConstants.URL, TestConstants.ADMIN, TestConstants.BEARER_TEST)).thenReturn(client);
        when(restApiUtil.postBatchRequest(TestConstants.URL, new HttpEntity<>(bundleDto, headers))).thenReturn(
                responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(responseEntity.getBody())).thenReturn(
                Map.of(String.valueOf(ResourceType.Encounter), List.of(TestConstants.PATIENT_ID)));
        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.URL);
        when(fhirAssessmentMapper.setMedicationDispense(assessmentDTO.getEncounter(), "ORSAssessmentDTO", "COMPLETED", null)).thenReturn(medicationDispense);
        when(fhirAssessmentMapper.mapDiagnosticReport(Constants.RDT_TEST, assessmentDTO,
                TestConstants.STRING_VALUE, TestConstants.URL)).thenReturn(diagnosticReport);
        doNothing().when(fhirUtils).setBundle(TestConstants.URL, TestConstants.URL, Bundle.HTTPVerb.POST, diagnosticReport, bundle, assessmentDTO.getEncounter().getProvenance());
        doNothing().when(fhirUtils).setBundle(TestConstants.URL, TestConstants.URL, Bundle.HTTPVerb.POST, medicationDispense, bundle, assessmentDTO.getEncounter().getProvenance());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.SUMMARY, Constants.SUMMARY)).thenReturn(observation);

        AssessmentDTO responseOne = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(responseOne);

        //referred false
        assessmentDTO.getEncounter().setReferred(Boolean.FALSE);
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.DIARRHOEA,
                Constants.DIARRHOEA)).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.FEVER,
                Constants.FEVER)).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.COUGH,
                Constants.COUGH)).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.SUMMARY, null)).thenReturn(
                new Observation());

        AssessmentDTO responseTwo = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(responseTwo);
        TestDataProvider.cleanUp();
    }

    /**
     * Creates new Assessment  Unit Test case
     */
    @Test
    void createAssessmentWithPatient() {
        TestDataProvider.init();
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        Observation observation = TestDataProvider.getHeightObservation();
        assessmentDTO.getEncounter().setPatientReference(TestConstants.PATIENT_REFERENCE);
        assessmentDTO.setId(TestConstants.ENCOUNTER_REFERENCE);
        ReflectionTestUtils.setField(assessmentService, TestConstants.FHIR_SERVER_URL, TestConstants.URL);
        IGenericClient client = mock(IGenericClient.class, new ReturnsDeepStubs());
        Bundle bundle = new Bundle();
        bundle.setEntry(new ArrayList<>());
        String bundleDto = "";
        HttpHeaders headers = new HttpHeaders();
        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.RelatedPerson), TestDataProvider.getHouseholdData());
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        IUntypedQuery<IBaseBundle> mockClient = client.search();
        IQuery<IBaseBundle> resource = mockClient.forResource(Encounter.class);
        assessmentDTO.getAssessmentDetails().getIccm().getDiarrhoea().setDiarrhoeaSigns(null);
        assessmentDTO.getAssessmentDetails().getIccm().getDiarrhoea().setOrsDispensedStatus(TestConstants.COUNTRY);
        assessmentDTO.getAssessmentDetails().getIccm().getFever().setAct(TestConstants.COUNTRY);
        assessmentDTO.getAssessmentDetails().getIccm().getFever().setRdtTest(TestConstants.COUNTRY);
        assessmentDTO.getAssessmentDetails().getIccm().getCough().setAmoxicillin(TestConstants.COUNTRY);
        assessmentDTO.getEncounter().setId(TestConstants.TWO_STR);
        assessmentDTO.getEncounter().setMemberId(TestConstants.TWO_STR);
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId(TestConstants.TWO_STR);
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setDateOfBirth(new Date());
        PregnancyInfo pregnancyInfo = TestDataProvider.getPregnancyInfo();
        DiagnosticReport diagnosticReport = new DiagnosticReport();
        MedicationDispense medicationDispense = new MedicationDispense();
        medicationDispense.getMedicationCodeableConcept().setText("zincAssessmentDTO");
        medicationDispense.getMedicationCodeableConcept().setCoding(List.of(new Coding().setCode("ORSAssessmentDTO")));
        medicationDispense.setStatus(MedicationDispense.MedicationDispenseStatus.COMPLETED);

        //When
        TestDataProvider.getStaticMock();
        when(patientService.getPatientVitals(requestDTO)).thenReturn(pregnancyInfo);
        when(fhirAssessmentMapper.createEncounter(assessmentDTO.getEncounter(), bundle, assessmentDTO.getAssessmentType(), null)).thenReturn(TestConstants.TWO_STR);
        doNothing().when(patientService).setPatientReferenceInEncounterDetails(assessmentDTO.getEncounter(), bundle);
        when(householdService.getHouseholdMemberById(assessmentDTO.getEncounter().getMemberId())).thenReturn(householdMemberDTO);
        when(client.search()).thenReturn((mockClient));
        when(mockClient.forResource(Encounter.class)).thenReturn(resource);
        when(resource.where(any(ICriterion.class))).thenReturn(resource);
        when(resource.returnBundle(any(Class.class)).execute()).thenReturn(bundle);
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.SUMMARY, Constants.SUMMARY)).thenReturn(observation);


        // Mock the behavior of the client search
        IGenericClient clientPatient = mock(IGenericClient.class, new ReturnsDeepStubs());
        Bundle bundlePatient = new Bundle();
        bundlePatient.addEntry(new Bundle.BundleEntryComponent().setResource(new Patient()));
        IUntypedQuery<IBaseBundle> mockClientPatient = client.search();
        IQuery<IBaseBundle> resourcePatient = mockClient.forResource(Patient.class);

        //When
        when(clientPatient.search()).thenReturn((mockClientPatient));
        when(mockClient.forResource(Patient.class)).thenReturn(resourcePatient);
        when(resourcePatient.where(any(ICriterion.class))).thenReturn(resourcePatient);
        when(resourcePatient.returnBundle(any(Class.class)).execute()).thenReturn(bundlePatient);
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.DIARRHOEA,
                Constants.DIARRHOEA)).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.FEVER,
                Constants.FEVER)).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.COUGH,
                Constants.COUGH)).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.SUMMARY, null)).thenReturn(
                new Observation());
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(fhirUtils.getClient(TestConstants.URL, TestConstants.ADMIN, TestConstants.BEARER_TEST)).thenReturn(client);
        when(restApiUtil.postBatchRequest(TestConstants.URL, new HttpEntity<>(bundleDto, headers))).thenReturn(
                responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(responseEntity.getBody())).thenReturn(
                Map.of(String.valueOf(ResourceType.Encounter), List.of(TestConstants.PATIENT_ID)));
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.HAS_FEVER, Constants.FEVER)).thenReturn(
                new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.HAS_COUGH, Constants.COUGH)).thenReturn(
                new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.HAS_DIARRHOEA, Constants.DIARRHOEA)).thenReturn(
                new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.COUGH_OR_DIFFICULT_BREATHING, Constants.COUGH)).thenReturn(
                new Observation());
        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.URL);
        when(fhirAssessmentMapper.setMedicationDispense(assessmentDTO.getEncounter(), "ORSAssessmentDTO", "COMPLETED", null)).thenReturn(medicationDispense);
        when(fhirAssessmentMapper.mapDiagnosticReport(Constants.RDT_TEST, assessmentDTO,
                TestConstants.STRING_VALUE, TestConstants.URL)).thenReturn(diagnosticReport);
        doNothing().when(fhirUtils).setBundle(TestConstants.URL, TestConstants.URL, Bundle.HTTPVerb.POST, diagnosticReport, bundle, assessmentDTO.getEncounter().getProvenance());
        doNothing().when(fhirUtils).setBundle(TestConstants.URL, TestConstants.URL, Bundle.HTTPVerb.POST, medicationDispense, bundle, assessmentDTO.getEncounter().getProvenance());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.SUMMARY, Constants.SUMMARY)).thenReturn(
                new Observation());

        AssessmentDTO responseOne = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(responseOne);

        //referred false
        assessmentDTO.getEncounter().setReferred(Boolean.FALSE);
        assessmentDTO.getAssessmentDetails().getIccm().getFever().setHasFever(Boolean.FALSE);
        assessmentDTO.getAssessmentDetails().getIccm().getCough().setHasCough(Boolean.FALSE);
        assessmentDTO.getAssessmentDetails().getIccm().getDiarrhoea().setHasDiarrhoea(Boolean.FALSE);
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.SUMMARY, null)).thenReturn(
                new Observation());

        AssessmentDTO responseTwo = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(responseTwo);
        TestDataProvider.cleanUp();
    }

    /**
     * Creates new Assessment  Unit Test case
     */
    @Test
    void createAssessmentWithPatientANC() {
        TestDataProvider.init();
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTOAnc();
        Observation observation = TestDataProvider.getHeightObservation();
        assessmentDTO.setAssessmentType(Constants.ANC);
        assessmentDTO.getEncounter().setPatientReference(TestConstants.PATIENT_REFERENCE);
        assessmentDTO.setId(TestConstants.ENCOUNTER_REFERENCE);
        ReflectionTestUtils.setField(assessmentService, TestConstants.FHIR_SERVER_URL, TestConstants.URL);
        IGenericClient client = mock(IGenericClient.class, new ReturnsDeepStubs());
        Bundle bundle = new Bundle();
        bundle.setEntry(new ArrayList<>());
        String bundleDto = "";
        HttpHeaders headers = new HttpHeaders();
        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.RelatedPerson), TestDataProvider.getHouseholdData());
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        IUntypedQuery<IBaseBundle> mockClient = client.search();
        IQuery<IBaseBundle> resource = mockClient.forResource(Encounter.class);

        //When
        TestDataProvider.getStaticMock();
        when(client.search()).thenReturn((mockClient));
        when(mockClient.forResource(Encounter.class)).thenReturn(resource);
        when(resource.where(any(ICriterion.class))).thenReturn(resource);
        when(resource.returnBundle(any(Class.class)).execute()).thenReturn(bundle);

        // Mock the behavior of the client search
        IGenericClient clientPatient = mock(IGenericClient.class, new ReturnsDeepStubs());
        Bundle bundlePatient = new Bundle();
        bundlePatient.addEntry(new Bundle.BundleEntryComponent().setResource(new Patient()));
        IUntypedQuery<IBaseBundle> mockClientPatient = client.search();
        IQuery<IBaseBundle> resourcePatient = mockClient.forResource(Patient.class);

        //When
        when(clientPatient.search()).thenReturn((mockClientPatient));
        when(mockClient.forResource(Patient.class)).thenReturn(resourcePatient);
        when(resourcePatient.where(any(ICriterion.class))).thenReturn(resourcePatient);
        when(resourcePatient.returnBundle(any(Class.class)).execute()).thenReturn(bundlePatient);
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                Constants.ANC, Constants.ANC)).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.SUMMARY, null)).thenReturn(
                new Observation());
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(fhirUtils.getClient(TestConstants.URL, TestConstants.ADMIN, TestConstants.BEARER_TEST)).thenReturn(client);
        when(restApiUtil.postBatchRequest(TestConstants.URL, new HttpEntity<>(bundleDto, headers))).thenReturn(
                responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(responseEntity.getBody())).thenReturn(
                Map.of(String.valueOf(ResourceType.Encounter), List.of(TestConstants.PATIENT_ID)));
        when(fhirAssessmentMapper.createSignsObservation(assessmentDTO.getAssessmentDetails().getAnc().getAncSigns(),
                assessmentDTO.getEncounter(), Constants.SIGNS,
                assessmentDTO.getAssessmentDetails().getAnc().getOtherSigns())).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.SUMMARY, Constants.SUMMARY)).thenReturn(observation);


        AssessmentDTO responseOne = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(responseOne);
        TestDataProvider.cleanUp();
    }

    /**
     * Creates new Assessment  Unit Test case
     */
    @Test
    void createAssessmentWithPatientPNC() {
        TestDataProvider.init();
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTOPnc();
        Observation observation = TestDataProvider.getHeightObservation();
        assessmentDTO.setAssessmentType(Constants.PNC);
        assessmentDTO.getEncounter().setPatientReference(TestConstants.PATIENT_REFERENCE);
        assessmentDTO.setId(TestConstants.ENCOUNTER_REFERENCE);
        ReflectionTestUtils.setField(assessmentService, TestConstants.FHIR_SERVER_URL, TestConstants.URL);
        IGenericClient client = mock(IGenericClient.class, new ReturnsDeepStubs());
        Bundle bundle = new Bundle();
        bundle.setEntry(new ArrayList<>());
        String bundleDto = "";
        HttpHeaders headers = new HttpHeaders();
        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.RelatedPerson), TestDataProvider.getHouseholdData());
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        IUntypedQuery<IBaseBundle> mockClient = client.search();
        IQuery<IBaseBundle> resource = mockClient.forResource(Encounter.class);

        //When
        TestDataProvider.getStaticMock();
        when(client.search()).thenReturn((mockClient));
        when(mockClient.forResource(Encounter.class)).thenReturn(resource);
        when(resource.where(any(ICriterion.class))).thenReturn(resource);
        when(resource.returnBundle(any(Class.class)).execute()).thenReturn(bundle);

        // Mock the behavior of the client search
        IGenericClient clientPatient = mock(IGenericClient.class, new ReturnsDeepStubs());
        Bundle bundlePatient = new Bundle();
        bundlePatient.addEntry(new Bundle.BundleEntryComponent().setResource(new Patient()));
        IUntypedQuery<IBaseBundle> mockClientPatient = client.search();
        IQuery<IBaseBundle> resourcePatient = mockClient.forResource(Patient.class);

        //When
        when(clientPatient.search()).thenReturn((mockClientPatient));
        when(mockClient.forResource(Patient.class)).thenReturn(resourcePatient);
        when(resourcePatient.where(any(ICriterion.class))).thenReturn(resourcePatient);
        when(resourcePatient.returnBundle(any(Class.class)).execute()).thenReturn(bundlePatient);
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                Constants.PNC_NEONATE, Constants.PNC_NEONATE)).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                Constants.PNC_MOTHER, Constants.PNC_MOTHER)).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.SUMMARY, null)).thenReturn(
                new Observation());
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(fhirUtils.getClient(TestConstants.URL, TestConstants.ADMIN, TestConstants.BEARER_TEST)).thenReturn(client);
        when(restApiUtil.postBatchRequest(TestConstants.URL, new HttpEntity<>(bundleDto, headers))).thenReturn(
                responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(responseEntity.getBody())).thenReturn(
                Map.of(String.valueOf(ResourceType.Encounter), List.of(TestConstants.PATIENT_ID)));
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.SUMMARY, Constants.SUMMARY)).thenReturn(observation);


        AssessmentDTO responseOne = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(responseOne);
        TestDataProvider.cleanUp();
    }

    /**
     * Creates new Assessment  Unit Test case
     */
    @Test
    void createAssessmentWithPatientPNCChild() {
        TestDataProvider.init();
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTOPncChild();
        Observation heightObservation = TestDataProvider.getHeightObservation();
        assessmentDTO.setAssessmentType(Constants.CHILDHOOD_VISIT);
        assessmentDTO.getEncounter().setPatientReference(TestConstants.PATIENT_REFERENCE);
        assessmentDTO.setId(TestConstants.ENCOUNTER_REFERENCE);
        ReflectionTestUtils.setField(assessmentService, TestConstants.FHIR_SERVER_URL, TestConstants.URL);
        // Mock the behavior of the client search
        IGenericClient client = mock(IGenericClient.class, new ReturnsDeepStubs());
        Bundle bundle = new Bundle();
        bundle.setEntry(new ArrayList<>());
        String bundleDto = "";
        HttpHeaders headers = new HttpHeaders();
        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.RelatedPerson), TestDataProvider.getHouseholdData());
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        IUntypedQuery<IBaseBundle> mockClient = client.search();
        IQuery<IBaseBundle> resource = mockClient.forResource(Encounter.class);

        assessmentDTO.getEncounter().setId(TestConstants.TWO_STR);
        assessmentDTO.getEncounter().setMemberId(TestConstants.TWO_STR);
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId(TestConstants.TWO_STR);
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setDateOfBirth(new Date());
        PregnancyInfo pregnancyInfo = TestDataProvider.getPregnancyInfo();

        Observation observation = new Observation();

        //When
        TestDataProvider.getStaticMock();
        when(patientService.getPatientVitals(requestDTO)).thenReturn(pregnancyInfo);
        when(fhirAssessmentMapper.createEncounter(assessmentDTO.getEncounter(), bundle, assessmentDTO.getAssessmentType(), null)).thenReturn(TestConstants.TWO_STR);
        doNothing().when(patientService).setPatientReferenceInEncounterDetails(assessmentDTO.getEncounter(), bundle);
        when(householdService.getHouseholdMemberById(assessmentDTO.getEncounter().getMemberId())).thenReturn(householdMemberDTO);
        when(client.search()).thenReturn((mockClient));
        when(mockClient.forResource(Encounter.class)).thenReturn(resource);
        when(resource.where(any(ICriterion.class))).thenReturn(resource);
        when(resource.returnBundle(any(Class.class)).execute()).thenReturn(bundle);

        // Mock the behavior of the client search
        IGenericClient clientPatient = mock(IGenericClient.class, new ReturnsDeepStubs());
        Bundle bundlePatient = new Bundle();
        bundlePatient.addEntry(new Bundle.BundleEntryComponent().setResource(new Patient()));
        IUntypedQuery<IBaseBundle> mockClientPatient = client.search();
        IQuery<IBaseBundle> resourcePatient = mockClient.forResource(Patient.class);

        //When
        when(clientPatient.search()).thenReturn((mockClientPatient));
        when(mockClient.forResource(Patient.class)).thenReturn(resourcePatient);
        when(resourcePatient.where(any(ICriterion.class))).thenReturn(resourcePatient);
        when(resourcePatient.returnBundle(any(Class.class)).execute()).thenReturn(bundlePatient);
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                Constants.CHILDHOOD_VISIT, Constants.CHILDHOOD_VISIT)).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                Constants.PNC_MOTHER, Constants.PNC_MOTHER)).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.SUMMARY, null)).thenReturn(
                new Observation());
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(fhirUtils.getClient(TestConstants.URL, TestConstants.ADMIN, TestConstants.BEARER_TEST)).thenReturn(client);
        when(restApiUtil.postBatchRequest(TestConstants.URL, new HttpEntity<>(bundleDto, headers))).thenReturn(
                responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(responseEntity.getBody())).thenReturn(
                Map.of(String.valueOf(ResourceType.Encounter), List.of(TestConstants.PATIENT_ID)));
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                Constants.CHILDHOOD, Constants.CHILDHOOD)).thenReturn(observation);
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.SUMMARY, Constants.SUMMARY)).thenReturn(heightObservation);


        AssessmentDTO responseOne = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(responseOne);
        TestDataProvider.cleanUp();
    }

    /**
     * Creates new Assessment  Unit Test case
     */
    @Test
    void createOtherAssessment() {
        TestDataProvider.init();
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTOOther();
        Observation observation = TestDataProvider.getHeightObservation();
        assessmentDTO.getEncounter().setPatientReference(Constants.OTHER_SYMPTOMS);
        assessmentDTO.setAssessmentType(Constants.OTHER_SYMPTOMS);
        assessmentDTO.setId(TestConstants.ENCOUNTER_REFERENCE);
        ReflectionTestUtils.setField(assessmentService, TestConstants.FHIR_SERVER_URL, TestConstants.URL);
        // Mock the behavior of the client search
        IGenericClient client = mock(IGenericClient.class, new ReturnsDeepStubs());
        Bundle bundle = new Bundle();
        bundle.setEntry(new ArrayList<>());
        String bundleDto = "";
        HttpHeaders headers = new HttpHeaders();
        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.RelatedPerson), TestDataProvider.getHouseholdData());
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        IUntypedQuery<IBaseBundle> mockClient = client.search();
        IQuery<RelatedPerson> resource = mockClient.forResource(any(Class.class));

        assessmentDTO.getEncounter().setId(TestConstants.TWO_STR);
        assessmentDTO.getEncounter().setMemberId(TestConstants.TWO_STR);
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId(TestConstants.TWO_STR);
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setDateOfBirth(new Date());
        PregnancyInfo pregnancyInfo = TestDataProvider.getPregnancyInfo();

        DiagnosticReport diagnosticReport = new DiagnosticReport();
        MedicationDispense medicationDispense = new MedicationDispense();
        medicationDispense.getMedicationCodeableConcept().setText("ACTAssessmentDTO");
        medicationDispense.getMedicationCodeableConcept().setCoding(List.of(new Coding().setCode("ORSAssessmentDTO")));
        medicationDispense.setStatus(MedicationDispense.MedicationDispenseStatus.COMPLETED);

        //When
        TestDataProvider.getStaticMock();
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.SUMMARY, Constants.SUMMARY)).thenReturn(observation);
        when(patientService.getPatientVitals(requestDTO)).thenReturn(pregnancyInfo);
        when(fhirAssessmentMapper.createEncounter(assessmentDTO.getEncounter(), bundle, assessmentDTO.getAssessmentType(), null)).thenReturn(TestConstants.TWO_STR);
        doNothing().when(patientService).setPatientReferenceInEncounterDetails(assessmentDTO.getEncounter(), bundle);
        when(householdService.getHouseholdMemberById(assessmentDTO.getEncounter().getMemberId())).thenReturn(householdMemberDTO);
        when(client.search()).thenReturn((mockClient));
        when(mockClient.forResource(any(Class.class))).thenReturn(resource);
        when(resource.where(any(ICriterion.class))).thenReturn(resource);
        when(resource.returnBundle(any(Class.class)).execute()).thenReturn(bundle);
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.DIARRHOEA,
                Constants.DIARRHOEA)).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.FEVER,
                Constants.FEVER)).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.COUGH,
                Constants.COUGH)).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.SUMMARY, null)).thenReturn(
                new Observation());
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(fhirUtils.getClient(TestConstants.URL, TestConstants.ADMIN, TestConstants.BEARER_TEST)).thenReturn(client);
        when(restApiUtil.postBatchRequest(TestConstants.URL, new HttpEntity<>(bundleDto, headers))).thenReturn(
                responseEntity);
        when(fhirUtils.getFhirIdsFromResponse(responseEntity.getBody())).thenReturn(
                Map.of(String.valueOf(ResourceType.Encounter), List.of(TestConstants.PATIENT_ID)));
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.HAS_FEVER, Constants.FEVER)).thenReturn(
                new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.HAS_COUGH, Constants.COUGH)).thenReturn(
                new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.HAS_DIARRHOEA, Constants.DIARRHOEA)).thenReturn(
                new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.COUGH_OR_DIFFICULT_BREATHING, Constants.COUGH)).thenReturn(
                new Observation());
        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.URL);
        when(fhirAssessmentMapper.setMedicationDispense(assessmentDTO.getEncounter(), "ORSAssessmentDTO", "COMPLETED", null)).thenReturn(medicationDispense);
        when(fhirAssessmentMapper.mapDiagnosticReport(Constants.RDT_TEST, assessmentDTO,
                TestConstants.STRING_VALUE, TestConstants.URL)).thenReturn(diagnosticReport);
        doNothing().when(fhirUtils).setBundle(TestConstants.URL, TestConstants.URL, Bundle.HTTPVerb.POST, diagnosticReport, bundle, assessmentDTO.getEncounter().getProvenance());
        doNothing().when(fhirUtils).setBundle(TestConstants.URL, TestConstants.URL, Bundle.HTTPVerb.POST, medicationDispense, bundle, assessmentDTO.getEncounter().getProvenance());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.SUMMARY, Constants.SUMMARY)).thenReturn(
                new Observation());

        AssessmentDTO responseOne = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(responseOne);

        //referred false
        assessmentDTO.getEncounter().setReferred(Boolean.FALSE);
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.DIARRHOEA,
                Constants.DIARRHOEA)).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.FEVER,
                Constants.FEVER)).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.COUGH,
                Constants.COUGH)).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.SUMMARY, null)).thenReturn(
                new Observation());

        AssessmentDTO responseTwo = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(responseTwo);

        assessmentDTO.getAssessmentDetails().getOtherSymptoms().getFever().setHasFever(Boolean.FALSE);
        assessmentDTO.getAssessmentDetails().getOtherSymptoms().setSignsAndSymptoms(null);
        AssessmentDTO responseValues = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(responseValues);

        assessmentDTO.getAssessmentDetails().getOtherSymptoms().getFever().setHasFever(Boolean.FALSE);
        responseValues = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(responseValues);

        assessmentDTO.getAssessmentDetails().setOtherSymptoms(null);
        responseValues = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(responseValues);

        assessmentDTO.setAssessmentType(Constants.ICCM);
        assessmentDTO.getAssessmentDetails().setIccm(null);
        responseValues = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(responseValues);

        assessmentDTO.setAssessmentType(Constants.ANC);
        assessmentDTO.getAssessmentDetails().setAnc(null);
        responseValues = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(responseValues);

        assessmentDTO.setAssessmentType(Constants.PNC);
        assessmentDTO.getAssessmentDetails().setPncMother(null);
        assessmentDTO.getAssessmentDetails().setPncNeonatal(null);
        responseValues = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(responseValues);

        assessmentDTO.setAssessmentType(Constants.CHILDHOOD_VISIT);
        assessmentDTO.getAssessmentDetails().setPncChild(null);
        responseValues = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(responseValues);

        TestDataProvider.cleanUp();
    }

}
