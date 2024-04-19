package com.mdtlabs.coreplatform.fhirmapper.patient.controller;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;

/**
 * <p>
 * PatientControllerTest class used to test all possible positive
 * and negative cases for all methods and conditions used in PatientController class.
 * </p>
 *
 * @author Nandhakumar
 * @since Feb 8, 2023
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PatientControllerTest {

    @InjectMocks
    PatientController patientController;

    @Mock
    PatientService patientService;

    @Test
    void getPatient() {
        when(patientService.getPatientList(new PatientRequestDTO())).thenReturn(Map.of());
        Map<String, Object> map =  patientController.getPatient(new PatientRequestDTO());
        assertNotNull(map);
    }

    @Test
    void getPatientDetails() {
        RequestDTO requestDTO = new RequestDTO();
        when(patientService.getPatientDetails(requestDTO)).thenReturn(new PatientDetailsDTO());
        PatientDetailsDTO patientDetailsDTO = patientController.getPatientDetails(requestDTO);
        assertNotNull(patientDetailsDTO);
    }

    @Test
    void searchPatient() {
        PatientRequestDTO requestDTO = new PatientRequestDTO();
        when(patientService.searchPatient(requestDTO)).thenReturn(List.of());
        List<PatientDTO> patientDetailsDTO = patientController.searchPatient(requestDTO);
        assertNotNull(patientDetailsDTO);
    }

    @Test
    void getPatientStatus() {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPatientId(TestConstants.ONE_TWO_THREE_FOUR);
        requestDTO.setAssessmentType(List.of(TestConstants.ACTIVE_UPPER));
        when(patientService.getPatientStatus(TestConstants.ONE_TWO_THREE_FOUR, TestConstants.ACTIVE_UPPER)).thenReturn(List.of());
        List<Map<String, Object>> patientDetailsDTO = patientController.getPatientStatus(requestDTO);
        assertNotNull(patientDetailsDTO);
    }

    @Test
    void updatePatientStatus() {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPatientId(TestConstants.ONE_TWO_THREE_FOUR);
        requestDTO.setAssessmentType(List.of(TestConstants.ACTIVE_UPPER));
        when(patientService.updateStatusOfServiceRequest(requestDTO)).thenReturn(new ResponseEntity<>(HttpStatus.OK));
        ResponseEntity patientDetailsDTO = patientController.updatePatientStatus(requestDTO);
        assertNotNull(patientDetailsDTO);
    }
}