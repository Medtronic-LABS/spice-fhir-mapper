package com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.gclient.ICriterion;
import ca.uhn.fhir.rest.gclient.IQuery;
import ca.uhn.fhir.rest.gclient.IUntypedQuery;
import org.hl7.fhir.instance.model.api.IBaseBundle;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Group;
import org.hl7.fhir.r4.model.Observation;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewPregnancyDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewPregnancySummaryDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ObservationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MedicalReviewPregnancyANCServiceImplTest {

    @InjectMocks
    private MedicalReviewPregnancyANCServiceImpl medicalReviewPregnancyANCService;

    @Mock
    private FhirAssessmentMapper fhirAssessmentMapper;

    @Mock
    private FhirUtils fhirUtils;

    @Mock
    private RestApiUtil restApiUtil;

    @Mock
    private PatientService patientService;

    @Test
    void createValueObservation() {
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(new FhirResponseDTO(), HttpStatus.OK);
        when(restApiUtil.postBatchRequest(null, null)).thenReturn(responseEntity);
        Map<String, List<String>> mapValue = new HashMap<>();
        mapValue.put(String.valueOf(ResourceType.Encounter), List.of(TestConstants.PATIENT_ID));
        mapValue.put(String.valueOf(ResourceType.Patient), List.of(TestConstants.PATIENT_ID));
        when(fhirUtils.getFhirIdsFromResponse(responseEntity.getBody())).thenReturn(mapValue);
        ObservationDTO response = medicalReviewPregnancyANCService.createValueObservation(
                TestDataProvider.getObservationDTO());
        assertNotNull(response);
    }

    @Test
    void getPatientWeight() {
        RequestDTO requestDTO = new RequestDTO();
        Observation observation = new Observation();
        observation.getCode().setText(Constants.WEIGHT);
        List<String> types = new ArrayList<>();
        types.add(requestDTO.getType());
        observation.getValueQuantity().setValue(Constants.ONE);
        Bundle bundle = new Bundle().addEntry(new Bundle.BundleEntryComponent());
        when(fhirAssessmentMapper.getPatientBasicDetails(requestDTO.getMemberId(), types)).thenReturn(
                bundle);
        Map<String, Double> response = medicalReviewPregnancyANCService.getPatientWeight(requestDTO);
        assertNotNull(response);

        when(fhirAssessmentMapper.getPatientBasicDetails(requestDTO.getMemberId(), types)).thenReturn(
                new Bundle());
        response = medicalReviewPregnancyANCService.getPatientWeight(requestDTO);
        assertNotNull(response);
    }

    @Test
    void getPatientBp() {
        RequestDTO requestDTO = new RequestDTO();
        Observation observation = new Observation();
        List<String> types = new ArrayList<>();
        types.add(requestDTO.getType());
        Observation.ObservationComponentComponent observationComponentComponent = new Observation.ObservationComponentComponent();
        observationComponentComponent.getCode().setText(Constants.BP);
        observationComponentComponent.getValueQuantity().setValue(Constants.ONE);
        observation.addComponent(observationComponentComponent);
        Bundle bundle = new Bundle().addEntry(new Bundle.BundleEntryComponent());
        when(fhirAssessmentMapper.getPatientBasicDetails(requestDTO.getMemberId(), types)).thenReturn(
                bundle);
        Map<String, Double> response = medicalReviewPregnancyANCService.getPatientBp(requestDTO);
        assertNotNull(response);

        when(fhirAssessmentMapper.getPatientBasicDetails(requestDTO.getMemberId(), types)).thenReturn(
                new Bundle());
        response = medicalReviewPregnancyANCService.getPatientBp(requestDTO);
        assertNotNull(response);
    }

    @Test
    void createMedicalReview() {
        MedicalReviewPregnancyDTO medicalReviewPregnancyDTO = TestDataProvider.createWithTestValuesAnc();
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(new FhirResponseDTO(), HttpStatus.OK);
        EncounterDetailsDTO encounterDetailsDTO = medicalReviewPregnancyDTO.getEncounter();
        medicalReviewPregnancyDTO.getEncounter().setPatientReference(null);
        when(patientService.createPatient(encounterDetailsDTO.getPatientId(), new Bundle(),
                encounterDetailsDTO.getProvenance())).thenReturn(Map.of(String.valueOf(ResourceType.Patient), ""));
        when(restApiUtil.postBatchRequest(null, null)).thenReturn(responseEntity);
        when(fhirAssessmentMapper.setObservation(medicalReviewPregnancyDTO.getEncounter(),
                Constants.PREGNANCY_ANC_MEDICAL_REVIEW, Constants.PREGNANCY_ANC_MEDICAL_REVIEW)).thenReturn(
                new Observation());
        when(fhirAssessmentMapper.createSignsObservation(medicalReviewPregnancyDTO.getPresentingComplaints(),
                medicalReviewPregnancyDTO.getEncounter().getPatientReference(), medicalReviewPregnancyDTO.getId(),
                Constants.PRESENTING_COMPLAINTS, medicalReviewPregnancyDTO.getPresentingComplaintsNotes())).thenReturn(
                new Observation());
        when(fhirAssessmentMapper.createSignsObservation(medicalReviewPregnancyDTO.getObstetricExaminations(),
                medicalReviewPregnancyDTO.getEncounter().getPatientReference(), medicalReviewPregnancyDTO.getId(),
                Constants.OBSTETRIC_EXAMINATION, medicalReviewPregnancyDTO.getObstetricExaminationNotes())).thenReturn(
                new Observation());
        Map<String, String> response = medicalReviewPregnancyANCService.createMedicalReview(
                medicalReviewPregnancyDTO);
        assertNotNull(response);
    }

    @Test
    void getPregnancyMedicalReviewDetails() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(medicalReviewPregnancyANCService, TestConstants.FHIR_SERVER_URL,
                TestConstants.URL);
        // Mock the behavior of the client search
        IGenericClient client = mock(IGenericClient.class, new ReturnsDeepStubs());
        Bundle bundle = new Bundle();
        Group group = new Group();
        Encounter encounter = new Encounter();
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
                .setValue(TestConstants.URL);
        Observation observationPresentingComplaints = new Observation();
        observationPresentingComplaints.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.PRESENTING_COMPLAINTS);
        Observation.ObservationComponentComponent comPc = new Observation.ObservationComponentComponent();
        comPc.getCode().setText(Constants.CLINICAL_NOTES);
        comPc.getValueCodeableConcept().setText(Constants.CLINICAL_NOTES);
        observationPresentingComplaints.addComponent(comPc);

        Observation observationSe = new Observation();
        observationSe.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.OBSTETRIC_EXAMINATION);
        Observation.ObservationComponentComponent coms = new Observation.ObservationComponentComponent();
        coms.getCode().setText(Constants.CLINICAL_NOTES);
        coms.getValueCodeableConcept().setText(Constants.CLINICAL_NOTES);
        observationSe.addComponent(coms);


        Observation observationAF = new Observation();
        observationAF.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.PREGNANCY_ANC_MEDICAL_REVIEW);
        Observation.ObservationComponentComponent com = new Observation.ObservationComponentComponent();
        com.getCode().setText(Constants.BMI);
        com.getValueQuantity().setValue(Constants.ONE);
        observationAF.addComponent(com);

        Observation.ObservationComponentComponent comF = new Observation.ObservationComponentComponent();
        comF.getCode().setText(Constants.FUNDAL_HEIGHT);
        comF.getValueQuantity().setValue(Constants.ONE);
        observationAF.addComponent(comF);

        Observation.ObservationComponentComponent comN = new Observation.ObservationComponentComponent();
        comN.getCode().setText(Constants.CLINICAL_NOTES);
        comN.getValueCodeableConcept().setText(Constants.CLINICAL_NOTES);
        observationAF.addComponent(comN);

        Observation.ObservationComponentComponent comC = new Observation.ObservationComponentComponent();
        comC.getCode().setText(Constants.FETAL_HEART_RATE);
        comC.getValueQuantity().setValue(Constants.ONE);
        observationAF.addComponent(comC);

        Observation.ObservationComponentComponent comT = new Observation.ObservationComponentComponent();
        comT.getCode().setText(Constants.NO);
        comT.getValueCodeableConcept().setText(Constants.CLINICAL_NOTES);
        observationAF.addComponent(comT);

        bundle.setEntry(List.of(new Bundle.BundleEntryComponent().setResource(observationAF),
                new Bundle.BundleEntryComponent().setResource(observationSe),
                new Bundle.BundleEntryComponent().setResource(observationPresentingComplaints),
                new Bundle.BundleEntryComponent().setResource(new Observation()),
                new Bundle.BundleEntryComponent().setResource(new Encounter()),
                new Bundle.BundleEntryComponent().setResource(encounter)));
        IUntypedQuery<IBaseBundle> mockClient = client.search();
        IQuery<IBaseBundle> resource = mockClient.byUrl(TestConstants.FHIR_SERVER_URL);
        when(client.search()).thenReturn((mockClient));
        when(mockClient.byUrl(any())).thenReturn(resource);
        when(resource.returnBundle(any(Class.class)).execute()).thenReturn(bundle);

        Bundle bundlePerson = new Bundle();
        bundlePerson.setEntry(List.of(new Bundle.BundleEntryComponent().setResource(new RelatedPerson())));
        IUntypedQuery<IBaseBundle> mockClientPerson = client.search();
        IQuery<IBaseBundle> resourcePerson = mockClient.byUrl(TestConstants.FHIR_SERVER_URL);
        when(client.search()).thenReturn((mockClientPerson));
        when(mockClientPerson.forResource(any(Class.class))).thenReturn(resourcePerson);
        when(resourcePerson.count(0)).thenReturn(resourcePerson);
        when(resourcePerson.revInclude(any())).thenReturn(resourcePerson);
        when(fhirUtils.getClient(TestConstants.URL, TestConstants.ADMIN, TestConstants.BEARER_TEST)).thenReturn(client);
        when(resourcePerson.where(any(ICriterion.class))).thenReturn(resourcePerson);
        when(resourcePerson.returnBundle(any(Class.class)).execute()).thenReturn(bundle);
        when(fhirUtils.getClient(TestConstants.URL, TestConstants.ADMIN, TestConstants.BEARER_TEST)).thenReturn(client);
        MedicalReviewPregnancySummaryDetailsDTO response =
                medicalReviewPregnancyANCService.getPregnancyMedicalReviewDetails(TestConstants.UNIQUE_ID);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }
}