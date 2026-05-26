package com.mdtlabs.coreplatform.fhirmapper.converter;

import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.MetaCodeConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BpLogDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BpLogDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;

import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Observation;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BloodPressureConverterTest {
    @Mock
    FhirUtils fhirUtils;

    @InjectMocks
    BloodPressureConverter bloodPressureConverter;

    @Mock
    FhirAssessmentMapper fhirAssessmentMapper;

    /**
     * Creates new blood pressure observation
     * Unit Test case
     */
    @Test
    void createBloodPressure() {
        BpLogDTO bpLogDTO = TestDataProvider.getBpLogRequest();
        Map<String, String> cvdRiskDetails = TestDataProvider.getCvdRiskDetails();
        Observation observation = null;

        // when
        when(fhirUtils.setCodes(anyString())).thenReturn(TestDataProvider.getCodeableConceptTest());
        observation = bloodPressureConverter.createBloodPressureObservation(bpLogDTO, new Date(), cvdRiskDetails);
        Assertions.assertNotNull(observation);
    }

    /**
     * Creates new blood pressure observation with date time as null
     * Unit Test case
     */
    @Test
    void createBloodPressureWithNullDate() {
        BpLogDTO bpLogDTO = TestDataProvider.getBpLogRequest();
        Map<String, String> cvdRiskDetails = TestDataProvider.getCvdRiskDetails();
        Observation observation = null;

        // when
        when(fhirUtils.setCodes(anyString())).thenReturn(TestDataProvider.getCodeableConceptTest());
        observation = bloodPressureConverter.createBloodPressureObservation(bpLogDTO, null, cvdRiskDetails);
        Assertions.assertNotNull(observation);
    }

    @Test
    void createBloodPressureObservation_withIntegerBpLogDetails() {
        BpLogDTO bpLogDTO = new BpLogDTO();
        BpLogDetailsDTO details = new BpLogDetailsDTO();
        details.setSystolic(130);
        details.setDiastolic(85);
        details.setPulse(72);
        bpLogDTO.setBpLogDetails(List.of(details));
        bpLogDTO.setIsBeforeHtnDiagnosis(true);

        when(fhirUtils.setCodes(anyString())).thenAnswer(invocation -> {
            CodeableConcept codeableConcept = new CodeableConcept();
            codeableConcept.setText(invocation.getArgument(0));
            return codeableConcept;
        });

        Observation observation = bloodPressureConverter.createBloodPressureObservation(
                bpLogDTO, new Date(), TestDataProvider.getCvdRiskDetails());

        Assertions.assertNotNull(observation);
        Assertions.assertTrue(observation.getComponent().stream()
                .anyMatch(c -> (MetaCodeConstants.SYSTOLIC_BLOOD_PRESSURE + " 1")
                        .equals(c.getCode().getText())));
        Assertions.assertTrue(observation.getComponent().stream()
                .anyMatch(c -> (MetaCodeConstants.PULSE + " 1").equals(c.getCode().getText())));
        verify(fhirAssessmentMapper).createObservationComponent(anyBoolean(), anyString(), any());
    }

    @Test
    void createBloodPressureObservation_withPartialBpLogDetails() {
        BpLogDTO bpLogDTO = new BpLogDTO();
        BpLogDetailsDTO details = new BpLogDetailsDTO();
        details.setSystolic(120);
        bpLogDTO.setBpLogDetails(List.of(details));

        when(fhirUtils.setCodes(anyString())).thenReturn(TestDataProvider.getCodeableConceptTest());

        Observation observation = bloodPressureConverter.createBloodPressureObservation(
                bpLogDTO, new Date(), Map.of());

        Assertions.assertEquals(1, observation.getComponent().size());
    }
}
