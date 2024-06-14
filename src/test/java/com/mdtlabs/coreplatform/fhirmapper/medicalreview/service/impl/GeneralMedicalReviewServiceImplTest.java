package com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.gclient.ICriterion;
import ca.uhn.fhir.rest.gclient.IQuery;
import ca.uhn.fhir.rest.gclient.IUntypedQuery;
import org.hl7.fhir.instance.model.api.IBaseBundle;
import org.hl7.fhir.r4.model.Annotation;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.MetaCodeDetails;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewSummaryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewSummaryDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;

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

    @Test
    void createGeneralMedicalReview() {
        //given
        GeneralMedicalReviewDTO generalMedicalReviewDTO = new GeneralMedicalReviewDTO();
        generalMedicalReviewDTO.getEncounter().setPatientReference(TestConstants.NAME);
        generalMedicalReviewDTO.setClinicalNotes(TestConstants.NAME);
        String uuid = TestConstants.UNIQUE_ID;
        Map<String, MetaCodeDetails> map = new HashMap<>();
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId(TestConstants.NAME);
        provenanceDTO.setOrganizationId(TestConstants.NAME);
        EncounterDetailsDTO encounterDetailsDTO = new EncounterDetailsDTO();
        encounterDetailsDTO.setId(TestConstants.NAME);
        encounterDetailsDTO.setStartTime(new Date());
        encounterDetailsDTO.setEndTime(new Date());
        encounterDetailsDTO.setVisitNumber(TestConstants.TEN);
        encounterDetailsDTO.setProvenance(provenanceDTO);
        encounterDetailsDTO.setPatientReference(TestConstants.NAME);
        encounterDetailsDTO.setMemberId(TestConstants.NAME);
        encounterDetailsDTO.setHouseholdId(TestConstants.NAME);
        generalMedicalReviewDTO.setEncounter(encounterDetailsDTO);
        Encounter encounter = new Encounter();
        Observation observation = new Observation();
        List<Observation.ObservationComponentComponent> theComponent = new ArrayList<>();
        observation.setComponent(theComponent);
        //when
        when(fhirUtils.initiateCodesMap()).thenReturn(map);
        ReflectionTestUtils.setField(generalMedicalReviewService, TestConstants.FHIR_SERVER_URL, TestConstants.URL);
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(new FhirResponseDTO(), HttpStatus.OK);
        when(fhirUtils.getUniqueId()).thenReturn(uuid);
        when(fhirAssessmentMapper.setEncounter(encounter, generalMedicalReviewDTO.getEncounter(),
                Constants.ABOVE_5_GENERAL_MEDICAL_REVIEW, Boolean.TRUE)).thenReturn(encounter);
        when(fhirAssessmentMapper.setObservation(encounterDetailsDTO, Constants.ABOVE_5_GENERAL_MEDICAL_REVIEW,
                Constants.ABOVE_5_GENERAL_MEDICAL_REVIEW)).thenReturn(observation);
        when(fhirAssessmentMapper.createObservationComponent(generalMedicalReviewDTO.getClinicalNotes())).thenReturn(
                new Observation.ObservationComponentComponent());
        when(restApiUtil.postBatchRequest(TestConstants.URL, null)).thenReturn(responseEntity);
        Map<String, List<String>> mapValue = new HashMap<>();
        mapValue.put(String.valueOf(ResourceType.Encounter), List.of(TestConstants.PATIENT_ID));
        mapValue.put(String.valueOf(ResourceType.Patient), List.of(TestConstants.PATIENT_ID));
        when(fhirUtils.getFhirIdsFromResponse(responseEntity.getBody())).thenReturn(mapValue);
        //then
        Map<String, String> response = generalMedicalReviewService.createGeneralMedicalReview(
                generalMedicalReviewDTO);
        Assertions.assertNotNull(response);

        Map<String, List<String>> mapValueTwo = new HashMap<>();
        when(fhirUtils.getFhirIdsFromResponse(responseEntity.getBody())).thenReturn(mapValueTwo);
        //then
        response = generalMedicalReviewService.createGeneralMedicalReview(generalMedicalReviewDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getGeneralMedicalReviewDetails() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(generalMedicalReviewService, TestConstants.FHIR_SERVER_URL, TestConstants.URL);
        // Mock the behavior of the client search
        IGenericClient client = mock(IGenericClient.class, new ReturnsDeepStubs());
        Bundle bundle = new Bundle();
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
        observationPresentingComplaints.addNote(new Annotation().setText(Constants.CLINICAL_NOTES));

        Observation observationSe = new Observation();
        observationSe.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.SYSTEMIC_EXAMINATIONS);
        Observation.ObservationComponentComponent coms = new Observation.ObservationComponentComponent();
        coms.getCode().setText(Constants.CLINICAL_NOTES);
        coms.getValueCodeableConcept().setText(Constants.CLINICAL_NOTES);
        observationSe.addComponent(coms);
        observationSe.addNote(new Annotation().setText(Constants.CLINICAL_NOTES));


        Observation observationAF = new Observation();
        observationAF.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.ABOVE_5_GENERAL_MEDICAL_REVIEW);
        Observation.ObservationComponentComponent com = new Observation.ObservationComponentComponent();
        com.getCode().setText(Constants.CLINICAL_NOTES);
        com.getValueCodeableConcept().setText(Constants.CLINICAL_NOTES);
        observationAF.addComponent(com);
        observationAF.addNote(new Annotation().setText(Constants.CLINICAL_NOTES));

        bundle.setEntry(List.of(new Bundle.BundleEntryComponent().setResource(observationAF),
                new Bundle.BundleEntryComponent().setResource(observationSe),
                new Bundle.BundleEntryComponent().setResource(observationPresentingComplaints),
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

        //then
        GeneralMedicalReviewSummaryDetailsDTO response = generalMedicalReviewService.getGeneralMedicalReviewDetails(
                TestConstants.PATIENT_ID, TestConstants.PATIENT_ID);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void getGeneralMedicalReviewDetailsWithOutNote() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(generalMedicalReviewService, TestConstants.FHIR_SERVER_URL, TestConstants.URL);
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
                .setValue(Constants.SYSTEMIC_EXAMINATIONS);
        Observation.ObservationComponentComponent coms = new Observation.ObservationComponentComponent();
        coms.getCode().setText(Constants.CLINICAL_NOTES);
        coms.getValueCodeableConcept().setText(Constants.CLINICAL_NOTES);
        observationSe.addComponent(coms);


        Observation observationAF = new Observation();
        observationAF.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.ABOVE_5_GENERAL_MEDICAL_REVIEW);
        Observation.ObservationComponentComponent com = new Observation.ObservationComponentComponent();
        observationAF.addComponent(com);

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
        GeneralMedicalReviewSummaryDetailsDTO response = generalMedicalReviewService.getGeneralMedicalReviewDetails(
                TestConstants.PATIENT_ID, TestConstants.PATIENT_REFERENCE);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void saveSummaryDetails() {
        //given
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(generalMedicalReviewService, TestConstants.FHIR_SERVER_URL, TestConstants.URL);
        // Mock the behavior of the client search
        IGenericClient client = mock(IGenericClient.class, new ReturnsDeepStubs());
        Bundle bundle = new Bundle();
        Group group = new Group();
        bundle.setEntry(List.of(new Bundle.BundleEntryComponent().setResource(group),
                new Bundle.BundleEntryComponent().setResource(new Encounter())));
        IUntypedQuery<IBaseBundle> mockClient = client.search();
        IQuery<IBaseBundle> resource = mockClient.byUrl(TestConstants.FHIR_SERVER_URL);
        when(client.search()).thenReturn((mockClient));
        when(mockClient.byUrl(any())).thenReturn(resource);
        when(resource.returnBundle(any(Class.class)).execute()).thenReturn(bundle);

        Bundle bundlePerson = new Bundle();
        bundlePerson.setEntry(List.of(new Bundle.BundleEntryComponent().setResource(new Encounter())));
        IUntypedQuery<IBaseBundle> mockClientPerson = client.search();
        IQuery<IBaseBundle> resourcePerson = mockClient.byUrl(TestConstants.FHIR_SERVER_URL);
        when(client.search()).thenReturn((mockClientPerson));
        when(mockClientPerson.forResource(any(Class.class))).thenReturn(resourcePerson);
        when(resourcePerson.count(0)).thenReturn(resourcePerson);
        when(resourcePerson.where(any(ICriterion.class))).thenReturn(resourcePerson);
        when(resourcePerson.returnBundle(any(Class.class)).execute()).thenReturn(bundle);
        when(fhirUtils.getClient(TestConstants.URL, TestConstants.ADMIN, TestConstants.BEARER_TEST)).thenReturn(client);
        GeneralMedicalReviewSummaryDTO generalMedicalReviewSummaryDTO = new GeneralMedicalReviewSummaryDTO();
        generalMedicalReviewSummaryDTO.setPatientReference("111111");
        generalMedicalReviewSummaryDTO.setCost(TestConstants.URL);
        generalMedicalReviewSummaryDTO.setMedicalSupplies(List.of(TestConstants.FHIR_SERVER_URL));
        generalMedicalReviewSummaryDTO.setNextVisitDate(new Date());
        generalMedicalReviewSummaryDTO.setPatientStatus(TestConstants.URL);

        //then
        GeneralMedicalReviewSummaryDTO reviewSummaryDTO = generalMedicalReviewService.saveSummaryDetails(
                generalMedicalReviewSummaryDTO);
        Assertions.assertNotNull(reviewSummaryDTO);
        TestDataProvider.cleanUp();
    }
}