package com.mdtlabs.coreplatform.fhirmapper.assessment.service;

import java.util.ArrayList;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.gclient.ICriterion;
import ca.uhn.fhir.rest.gclient.IQuery;
import ca.uhn.fhir.rest.gclient.IUntypedQuery;
import org.hl7.fhir.instance.model.api.IBaseBundle;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.RelatedPerson;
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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.fhirmapper.Assessment.service.impl.AssessmentServiceImpl;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.household.service.HouseholdService;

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
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setPatientReference(TestConstants.PATIENT_REFERENCE);
        assessmentDTO.setId(TestConstants.ENCOUNTER_REFERENCE);
        ResponseEntity<FhirResponseDTO> response =  new ResponseEntity<>(new FhirResponseDTO(), HttpStatus.OK);
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        ReflectionTestUtils.setField(assessmentService, TestConstants.FHIR_SERVER_URL, TestConstants.URL);
        // Mock the behavior of the client search
        IGenericClient client = mock(IGenericClient.class, new ReturnsDeepStubs());
        Bundle bundle = new Bundle();
        bundle.setEntry(new ArrayList<>());
        String bundleDto = new String();
        HttpHeaders headers = new HttpHeaders();
        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                Constants.FHIR_RESOURCE_RELATED_PERSON,
                TestDataProvider.getHouseholdData());
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        IUntypedQuery<IBaseBundle> mockClient = client.search();
        IQuery<RelatedPerson> resource = mockClient.forResource(any(Class.class));

        //When
        when(client.search()).thenReturn((mockClient));
        when(mockClient.forResource(any(Class.class))).thenReturn(resource);
        when(resource.where(any(ICriterion.class))).thenReturn(resource);
        when(resource.returnBundle(any(Class.class)).execute()).thenReturn(bundle);
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                Constants.DIARRHOEA, Constants.DIARRHOEA, assessmentDTO.getCodes())).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.FEVER,
                Constants.FEVER, assessmentDTO.getCodes())).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.COUGH,
                Constants.COUGH, assessmentDTO.getCodes())).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                Constants.SUMMARY, null, assessmentDTO.getCodes())).thenReturn(new Observation());
        when(householdService.getHouseholdMemberByPatientId(assessmentDTO.getPatientId())).thenReturn(TestDataProvider.getHouseHoldMember());
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(fhirUtils.getClient(TestConstants.URL, TestConstants.ADMIN, TestConstants.BEARER_TEST)).thenReturn(client);
        when(restApiUtil.postBatchRequest(TestConstants.URL, new HttpEntity<>(bundleDto, headers))).thenReturn(
                responseEntity);

       AssessmentDTO responseOne = assessmentService.createAssessment(assessmentDTO);
       Assertions.assertNotNull(responseOne);

        //referred false
        assessmentDTO.setReferred(Boolean.FALSE);
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                Constants.DIARRHOEA, Constants.DIARRHOEA, assessmentDTO.getCodes())).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.FEVER,
                Constants.FEVER, assessmentDTO.getCodes())).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.COUGH,
                Constants.COUGH, assessmentDTO.getCodes())).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                Constants.SUMMARY, null, assessmentDTO.getCodes())).thenReturn(new Observation());

        AssessmentDTO responseTwo = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(responseTwo);
        TestDataProvider.cleanUp();
    }

    /**
     * Creates new Assessment  Unit Test case
     */
    @Test
    void createAssessmentWithPatient() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.setPatientReference(TestConstants.PATIENT_REFERENCE);
        assessmentDTO.setId(TestConstants.ENCOUNTER_REFERENCE);
        ResponseEntity<FhirResponseDTO> response =  new ResponseEntity<>(new FhirResponseDTO(), HttpStatus.OK);
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        ReflectionTestUtils.setField(assessmentService, TestConstants.FHIR_SERVER_URL, TestConstants.URL);
        // Mock the behavior of the client search
        IGenericClient client = mock(IGenericClient.class, new ReturnsDeepStubs());
        Bundle bundle = new Bundle();
        bundle.setEntry(new ArrayList<>());
        String bundleDto = new String();
        HttpHeaders headers = new HttpHeaders();
        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                Constants.FHIR_RESOURCE_RELATED_PERSON,
                TestDataProvider.getHouseholdData());
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        IUntypedQuery<IBaseBundle> mockClient = client.search();
        IQuery<IBaseBundle> resource = mockClient.forResource(Encounter.class);
        assessmentDTO.getAssessmentDetails().getIccm().getDiarrhoea().setDiarrhoeaSigns(null);
        assessmentDTO.getAssessmentDetails().getIccm().getDiarrhoea().setOrsDispensedStatus(TestConstants.COUNTRY);
        assessmentDTO.getAssessmentDetails().getIccm().getFever().setAct(TestConstants.COUNTRY);
        assessmentDTO.getAssessmentDetails().getIccm().getFever().setRdtTest(TestConstants.COUNTRY);
        assessmentDTO.getAssessmentDetails().getIccm().getCough().setAmoxicillin(TestConstants.COUNTRY);

        //When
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
                Constants.DIARRHOEA, Constants.DIARRHOEA, assessmentDTO.getCodes())).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.FEVER,
                Constants.FEVER, assessmentDTO.getCodes())).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(), Constants.COUGH,
                Constants.COUGH, assessmentDTO.getCodes())).thenReturn(new Observation());
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                Constants.SUMMARY, null, assessmentDTO.getCodes())).thenReturn(new Observation());
        when(householdService.getHouseholdMemberByPatientId(assessmentDTO.getPatientId())).thenReturn(TestDataProvider.getHouseHoldMember());
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(fhirUtils.getClient(TestConstants.URL, TestConstants.ADMIN, TestConstants.BEARER_TEST)).thenReturn(client);
        when(restApiUtil.postBatchRequest(TestConstants.URL, new HttpEntity<>(bundleDto, headers))).thenReturn(
                responseEntity);

        AssessmentDTO responseOne = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(responseOne);

        //referred false
        assessmentDTO.setReferred(Boolean.FALSE);
        assessmentDTO.getAssessmentDetails().getIccm().getFever().setHasFever(Boolean.FALSE);
        assessmentDTO.getAssessmentDetails().getIccm().getCough().setHasCough(Boolean.FALSE);
        assessmentDTO.getAssessmentDetails().getIccm().getDiarrhoea().setHasDiarrhoea(Boolean.FALSE);
        when(fhirAssessmentMapper.setObservation(assessmentDTO.getEncounter(),
                Constants.SUMMARY, null, assessmentDTO.getCodes())).thenReturn(new Observation());

        AssessmentDTO responseTwo = assessmentService.createAssessment(assessmentDTO);
        Assertions.assertNotNull(responseTwo);

        TestDataProvider.cleanUp();
    }

}
