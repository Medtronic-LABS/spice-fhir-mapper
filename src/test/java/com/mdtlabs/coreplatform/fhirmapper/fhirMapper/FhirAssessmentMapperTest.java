package com.mdtlabs.coreplatform.fhirmapper.fhirMapper;

import java.util.ArrayList;
import java.util.Date;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.gclient.ICriterion;
import ca.uhn.fhir.rest.gclient.IQuery;
import ca.uhn.fhir.rest.gclient.IUntypedQuery;
import org.hl7.fhir.instance.model.api.IBaseBundle;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.internal.stubbing.defaultanswers.ReturnsDeepStubs;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;

@ExtendWith(MockitoExtension.class)
class FhirAssessmentMapperTest {

    @InjectMocks
    private FhirAssessmentMapper fhirAssessmentMapper;

    @Mock
    private FhirUtils fhirUtils;

    @Test
    void setPatient() {
        //given
        Patient patient = new Patient();
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        //then
        Patient result = fhirAssessmentMapper.setPatient(patient, householdMemberDTO, TestConstants.ADMIN);
    }

    @Test
    void createEncounter1() {
        //given
        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        IGenericClient client = mock(IGenericClient.class, new ReturnsDeepStubs());
        Bundle bundle = new Bundle();
        bundle.setEntry(new ArrayList<>());
        IUntypedQuery<IBaseBundle> mockClient = client.search();
        IQuery<RelatedPerson> resource = mockClient.forResource(any(Class.class));

        //When
        when(client.search()).thenReturn((mockClient));
        when(mockClient.forResource(any(Class.class))).thenReturn(resource);
        when(resource.where(any(ICriterion.class))).thenReturn(resource);
        when(resource.returnBundle(any(Class.class)).execute()).thenReturn(bundle);
        when(fhirUtils.getClient(TestConstants.URL, TestConstants.ADMIN, TestConstants.BEARER_TEST)).thenReturn(client);
        ReflectionTestUtils.setField(fhirAssessmentMapper, TestConstants.FHIR_SERVER_URL, TestConstants.URL);


        EncounterDetailsDTO encounterDetailsDTO = TestDataProvider.getAssessmentDTO().getEncounter();
        String url = fhirAssessmentMapper.createEncounter(encounterDetailsDTO, new Bundle(), TestConstants.FHIR_SERVER_URL);
        TestDataProvider.cleanUp();
    }

    @Test
    void createObservation() {
    }

    @Test
    void testCreateObservation() {
    }

    @Test
    void addObservationToBundle() {
    }

    @Test
    void setPatientBasicDetails() {
    }

    @Test
    void setEncounter() {
    }

    @Test
    void setObservation() {
    }

    @Test
    void setValuesToObservation() {
    }

    @Test
    void setQuantityToObservation() {
    }

    @Test
    void setMedicationDispense() {
    }

    @Test
    void setMedicationRequest() {
    }

    @Test
    void createObservationComponent() {
    }

    @Test
    void testCreateObservationComponent() {
    }

    @Test
    void testCreateObservationComponent1() {
    }

    @Test
    void testCreateObservationComponent2() {
    }

    @Test
    void mapDiagnosticReport() {
    }

    @Test
    void setReferralTicket() {
    }
}