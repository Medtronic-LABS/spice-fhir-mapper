package com.mdtlabs.coreplatform.fhirmapper.converter;

import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;

import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import org.hl7.fhir.r4.model.Observation;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PregnancyConverterTest {

    @Mock
    FhirUtils fhirUtils;

    @Mock
    CommonConverter commonConverter;

    @Mock
    FhirAssessmentMapper fhirAssessmentMapper;

    @InjectMocks
    PregnancyConverter pregnancyConverter;

    @Test
    void createPregnancyObservationTest() {
        PregnancyDetailsDTO pregnancyAncDTO = TestDataProvider.getPregnancyAncRequest();
        Observation observation = null;

        // when
        doNothing().when(fhirAssessmentMapper).createObservationComponent(anyBoolean(), anyString(), anyList());

        // response
        observation = pregnancyConverter.createPregnancyObservation(pregnancyAncDTO);
        Assertions.assertNotNull(observation);
    }

    @Test
    void createPregnancyObservationWithDateAsNull() {
        PregnancyDetailsDTO pregnancyAncDTO = TestDataProvider.getPregnancyAncRequest();
        Observation observation = null;

        // when
        doNothing().when(fhirAssessmentMapper).createObservationComponent(anyBoolean(), anyString(), anyList());

        // response
        observation = pregnancyConverter.createPregnancyObservation(pregnancyAncDTO);
        Assertions.assertNotNull(observation);

    }
}
