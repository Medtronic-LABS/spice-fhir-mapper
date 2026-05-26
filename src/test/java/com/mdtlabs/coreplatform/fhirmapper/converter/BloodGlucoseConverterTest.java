package com.mdtlabs.coreplatform.fhirmapper.converter;

import java.util.Date;
import java.util.List;

import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.StringType;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.MetaCodeConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DiabetesDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GlucoseLogDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BloodGlucoseConverterTest {
    @Mock
    FhirUtils fhirUtils;

    @InjectMocks
    BloodGlucoseConverter bloodGlucoseConverter;

    @Mock
    FhirAssessmentMapper fhirAssessmentMapper;

    /**
     * Creates new blood glucose observation
     * with glucose type as rbs
     * Unit Test case
     */
    @Test
    void createBloodGlucoseObservationWithFbs() {
        GlucoseLogDTO glucoseLogDTO = TestDataProvider.getGlucoseLogRequest();
        Observation observation = null;

        // when
        when(fhirUtils.setCodes(anyString())).thenReturn(TestDataProvider.getCodeableConceptTest());
        observation = bloodGlucoseConverter.createBloodGlucoseObservation(new GlucoseLogDTO());
        Assertions.assertNotNull(observation);
    }

    /**
     * Creates new blood glucose observation with
     * glucose type as rbs
     * Unit Test case
     */
    @Test
    void createBloodGlucoseObservationWithRbs() {
        GlucoseLogDTO glucoseLogDTO = new GlucoseLogDTO();
        glucoseLogDTO.setGlucoseType(FhirConstants.RBS);
        glucoseLogDTO.setDiabetes(List.of(new DiabetesDTO()));
        glucoseLogDTO.getDiabetes().get(0).setName(TestConstants.TEXT);
        glucoseLogDTO.setGlucoseDateTime(null);
        glucoseLogDTO.setGlucoseValue(22.0);
        glucoseLogDTO.setLastMealTime(new Date());
        glucoseLogDTO.setHba1c(22.0);
        glucoseLogDTO.setHba1cUnit("Hba1c");
        glucoseLogDTO.setDiabetes(TestDataProvider.getGlucoseLogRequest().getDiabetes());
        Observation observation = null;

        // when
        when(fhirUtils.setCodes(anyString())).thenReturn(TestDataProvider.getCodeableConceptTest());
        observation = bloodGlucoseConverter.createBloodGlucoseObservation(glucoseLogDTO);
        Assertions.assertNotNull(observation);
    }

    @Test
    void convertObservationToGlucoseLogDTO() {
        Observation observation = TestDataProvider.getBloodGlucoseObservation();

        GlucoseLogDTO response = bloodGlucoseConverter.convertObservationToGlucoseLogDTO(observation);

        Assertions.assertNotNull(response);
        Assertions.assertNotNull(response.getGlucoseValue());
        Assertions.assertNotNull(response.getDiabetes());
    }

    @Test
    void createBloodGlucoseObservation_withHba1cDateTimeAndFbs() {
        Date hba1cDate = new Date();
        Date glucoseDate = new Date(System.currentTimeMillis() - 86_400_000L);
        GlucoseLogDTO glucoseLogDTO = new GlucoseLogDTO();
        glucoseLogDTO.setGlucoseValue(7.5);
        glucoseLogDTO.setGlucoseUnit("mmol/L");
        glucoseLogDTO.setGlucoseType(FhirConstants.FBS);
        glucoseLogDTO.setGlucoseDateTime(glucoseDate);
        glucoseLogDTO.setHba1cDateTime(hba1cDate);
        glucoseLogDTO.setHba1c(6.2);
        glucoseLogDTO.setHba1cUnit("%");
        glucoseLogDTO.setLastMealTime(new Date());
        glucoseLogDTO.setIsBeforeDiabetesDiagnosis(true);

        when(fhirUtils.setCodes(anyString())).thenAnswer(invocation -> {
            CodeableConcept codeableConcept = new CodeableConcept();
            codeableConcept.setText(invocation.getArgument(0));
            return codeableConcept;
        });

        Observation observation = bloodGlucoseConverter.createBloodGlucoseObservation(glucoseLogDTO);

        Assertions.assertEquals(7.5, observation.getValueQuantity().getValue().doubleValue());
        Assertions.assertEquals("mmol/L", observation.getValueQuantity().getUnit());
        Assertions.assertEquals(glucoseDate, observation.getEffectiveDateTimeType().getValue());
        Assertions.assertTrue(observation.getComponent().stream()
                .anyMatch(c -> MetaCodeConstants.HBA1C_DATE_TIME_KEY.equals(c.getCode().getText())));
        Assertions.assertTrue(observation.getComponent().stream()
                .anyMatch(c -> MetaCodeConstants.HBA1c.equals(c.getCode().getText())));
    }

    @Test
    void createBloodGlucoseObservation_withoutOptionalFields() {
        GlucoseLogDTO glucoseLogDTO = new GlucoseLogDTO();
        glucoseLogDTO.setGlucoseDateTime(null);

        when(fhirUtils.setCodes(anyString())).thenReturn(TestDataProvider.getCodeableConceptTest());

        Observation observation = bloodGlucoseConverter.createBloodGlucoseObservation(glucoseLogDTO);

        Assertions.assertNotNull(observation);
        Assertions.assertNotNull(observation.getEffectiveDateTimeType().getValue());
    }

    @Test
    void convertObservationToGlucoseLogDTO_mapsHba1cDateTimeAndHba1c() {
        Observation observation = new Observation();
        observation.getValueQuantity().setValue(7.5).setUnit("mmol/L");
        observation.setEffective(new DateTimeType(new Date()));
        observation.getMeta().setLastUpdated(new Date());

        Observation.ObservationComponentComponent hba1c = new Observation.ObservationComponentComponent();
        hba1c.getCode().setText(MetaCodeConstants.HBA1c);
        hba1c.setValue(new Quantity().setValue(6.0).setUnit("%"));
        observation.addComponent(hba1c);

        Date hba1cDate = new Date();
        Observation.ObservationComponentComponent hba1cDateTime = new Observation.ObservationComponentComponent();
        hba1cDateTime.getCode().setText(MetaCodeConstants.HBA1C_DATE_TIME_KEY);
        hba1cDateTime.setValue(new DateTimeType(hba1cDate));
        observation.addComponent(hba1cDateTime);

        Observation.ObservationComponentComponent fbs = new Observation.ObservationComponentComponent();
        fbs.getCode().setText(MetaCodeConstants.FBS);
        observation.addComponent(fbs);

        when(fhirUtils.getIdFromReference(anyString())).thenReturn("enc-1");

        GlucoseLogDTO result = bloodGlucoseConverter.convertObservationToGlucoseLogDTO(observation);

        Assertions.assertEquals(7.5, result.getGlucoseValue());
        Assertions.assertEquals(6.0, result.getHba1c());
        Assertions.assertEquals(hba1cDate, result.getHba1cDateTime());
        Assertions.assertEquals(MetaCodeConstants.FBS, result.getGlucoseType());
    }

    @Test
    void convertObservationToGlucoseLogDTO_mapsDiabetesSymptomKeys() {
        Observation observation = new Observation();
        observation.getValueQuantity().setValue(5.0).setUnit("mmol/L");
        observation.setEffective(new DateTimeType(new Date()));
        observation.getMeta().setLastUpdated(new Date());

        Observation.ObservationComponentComponent frequentUrination = new Observation.ObservationComponentComponent();
        frequentUrination.getCode().setText(MetaCodeConstants.FREQUENT_URINATION_KEY);
        observation.addComponent(frequentUrination);

        Observation.ObservationComponentComponent other = new Observation.ObservationComponentComponent();
        other.getCode().setText(MetaCodeConstants.OTHER_KEY);
        other.setValue(new StringType("custom symptom"));
        observation.addComponent(other);

        Observation.ObservationComponentComponent lastMeal = new Observation.ObservationComponentComponent();
        lastMeal.getCode().setText(MetaCodeConstants.LAST_MEAL_TIME_KEY);
        lastMeal.setValue(new DateTimeType(new Date()));
        observation.addComponent(lastMeal);

        when(fhirUtils.getIdFromReference(anyString())).thenReturn("enc-2");

        GlucoseLogDTO result = bloodGlucoseConverter.convertObservationToGlucoseLogDTO(observation);

        Assertions.assertEquals(2, result.getDiabetes().size());
        Assertions.assertNotNull(result.getLastMealTime());
    }
}
