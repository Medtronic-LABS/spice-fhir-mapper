package com.mdtlabs.coreplatform.fhirmapper.assessment.controller;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.fhirmapper.Assessment.controller.AssessmentController;
import com.mdtlabs.coreplatform.fhirmapper.Assessment.service.AssessmentService;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralTicketDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;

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
public class AssessmentControllerTest {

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
    void createTB() {
        AssessmentDTO assessmentDTO = TestDataProvider.getAssessmentDTO();
        when(assessmentService.createTB(assessmentDTO)).thenReturn(new ResponseEntity<>(HttpStatus.OK));
        ResponseEntity responsevalue = assessmentController.createTB(assessmentDTO);
        Assertions.assertNotNull(responsevalue);
    }

    @Test
    void getReferralTicket() {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setPatientId(TestConstants.ONE_TWO_THREE_FOUR);
        requestDTO.setTicketId(TestConstants.TWO_THREE_FOUR);
        when(assessmentService.getReferralTicketes(TestConstants.ONE_TWO_THREE_FOUR,
                TestConstants.TWO_THREE_FOUR)).thenReturn(List.of(new ReferralTicketDTO()));
        List<ReferralTicketDTO> responsevalue = assessmentController.getReferralTicket(requestDTO);
        Assertions.assertNotNull(responsevalue);
        Assertions.assertEquals(TestConstants.ONE, responsevalue.size());
    }
}
