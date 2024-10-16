package com.mdtlabs.coreplatform.fhirmapper.labtest.controller;

import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.LabTestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.LabTestHistoryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.LabTestRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.labtest.service.InvestigationService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InvestigationControllerTest {

    @InjectMocks
    private InvestigationController investigationController;

    @Mock
    private InvestigationService investigationService;

    @Test
    void createOrUpdateInvestigation() {
        //given
        LabTestRequestDTO labTestRequestDTO = new LabTestRequestDTO();

        //when
        when(investigationService.createOrUpdateInvestigation(labTestRequestDTO)).thenReturn(new HashMap<>());

        //then
        Map<String, String> response = investigationController.createOrUpdateInvestigation(labTestRequestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getListOfInvestigatedDetails() {
        //given
        RequestDTO requestDTO = new RequestDTO();

        //when
        when(investigationService.getListOfInvestigatedDetails(requestDTO)).thenReturn(new ArrayList<>());

        //then
        List<LabTestDTO> response = investigationController.getListOfInvestigatedDetails(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void removeInvestigatedDetails() {
        //given
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setId(TestConstants.TWO_STR);
        requestDTO.setProvenance(TestDataProvider.getProvenance());

        //when
        when(investigationService.removeInvestigation(requestDTO.getId(), requestDTO.getProvenance())).thenReturn(new HashMap<>());

        //then
        Map<String, String> response = investigationController.removeInvestigatedDetails(requestDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getInvestigatedDetails() {
        //given
        LabTestHistoryDTO labTestHistoryDTO = new LabTestHistoryDTO();
        RequestDTO requestDTO = new RequestDTO();

        //when
        when(investigationService.getInvestigatedDetails(requestDTO)).thenReturn(labTestHistoryDTO);

        //then
        LabTestHistoryDTO response = investigationController.getInvestigatedDetails(requestDTO);
        Assertions.assertNotNull(response);
    }
}