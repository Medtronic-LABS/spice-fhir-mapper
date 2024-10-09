package com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.gclient.ICriterion;
import ca.uhn.fhir.rest.gclient.IQuery;
import ca.uhn.fhir.rest.gclient.IUntypedQuery;

import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.*;
import org.hl7.fhir.instance.model.api.IBaseBundle;
import org.hl7.fhir.r4.model.*;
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
import static org.mockito.Mockito.*;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirMapper;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;


@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MedicalReviewPregnancyPNCServiceImplTest {

    @InjectMocks
    MedicalReviewPregnancyPNCServiceImpl medicalReviewPregnancyPNCService;

    @Mock
    FhirUtils fhirUtils;

    @Mock
    FhirMapper fhirMapper;

    @Mock
    FhirAssessmentMapper fhirAssessmentMapper;

    @Mock
    PatientService patientService;

    @Mock
    RestApiUtil restApiUtil;

    @Mock
    private LabourServiceImpl labourService;


    @Test
    void savePncMedicalReview() {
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

        EncounterDetailsDTO encounterDetailsDTO = TestDataProvider.getEncounterDetailsData();
        encounterDetailsDTO.setPatientId(TestConstants.PATIENT_ID);

        PncMedicalReviewDTO pncMedicalReviewDTO = new PncMedicalReviewDTO();
        PncMotherMedicalReviewDTO pncMotherMedicalReviewDTO = new PncMotherMedicalReviewDTO();
        pncMotherMedicalReviewDTO.setEncounter(TestDataProvider.getEncounterDetailsData());
        PncChildMedicalReviewDTO pncChildMedicalReviewDTO = new PncChildMedicalReviewDTO();
        pncChildMedicalReviewDTO.setEncounter(encounterDetailsDTO);

        pncMedicalReviewDTO.setPncMother(pncMotherMedicalReviewDTO);
        pncMedicalReviewDTO.setPncChild(pncChildMedicalReviewDTO);

        RequestDTO request = new RequestDTO();
        request.setMemberId(TestConstants.STRING_VALUE);

        PregnancyInfo pregnancyInfo = TestDataProvider.getPregnancyInfo();
        pregnancyInfo.setAncVisitNo(TestConstants.INT_THREE);
        pregnancyInfo.setAncMedicalReviewVisitNo(TestConstants.INT_THREE);

        String bundleDto = new String();
        HttpHeaders headers = new HttpHeaders();
        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.RelatedPerson),
                pncMotherMedicalReviewDTO);
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        responseEntity.getBody().setId(TestConstants.STRING_THREE);
        ReflectionTestUtils.setField(medicalReviewPregnancyPNCService, "fhirServerUrl", "fhirServerUrl");

        //when
        doNothing().when(patientService).setPatientReferenceInEncounterDetails(pncMedicalReviewDTO
                .getPncMother().getEncounter(), bundle);
        when(patientService.createOrUpdateMedicalReviewEncounter(pncMedicalReviewDTO.getPncMother().getId(),
                pncMedicalReviewDTO.getPncMother().getEncounter(), Constants.PNC_MOTHER_MEDICAL_REVIEW,
                null, bundle)).thenReturn(TestConstants.STRING_VALUE);
        doNothing().when(fhirAssessmentMapper).createVitalObservation(bundle, pncMedicalReviewDTO.getPncMother().getEncounter(),
                Constants.PNC_MOTHER_MEDICAL_REVIEW, pncMedicalReviewDTO.getPncMother().getEncounter().getVisitNumber(),
                pncMedicalReviewDTO.getPncMother().getEncounter().getPatientReference());
        when(fhirAssessmentMapper.setObservation(pncMedicalReviewDTO.getPncMother().getEncounter(),
                Constants.MOTHER_ALIVE, Constants.PNC_MOTHER_MEDICAL_REVIEW)).thenReturn(observation);
        doNothing().when(fhirAssessmentMapper).setValuesToObservation(observation,
                null, pncMedicalReviewDTO.getPncMother().getIsMotherAlive(), null);
        when(patientService.getPatientVitals(request)).thenReturn(pregnancyInfo);
        doNothing().when(patientService).closeAncDetails(bundle, new RequestDTO());
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(restApiUtil.postBatchRequest("fhirServerUrl", new HttpEntity<>(bundleDto, headers))).thenReturn(
                responseEntity);

        //then
        Map<String, String> response = medicalReviewPregnancyPNCService.savePncMedicalReview(pncMedicalReviewDTO);
        Assertions.assertNotNull(response);
    }

