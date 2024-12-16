package com.mdtlabs.coreplatform.fhirmapper.patient.service.impl;

import java.util.*;

import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.*;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.fhir.SearchPersonDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.converter.*;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotAcceptableException;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ConfirmDiagnosisDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DiagnosisDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EnrollmentRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EnrollmentResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientFilterDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirMapper;
import com.mdtlabs.coreplatform.fhirmapper.household.service.HouseholdService;
import com.mdtlabs.coreplatform.fhirmapper.patientvisit.service.PatientVisitService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PatientServiceImplTest {

    @InjectMocks
    private PatientServiceImpl patientService;

    @Mock
    private RestApiUtil restApiUtil;

    @Mock
    private PatientConverter patientConverter;

    @Mock
    private HouseholdService householdService;

    @Mock
    private FhirMapper fhirMapper;

    @Mock
    private FhirUtils fhirUtils;

    @Mock
    private FhirAssessmentMapper fhirAssessmentMapper;

    @Mock
    private HttpEntity<?> httpEntity;

    @Mock
    PregnancyConverter pregnancyConverter;

    @Mock
    private CommonConverter commonConverter;

    @Mock
    private VitalSignsConverter vitalSignsConverter;

    @Mock
    private SpiceConverter spiceConverter;

    @Mock
    private SearchPersonDetailsConverter searchPersonDetailsConverter;

    @Mock
    private PatientVisitService patientVisitService;

    @Mock
    private EncounterConverter encounterConverter;

    @Test
    void getPatientList() {
        //given
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        Bundle bundle = new Bundle();

        //when
        when(restApiUtil.getBatchRequest(any())).thenReturn(bundle);

        //then
        Map<String, Object> response = patientService.getPatientList(patientRequestDTO);
        assertFalse(response.isEmpty());

        //given
        patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        patientRequestDTO.setSkip(50);

        //when
        when(restApiUtil.getBatchRequest(any())).thenReturn(bundle);

        //then
        response = patientService.getPatientList(patientRequestDTO);
        assertFalse(response.isEmpty());

        //given
        PatientFilterDTO filterDTO = new PatientFilterDTO();
        filterDTO.setPatientStatus(List.of("Recovered"));
        patientRequestDTO.setSkip(100);
        patientRequestDTO.setFilter(filterDTO);

        //when
        when(restApiUtil.getBatchRequest(any())).thenReturn(bundle);

        //then
        response = patientService.getPatientList(patientRequestDTO);
        assertFalse(response.isEmpty());
    }

    @Test
    void getPatientDetails() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        requestDTO.setPatientId(TestConstants.TWO_STR);
        Bundle bundle = new Bundle();
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setId(TestConstants.TWO_STR);

        //when
        when(restApiUtil.getBatchRequest(String.format(Constants.GET_PATIENT_BY_ID, FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, requestDTO.getPatientId()))).thenReturn(bundle);
        when(householdService.getHouseholdMemberByPatientId(requestDTO.getPatientId())).thenReturn(null);

        //then
        Assertions.assertThrows(DataNotFoundException.class, () -> patientService.getPatientDetails(requestDTO));

        //given
        HouseholdDTO householdDTO = TestDataProvider.getHouseholdData();
        RequestDTO householdRequestDTO = new RequestDTO();
        householdRequestDTO.setId(householdMemberDTO.getHouseholdId());

        Reference reference = new Reference();
        reference.setId(TestConstants.TWO_STR);

        CodeableConcept codeableConcept = new CodeableConcept();
        codeableConcept.setText(Constants.ANC_VISIT_NUMBER);
        Observation observation = new Observation();
        observation.setCode(codeableConcept);
        observation.setPerformer(List.of(reference));

        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(observation);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        //when
        when(restApiUtil.getBatchRequest(String.format(Constants.GET_PATIENT_BY_ID, FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, requestDTO.getPatientId()))).thenReturn(bundle);
        when(householdService.getHouseholdMemberByPatientId(requestDTO.getPatientId())).thenReturn(householdMemberDTO);
        when(householdService.getHouseholdList(householdRequestDTO)).thenReturn(List.of(householdDTO));
        when(restApiUtil.getBatchRequest(any())).thenReturn(bundle);
        when(fhirUtils.getIdFromReference(observation.getPerformer().getFirst().getReference())).thenReturn(TestConstants.TWO_STR);

        //then
        PatientDetailsDTO response = patientService.getPatientDetails(requestDTO);
        Assertions.assertNotNull(response);
    }

   @Test
    void getPatientDetailsByPatientReference() {
        //when
        when(restApiUtil.getBatchRequest(String.format(Constants.GET_PATIENT_BY_PATIENT_REFERENCE, TestConstants.STRING_THREE))).thenReturn(new Bundle());

        //then
        Bundle response = patientService.getPatientDetailsByPatientReference(TestConstants.STRING_THREE);
        Assertions.assertNotNull(response);
    }

    @Test
    void searchPatient() {
        //given
        Bundle bundle = new Bundle();
        PatientRequestDTO patientRequestDTO = TestDataProvider.getPatientRequestDTO();
        patientRequestDTO.setSearchText(TestConstants.TEXT);

        //when
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);

        //then
        Map<String, Object> response = patientService.searchPatient(patientRequestDTO);
        Assertions.assertNotNull(response);

        //given
        patientRequestDTO.setSearchText(TestConstants.ONE_TWO_THREE_FOUR);

        //when
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);

        //then
        response = patientService.searchPatient(patientRequestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getPatientStatus() {
        //given
        Bundle bundle = new Bundle();
        bundle.setTotal(Constants.ONE);
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        requestDTO.setPatientId(TestConstants.TWO_STR);
        requestDTO.setCategory(TestConstants.ICCM);
        requestDTO.setTicketType(TestConstants.ASSESSMENT);
        requestDTO.setMemberId(TestConstants.PATIENT_ID);
        requestDTO.setGender(TestConstants.FEMALE);

        Patient patient = new Patient();
        patient.setId(TestConstants.TWO_STR);

        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(patient);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        //when
        when(restApiUtil.getBatchRequest(String.format(Constants.GET_PATIENT_BY_ID,
                FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL, TestConstants.TWO_STR))).thenReturn(bundle);
        when(fhirAssessmentMapper.extractStatus(Constants.REFERRED, Constants.SKIP_STATUS)).thenReturn(Constants.REFERRED);
        when(restApiUtil.getBatchRequest("Observation?identifier=nullobservation-type|PatientVitals&performer=RelatedPerson/patientId&status=preliminary&_count=9999"))
                .thenReturn(bundle);

        //then
        Map<String, Object> response = patientService.getPatientStatus(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getPatientPregnancyDetails() {
        //given
        Bundle bundle = new Bundle();
        Observation observation = new Observation();
        CodeableConcept codeableConcept = new CodeableConcept();
        Reference reference = new Reference();
        reference.setId(TestConstants.TWO_STR);
        reference.setReference(TestConstants.TEXT);
        codeableConcept.setText(Constants.ANC_VISIT_NUMBER);
        observation.setCode(codeableConcept);
        observation.setPerformer(List.of(reference));
        observation.setValue(new IntegerType(TestConstants.TEN));
        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(observation);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        //when
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        when(fhirUtils.getIdFromReference(anyString())).thenReturn(TestConstants.STRING_THREE);

        //then
        PregnancyDetailsDTO response = patientService.getPatientPregnancyDetails(TestConstants.TWO_STR, TestConstants.STRING_THREE, TestConstants.PATIENT_ID);
        Assertions.assertNotNull(response);

        //given
        codeableConcept.setText(Constants.WEIGHT);
        observation.setValue(new Quantity(TestConstants.TEN));
        //then
        response = patientService.getPatientPregnancyDetails(TestConstants.TWO_STR, TestConstants.STRING_THREE, TestConstants.PATIENT_ID);
        Assertions.assertNotNull(response);

        //given
        codeableConcept.setText(Constants.LAST_MENSTRUAL_PERIOD);
        observation.setValue(new DateTimeType(new Date()));
        //then
        response = patientService.getPatientPregnancyDetails(TestConstants.TWO_STR, TestConstants.STRING_THREE, TestConstants.PATIENT_ID);
        Assertions.assertNotNull(response);

        //given
        codeableConcept.setText(Constants.ESTIMATED_DELIVERY_DATE);
        observation.setValue(new DateTimeType(new Date()));
        //then
        response = patientService.getPatientPregnancyDetails(TestConstants.TWO_STR, TestConstants.STRING_THREE, TestConstants.PATIENT_ID);
        Assertions.assertNotNull(response);

        //given
        codeableConcept.setText(Constants.PNC_VISIT_NUMBER);
        observation.setValue(new IntegerType(TestConstants.TEN));
        //then
        response = patientService.getPatientPregnancyDetails(TestConstants.TWO_STR, TestConstants.STRING_THREE, TestConstants.PATIENT_ID);
        Assertions.assertNotNull(response);

        //given
        codeableConcept.setText(Constants.DATE_OF_DELIVERY);
        observation.setValue(new DateTimeType(new Date()));
        //then
        response = patientService.getPatientPregnancyDetails(TestConstants.TWO_STR, TestConstants.STRING_THREE, TestConstants.PATIENT_ID);
        Assertions.assertNotNull(response);

        //given
        codeableConcept.setText(Constants.NO_OF_NEONATES);
        observation.setValue(new IntegerType(TestConstants.TEN));
        //then
        response = patientService.getPatientPregnancyDetails(TestConstants.TWO_STR, TestConstants.STRING_THREE, TestConstants.PATIENT_ID);
        Assertions.assertNotNull(response);

        //given
        codeableConcept.setText(Constants.CHILDHOOD_VISIT_NUMBER);
        observation.setValue(new IntegerType(TestConstants.TEN));
        //then
        response = patientService.getPatientPregnancyDetails(TestConstants.TWO_STR, TestConstants.STRING_THREE, TestConstants.PATIENT_ID);
        Assertions.assertNotNull(response);

        //given
        codeableConcept.setText(Constants.PREGNANCY_ANC_MEDICAL_REVIEW);
        observation.setValue(new IntegerType(TestConstants.TEN));
        //then
        response = patientService.getPatientPregnancyDetails(TestConstants.TWO_STR, TestConstants.STRING_THREE, TestConstants.PATIENT_ID);
        Assertions.assertNotNull(response);

        //given
        codeableConcept.setText(Constants.PNC_MOTHER_MEDICAL_REVIEW);
        observation.setValue(new IntegerType(TestConstants.TEN));
        //then
        response = patientService.getPatientPregnancyDetails(TestConstants.TWO_STR, TestConstants.STRING_THREE, TestConstants.PATIENT_ID);
        Assertions.assertNotNull(response);
    }

    @Test
    void updateStatusOfServiceRequest() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId(TestConstants.TWO_STR);
        provenanceDTO.setOrganizationId(TestConstants.TWO_STR);
        requestDTO.setCategory(TestConstants.ASSESSMENT);
        requestDTO.setTicketType(TestConstants.ICCM);
        requestDTO.setMemberId(TestConstants.TWO_STR);
        requestDTO.setPatientStatus(TestConstants.RECOVERED);
        requestDTO.setProvenance(provenanceDTO);
        Bundle bundle = new Bundle();
        ServiceRequest serviceRequest = new ServiceRequest();
        Identifier identifier = new Identifier();
        identifier.setSystem(FhirIdentifierConstants.PATIENT_CURRENT_STATUS_SYSTEM_URL);
        identifier.setValue(TestConstants.RECOVERED);
        serviceRequest.setId(TestConstants.TWO_STR);
        serviceRequest.setIdentifier(List.of(identifier));
        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(serviceRequest);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        //when
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        when(fhirUtils.getIdFromHistoryUrl(serviceRequest.getId())).thenReturn(TestConstants.TWO_STR);
        doNothing().when(fhirUtils).setBundle(TestConstants.URL, TestConstants.URL, Bundle.HTTPVerb.PUT, serviceRequest, bundle, requestDTO.getProvenance());

        //then
        ResponseEntity<FhirResponseDTO> response = patientService.updateStatusOfServiceRequest(requestDTO);
        Assertions.assertNull(response);
    }

    @Test
    void createReferralTicket() {
        //given
        ReflectionTestUtils.setField(patientService, "fhirServerUrl" , "fhirServerUrl");
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId(TestConstants.TWO_STR);
        provenanceDTO.setOrganizationId(TestConstants.TWO_STR);

        ReferralDetailsDTO referralDetailsDTO = TestDataProvider.getReferralDetailsDTO();
        referralDetailsDTO.setPatientStatus(Constants.REFERRED);
        referralDetailsDTO.setPatientId(TestConstants.TWO_STR);
        referralDetailsDTO.setProvenance(provenanceDTO);

        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setPatientReference(TestConstants.TWO_STR);
        householdMemberDTO.setPatientId(TestConstants.TWO_STR);
        Patient patient = TestDataProvider.getPatient();
        Bundle bundle = new Bundle();
        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(patient);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        ServiceRequest serviceRequest = new ServiceRequest();
        Identifier identifier = new Identifier();
        identifier.setSystem(FhirIdentifierConstants.PATIENT_CURRENT_STATUS_SYSTEM_URL);
        identifier.setValue(TestConstants.RECOVERED);
        serviceRequest.setId(TestConstants.TWO_STR);
        serviceRequest.setIdentifier(List.of(identifier));

        //when
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        when(householdService.getHouseholdMemberByPatientId(TestConstants.TWO_STR)).thenReturn(householdMemberDTO);
        when(fhirUtils.getIdFromHistoryUrl(TestConstants.TWO_STR)).thenReturn(TestConstants.TWO_STR);
        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.TWO_STR);
        when(fhirAssessmentMapper.createReferralTicket(referralDetailsDTO)).thenReturn(serviceRequest);
        doNothing().when(fhirUtils).setBundle("", "", Bundle.HTTPVerb.POST, serviceRequest, bundle, referralDetailsDTO.getProvenance());
        when(restApiUtil.constructRequestEntity(bundle)).thenReturn(any());
        when(restApiUtil.postBatchRequest("fhirServerUrl", any())).thenReturn(any());

        //then
        ReferralDetailsDTO response = patientService.createReferralTicket(referralDetailsDTO, bundle, true, false, Boolean.TRUE);
        Assertions.assertNotNull(response);
    }

    @Test
    void createReferralTicketForMedicalReview() {
        //given
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId(TestConstants.TWO_STR);
        provenanceDTO.setOrganizationId(TestConstants.TWO_STR);

        ReferralDetailsDTO referralDetailsDTO = TestDataProvider.getReferralDetailsDTO();
        referralDetailsDTO.setPatientStatus(Constants.REFERRED);
        referralDetailsDTO.setPatientId(TestConstants.TWO_STR);
        referralDetailsDTO.setMemberId(TestConstants.TWO_STR);
        referralDetailsDTO.setEncounterId(TestConstants.TWO_STR);
        referralDetailsDTO.setCategory(TestConstants.ASSESSMENT);
        referralDetailsDTO.setProvenance(provenanceDTO);

        Bundle bundle = new Bundle();
        ServiceRequest serviceRequest = new ServiceRequest();
        Identifier identifier = new Identifier();
        identifier.setSystem(FhirIdentifierConstants.PATIENT_CURRENT_STATUS_SYSTEM_URL);
        identifier.setValue(TestConstants.RECOVERED);
        serviceRequest.setId(TestConstants.TWO_STR);
        serviceRequest.setIdentifier(List.of(identifier));
        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(serviceRequest);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setPatientReference(TestConstants.TWO_STR);
        householdMemberDTO.setPatientId(TestConstants.TWO_STR);

        Bundle patientBundle = new Bundle();
        List<Bundle.BundleEntryComponent> patientEntry = new ArrayList<>();
        Bundle.BundleEntryComponent patientBundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(patientBundle);
        entry.add(patientBundleEntryComponent);
        bundle.setEntry(patientEntry);

        //when
        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.TWO_STR);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        when(fhirUtils.getIdFromResourceUrl(referralDetailsDTO.getEncounterId())).thenReturn("Encounter/2");
        when(fhirAssessmentMapper.updateEncounterStatusDetails("Encounter/2", referralDetailsDTO.getProvenance(),  Constants.REFERRED, bundle)).thenReturn(new Encounter());

        when(restApiUtil.getBatchRequest(anyString())).thenReturn(patientBundle);
        when(householdService.getHouseholdMemberByPatientId(TestConstants.TWO_STR)).thenReturn(householdMemberDTO);
        when(fhirUtils.getIdFromHistoryUrl(TestConstants.TWO_STR)).thenReturn(TestConstants.TWO_STR);
        when(householdService.getHouseholdMemberById(referralDetailsDTO.getMemberId())).thenReturn(householdMemberDTO);
        when(fhirAssessmentMapper.createReferralTicket(referralDetailsDTO)).thenReturn(serviceRequest);

        //then
        ReferralDetailsDTO response = patientService.createReferralTicketForMedicalReview(referralDetailsDTO, bundle, true, true);
        Assertions.assertNotNull(response);
    }

    @Test
    void closePncNeonateDetails() {
        //given
        Bundle bundle = new Bundle();
        ServiceRequest serviceRequest = new ServiceRequest();
        Identifier identifier = new Identifier();
        identifier.setSystem(FhirIdentifierConstants.PATIENT_CURRENT_STATUS_SYSTEM_URL);
        identifier.setValue(TestConstants.RECOVERED);
        serviceRequest.setId(TestConstants.TWO_STR);
        serviceRequest.setIdentifier(new ArrayList<>(Arrays.asList(identifier)));
        serviceRequest.setPatientInstruction(TestConstants.STRING_VALUE);
        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(serviceRequest);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId(TestConstants.TWO_STR);
        provenanceDTO.setOrganizationId(TestConstants.TWO_STR);

        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setCategory(StringUtil.concatString(Constants.RMNCH, Constants.COMMA, Constants.RMNCH_VISIT));
        requestDTO.setClosedReason(Constants.MISCARRIAGE);

        //when
        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.PATIENT_REFERENCE);
        when(fhirUtils.getIdFromHistoryUrl(serviceRequest.getId())).thenReturn(TestConstants.TWO_STR);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);

        //then
        patientService.closePncNeonateDetails(bundle, requestDTO);
        verify(restApiUtil).getBatchRequest(anyString());
    }

    @Test
    void closeAncDetails() {
        //given
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId(TestConstants.TWO_STR);
        provenanceDTO.setOrganizationId(TestConstants.TWO_STR);

        Bundle bundle = new Bundle();
        ServiceRequest serviceRequest = new ServiceRequest();
        Identifier identifier = new Identifier();
        identifier.setSystem(FhirIdentifierConstants.PATIENT_CURRENT_STATUS_SYSTEM_URL);
        identifier.setValue(TestConstants.RECOVERED);
        serviceRequest.setId(TestConstants.TWO_STR);
        serviceRequest.setIdentifier(new ArrayList<>(Arrays.asList(identifier)));
        serviceRequest.setPatientInstruction(TestConstants.STRING_VALUE);
        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(serviceRequest);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setClosedReason(Constants.MISCARRIAGE);

        //when
        doNothing().when(fhirAssessmentMapper).updateVitalObservationsStatus(List.of(Constants.LAST_MENSTRUAL_PERIOD, Constants.ANC_VISIT_NUMBER, Constants.ESTIMATED_DELIVERY_DATE,
                Constants.PREGNANCY_ANC_MEDICAL_REVIEW), bundle, TestConstants.TWO_STR, provenanceDTO);

        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.PATIENT_REFERENCE);
        when(fhirUtils.getIdFromHistoryUrl(serviceRequest.getId())).thenReturn(TestConstants.TWO_STR);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);

        //then
        patientService.closeAncDetails(bundle, requestDTO);
        verify(fhirUtils).getIdFromHistoryUrl(serviceRequest.getId());
    }

    @Test
    void closePncDetails() {
        //given
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId(TestConstants.TWO_STR);
        provenanceDTO.setOrganizationId(TestConstants.TWO_STR);

        Bundle bundle = new Bundle();
        ServiceRequest serviceRequest = new ServiceRequest();
        Identifier identifier = new Identifier();
        identifier.setSystem(FhirIdentifierConstants.PATIENT_CURRENT_STATUS_SYSTEM_URL);
        identifier.setValue(TestConstants.RECOVERED);
        serviceRequest.setId(TestConstants.TWO_STR);
        serviceRequest.setIdentifier(new ArrayList<>(Arrays.asList(identifier)));
        serviceRequest.setPatientInstruction(TestConstants.STRING_VALUE);
        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(serviceRequest);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setClosedReason(Constants.MISCARRIAGE);

        //closeChildhoodDetails
        //when
        doNothing().when(fhirAssessmentMapper).updateVitalObservationsStatus(List.of(Constants.CHILDHOOD_VISIT_NUMBER), bundle, TestConstants.TWO_STR, provenanceDTO);

        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.PATIENT_REFERENCE);
        when(fhirUtils.getIdFromHistoryUrl(serviceRequest.getId())).thenReturn(TestConstants.TWO_STR);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);

        //then
        patientService.closeChildhoodDetails(bundle, requestDTO);
        verify(fhirUtils).getIdFromHistoryUrl(serviceRequest.getId());
    }

    @Test
    void closePncDetailsWithData() {
        //given
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId(TestConstants.TWO_STR);
        provenanceDTO.setOrganizationId(TestConstants.TWO_STR);

        Bundle bundle = new Bundle();
        ServiceRequest serviceRequest = new ServiceRequest();
        Identifier identifier = new Identifier();
        identifier.setSystem(FhirIdentifierConstants.PATIENT_CURRENT_STATUS_SYSTEM_URL);
        identifier.setValue(TestConstants.RECOVERED);
        serviceRequest.setId(TestConstants.TWO_STR);
        serviceRequest.setIdentifier(new ArrayList<>(Arrays.asList(identifier)));
        serviceRequest.setPatientInstruction(TestConstants.STRING_VALUE);
        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(serviceRequest);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setClosedReason(Constants.MISCARRIAGE);

        //closePncDetails
        //when
        doNothing().when(fhirAssessmentMapper).updateVitalObservationsStatus(List.of(Constants.PNC_VISIT_NUMBER, Constants.DATE_OF_DELIVERY, Constants.PNC_MOTHER_MEDICAL_REVIEW,
                Constants.NO_OF_NEONATES), bundle, TestConstants.TWO_STR, provenanceDTO);

        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.PATIENT_REFERENCE);
        when(fhirUtils.getIdFromHistoryUrl(serviceRequest.getId())).thenReturn(TestConstants.TWO_STR);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);

        //then
        patientService.closePncDetails(bundle, requestDTO);
        verify(restApiUtil).getBatchRequest(anyString());
    }

    @Test
    void getPatientById() {
        //given
        Patient patient = TestDataProvider.getPatient();
        patient.setId(TestConstants.TWO_STR);
        Bundle bundle = new Bundle();
        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(patient);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        //when
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);

        //then
        Patient response = patientService.getPatientById(TestConstants.TWO_STR);
        Assertions.assertNotNull(response);
    }

    @Test
    void createPatientByPatientId() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        requestDTO.setPatientId(null);

        //then
        Assertions.assertThrows(DataNotAcceptableException.class, () -> patientService.createPatientByPatientId(requestDTO));

        //given
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId(TestConstants.TWO_STR);
        provenanceDTO.setOrganizationId(TestConstants.TWO_STR);
        requestDTO.setPatientId(TestConstants.TWO_STR);
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setPatientReference(null);
        requestDTO.setProvenance(provenanceDTO);
        Patient patient = TestDataProvider.getPatient();

        //when
        when(householdService.getHouseholdMemberByPatientId(TestConstants.TWO_STR)).thenReturn(householdMemberDTO);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(new Bundle());
        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.UNIQUE_ID);
        when(fhirAssessmentMapper.setPatient(new Patient(), householdMemberDTO, provenanceDTO.getUserId())).thenReturn(patient);
        when(fhirUtils.getIdFromResourceUrl(TestConstants.TWO_STR)).thenReturn(TestConstants.TWO_STR);

        //then
        String response = patientService.createPatientByPatientId(requestDTO);
        Assertions.assertNull(response);
    }

    @Test
    void updatePregnancyStatusWithEmptyBundle() {
        //given
        Patient patient = TestDataProvider.getPatient();
        patient.setId(TestConstants.TWO_STR);
        Bundle bundle = new Bundle();
        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(patient);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId(TestConstants.TWO_STR);
        provenanceDTO.setOrganizationId(TestConstants.TWO_STR);

        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.setId(TestConstants.TWO_STR);

        //when
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        when(fhirAssessmentMapper.setPregnancyStatus(Boolean.TRUE, patient)).thenReturn(patient);
        when(fhirAssessmentMapper.setPregnancyStatus(Boolean.TRUE, relatedPerson)).thenReturn(relatedPerson);
        when(householdService.getRelatedPersonByPatientId(TestConstants.TWO_STR)).thenReturn(relatedPerson);
        doNothing().when(fhirUtils).setBundleUsingId(relatedPerson.getId(), TestConstants.FHIR_SERVER_URL, Bundle.HTTPVerb.PUT, relatedPerson, bundle, provenanceDTO);

        //then
        patientService.updatePatientStatus(new Bundle(), Boolean.TRUE, provenanceDTO, TestConstants.TWO_STR, Boolean.TRUE);
        verify(householdService).getRelatedPersonByPatientId(TestConstants.TWO_STR);
    }

    @Test
    void updatePregnancyStatus() {
        //given
        Patient patient = TestDataProvider.getPatient();
        patient.setId(TestConstants.TWO_STR);
        Bundle bundle = new Bundle();
        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(patient);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId(TestConstants.TWO_STR);
        provenanceDTO.setOrganizationId(TestConstants.TWO_STR);

        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.setId(TestConstants.TWO_STR);

        //when
        when(fhirAssessmentMapper.setPregnancyStatus(Boolean.TRUE, patient)).thenReturn(patient);
        when(householdService.getRelatedPersonByPatientId(TestConstants.TWO_STR)).thenReturn(relatedPerson);
        when(fhirAssessmentMapper.setPregnancyStatus(Boolean.TRUE, relatedPerson)).thenReturn(relatedPerson);
        doNothing().when(fhirUtils).setBundleUsingId(relatedPerson.getId(), TestConstants.FHIR_SERVER_URL, Bundle.HTTPVerb.PUT, relatedPerson, bundle, provenanceDTO);

        //then
        patientService.updatePatientStatus(bundle, Boolean.TRUE, provenanceDTO, TestConstants.TWO_STR, Boolean.TRUE);
        verify(householdService).getRelatedPersonByPatientId(TestConstants.TWO_STR);
    }

    @Test
    void createDiagnosis() {
        //given
        DiagnosisDTO diagnosisDTO = TestDataProvider.getDiagnosisDTO();

        //then
        Assertions.assertThrows(SpiceValidation.class, () -> patientService.createDiagnosis(diagnosisDTO));

        //given
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId(TestConstants.TWO_STR);
        provenanceDTO.setOrganizationId(TestConstants.TWO_STR);

        diagnosisDTO.setPatientId(TestConstants.TWO_STR);
        diagnosisDTO.setOtherNotes(TestConstants.TEXT);
        diagnosisDTO.setProvenance(provenanceDTO);
        diagnosisDTO.setType(TestConstants.ASSESSMENT);
        diagnosisDTO.setDiseases(new ArrayList<>());
        Condition condition = new Condition();
        Bundle bundle = new Bundle();

        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        householdMemberDTO.setId(TestConstants.TWO_STR);

        CodeableConcept codeableConcept = new CodeableConcept();
        codeableConcept.setText(TestConstants.TEXT);

        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.Organization),
                TestDataProvider.getHealthFacilityRequestDTO());
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);

        //when
        when(householdService.getHouseholdMemberByPatientId(TestConstants.TWO_STR)).thenReturn(householdMemberDTO);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(new Bundle());
        when(fhirUtils.getIdFromResourceUrl(TestConstants.TWO_STR)).thenReturn(TestConstants.TWO_STR);
        when(fhirUtils.createCodeableConcept("otherNotes")).thenReturn(codeableConcept);

        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.UNIQUE_ID);
        doNothing().when(fhirUtils).setBundle("", "", Bundle.HTTPVerb.POST, condition, bundle, diagnosisDTO.getProvenance());
        when(fhirUtils.getFhirBaseUrl()).thenReturn(TestConstants.URL);
        when(restApiUtil.constructRequestEntity(bundle)).thenReturn(any());
        when(restApiUtil.postBatchRequest(TestConstants.URL, any())).thenReturn(responseEntity);
        //then
        patientService.createDiagnosis(diagnosisDTO);
    }

    @Test
    void listPatientsWithValidRequest() {
        // given
        PatientRequestDTO requestDTO = new PatientRequestDTO();
        requestDTO.setSiteId("siteId");
        requestDTO.setSkip(0);
        requestDTO.setLimit(10);
        Bundle bundle = new Bundle();
        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(TestDataProvider.getPatient());
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        // when
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        when(patientConverter.convertToPatientDetails(any(Patient.class), any(PatientDetailsDTO.class))).thenReturn(new PatientDetailsDTO());

        // then
        Map<String, Object> response = patientService.listPatients(requestDTO);
        Assertions.assertNotNull(response);
        assertTrue(response.containsKey(Constants.PATIENT_LIST));
        assertTrue(response.containsKey(Constants.TOTAL_COUNT));
    }

    @Test
    void updatePatient(){
        // given
        EnrollmentRequestDTO enrollmentRequestDTO = TestDataProvider.getEnrollmentRequestDTO();
        Patient patient = TestDataProvider.getPatient();
        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.Organization),
                TestDataProvider.getHealthFacilityRequestDTO());
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        Bundle bundle = new Bundle();
        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(TestDataProvider.getPatient());
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);
        // when
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        // then
        EnrollmentResponseDTO enrollmentResponseDto = patientService.updatePatient(enrollmentRequestDTO);
        Assertions.assertNotNull(enrollmentResponseDto);
    }


    @Test
    void testUpdatePregnancyANCRisk_WhenIsPregnancyRiskIsNull() {
        when(fhirUtils.initiateCodesMap()).thenReturn(null);
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(httpEntity);
        PregnancyDetailsDTO pregnancyDetailsDTO = new PregnancyDetailsDTO();
        pregnancyDetailsDTO.setIsPregnancyRisk(null);
        Boolean result = patientService.updatePregnancyANCRisk(pregnancyDetailsDTO);
        assertFalse(result, "Expected result to be false when IsPregnancyRisk is null");
        verify(restApiUtil, never()).getBatchRequest(anyString());
    }

    @Test
    void testUpdatePregnancyANCRisk_WhenPregnancyObservationNotFound() {
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId("106");
        provenanceDTO.setOrganizationId(String.valueOf(30));
        provenanceDTO.setModifiedDate(new Date());

        PregnancyDetailsDTO pregnancyDetailsDTO = new PregnancyDetailsDTO();
        pregnancyDetailsDTO.setIsPregnancyRisk(true);
        pregnancyDetailsDTO.setMemberReference("123");
        pregnancyDetailsDTO.setIsPregnant(true);
        pregnancyDetailsDTO.setPatientReference("23005");
        pregnancyDetailsDTO.setProvenance(provenanceDTO);
        when(fhirUtils.initiateCodesMap()).thenReturn(null);
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(httpEntity);

        Bundle pregnancyBundle = new Bundle();
        pregnancyBundle.setEntry(new ArrayList<>());
        Bundle relatedPersonBundle = getBundle(new RelatedPerson());
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(relatedPersonBundle);
        when(restApiUtil.getBatchRequest("Observation?code:text=pregnancy&status=preliminary&performer=RelatedPerson/123&_sort=-_lastUpdated&_count=1")).thenReturn(pregnancyBundle);

        // When
        Boolean result = patientService.updatePregnancyANCRisk(pregnancyDetailsDTO);

        // Then
        assertFalse(result, "Expected result to be false when no pregnancy observation is found");
        verify(restApiUtil, never()).postBatchRequest(anyString(), any());  // No batch request sent
    }

    @Test
    void updatePregnancyANCRiskWhnPregnancyDetailIsValid() {
        when(fhirUtils.initiateCodesMap()).thenReturn(null);
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(httpEntity);
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setUserId("106");
        provenanceDTO.setOrganizationId(String.valueOf(30));
        provenanceDTO.setModifiedDate(new Date());

        PregnancyDetailsDTO pregnancyDetailsDTO = new PregnancyDetailsDTO();
        pregnancyDetailsDTO.setIsPregnancyRisk(true);
        pregnancyDetailsDTO.setMemberReference("123");
        pregnancyDetailsDTO.setIsPregnant(true);
        pregnancyDetailsDTO.setPatientReference("23005");
        pregnancyDetailsDTO.setProvenance(provenanceDTO);

        Bundle relatedPersonBundle = getBundle(new RelatedPerson());
        Bundle pregnancyBundle = getBundle(new Observation());

        when(restApiUtil.getBatchRequest(anyString())).thenReturn(relatedPersonBundle);

        when(restApiUtil.getPatientById(anyString())).thenReturn(new Patient());
        when(restApiUtil.getBatchRequest("Observation?code:text=pregnancy&status=preliminary&performer=RelatedPerson/123&_sort=-_lastUpdated&_count=1")).thenReturn(pregnancyBundle);
        when(pregnancyConverter.updatePregnancyObservation(any(), any())).thenReturn(new Observation());
        Observation pregnancyObservation = (Observation) pregnancyBundle.getEntry().getFirst().getResource();
        Boolean status = patientService.updatePregnancyANCRisk(pregnancyDetailsDTO);
        assertNotNull(status);
        assertTrue(status);
    }

    private Bundle getBundle(Resource resource) {
        Bundle bundle = new Bundle();
        resource.setId(TestConstants.TWO_STR);

        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();

        bundleEntryComponent.setResource(resource);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);
        return bundle;
    }

    @Test
    void deletePatientByPatientIdThrowAnExceptionWhenRequsetObjectIsNull() {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPatientId(null);
        assertThrows(DataNotAcceptableException.class, () -> {
            patientService.deletePatientByPatientId(requestDTO);
        });
    }

    @Test
    void deletePatientByPatientId() {
        Patient patient = TestDataProvider.getPatient();
                new Patient();
        patient.setId("patient123");
        patient.addIdentifier().setSystem("http://example.com").setValue("patient123");

        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.setId("relatedPerson123");
        relatedPerson.addIdentifier().setSystem("http://example.com").setValue("relatedPerson123");


        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        requestDTO.setPatientId(TestConstants.TWO_STR);
        requestDTO.setReason(Constants.PATIENT_DEAD);
        requestDTO.setProvenance(TestDataProvider.getProvenance());

        Bundle relatedPersonBundle = getBundle(new RelatedPerson());
        Bundle patientBundle = new Bundle();
        patientBundle.getEntry().add(new Bundle.BundleEntryComponent().setResource(TestDataProvider.getPatient()));

        when(restApiUtil.getBatchRequest("Patient?_id=2")).thenReturn(patientBundle);
        when(restApiUtil.getBatchRequest("RelatedPerson?_id=1234")).thenReturn(relatedPersonBundle);

        patientService.deletePatientByPatientId(requestDTO);
        assertFalse(relatedPerson.getActive());
    }

    @Test
    void listNcdPatients(){
        PatientRequestDTO requestDTO = TestDataProvider.getPatientRequestDTO();
        requestDTO.setId(TestConstants.TWO_STR);
        Bundle bundle = new Bundle();
        bundle.getEntry().add(new Bundle.BundleEntryComponent().setResource(TestDataProvider.getPatient()));

        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        Map<String, PatientDetailsDTO> response = patientService.listNcdPatients(requestDTO);
        assertNotNull(response);
        assertEquals(1, response.size());
    }

    @Test
    void searchPatientDetails() {
        when(fhirUtils.initiateCodesMap()).thenReturn(null);
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        requestDTO.setPatientId(TestConstants.TWO_STR);
        requestDTO.setReason(Constants.PATIENT_DEAD);
        requestDTO.setProvenance(TestDataProvider.getProvenance());

        Bundle bundle = getBundle(new RelatedPerson());
        Bundle vitalResponsBundle = getBundle(new Observation());

        PatientDetailsDTO patientDetailsDTO = new PatientDetailsDTO();
        patientDetailsDTO.setId(TestConstants.TWO_STR);
        patientDetailsDTO.setPhq4score("3");

        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        when((restApiUtil.getBatchRequest("Observation?identifier=nullobservation-type|vitalsigns&performer=RelatedPerson/2&_sort=-_lastUpdated&_count=1&_include=Observation:derived-from&_include=Observation:subject"))).thenReturn(vitalResponsBundle);
        when(searchPersonDetailsConverter.constructSearchPersonDetails(any(), anyString())).thenReturn(patientDetailsDTO);

        PatientDetailsDTO response = patientService.searchPatientDetails(requestDTO);
        System.out.println("reponse :  " + response);
    }

    @Test
    void testGetPatientDiagnosisDetails_noPatientReference() {
        RequestDTO request = new RequestDTO();
        request.setPatientReference(null);
        ConfirmDiagnosisDTO result = patientService.getPatientDiagnosisDetails(request, false);
        assertNotNull(result);
    }

    @Test
    void testGetPatientDiagnosisDetails_isFromDetailsTrue() {
        RequestDTO request = new RequestDTO();
        request.setPatientReference(TestConstants.PATIENT_ID);
        request.setDiagnosisType(Arrays.asList(TestConstants.DIAGNOSIS_TYPE, TestConstants.DIAGNOSIS_TYPE));

        String patientReference = TestConstants.PATIENT_ID;
        String url = String.format(Constants.CONDITION_QUERY_VERIFICATION_STATUS, patientReference);

        Bundle mockBundle = mock(Bundle.class);
        when(restApiUtil.getBatchRequest(url)).thenReturn(mockBundle);
        when(mockBundle.getEntry()).thenReturn(Collections.emptyList()); // Ensure the entry list is empty

        ConfirmDiagnosisDTO result = patientService.getPatientDiagnosisDetails(request, true);

        assertNotNull(result);
        verify(restApiUtil).getBatchRequest(url);
        verify(fhirAssessmentMapper, never()).mapToDiagnosis(any()); // Ensure mapToDiagnosis is not called when bundle entry is empty
    }

    @Test
    void createPatientByMemberReference() {
        //given
        ProvenanceDTO provenanceDTO = TestDataProvider.getProvenance();
        String memberReference = TestConstants.STRING_VALUE;
        Patient patient = TestDataProvider.getPatient();
        patient.setId(TestConstants.UNIQUE_ID);
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        Bundle bundle = TestDataProvider.getBundle(relatedPerson);
        bundle.getEntry().getFirst().setResource(relatedPerson);
        relatedPerson.setPatient(TestDataProvider.getRelatedPerson().getPatient());

        //when
        fhirUtils.setBundle(TestConstants.URL,TestConstants.URL, Bundle.HTTPVerb.POST, relatedPerson, bundle, provenanceDTO);
        when(fhirUtils.getUniqueId()).thenReturn(TestConstants.UNIQUE_ID);
        when(patientConverter.createPatientFromRelatedPerson(relatedPerson)).thenReturn(patient);
        when(restApiUtil.getBatchRequest(StringUtil.concatString(ResourceType.RelatedPerson.name(),
                Constants.QUESTION_MARK, RelatedPerson.SP_RES_ID, Constants.EQUAL_SYMBOL,
                memberReference))).thenReturn(bundle);
        patientService.createPatientByMemberReference(memberReference, provenanceDTO, bundle);
    }

    @Test
    void updatePregnancyANCRisk() {
        PregnancyDetailsDTO pregnancyDetailsDTO = TestDataProvider.getPregnancyDetailsDTO();
        pregnancyDetailsDTO.setProvenance(TestDataProvider.getProvenance());
        assert pregnancyDetailsDTO != null;
        pregnancyDetailsDTO.setIsPregnancyRisk(true);
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        Bundle bundle =  new Bundle();
        Bundle relatedPersonBundle = TestDataProvider.getBundle(relatedPerson);
        relatedPersonBundle.addEntry().setResource(relatedPerson);
        bundle.addEntry().setResource(relatedPerson);
        pregnancyDetailsDTO.setPatientReference(TestConstants.PATIENT_REFERENCE);
        Patient patient = TestDataProvider.getPatient();
        Bundle pregnancyBundle = TestDataProvider.getBundle(patient);
        Observation pregnancyObservation = TestDataProvider.getPregnancyAncObservation();
        pregnancyBundle.getEntry().getFirst().setResource(pregnancyObservation);
        ProvenanceDTO pregnancyProvenanceDTO = TestDataProvider.getProvenance();
        pregnancyProvenanceDTO.setOrganizationId(TestConstants.UNIQUE_ID);
        pregnancyObservation.addPerformer(new Reference(String.format(FhirConstants.ORGANIZATION_ID,
                pregnancyProvenanceDTO.getOrganizationId())));

        //when
        when(restApiUtil.getPatientById(StringUtil.concatString(any(), FhirConstants.PATIENT,
                Constants.FORWARD_SLASH, pregnancyDetailsDTO.getPatientReference()))).thenReturn(patient);
        when(restApiUtil.getBatchRequest("RelatedPerson?_id=null")).thenReturn(relatedPersonBundle);
        when(restApiUtil.getBatchRequest("Observation?code:text=pregnancy&status=preliminary&performer=RelatedPerson/null&_sort=-_lastUpdated&_count=1")).thenReturn(pregnancyBundle);
        when(pregnancyConverter.updatePregnancyObservation(pregnancyObservation, pregnancyDetailsDTO)).thenReturn(pregnancyObservation);
        patientService.updatePregnancyANCRisk(pregnancyDetailsDTO);
    }

    @Test
    void updateReferredSite() {
        ScreeningLogRequestDTO requestDTO = TestDataProvider.getScreeningLogRequest();
        String memberFhirId = requestDTO.getMemberReference();
        String patientFhirId = TestConstants.PATIENT_ID;
        ProvenanceDTO provenanceDTO = TestDataProvider.getProvenance();
        provenanceDTO.setUserId(TestConstants.UNIQUE_ID);
        provenanceDTO.setOrganizationId(TestConstants.UNIQUE_ID);
        provenanceDTO.setModifiedDate(new Date());
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        Bundle relatedPersonbundle = TestDataProvider.getRelatedPersonBundle();
        List<Identifier> identifiers = new ArrayList<>();
        Identifier identifier = new Identifier();
        relatedPersonbundle.setIdentifier(identifier);
        identifier.setSystem("ORGANIZATION_ID_SYSTEM_URL");
        identifiers.add(identifier);
        relatedPerson.setIdentifier(identifiers);
        relatedPersonbundle.addEntry()
                .setResource(relatedPersonbundle);
        relatedPersonbundle.setEntry(TestDataProvider.getRelatedPersonBundle().getEntry());
        relatedPersonbundle.getEntry().getFirst().setResource(relatedPerson);
        Patient patient = TestDataProvider.getPatient();
        patient.setIdentifier(identifiers);
        patient.setId(patientFhirId);
        relatedPerson.setPatient(TestDataProvider.getRelatedPerson().getPatient());
        Bundle patientBundle = TestDataProvider.getBundle(patient);
        patientBundle.addEntry().setResource(patient);
        List<Bundle.BundleEntryComponent> patientBundleEntries = patientBundle.getEntry();
        patientBundle.setEntry(patientBundleEntries);
        patientBundle.setIdentifier(identifier);

        //when
        fhirUtils.setBundle(StringUtil.concatString(FhirConstants.RELATED_PERSON,
                        Constants.FORWARD_SLASH, memberFhirId),
                StringUtil.concatString(Constants.FHIR_BASE_URL, memberFhirId),
                Bundle.HTTPVerb.PUT, relatedPerson, relatedPersonbundle, provenanceDTO);
        when(restApiUtil.getBatchRequest(String.format(Constants.GET_MEMBER_ID, memberFhirId))).thenReturn(relatedPersonbundle);
        when(restApiUtil.getBatchRequest("Patient?_id=urn:uuid:null&active=true")).thenReturn(patientBundle);
        patientService.updateReferredSite(requestDTO);
    }

    @Test
    void getPregnancyDetails() {
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        PregnancyDetailsDTO pregnancyDetailsDTO = TestDataProvider.getPregnancyDetailsDTO();
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        Patient patient = TestDataProvider.getPatient();
        assert pregnancyDetailsDTO != null;
        pregnancyDetailsDTO.setMemberReference(requestDTO.getId());
        Bundle bundle = TestDataProvider.getBundle(TestDataProvider.getCondition());
        bundle.addEntry().setResource(bundle);
        SearchPersonDetailsDTO searchPersonDetailsDTO = new SearchPersonDetailsDTO();
        searchPersonDetailsDTO.setRelatedPerson(relatedPerson);
        searchPersonDetailsDTO.setPatient(patient);
        searchPersonDetailsDTO.setPregnancyObservation(TestDataProvider.getPregnancyAncObservation());
        searchPersonDetailsDTO.setWeightObservation(TestDataProvider.getWeightObservation());

        //when
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        patientService.getPregnancyDetails(requestDTO);
    }

    @Test
    void updatePatientOverallStatus() {
        Bundle bundle = new Bundle();
        String patientStatus = TestConstants.PATIENT_ID;
        ProvenanceDTO provenanceDTO = TestDataProvider.getProvenance();
        String memberId = TestConstants.UNIQUE_ID;
        Patient patient = TestDataProvider.getPatient();
        bundle.addEntry().setResource(patient);
        patient.setId(TestConstants.PATIENT_ID);

        patientService.updatePatientOverallStatus(bundle,patientStatus,provenanceDTO,memberId);

    }

    @Test
    void updatePatientOverallStatus_NUll_Patient() {
        Bundle bundle = new Bundle();
        String patientStatus = TestConstants.PATIENT_ID;
        ProvenanceDTO provenanceDTO = TestDataProvider.getProvenance();
        String memberId = TestConstants.UNIQUE_ID;
        Patient patient = null;
        bundle.addEntry().setResource(patient);
        patient = TestDataProvider.getPatient();

        patientService.updatePatientOverallStatus(bundle,patientStatus,provenanceDTO,memberId);

    }
}

