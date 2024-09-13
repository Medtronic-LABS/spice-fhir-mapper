package com.mdtlabs.coreplatform.fhirmapper.converter;

import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.pregnancy.PregnancyAncDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;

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

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PregnancyConverterTest {

    @Mock
    FhirUtils fhirUtils;

    @Mock
    CommonConverter commonConverter;

    @InjectMocks
    PregnancyConverter pregnancyConverter;

    @Test
    void createPregnancyObservationTest() {
        PregnancyAncDTO pregnancyAncDTO = TestDataProvider.getPregnancyAncRequest();
        Observation observation = null;

        // response
        observation = pregnancyConverter.createPregnancyAncObservation(pregnancyAncDTO, new Date());
        Assertions.assertNotNull(observation);
    }

    @Test
    void createPregnancyObservationWithDateAsNull() {
        PregnancyAncDTO pregnancyAncDTO = TestDataProvider.getPregnancyAncRequest();
        Observation observation = null;

        // response
        observation = pregnancyConverter.createPregnancyAncObservation(pregnancyAncDTO, null);
        Assertions.assertNotNull(observation);

    }
}
