package com.mdtlabs.coreplatform.fhirmapper.prescription.service.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.MedicationRequest;
import org.hl7.fhir.r4.model.Period;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.ResourceType;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionHistoryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirMapper;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = org.mockito.quality.Strictness.LENIENT)
class PrescriptionRequestServiceImplTest {

    @InjectMocks
    private PrescriptionRequestServiceImpl prescriptionRequestService;

    @Mock
    private FhirAssessmentMapper fhirAssessmentMapper;

    @Mock
    private RestApiUtil restApiUtil;

    @Mock
    private FhirMapper fhirMapper;

    @Mock
    private FhirUtils fhirUtils;

    @Test
    void createMedicationRequest() {
        //given
        List<PrescriptionDTO> prescriptionToSave = new ArrayList<>();
        EncounterDetailsDTO encounterDetails = new EncounterDetailsDTO();
        Bundle bundle = new Bundle();

        //when
        when(fhirAssessmentMapper.createObservation(encounterDetails, Constants.SIGNATURE, Constants.PRESCRIPTION,
                encounterDetails.getSignature(), bundle)).thenReturn(TestConstants.SIGNATURE);

        //then
        prescriptionRequestService.createMedicationRequest(prescriptionToSave, TestConstants.PATIENT_REFERENCE, encounterDetails, bundle);
        Mockito.verify(fhirAssessmentMapper).createObservation(encounterDetails, Constants.SIGNATURE, Constants.PRESCRIPTION,
                encounterDetails.getSignature(), bundle);
    }

