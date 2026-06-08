package com.mdtlabs.coreplatform.fhirmapper.assessment.controller;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.fhirmapper.assessment.service.AssessmentService;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BpLogDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GlucoseLogDTO;

/**
 * <p>
 * AssessmentControllerTest class used to test all possible positive
 * and negative cases for all methods and conditions used in AssessmentController class.
 * </p>
 *
 * @author Nandhakumar
 * @since Feb 8, 2023
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AssessmentControllerTest {

    @Mock
    AssessmentService assessmentService;

    @InjectMocks
    AssessmentController assessmentController;

    /**
     * Creates new Assessment  Unit Test case
     */
    @Test
    void createAssessment() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        when(assessmentService.createAssessment(assessmentDTO)).thenReturn(assessmentDTO);
        AssessmentDTO responsevalue = assessmentController.createAssessment(assessmentDTO);
        Assertions.assertNotNull(responsevalue);
    }

    @Test
    void getLatestBpLog() {
        //given
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        when(assessmentService.getLatestBpLog(assessmentDTO)).thenReturn(TestDataProvider.getBpLogRequest());
        BpLogDTO response = assessmentController.getLatestBpLog(assessmentDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getLatestGlucoseLog() {
        //given
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        when(assessmentService.getLatestGlucoseLog(assessmentDTO)).thenReturn(TestDataProvider.getGlucoseLogRequest());
        GlucoseLogDTO response = assessmentController.getLatestGlucoseLog(assessmentDTO);
        Assertions.assertNotNull(response);
    }

    @Test
    void getReferralFacilityTypesByEncounterIds_returnsMapFromService() {
        List<String> encounterIds = List.of("499013", "499014");
        Map<String, String> expected = Map.of(
                "499013", "Upazila Health Complex",
                "499014", "District Hospital");
        when(assessmentService.getReferralFacilityTypesByEncounterIds(encounterIds)).thenReturn(expected);

        Map<String, String> response = assessmentController.getReferralFacilityTypesByEncounterIds(encounterIds);

        Assertions.assertEquals(expected, response);
        verify(assessmentService).getReferralFacilityTypesByEncounterIds(encounterIds);
    }

    @Test
    void getReferralFacilityTypesByEncounterIds_returnsEmptyMap_whenServiceReturnsEmpty() {
        List<String> encounterIds = List.of("499020");
        when(assessmentService.getReferralFacilityTypesByEncounterIds(encounterIds))
                .thenReturn(Collections.emptyMap());

        Map<String, String> response = assessmentController.getReferralFacilityTypesByEncounterIds(encounterIds);

        Assertions.assertNotNull(response);
        Assertions.assertTrue(response.isEmpty());
        verify(assessmentService).getReferralFacilityTypesByEncounterIds(encounterIds);
    }

    @Test
    void getReferralFacilityTypesByEncounterIds_delegatesEmptyListToService() {
        List<String> encounterIds = Collections.emptyList();
        when(assessmentService.getReferralFacilityTypesByEncounterIds(encounterIds))
                .thenReturn(Collections.emptyMap());

        Map<String, String> response = assessmentController.getReferralFacilityTypesByEncounterIds(encounterIds);

        Assertions.assertTrue(response.isEmpty());
        verify(assessmentService).getReferralFacilityTypesByEncounterIds(encounterIds);
    }

}
