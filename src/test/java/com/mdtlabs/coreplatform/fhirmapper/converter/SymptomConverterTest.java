package com.mdtlabs.coreplatform.fhirmapper.converter;

import java.util.Date;
import java.util.List;

import org.hl7.fhir.r4.model.Bundle;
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

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.MetaCodeConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SymptomDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SymptomConverterTest {

    @Mock
    FhirUtils fhirUtils;

    @InjectMocks
    SymptomConverter symptomConverter;

    @Test
    void createComplianceTest() {
        List<SymptomDTO> symptomDTOList = TestDataProvider.getSymptomList();
        Observation observation = null;

        // when
        when(fhirUtils.setCodes(anyString())).thenReturn(TestDataProvider.getCodeableConceptTest());
        observation = symptomConverter.createSymptomObservation(symptomDTOList, new Date());
        Assertions.assertNotNull(observation);
    }


    @Test
    void createComplianceTestWithDateAsNull() {
        List<SymptomDTO> symptomDTOList = TestDataProvider.getSymptomList();
        Observation observation = null;

        // when
        when(fhirUtils.setCodes(anyString())).thenReturn(TestDataProvider.getCodeableConceptTest());
        observation = symptomConverter.createSymptomObservation(symptomDTOList, null);
        Assertions.assertNotNull(observation);
    }

    @Test
    void getSymptomListByBundle() {
        //given
        Bundle bundle = new Bundle();
        Observation observation1 = new Observation();
        Observation.ObservationComponentComponent component1 = new Observation.ObservationComponentComponent();
        component1.setCode(new CodeableConcept().setText(MetaCodeConstants.FREQUENT_URINATION_KEY));
        observation1.addComponent(component1);
        Observation.ObservationComponentComponent component2 = new Observation.ObservationComponentComponent();
        component2.setCode(new CodeableConcept().setText(MetaCodeConstants.FAINTING_KEY));
        observation1.addComponent(component2);
        Observation.ObservationComponentComponent component3 = new Observation.ObservationComponentComponent();
        component3.setCode(new CodeableConcept().setText(MetaCodeConstants.SEIZURES_KEY));
        observation1.addComponent(component3);
        Observation.ObservationComponentComponent component4 = new Observation.ObservationComponentComponent();
        component4.setCode(new CodeableConcept().setText(MetaCodeConstants.BLURRY_VISION_AND_SUDDEN_VISION_LOSS_KEY));
        observation1.addComponent(component4);
        Observation.ObservationComponentComponent component5 = new Observation.ObservationComponentComponent();
        component5.setCode(new CodeableConcept().setText(MetaCodeConstants.NUMBNESS_ON_SIDE_OF_BODY_KEY));
        observation1.addComponent(component5);
        Observation.ObservationComponentComponent component6 = new Observation.ObservationComponentComponent();
        component6.setCode(new CodeableConcept().setText(MetaCodeConstants.SWELLING_OF_LIMBS_KEY));
        observation1.addComponent(component6);
        Observation.ObservationComponentComponent component7 = new Observation.ObservationComponentComponent();
        component7.setCode(new CodeableConcept().setText(MetaCodeConstants.DIZZINESS_UPON_STANDING_KEY));
        observation1.addComponent(component7);
        Observation.ObservationComponentComponent component8 = new Observation.ObservationComponentComponent();
        component8.setCode(new CodeableConcept().setText(MetaCodeConstants.CHEST_PAIN_OR_DISCOMFORT_KEY));
        observation1.addComponent(component8);
        Observation.ObservationComponentComponent component9 = new Observation.ObservationComponentComponent();
        component9.setCode(new CodeableConcept().setText(MetaCodeConstants.SWELLING_OF_TONGUE_OR_LIPS_KEY));
        observation1.addComponent(component9);
        Observation.ObservationComponentComponent component10 = new Observation.ObservationComponentComponent();
        component10.setCode(new CodeableConcept().setText(MetaCodeConstants.PALPITATIONS_OR_IRREGULAR_HEARTBEATS_KEY));
        observation1.addComponent(component10);
        Observation.ObservationComponentComponent component11 = new Observation.ObservationComponentComponent();
        component11.setCode(new CodeableConcept().setText(MetaCodeConstants.SHORTNESS_OF_BREATH_WITH_USUAL_ACTIVITIES_KEY));
        observation1.addComponent(component11);
        Observation.ObservationComponentComponent component12 = new Observation.ObservationComponentComponent();
        component12.setCode(new CodeableConcept().setText(MetaCodeConstants.EXCESSIVE_THIRST_KEY));
        observation1.addComponent(component12);
        Observation.ObservationComponentComponent component13 = new Observation.ObservationComponentComponent();
        component13.setCode(new CodeableConcept().setText(MetaCodeConstants.SIGNIFICANT_HUNGER_KEY));
        observation1.addComponent(component13);
        Observation.ObservationComponentComponent component14 = new Observation.ObservationComponentComponent();
        component14.setCode(new CodeableConcept().setText(MetaCodeConstants.SLOW_HEALING_OR_INFECTED_FOOT_WOUND_KEY));
        observation1.addComponent(component14);
        bundle.addEntry(new Bundle.BundleEntryComponent().setResource(observation1));

        //then
        List<String> response = symptomConverter.getSymptomListByBundle(bundle);
        Assertions.assertNotNull(response);
    }
}