    @Test
    void getPrescriptions() {
        //given
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setIsActive(Boolean.TRUE);
        requestDTO.setPatientReference(TestConstants.PATIENT_REFERENCE);
        Bundle bundle = new Bundle();

        MedicationRequest medicationRequest = new MedicationRequest();

        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(medicationRequest);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        PrescriptionDTO prescriptionDTO = new PrescriptionDTO();

        //when
        when(restApiUtil.getBatchRequest(String.format(Constants.PRESCRIPTION_LIST_PARAMS, requestDTO.getPatientReference(),
                Boolean.FALSE.equals(requestDTO.getIsActive()) ? Constants.COMPLETED_SMALLER_CASE : Constants.ACTIVE))).thenReturn(bundle);
        when(fhirMapper.mapPrescriptionDTO(medicationRequest)).thenReturn(prescriptionDTO);

        //then
        List<PrescriptionDTO> response = prescriptionRequestService.getPrescriptions(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getPrescribedDetails() {
        //given
        RequestDTO requestDTO = new RequestDTO();
        //then
        Assertions.assertThrows(SpiceValidation.class, () -> prescriptionRequestService.getPrescribedDetails(requestDTO));

        //given
        requestDTO.setPatientReference(TestConstants.PATIENT_REFERENCE);
        Bundle bundle = new Bundle();

        Identifier identifier = new Identifier();
        identifier.setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL);
        identifier.setValue(TestConstants.REFERRED);

        Period period = new Period();
        period.setStart(new Date());

        Encounter encounter = new Encounter();
        encounter.setIdentifier(List.of(identifier));
        encounter.setPeriod(period);
        encounter.setId(TestConstants.STRING_THREE);

        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(encounter);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);
        //when
        when(restApiUtil.getBatchRequest(String.format(Constants.GET_PRESCRIPTION_ENCOUNTER_QUERY, requestDTO.getPatientReference(),
                StringUtil.concatString(FhirIdentifierConstants.PRESCRIPTION_STATUS_SYSTEM_URL, Constants.VERTICAL_BAR, Constants.PRESCRIBED)))).thenReturn(bundle);

        when(restApiUtil.getBatchRequest(String.format(Constants.GET_ENCOUNTER_BY_ID_QUERY, TestConstants.STRING_THREE))).thenReturn(bundle);
        when(restApiUtil.getBatchRequest(String.format(Constants.PRESCRIPTION_LIST_PARAMS, requestDTO.getPatientReference(),
                String.join(Constants.COMMA, List.of(Constants.COMPLETED_SMALLER_CASE, Constants.ACTIVE))))).thenReturn(bundle);
        //then
        PrescriptionHistoryDTO response = prescriptionRequestService.getPrescribedDetails(requestDTO);
        Assertions.assertNotNull(response);

        //given
        requestDTO.setEncounterId(TestConstants.STRING_THREE);
        //when
        when(restApiUtil.getBatchRequest(String.format(Constants.GET_ENCOUNTER_BY_ID_QUERY, requestDTO.getEncounterId()))).thenReturn(bundle);
        when(restApiUtil.getBatchRequest(String.format(Constants.PRESCRIPTION_LIST_PARAMS, requestDTO.getPatientReference(),
                String.join(Constants.COMMA, List.of(Constants.COMPLETED_SMALLER_CASE, Constants.ACTIVE))))).thenReturn(bundle);
        //then
        response = prescriptionRequestService.getPrescribedDetails(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getPrescriptionsByEncounter() {
        //given
        Bundle bundle = new Bundle();

        MedicationRequest medicationRequest = new MedicationRequest();
        medicationRequest.setId(TestConstants.STRING_THREE);
        medicationRequest.setEncounter(new Reference(TestConstants.ENCOUNTER_REFERENCE));

        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(medicationRequest);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        //when
        when(restApiUtil.getBatchRequest(String.format(Constants.PRESCRIPTION_LIST_PARAMS, TestConstants.PATIENT_REFERENCE,
                String.join(Constants.COMMA, List.of(Constants.COMPLETED_SMALLER_CASE, Constants.ACTIVE))))).thenReturn(bundle);
        when(restApiUtil.getBatchRequest(String.format(Constants.MEDICATION_REQUEST_HISTORY, TestConstants.STRING_THREE))).thenReturn(bundle);

        //then
        List<PrescriptionDTO> response = prescriptionRequestService.getPrescriptionsByEncounter(TestConstants.STRING_THREE, TestConstants.PATIENT_REFERENCE);
        Assertions.assertNotNull(response);
    }

    @Test
    void getPrescriptionHistory() {
        //given
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPrescriptionId(TestConstants.STRING_THREE);

        Bundle bundle = new Bundle();

        MedicationRequest medicationRequest = new MedicationRequest();
        medicationRequest.setId(TestConstants.STRING_THREE);
        medicationRequest.setEncounter(new Reference(TestConstants.ENCOUNTER_REFERENCE));

        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(medicationRequest);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        //when
        when(restApiUtil.getBatchRequest(String.format(Constants.MEDICATION_REQUEST_HISTORY, requestDTO.getPrescriptionId()))).thenReturn(bundle);
        when(fhirMapper.mapPrescriptionDTO(medicationRequest)).thenReturn(new PrescriptionDTO());

        //then
        List<PrescriptionDTO> response = prescriptionRequestService.getPrescriptionHistory(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void removePrescription() {
        //given
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);

        MedicationRequest medicationRequest = new MedicationRequest();
        medicationRequest.setId(TestConstants.STRING_THREE);
        medicationRequest.setEncounter(new Reference(TestConstants.ENCOUNTER_REFERENCE));

        List<Bundle.BundleEntryComponent> entry = new ArrayList<>();
        Bundle.BundleEntryComponent bundleEntryComponent = new Bundle.BundleEntryComponent();
        bundleEntryComponent.setResource(medicationRequest);
        entry.add(bundleEntryComponent);
        bundle.setEntry(entry);

        PrescriptionRequestDTO prescriptionRequestDTO = TestDataProvider.getPrescriptionRequestDTO();
        prescriptionRequestDTO.setPrescriptionId(TestConstants.STRING_THREE);
        prescriptionRequestDTO.setDiscontinuedReason(TestConstants.NO);
        prescriptionRequestDTO.setProvenance(TestDataProvider.getProvenance());

        FhirResponseDTO fhirResponse = TestDataProvider.getFhirResponse(TestConstants.TWO_STR,
                String.valueOf(ResourceType.RelatedPerson),
                prescriptionRequestDTO);
        ResponseEntity<FhirResponseDTO> responseEntity = new ResponseEntity<>(fhirResponse, HttpStatus.OK);
        responseEntity.getBody().setId(TestConstants.STRING_THREE);
        String bundleDto = new String();
        HttpHeaders headers = new HttpHeaders();

        ReflectionTestUtils.setField(prescriptionRequestService, "fhirServerUrl", "fhirServerUrl");

        //when
        when(restApiUtil.getBatchRequest(String.format(Constants.GET_PRESCRIPTION_PARAMS, String.join(Constants.COMMA,
                prescriptionRequestDTO.getPrescriptionId())))).thenReturn(bundle);
        doNothing().when(fhirUtils).setBundle(StringUtil.concatString(Constants.FHIR_RESOURCE_MEDICATION_REQUEST, Constants.FORWARD_SLASH, medicationRequest.getIdPart()),
                StringUtil.concatString(Constants.FHIR_BASE_URL, medicationRequest.getIdPart()),
                Bundle.HTTPVerb.PUT, medicationRequest, bundle, prescriptionRequestDTO.getProvenance());
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(bundleDto, headers));
        when(restApiUtil.postBatchRequest("fhirServerUrl", new HttpEntity<>(bundleDto, headers))).thenReturn(responseEntity);

        //then
        prescriptionRequestService.removePrescription(prescriptionRequestDTO, MedicationRequest.MedicationRequestStatus.COMPLETED);
        Mockito.verify(restApiUtil).getBatchRequest(String.format(Constants.GET_PRESCRIPTION_PARAMS, String.join(Constants.COMMA,
                prescriptionRequestDTO.getPrescriptionId())));
    }
}