//    @Test
    void getPNCMedicalReviewDetails() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(medicalReviewPregnancyPNCService, TestConstants.FHIR_SERVER_URL,
                TestConstants.URL);
        // Mock the behavior of the client search
        IGenericClient client = mock(IGenericClient.class, new ReturnsDeepStubs());
        Bundle bundle = new Bundle();
        Encounter encounter = new Encounter();
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
                .setValue(TestConstants.URL);
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.VISIT_NUMBER_SYSTEM_URL)
                .setValue(TestConstants.ONE_STR);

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

        Observation observationPe = new Observation();
        observationPe.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.PHYSICAL_EXAMINATIONS);
        Observation.ObservationComponentComponent comPe = new Observation.ObservationComponentComponent();
        comPe.getCode().setText(Constants.CLINICAL_NOTES);
        comPe.getValueCodeableConcept().setText(Constants.CLINICAL_NOTES);
        observationPe.addComponent(comPe);
        observationPe.addNote(new Annotation().setText(Constants.CLINICAL_NOTES));

        Observation observationAF = new Observation();
        observationAF.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.PNC_MOTHER_MEDICAL_REVIEW);
        Observation.ObservationComponentComponent com = new Observation.ObservationComponentComponent();
        com.getCode().setText(Constants.CLINICAL_NOTES);
        com.getValueCodeableConcept().setText(Constants.CLINICAL_NOTES);
        observationAF.addComponent(com);

        Observation observationsfMo = new Observation();
        observationsfMo.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.PNC_MOTHER_SYSTEMIC_EXAMINATION);
        Observation.ObservationComponentComponent value = new Observation.ObservationComponentComponent();
        value.getCode().setText(Constants.BREAST_CONDITION);
        value.getValueCodeableConcept().setText(Constants.CLINICAL_NOTES);
        observationsfMo.addComponent(com);

        Observation.ObservationComponentComponent valueA = new Observation.ObservationComponentComponent();
        valueA.getCode().setText(Constants.BREAST_CONDITION_NOTES);
        valueA.getValueCodeableConcept().setText(Constants.CLINICAL_NOTES);
        observationsfMo.addComponent(valueA);

        Observation.ObservationComponentComponent valueB = new Observation.ObservationComponentComponent();
        valueB.getCode().setText(Constants.INVOLUTIONS_OF_THE_UTERUS_NOTES);
        valueB.getValueCodeableConcept().setText(Constants.CLINICAL_NOTES);
        observationsfMo.addComponent(valueB);

        Observation.ObservationComponentComponent valueC = new Observation.ObservationComponentComponent();
        valueC.getCode().setText(Constants.INVOLUTIONS_OF_THE_UTERUS);
        valueC.getValueCodeableConcept().setText(Constants.CLINICAL_NOTES);
        observationsfMo.addComponent(valueC);

        Observation.ObservationComponentComponent comMother = new Observation.ObservationComponentComponent();
        comMother.getCode().setText(Constants.MOTHER_ALIVE);
        comMother.getValueCodeableConcept().setText(Constants.CLINICAL_NOTES);
        observationAF.addComponent(comMother);
        observationAF.addNote(new Annotation().setText(Constants.CLINICAL_NOTES));

        Observation observationCF = new Observation();
        observationCF.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(Constants.PNC_CHILD_MEDICAL_REVIEW);
        Observation.ObservationComponentComponent comCf = new Observation.ObservationComponentComponent();
        comCf.getCode().setText(Constants.CLINICAL_NOTES);
        comCf.getValueCodeableConcept().setText(Constants.CLINICAL_NOTES);
        observationCF.addComponent(comCf);

        Observation.ObservationComponentComponent comChild = new Observation.ObservationComponentComponent();
        comChild.getCode().setText(Constants.MOTHER_ALIVE);
        comChild.getValueCodeableConcept().setText(Constants.CLINICAL_NOTES);
        observationCF.addComponent(comChild);
        observationCF.addNote(new Annotation().setText(Constants.CLINICAL_NOTES));
        bundle.setEntry(List.of(new Bundle.BundleEntryComponent().setResource(observationAF),
                new Bundle.BundleEntryComponent().setResource(observationSe),
                new Bundle.BundleEntryComponent().setResource(observationPresentingComplaints),
                new Bundle.BundleEntryComponent().setResource(observationPe),
                new Bundle.BundleEntryComponent().setResource(observationCF),
                new Bundle.BundleEntryComponent().setResource(observationsfMo),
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
        PncMedicalReviewDTO pncMedicalReviewDTO = medicalReviewPregnancyPNCService.getPNCMedicalReviewDetails(
                TestConstants.PATIENT_ID, TestConstants.PATIENT_ID, TestConstants.PATIENT_REFERENCE);
        Assertions.assertNotNull(pncMedicalReviewDTO);
        TestDataProvider.cleanUp();
    }

    @Test
    void createPncChild() {
        //given
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        //then
        Assertions.assertThrows(SpiceValidation.class, () -> medicalReviewPregnancyPNCService.createPncChild(householdMemberDTO));

        //given
        householdMemberDTO.setMotherPatientId(TestConstants.ONE_STR);
        householdMemberDTO.setMemberId(TestConstants.ONE_TWO_THREE);
        householdMemberDTO.setDateOfBirth(new Date());
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        EncounterDetailsDTO encounterDetailsDTO = new EncounterDetailsDTO();
        String bundleDto = new String();
        HttpHeaders headers = new HttpHeaders();
        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.RelatedPerson),
                householdMemberDTO);

        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        responseEntity.getBody().setId(TestConstants.STRING_THREE);
        ReflectionTestUtils.setField(medicalReviewPregnancyPNCService, "fhirServerUrl", "fhirServerUrl");

        //when
        when(labourService.createChild(householdMemberDTO.getHouseholdId(),
                householdMemberDTO)).thenReturn(householdMemberDTO);
        doNothing().when(fhirAssessmentMapper).createVitalObservation(bundle, encounterDetailsDTO, Constants.NEONATE_PATIENT_ID,
                householdMemberDTO.getPatientId(), householdMemberDTO.getMotherPatientId());
        doNothing().when(fhirAssessmentMapper).createVitalObservation(bundle, encounterDetailsDTO, Constants.DATE_OF_DELIVERY,
                householdMemberDTO.getDateOfBirth(),null);
        when(restApiUtil.constructRequestEntity(bundle)).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(restApiUtil.postBatchRequest("fhirServerUrl", new HttpEntity<>(bundleDto, headers))).thenReturn(
                responseEntity);

        //then
        medicalReviewPregnancyPNCService.createPncChild(householdMemberDTO);
        verify(labourService).createChild(householdMemberDTO.getHouseholdId(),
                householdMemberDTO);
    }
}