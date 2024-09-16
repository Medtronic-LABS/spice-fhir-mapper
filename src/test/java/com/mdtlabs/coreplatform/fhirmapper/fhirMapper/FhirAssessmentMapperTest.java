package com.mdtlabs.coreplatform.fhirmapper.fhirMapper;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.gclient.IQuery;
import ca.uhn.fhir.rest.gclient.IUntypedQuery;
import org.hl7.fhir.instance.model.api.IBaseBundle;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.ContactPoint;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.DiagnosticReport;
import org.hl7.fhir.r4.model.HumanName;
import org.hl7.fhir.r4.model.MedicationDispense;
import org.hl7.fhir.r4.model.MedicationRequest;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Organization;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Practitioner;
import org.hl7.fhir.r4.model.Provenance;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.Resource;
import org.hl7.fhir.r4.model.ResourceType;
import org.hl7.fhir.r4.model.ServiceRequest;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.internal.stubbing.defaultanswers.ReturnsDeepStubs;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ObservationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralTicketDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.user.service.UserService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FhirAssessmentMapperTest {

    @InjectMocks
    private FhirAssessmentMapper fhirAssessmentMapper;

    @Mock
    private FhirUtils fhirUtils;

    @Mock
    private UserService userService;

    @Mock
    private RestApiUtil restApiUtil;

    @Test
    void setPatient() {
        //given
        Patient patient = new Patient();
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        //then
        Patient result = fhirAssessmentMapper.setPatient(patient, householdMemberDTO, TestConstants.ADMIN);
        assertNotNull(result);
    }

    @Test
    void createEncounter() {
        //given
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(fhirAssessmentMapper, TestConstants.FHIR_SERVER_URL, TestConstants.URL);
        EncounterDetailsDTO encounterDetailsDTO = TestDataProvider.getAssessmentDTO().getEncounter();
        String url = fhirAssessmentMapper.createEncounter(encounterDetailsDTO, new Bundle(),
                TestConstants.FHIR_SERVER_URL, null);
        encounterDetailsDTO.setReferred(Boolean.FALSE);
        String url2 = fhirAssessmentMapper.createEncounter(encounterDetailsDTO, new Bundle(),
                TestConstants.FHIR_SERVER_URL, null);
        assertNotNull(url);
        assertNotNull(url2);
        TestDataProvider.cleanUp();
    }

    @Test
    void createObservation() {
        Bundle bundle = new Bundle();
        EncounterDetailsDTO encounterDetailsDTO = TestDataProvider.getAssessmentDTO().getEncounter();
        fhirAssessmentMapper.createObservation(encounterDetailsDTO, TestConstants.NAME, Boolean.TRUE,
                TestConstants.FHIR_SERVER_URL, bundle);
        fhirAssessmentMapper.createObservation(encounterDetailsDTO, TestConstants.NAME, Boolean.FALSE,
                TestConstants.FHIR_SERVER_URL, bundle);

        fhirAssessmentMapper.createObservation(encounterDetailsDTO, TestConstants.NAME, TestConstants.URL,
                TestConstants.FHIR_SERVER_URL, bundle);
        fhirAssessmentMapper.createObservation(encounterDetailsDTO, TestConstants.NAME, TestConstants.URL,
                TestConstants.FHIR_SERVER_URL, bundle);
        assertNotNull(bundle);
        assertNotNull(bundle.getEntry());
    }

    @Test
    void addObservationToBundle() {
        String url = fhirAssessmentMapper.addObservationToBundle(new Observation(), new Bundle(), new ProvenanceDTO());
        assertNotNull(url);
    }

    @Test
    void setPatientBasicDetails() {
        Map<String, Observation> map = new HashMap<>();
        Map<String, Observation> mapWithObservations = new HashMap<>();

        PregnancyDetailsDTO pregnancyDetailsDTO = fhirAssessmentMapper.setPatientBasicDetails(map);
        assertNotNull(pregnancyDetailsDTO);

        //set Values
        Observation observation = new Observation();
        observation.getValueDateTimeType().setValue(new Date());
        mapWithObservations.put(Constants.LAST_MENSTRUAL_PERIOD, observation);

        Observation observationAnc = new Observation();
        observationAnc.getValueIntegerType().setValue(TestConstants.TEN);
        mapWithObservations.put(Constants.ANC, observationAnc);
        mapWithObservations.put(Constants.PNC, observationAnc);
        mapWithObservations.put(Constants.CHILDHOOD_VISIT, observationAnc);
        PregnancyDetailsDTO pregnancyDetailsDTOAnc = fhirAssessmentMapper.setPatientBasicDetails(mapWithObservations);
        assertNotNull(pregnancyDetailsDTOAnc);

    }

    @Test
    void setValuesToObservation() {
        Observation observationString = new Observation();
        Observation observationBoolean = new Observation();
        Observation observationDate = new Observation();

        fhirAssessmentMapper.setValuesToObservation(observationString, TestConstants.ACTIVE_UPPER, null, null);
        fhirAssessmentMapper.setValuesToObservation(observationBoolean, null, Boolean.TRUE, null);
        fhirAssessmentMapper.setValuesToObservation(observationDate, null, null, new Date());

        assertNotNull(observationBoolean.getValue());
        assertNotNull(observationString.getValue());
        assertNotNull(observationDate.getValue());

    }

    @Test
    void setQuantityToObservation() {
        Observation observation = new Observation();
        fhirAssessmentMapper.setQuantityToObservation(observation, 11.2, TestConstants.URL);
        assertNotNull(observation);

        fhirAssessmentMapper.setQuantityToObservation(observation, null, TestConstants.URL);
        assertNotNull(observation);

        fhirAssessmentMapper.setQuantityToObservation(observation, new Quantity(11.2), null);
        assertNotNull(observation);

        fhirAssessmentMapper.setQuantityToObservation(observation, null, null);
        assertNotNull(observation);
    }

    @Test
    void setMedicationDispense() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        CodeableConcept codeableConcept = new CodeableConcept();
        when(fhirUtils.setCodes(TestConstants.NAME)).thenReturn(codeableConcept);
        MedicationDispense medicationDispense = fhirAssessmentMapper.setMedicationDispense(assessmentDTO.getEncounter(),
                TestConstants.NAME, "COMPLETED", assessmentDTO.getId());
        assertNotNull(medicationDispense);
        assessmentDTO.getEncounter().setReferred(Boolean.FALSE);
        MedicationDispense medicationDispenseResult = fhirAssessmentMapper.setMedicationDispense(assessmentDTO.getEncounter(),
                TestConstants.NAME, "COMPLETED", assessmentDTO.getId());
        assertNotNull(medicationDispenseResult);
    }

    @Test
    void setMedicationRequest() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.getEncounter().setReferred(Boolean.TRUE);
        MedicationRequest medicationRequest = fhirAssessmentMapper.setMedicationRequest(assessmentDTO,
                TestConstants.NAME, List.of(), TestConstants.ACTIVE_UPPER);
        assertNotNull(medicationRequest);

        assessmentDTO.getEncounter().setReferred(Boolean.FALSE);
        MedicationRequest medicationRequestFalse = fhirAssessmentMapper.setMedicationRequest(assessmentDTO,
                TestConstants.NAME, List.of(), TestConstants.ACTIVE_UPPER);
        assertNotNull(medicationRequestFalse);
    }

    @Test
    void createObservationComponent() {
        Observation.ObservationComponentComponent value = fhirAssessmentMapper.createObservationComponent(
                TestConstants.FHIR_SERVER_URL);
        assertNotNull(value);
    }

    @Test
    void testCreateObservationComponent() {
        List<Observation.ObservationComponentComponent> observation = new ArrayList<>();
        List<Observation.ObservationComponentComponent> observationDate = new ArrayList<>();
        List<Observation.ObservationComponentComponent> observationString = new ArrayList<>();
        List<Observation.ObservationComponentComponent> observationNullTest = new ArrayList<>();

        fhirAssessmentMapper.createObservationComponent(TestConstants.FHIR_SERVER_URL, TestConstants.URL, observation);
        fhirAssessmentMapper.createObservationComponent(new Date(), TestConstants.URL, observationDate);
        fhirAssessmentMapper.createObservationComponent(Boolean.TRUE, TestConstants.URL, observationString);
        fhirAssessmentMapper.createObservationComponent(Boolean.FALSE, TestConstants.URL, observationNullTest);

        assertEquals(TestConstants.ONE, observationNullTest.size());
        assertEquals(TestConstants.ONE, observation.size());
        assertEquals(TestConstants.ONE, observationNullTest.size());
        assertEquals(TestConstants.ONE, observationNullTest.size());
    }

    @Test
    void mapDiagnosticReport() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        assessmentDTO.getEncounter().setReferred(Boolean.TRUE);
        DiagnosticReport report = fhirAssessmentMapper.mapDiagnosticReport(TestConstants.NAME, assessmentDTO,
                TestConstants.NOT_APPLICABLE, TestConstants.ENCOUNTER_REFERENCE);
        assertNotNull(report);
        assessmentDTO.getEncounter().setReferred(Boolean.FALSE);
        DiagnosticReport reportTwo = fhirAssessmentMapper.mapDiagnosticReport(TestConstants.NAME, assessmentDTO,
                TestConstants.URL, TestConstants.ENCOUNTER_REFERENCE);
        assertNotNull(reportTwo);
    }

    @Test
    void setReferralTicket() {
        ServiceRequest serviceRequest = new ServiceRequest();
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        serviceRequest.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
                .setValue(assessmentDTO.getPatientStatus());
        serviceRequest.setSubject(new Reference(assessmentDTO.getEncounter().getPatientReference()));
        serviceRequest.setAuthoredOn(assessmentDTO.getEncounter().getProvenance().getModifiedDate());
        serviceRequest.setPatientInstruction(assessmentDTO.getReferredReasons());
        serviceRequest.addPerformer(new Reference(
                StringUtil.concatString(String.valueOf(ResourceType.Practitioner), Constants.FORWARD_SLASH,
                        assessmentDTO.getEncounter().getProvenance().getUserId())));
        serviceRequest.setEncounter(new Reference(assessmentDTO.getId()));
        serviceRequest.setOccurrence(new DateTimeType(assessmentDTO.getSummary().getNextVisitDate()));
        serviceRequest.setStatus(ServiceRequest.ServiceRequestStatus.ACTIVE);
        serviceRequest.setIntent(ServiceRequest.ServiceRequestIntent.ORDER);
        // Add referred organization
        serviceRequest.addPerformer(new Reference(
                StringUtil.concatString(String.valueOf(ResourceType.Organization), Constants.FORWARD_SLASH,
                        TestConstants.ACTIVE_UPPER)));
        //Add current organization
        serviceRequest.setRequester(new Reference(
                StringUtil.concatString(String.valueOf(ResourceType.Organization), Constants.FORWARD_SLASH,
                        assessmentDTO.getEncounter().getProvenance().getOrganizationId())));

        Provenance provenance = new Provenance();
        Provenance.ProvenanceAgentComponent provenanceAgentComponent = new Provenance.ProvenanceAgentComponent();
        provenanceAgentComponent.setWho(new Reference(TestConstants.TWO_STR));
        provenanceAgentComponent.setOnBehalfOf(new Reference(TestConstants.TWO_STR));
        List<Provenance.ProvenanceAgentComponent> provenanceAgentComponents = new ArrayList<>();
        provenanceAgentComponents.add(provenanceAgentComponent);
        provenance.setAgent(provenanceAgentComponents);

        Map<String, Resource> resourceMap = new HashMap<>();
        Practitioner practitioner = new Practitioner();
        HumanName name = new HumanName();
        name.setText(TestConstants.NAME);
        practitioner.setName(List.of(name));
        ContactPoint contactPoint = new ContactPoint();
        contactPoint.setSystem(ContactPoint.ContactPointSystem.PHONE);
        contactPoint.setValue(TestConstants.ONE_STR);
        //Add Phone number Category
        practitioner.addTelecom(contactPoint);
        resourceMap.put(serviceRequest.getRequester().getReference(), new Organization());
        resourceMap.put(null, new Organization());
        resourceMap.put(serviceRequest.getPerformer().getFirst().getReference(), practitioner);
        resourceMap.put(StringUtil.concatString(String.valueOf(ResourceType.Organization), Constants.FORWARD_SLASH,
                TestConstants.ACTIVE_UPPER), new Organization());
        Map<String, Provenance> provenanceMap = new HashMap<>();
        provenanceMap.put(serviceRequest.getId(), provenance);

        //when
        when(fhirUtils.getIdFromHistoryUrl(serviceRequest.getId())).thenReturn(TestConstants.TWO_STR);
        when(userService.getUserById(provenanceMap.get(serviceRequest.getIdPart()).getAgent().getFirst().getWho().getReference())).thenReturn(practitioner);

        //then
        ReferralTicketDTO referralTicketDTO = fhirAssessmentMapper.setReferralTicket(serviceRequest,
                new ReferralTicketDTO(), resourceMap, provenanceMap);
        assertNotNull(referralTicketDTO);
        serviceRequest.setIdentifier(List.of());
        practitioner.setTelecom(List.of());
        ReferralTicketDTO referralTicketDTOTwo = fhirAssessmentMapper.setReferralTicket(serviceRequest,
                new ReferralTicketDTO(), resourceMap, provenanceMap);
        assertNotNull(referralTicketDTOTwo);
    }

    @Test
    void setValuesToObservationTest() {
        TestDataProvider.init();
        ObservationDTO observationDTO = new ObservationDTO();
        observationDTO.setType(Constants.WEIGHT);
        observationDTO.setWeight(11.2);
        EncounterDetailsDTO encounterDetailsDTO = new EncounterDetailsDTO();
        encounterDetailsDTO.setMemberId(TestConstants.TWO_STR);
        encounterDetailsDTO.setProvenance(new ProvenanceDTO());
        observationDTO.setEncounter(encounterDetailsDTO);
        ReflectionTestUtils.setField(fhirAssessmentMapper, TestConstants.FHIR_SERVER_URL, TestConstants.URL);
        // Mock the behavior of the client search
        IGenericClient client = mock(IGenericClient.class, new ReturnsDeepStubs());
        Bundle bundle = new Bundle();
        bundle.setTotal(0);
        IUntypedQuery<IBaseBundle> mockClient = client.search();
        IQuery<IBaseBundle> resource = mockClient.byUrl(TestConstants.FHIR_SERVER_URL);

        //when
        TestDataProvider.getStaticMock();
        when(client.search()).thenReturn((mockClient));
        when(mockClient.byUrl(any())).thenReturn(resource);
        when(resource.returnBundle(any(Class.class)).execute()).thenReturn(bundle);
        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.TWO_STR);
        when(fhirUtils.getClient(TestConstants.URL, TestConstants.ADMIN, TestConstants.BEARER_TEST)).thenReturn(client);
        when(restApiUtil.getBatchRequest(any())).thenReturn(bundle);

        //then
        fhirAssessmentMapper.createValueObservation(observationDTO, bundle);

        observationDTO.setType(Constants.LAST_MENSTRUAL_PERIOD);
        observationDTO.setDateValue(new Date());
        fhirAssessmentMapper.createValueObservation(observationDTO, new Bundle());

        observationDTO.setType(Constants.ANC_VISIT_NUMBER);
        observationDTO.setNumberValue(TestConstants.ONE.intValue());
        fhirAssessmentMapper.createValueObservation(observationDTO, new Bundle());

        observationDTO.setType(Constants.BP);
        fhirAssessmentMapper.createValueObservation(observationDTO, new Bundle());
        TestDataProvider.cleanUp();
    }

    @Test
    void createVitalObservation() {
        ObservationDTO observationDTO = new ObservationDTO();
        observationDTO.setType(Constants.WEIGHT);
        observationDTO.setWeight(11.2);
        EncounterDetailsDTO encounterDetailsDTO = new EncounterDetailsDTO();
        encounterDetailsDTO.setProvenance(new ProvenanceDTO());
        observationDTO.setEncounter(encounterDetailsDTO);

        TestDataProvider.init();
        TestDataProvider.getStaticMock();

        ReflectionTestUtils.setField(fhirAssessmentMapper, TestConstants.FHIR_SERVER_URL, TestConstants.URL);
        // Mock the behavior of the client search
        IGenericClient client = mock(IGenericClient.class, new ReturnsDeepStubs());
        Bundle bundle = new Bundle();
        bundle.setEntry(List.of(new Bundle.BundleEntryComponent()));
        IUntypedQuery<IBaseBundle> mockClient = client.search();
        IQuery<IBaseBundle> resource = mockClient.byUrl(TestConstants.FHIR_SERVER_URL);
        when(client.search()).thenReturn((mockClient));
        when(mockClient.byUrl(any())).thenReturn(resource);
        when(resource.returnBundle(any(Class.class)).execute()).thenReturn(bundle);
        when(fhirUtils.getClient(TestConstants.URL, TestConstants.ADMIN, TestConstants.BEARER_TEST)).thenReturn(client);
        when(restApiUtil.getBatchRequest(any())).thenReturn(bundle);

        fhirAssessmentMapper.createVitalObservation(new Bundle(), encounterDetailsDTO,"", 1,
                TestConstants.URL);

        fhirAssessmentMapper.createVitalObservation(new Bundle(), encounterDetailsDTO,"", new Date(),
                TestConstants.URL);

        TestDataProvider.cleanUp();
    }

    @Test
    void mapMedicationRequest() {
        MedicationRequest response = fhirAssessmentMapper.mapMedicationRequest(TestDataProvider.getPrescriptionDTO(),
                new MedicationRequest());
        Assertions.assertNotNull(response);
    }
}