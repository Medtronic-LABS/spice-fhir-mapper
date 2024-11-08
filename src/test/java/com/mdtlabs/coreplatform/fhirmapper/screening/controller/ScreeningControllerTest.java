package com.mdtlabs.coreplatform.fhirmapper.screening.controller;

import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ScreeningLog;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ScreeningLogRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ScreeningLogResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.screening.service.ScreeningService;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ScreeningControllerTest {

    @Mock
    ScreeningService screeningService;

    @InjectMocks
    ScreeningController screeningController;

    /**
     * Creates new Screening  Unit Test case
     */
    @Test
    void processScreeningLogTest() throws Exception {
        ScreeningLogRequestDTO screeningLogRequestDTO = TestDataProvider.getScreeningRequest();
        ScreeningLogResponseDTO response = new ScreeningLogResponseDTO();
        when(screeningService.processScreeningLog(screeningLogRequestDTO)).thenReturn(response);
        ScreeningLogResponseDTO responseValue = screeningController.processScreeningLog(screeningLogRequestDTO);
        Assertions.assertNotNull(responseValue);
    }


    /**
     * Get screening log Unit Test case
     */
    @Test
    void getScreeningLog() throws Exception {
        ScreeningLogRequestDTO screeningLogRequestDTO = TestDataProvider.getScreeningRequest();
        when(screeningService.getScreeningLog(screeningLogRequestDTO)).thenReturn(new ScreeningLog());
        ScreeningLog responseValue = screeningController.getScreeningLog(screeningLogRequestDTO);
        Assertions.assertNotNull(responseValue);
    }
}
