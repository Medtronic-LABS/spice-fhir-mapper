package com.mdtlabs.coreplatform.fhirmapper.converter;

import com.mdtlabs.coreplatform.fhirmapper.common.constants.MetaCodeConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SymptomDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.Observation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * <p>
 * Converts symptom DTO to FHIR Observation entity.
 * </p>
 *
 * @author Gopinath
 * @version 1.0
 * @since 2024-08-21
 */
@Component
public class SymptomConverter {
    private final FhirUtils fhirUtils;

    @Autowired
    public SymptomConverter(FhirUtils fhirUtils) {
        this.fhirUtils = fhirUtils;
    }

    /**
     * Converts symptom to FHIR Observation entity.
     *
     * @param symptoms   List of patient symptoms.
     *
     * @return The FHIR Observation entity representing.
     */
    public Observation createSymptomObservation(List<SymptomDTO> symptoms, Date recorderDate) {
        Observation symptomObservation = new Observation();
        DateTimeType effectiveDateTime;
        if (Objects.nonNull(recorderDate)) {
            effectiveDateTime = new DateTimeType(recorderDate);
        } else {
            effectiveDateTime = new DateTimeType(new Date());
        }
        for (SymptomDTO symptomDTO : symptoms) {
            Observation.ObservationComponentComponent symptomComponent =
                    new Observation.ObservationComponentComponent();
            switch (symptomDTO.getName()) {
                case MetaCodeConstants.FREQUENT_URINATION -> symptomComponent.setCode(fhirUtils.setCodes(
                        MetaCodeConstants.FREQUENT_URINATION_KEY));
                case MetaCodeConstants.FAINTING -> symptomComponent.setCode(fhirUtils.setCodes(
                        MetaCodeConstants.FAINTING_KEY));
                case MetaCodeConstants.SEIZURES -> symptomComponent.setCode(fhirUtils.setCodes(
                        MetaCodeConstants.SEIZURES_KEY));
                case MetaCodeConstants.BLURRY_VISION -> symptomComponent.setCode(fhirUtils.setCodes(
                        MetaCodeConstants.BLURRY_VISION_KEY));
                case MetaCodeConstants.SUDDEN_VISION_LOSS -> symptomComponent.setCode(fhirUtils.setCodes(
                        MetaCodeConstants.SUDDEN_VISION_LOSS_KEY));
                case MetaCodeConstants.NUMBNESS_ON_SIDE_OF_BODY -> symptomComponent.setCode(fhirUtils.setCodes(
                        MetaCodeConstants.NUMBNESS_ON_SIDE_OF_BODY_KEY));
                case MetaCodeConstants.SWELLING_OF_LIMBS -> symptomComponent.setCode(fhirUtils.setCodes(
                        MetaCodeConstants.SWELLING_OF_LIMBS_KEY));
                case MetaCodeConstants.DIZZINESS_UPON_STANDING -> symptomComponent.setCode(fhirUtils.setCodes(
                        MetaCodeConstants.DIZZINESS_UPON_STANDING_KEY));
                case MetaCodeConstants.CHEST_PAIN_OR_DISCOMFORT -> symptomComponent.setCode(fhirUtils.setCodes(
                        MetaCodeConstants.CHEST_PAIN_OR_DISCOMFORT_KEY));
                case MetaCodeConstants.SWELLING_OF_TONGUE_OR_LIPS -> symptomComponent.setCode(fhirUtils.setCodes(
                        MetaCodeConstants.SWELLING_OF_TONGUE_OR_LIPS_KEY));
                case MetaCodeConstants.PALPITATIONS_OR_IRREGULAR_HEARTBEATS -> symptomComponent.setCode(fhirUtils.setCodes(
                        MetaCodeConstants.PALPITATIONS_OR_IRREGULAR_HEARTBEATS_KEY));
                case MetaCodeConstants.SHORTNESS_OF_BREATH_WITH_USUAL_ACTIVITIES -> symptomComponent.setCode(fhirUtils.setCodes(
                        MetaCodeConstants.SHORTNESS_OF_BREATH_WITH_USUAL_ACTIVITIES_KEY));
                case MetaCodeConstants.EXCESSIVE_THIRST -> symptomComponent.setCode(fhirUtils.setCodes(
                        MetaCodeConstants.EXCESSIVE_THIRST_KEY));
                case MetaCodeConstants.SIGNIFICANT_HUNGER -> symptomComponent.setCode(fhirUtils.setCodes(
                        MetaCodeConstants.SIGNIFICANT_HUNGER_KEY));
                case MetaCodeConstants.SLOW_HEALING_OR_INFECTED_FOOT_WOUND -> symptomComponent.setCode(fhirUtils.setCodes(
                        MetaCodeConstants.SLOW_HEALING_OR_INFECTED_FOOT_WOUND_KEY));
                case MetaCodeConstants.FOOT_NUMBNESS_TINGLING_OR_PAIN -> symptomComponent.setCode(fhirUtils.setCodes(
                        MetaCodeConstants.FOOT_NUMBNESS_TINGLING_OR_PAIN_KEY));
                case MetaCodeConstants.SIGNIFICANT_FATIGUE_OR_WEAKNESS -> symptomComponent.setCode(fhirUtils.setCodes(
                        MetaCodeConstants.SIGNIFICANT_FATIGUE_OR_WEAKNESS_KEY));
                case MetaCodeConstants.UNPLANNED_WEIGHT_LOSS -> symptomComponent.setCode(fhirUtils.setCodes(
                        MetaCodeConstants.UNPLANNED_WEIGHT_LOSS_KEY));
                case MetaCodeConstants.NO_SYMPTOMS -> symptomComponent.setCode(fhirUtils.setCodes(
                        MetaCodeConstants.NO_SYMPTOMS_KEY));
                case MetaCodeConstants.OTHER -> symptomComponent.setCode(fhirUtils.setCodes(
                        MetaCodeConstants.OTHER_KEY));
            }
            symptomObservation.addComponent(symptomComponent);
        }
        symptomObservation.setEffective(effectiveDateTime);

        return symptomObservation;
    }

}
