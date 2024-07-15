package com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.impl;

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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.IccmResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.UnderFiveIccmDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirMapper;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.impl.PatientServiceImpl;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class IccmMedicalReviewServiceImplTest {

    @Mock
    PatientServiceImpl patientService;

    @InjectMocks
    IccmMedicalReviewServiceImpl iccmMedicalReviewService;

    @Mock
    FhirUtils fhirUtils;

    @Mock
    FhirMapper fhirMapper;

    @Mock
    FhirAssessmentMapper fhirAssessmentMapper;

    @Mock
    RestApiUtil restApiUtil;


    @Test
    void createMedicalReviewForUnder5years() {
        UnderFiveIccmDTO request = TestDataProvider.getUnderFiveIccmData();
        request.getEncounter().setPatientReference(null);
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(new FhirResponseDTO(), HttpStatus.OK);
        //when
        when(patientService.createPatient(request.getPatientId(), new Bundle(),
                request.getEncounter().getProvenance())).thenReturn(Map.of(String.valueOf(ResourceType.Patient), ""));
        when(fhirAssessmentMapper.createEncounter(request.getEncounter(), new Bundle(), request.getAssessmentName(),
                null)).thenReturn(TestConstants.UNIQUE_ID);
        when(fhirAssessmentMapper.setObservation(any(), any(), any())).thenReturn(new Observation());
        when(fhirAssessmentMapper.createObservationComponent(any())).thenReturn(
                new Observation.ObservationComponentComponent());
        when(restApiUtil.postBatchRequest(null, null)).thenReturn(responseEntity);
        Map<String, List<String>> mapValue = new HashMap<>();
        mapValue.put(String.valueOf(ResourceType.Encounter), List.of(TestConstants.PATIENT_ID));
        mapValue.put(String.valueOf(ResourceType.Patient), List.of(TestConstants.PATIENT_ID));
        when(fhirUtils.getFhirIdsFromResponse(responseEntity.getBody())).thenReturn(mapValue);
        Map<String, String> response = iccmMedicalReviewService.createMedicalReviewForUnder5years(request);
        Assertions.assertNotNull(response);
    }

    @Test
    void getMedicalReviewSummaryByEncounter() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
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

        IccmResponseDTO response = iccmMedicalReviewService.getMedicalReviewSummaryByEncounter(
                new MedicalReviewRequestDTO(), List.of(), null);
        Assertions.assertNotNull(response);
        TestDataProvider.cleanUp();
    }

}