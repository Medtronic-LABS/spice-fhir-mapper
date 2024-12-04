package com.mdtlabs.coreplatform.fhirmapper.ncdmedicalreview.service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.ResponseEntity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.LifestyleResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.NCDMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.converter.EncounterConverter;
import com.mdtlabs.coreplatform.fhirmapper.converter.PatientConverter;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import com.mdtlabs.coreplatform.fhirmapper.ncdmedicalreview.service.impl.NcdMedicalReviewServiceImpl;
import com.mdtlabs.coreplatform.fhirmapper.patienttreatmentplan.service.PatientTreatmentPlanService;
import com.mdtlabs.coreplatform.fhirmapper.patientvisit.service.impl.PatientVisitServiceImpl;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class NcdMedicalReviewServiceImplTest {

    @InjectMocks
    private NcdMedicalReviewServiceImpl ncdMedicalReviewService;

    @Mock
    private RestApiUtil restApiUtil;

    @Mock
    private FhirUtils fhirUtils;

    @Mock
    PatientVisitServiceImpl patientVisitService;

    @Mock
    private EncounterConverter encounterConverter;;

    @Mock
    private PatientConverter patientConverter;

    @Mock
    private FhirAssessmentMapper fhirAssessmentMapper;

    @Mock
    private PatientTreatmentPlanService patientTreatmentPlanService;

    @Test
    void getPatientLifestyleAndResultBundleEmpty() {
        //given
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPatientReference("12345");

        Bundle resultBundle = new Bundle();
        resultBundle.setEntry(new ArrayList<Bundle.BundleEntryComponent>());  // Empty entries

        //when
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(resultBundle);

        //then
        List<LifestyleResponseDTO> lifestyleResponses = ncdMedicalReviewService.getPatientLifestyle(requestDTO);
        Assertions.assertTrue(lifestyleResponses.isEmpty(), "The lifestyle responses should be empty when the result bundle is empty.");
    }

    @Test
    void getPatientLifestyleAndObservationIsNull() {
        //given
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPatientReference("12345");

        Bundle resultBundle = new Bundle();
        Bundle.BundleEntryComponent entry = new Bundle.BundleEntryComponent();
        Observation observation = new Observation();
        observation.setComponent(new ArrayList<>());
        entry.setResource(observation);

        resultBundle.setEntry(List.of(entry));

        //when
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(resultBundle);

        //then
        List<LifestyleResponseDTO> lifestyleResponses = ncdMedicalReviewService.getPatientLifestyle(requestDTO);
        Assertions.assertNotNull(lifestyleResponses, "The lifestyle responses should not be null.");
        Assertions.assertTrue(lifestyleResponses.isEmpty(), "The lifestyle responses should be empty when the observation has no components.");
    }

    @Test
    void getPatientLifestyleAndValidData() {
        //given
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPatientReference("12345");

        Bundle resultBundle = new Bundle();
        List<Bundle.BundleEntryComponent> entries = new ArrayList<>();
        Bundle.BundleEntryComponent entry = new Bundle.BundleEntryComponent();
        Observation observation = new Observation();

        // Create a mock component for the observation
        Observation.ObservationComponentComponent component = new Observation.ObservationComponentComponent();
        CodeableConcept code = new CodeableConcept();
        code.setText("Smoking");
        component.setCode(code);
        observation.setComponent(List.of(component));

        // Set the entry with the observation
        entry.setResource(observation);
        entries.add(entry);

        resultBundle.setEntry(entries);

        // Mock the fhirUtils call for "Smoking"
        when(fhirUtils.getText("Smoking")).thenReturn("Smoker");

        //when
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(resultBundle);

        //then
        List<LifestyleResponseDTO> lifestyleResponses = ncdMedicalReviewService.getPatientLifestyle(requestDTO);
        Assertions.assertNotNull(lifestyleResponses);
        Assertions.assertEquals(1, lifestyleResponses.size(), "There should be one lifestyle response.");
        Assertions.assertEquals("Smoking", lifestyleResponses.get(0).getValue());
        Assertions.assertEquals("Smoker", lifestyleResponses.get(0).getLifestyle());
    }

    @Test
    void createNcdMedicalReviewThrowAnException() {
        Bundle bundle = new Bundle();
        NCDMedicalReviewDTO request = new NCDMedicalReviewDTO();
        request.setMemberReference("dsds");

        System.out.println(bundle.isEmpty());
        when(restApiUtil.getBatchRequest(String.format("RelatedPerson?_id=%s&_include=RelatedPerson:patient",
                request.getMemberReference()))).thenReturn(bundle);
        assertThrows(NullPointerException.class,()->{
            ncdMedicalReviewService.createNcdMedicalReview(request);
        });
    }


//    @Test
    void createNcdMedicalReviewAndValidPatientAndRelatedPerson() {

        NCDMedicalReviewDTO request = TestDataProvider.getNCDMedicalReviewDTO();
        System.out.println("request : "+request);
        Bundle bundle = new Bundle();
        Patient patient = TestDataProvider.getPatient();
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();


        bundle.addEntry(new Bundle.BundleEntryComponent().setResource(patient));
        bundle.addEntry(new Bundle.BundleEntryComponent().setResource(relatedPerson));

        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle);
        when(patientConverter.createPatientFromRelatedPerson(any())).thenReturn(patient);

        Encounter encounter =TestDataProvider.getEncounter();
        encounter.setId(String.valueOf(1212));
        when(encounterConverter.createEncounter(request.getPatientReference(), request.getMemberReference(), FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL,
                Constants.NCD_MEDICAL_REVIEW_ENCOUNTER_TYPE, request.getProvenance())).thenReturn(encounter);
        System.out.println(encounter);
        Bundle bundle1 = new Bundle();
//        when(restApiUtil.getBatchRequest(String.format("Condition?identifier=%s|&subject=Patient/%s", FhirConstants.PATIENT_STATUS_DIAGNOSIS_SYSTEM_URL, request.getPatientReference()))).thenReturn(bundle1);
        when(patientVisitService.updatePatientVisitStatus(any(),anyBoolean(),anyBoolean(),anyBoolean(),anyString())).thenReturn(encounter);

        ResponseEntity<FhirResponseDTO> responseEntity = mock(ResponseEntity.class);
        FhirResponseDTO fhirResponseDTO = new FhirResponseDTO();
        fhirResponseDTO.setResourceType("Patient");
        fhirResponseDTO.setId("patient123");
        when(responseEntity.getBody()).thenReturn(fhirResponseDTO);

        when(restApiUtil.postBatchRequest(anyString(),any())).thenReturn(responseEntity);

        System.out.println("request.getEncounterReference : " + request.getEncounterReference());
        Map<String, String> response = ncdMedicalReviewService.createNcdMedicalReview(request);

        System.out.println("response :============= "+response);

        Assertions.assertNotNull(response);
        Assertions.assertTrue(response.containsKey("KEY_ENCOUNTER_REFERENCE"));
        Assertions.assertTrue(response.containsKey("KEY_PATIENT_REFERENCE"));
    }


    @Test
    void addOrUpdateNextVisitDateThrowAnExceptionWhenMedicalReviewDateIsNull() {
        NCDMedicalReviewDTO ncdMedicalReviewDTO = new NCDMedicalReviewDTO();
        ncdMedicalReviewDTO.setNextMedicalReviewDate(null);
        ncdMedicalReviewDTO.setMemberReference("member123");

        assertThrows(DataNotFoundException.class, () -> {
            ncdMedicalReviewService.addOrUpdateNextVisitDate(ncdMedicalReviewDTO);
        });

        ncdMedicalReviewDTO.setNextMedicalReviewDate(new Date());
        ncdMedicalReviewDTO.setMemberReference(null);

        assertThrows(DataNotFoundException.class, () -> {
            ncdMedicalReviewService.addOrUpdateNextVisitDate(ncdMedicalReviewDTO);
        });

    }


    @Test
    public void addOrUpdateNextVisitDateWhenValidDataProvided() {
        NCDMedicalReviewDTO ncdMedicalReviewDTO = new NCDMedicalReviewDTO();
        Date nextVisitDate = new Date();
        ProvenanceDTO provenance = TestDataProvider.getProvenance();
        ncdMedicalReviewDTO.setNextMedicalReviewDate(nextVisitDate);
        ncdMedicalReviewDTO.setMemberReference("member123");
        ncdMedicalReviewDTO.setPatientReference("patient123");
        ncdMedicalReviewDTO.setProvenance(provenance);

        ncdMedicalReviewService.addOrUpdateNextVisitDate(ncdMedicalReviewDTO);
        verify(patientTreatmentPlanService).createOrUpdateAppointment(
                Constants.FREQUENCY_MEDICAL_REVIEW,
                ncdMedicalReviewDTO.getNextMedicalReviewDate(),
                ncdMedicalReviewDTO.getMemberReference(),
                ncdMedicalReviewDTO.getPatientReference(),
                null,
                ncdMedicalReviewDTO.getProvenance()
        );
        assertEquals(nextVisitDate, ncdMedicalReviewDTO.getNextMedicalReviewDate());
    }

    @Test
    void getEncounterIdsByVisit() {
        String encounterId = "encounter-123";
        Encounter encounter = TestDataProvider.getEncounter();
        encounter.setId("encounter-123");
        Bundle bundle = TestDataProvider.getBundle(encounter);
        when(restApiUtil.getBatchRequest(String.format(Constants.GET_ENCOUNTER_BY_PART_OF, encounterId))).thenReturn(bundle);
        List<String> encounterIdsByVisit = ncdMedicalReviewService.getEncounterIdsByVisit(encounterId);
        assertFalse("Should not return empty list",encounterIdsByVisit.isEmpty());
    }

}

