package com.mdtlabs.coreplatform.fhirmapper.prescription.controller;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.hl7.fhir.r4.model.MedicationRequest;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionHistoryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.prescription.service.PrescriptionRequestService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PrescriptionRequestControllerTest {

    @InjectMocks
    PrescriptionRequestController prescriptionRequestController;

    @Mock
    PrescriptionRequestService prescriptionRequestService;

    @Test
    void getPrescriptions() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        PrescriptionDTO prescriptionDTO = TestDataProvider.getPrescriptionDTO();

        //when
        when(prescriptionRequestService.getPrescriptions(requestDTO)).thenReturn(List.of(prescriptionDTO));

        //then
        List<PrescriptionDTO> response = prescriptionRequestController.getPrescriptions(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void createOrUpdatePrescriptionRequest() {
        //given
        PrescriptionRequestDTO prescriptionDTO = TestDataProvider.getPrescriptionRequestDTO();

        //when
        when(prescriptionRequestService.createOrUpdateMedicationRequest(prescriptionDTO)).thenReturn(Map.of());

        //then
        Map<String, String> response = prescriptionRequestController.createOrUpdatePrescriptionRequest(prescriptionDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void removePrescription() {
        //given
        PrescriptionRequestDTO prescriptionDTO = TestDataProvider.getPrescriptionRequestDTO();

        //when
        doNothing().when(prescriptionRequestService).removePrescription(prescriptionDTO, MedicationRequest.MedicationRequestStatus.COMPLETED);

        //then
        prescriptionRequestController.removePrescription(prescriptionDTO);
        verify(prescriptionRequestService).removePrescription(prescriptionDTO, MedicationRequest.MedicationRequestStatus.COMPLETED);
    }

    @Test
    void getPrescribedDetails() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        PrescriptionHistoryDTO prescriptionHistoryDTO = TestDataProvider.getPrescriptionHistoryDTO();

        //when
        when(prescriptionRequestService.getPrescribedDetails(requestDTO)).thenReturn(prescriptionHistoryDTO);

        //then
        PrescriptionHistoryDTO response = prescriptionRequestController.getPrescribedDetails(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getPrescriptionHistory() {
        //given
        RequestDTO requestDTO = TestDataProvider.getRequestDTO();
        PrescriptionDTO prescriptionDTO = TestDataProvider.getPrescriptionDTO();

        //when
        when(prescriptionRequestService.getPrescriptionHistory(requestDTO)).thenReturn(List.of(prescriptionDTO));

        //then
        List<PrescriptionDTO> response = prescriptionRequestController.getPrescriptionHistory(requestDTO);
        Assertions.assertNotNull(response);
    }
}