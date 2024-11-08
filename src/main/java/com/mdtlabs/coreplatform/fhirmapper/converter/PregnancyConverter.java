package com.mdtlabs.coreplatform.fhirmapper.converter;

import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.MetaCodeConstants;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.pregnancy.PregnancySymptomDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;

import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirAssessmentMapper;
import org.hl7.fhir.r4.model.BooleanType;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.StringType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * <p>
 * Converts PregnancyAncDTO to FHIR Observation entity for Patient pregnant observations.
 * </p>
 *
 * @author Gokul
 * @version 1.0
 * @since 2024-08-14
 */
@Component
public class PregnancyConverter {
    private final FhirUtils fhirUtils;
    private final CommonConverter commonConverter;
    private final FhirAssessmentMapper fhirAssessmentMapper;

    @Autowired
    public PregnancyConverter(FhirUtils fhirUtils, CommonConverter commonConverter,
                              FhirAssessmentMapper fhirAssessmentMapper) {
        this.fhirUtils = fhirUtils;
        this.commonConverter = commonConverter;
        this.fhirAssessmentMapper = fhirAssessmentMapper;
    }

    /**
     * Create the pregnancy observation using pregnancy details.
     *
     * @param pregnancyDetailsDTO pregnancy details to create the pregnancy observation
     * @return Observation which contains the pregnancy details
     */
    public Observation createPregnancyObservation(PregnancyDetailsDTO pregnancyDetailsDTO) {
        Observation pregnancyObservation = new Observation();

        pregnancyObservation.setText(commonConverter.getNarrative(FhirConstants.PREGNANCY));

        // status
        if (Boolean.TRUE.equals(pregnancyDetailsDTO.getIsPregnant())) {
            pregnancyObservation.setStatus(Observation.ObservationStatus.PRELIMINARY);
        } else {
            pregnancyObservation.setStatus(Observation.ObservationStatus.FINAL);
        }

        // code
        pregnancyObservation.setCode(fhirUtils.setCodes(MetaCodeConstants.PREGNANCY_KEY));

        // identifier
        Identifier identifier = new Identifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(FhirConstants.PREGNANCY_DETAILS);
        pregnancyObservation.setIdentifier(List.of(identifier));

        // observation taken date
        DateTimeType effectiveDateTime;
        if (Objects.nonNull(pregnancyDetailsDTO.getProvenance().getModifiedDate())) {
            effectiveDateTime = new DateTimeType(pregnancyDetailsDTO.getProvenance().getModifiedDate());
        } else {
            effectiveDateTime = new DateTimeType(new Date());
        }
        pregnancyObservation.setEffective(effectiveDateTime);

        fhirAssessmentMapper.createObservationComponent(pregnancyDetailsDTO.getIsInterestedToEnroll(),
                MetaCodeConstants.IS_INTERESTED_TO_ENROLL_KEY, pregnancyObservation.getComponent());
        fhirAssessmentMapper.createObservationComponent(pregnancyDetailsDTO.getIsIptDrugProvided(),
                MetaCodeConstants.IS_IPT_DRUG_PROVIDED_KEY, pregnancyObservation.getComponent());
        fhirAssessmentMapper.createObservationComponent(pregnancyDetailsDTO.getIsIronFolateProvided(),
                MetaCodeConstants.IS_IRON_FOLATE_PROVIDED_KEY, pregnancyObservation.getComponent());
        fhirAssessmentMapper.createObservationComponent(pregnancyDetailsDTO.getIsMosquitoNetProvided(),
                MetaCodeConstants.IS_MOSQUITO_NET_PROVIDED_KEY, pregnancyObservation.getComponent());
        fhirAssessmentMapper.createObservationComponent(pregnancyDetailsDTO.getAttendedAncClinic(),
                MetaCodeConstants.ATTENDED_ANC_CLINIC_KEY, pregnancyObservation.getComponent());
        fhirAssessmentMapper.createObservationComponent(pregnancyDetailsDTO.getIsPregnant(),
                MetaCodeConstants.IS_PREGNANT_KEY, pregnancyObservation.getComponent());
        fhirAssessmentMapper.createObservationComponent(pregnancyDetailsDTO.getIsOnTreatment(),
                MetaCodeConstants.IS_ON_TREATMENT_KEY, pregnancyObservation.getComponent());

        pregnancyObservation.getComponent().add(createDateComponent(pregnancyDetailsDTO.getLastMenstrualPeriod(),
                MetaCodeConstants.LAST_MENSTRUAL_PERIOD_DATE_KEY));
        pregnancyObservation.getComponent().add(createDateComponent(pregnancyDetailsDTO.getEstimatedDeliveryDate(),
                MetaCodeConstants.ESTIMATED_DELIVERY_DATE_KEY));
        pregnancyObservation.getComponent().add(createStringComponent(pregnancyDetailsDTO.getGravida(),
                MetaCodeConstants.GRAVIDA_KEY));
        pregnancyObservation.getComponent().add(createStringComponent(pregnancyDetailsDTO.getParity(),
                MetaCodeConstants.PARITY_KEY));
        pregnancyObservation.getComponent().add(createStringComponent(pregnancyDetailsDTO.getNoOfFetus(),
                MetaCodeConstants.PREGNANCY_FETUSES_NUMBER_KEY));
        pregnancyObservation.getComponent().add(createDateComponent(pregnancyDetailsDTO.getActualDeliveryDate(),
                MetaCodeConstants.ACTUAL_DELIVERY_DATE));
        pregnancyObservation.getComponent().add(createStringComponent(pregnancyDetailsDTO.getGestationalAge(),
                MetaCodeConstants.GESTATIONAL_AGE_KEY));
        pregnancyObservation.getComponent().add(createStringComponent(pregnancyDetailsDTO.getMaternalOutcomes(),
                MetaCodeConstants.MATERNAL_OUTCOMES_KEY));
        pregnancyObservation.getComponent().add(createStringComponent(pregnancyDetailsDTO.getMaternalOutcomes(),
                MetaCodeConstants.NEONATAL_OUTCOMES_KEY));
        if (Boolean.TRUE.equals(pregnancyDetailsDTO.getIsPregnancyAnc())) {
            pregnancyObservation.getComponent().add(createBooleanComponent(pregnancyDetailsDTO.getIsPregnancyRisk(),
                    MetaCodeConstants.IS_PREGNANT_RISK_KEY));
        }

        if (Objects.nonNull(pregnancyDetailsDTO.getPregnancySymptoms()) &&
                !pregnancyDetailsDTO.getPregnancySymptoms().isEmpty()) {
            setPregnancySymptoms(pregnancyObservation, pregnancyDetailsDTO);
        }

        if (Objects.nonNull(pregnancyDetailsDTO.getPregnancyOtherSymptoms())) {
            commonConverter.setObservationNote(pregnancyObservation, MetaCodeConstants.PREGNANCY_OTHER_SYMPTOMS_KEY,
                    pregnancyDetailsDTO.getPregnancyOtherSymptoms());
        }

        return pregnancyObservation;
    }

    /**
     * Set the string component
     *
     * @param value to set the value
     * @param metaCode to get the meta code details
     * @return observation component
     */
    private Observation.ObservationComponentComponent createBooleanComponent(Boolean value, String metaCode) {
        Observation.ObservationComponentComponent component = null;
        if (Objects.nonNull(value)) {
            component = new Observation.ObservationComponentComponent();
            component.setCode(fhirUtils.setCodes(metaCode));
            component.setValue(new BooleanType(value));
        }
        return component;
    }

    /**
     * Set the string component
     *
     * @param value to set the value
     * @param metaCode to get the meta code details
     * @return observation component
     */
    private Observation.ObservationComponentComponent createStringComponent(String value, String metaCode) {
        Observation.ObservationComponentComponent component = null;
        if (Objects.nonNull(value)) {
            component = new Observation.ObservationComponentComponent();
            component.setCode(fhirUtils.setCodes(metaCode));
            component.setValue(new StringType(value));
        }
        return component;
    }

    /**
     * Set the string component
     *
     * @param value to set the value
     * @param metaCode to get the meta code details
     * @return observation component
     */
    private Observation.ObservationComponentComponent createDateComponent(Date value, String metaCode) {
        Observation.ObservationComponentComponent component = null;
        if (Objects.nonNull(value)) {
            component = new Observation.ObservationComponentComponent();
            component.setCode(fhirUtils.setCodes(metaCode));
            component.setValue(new DateTimeType(value));
        }
        return component;
    }

    /**
     * <p>
     * Set pregnant symptoms to FHIR observation entity using pregnancy details.
     * </p>
     *
     * @param observation       The FHIR Observation entity.
     * @param pregnancyDetailsDTO   The pregnancy details DTO.
     *
     */
    private void setPregnancySymptoms(Observation observation,
                                      PregnancyDetailsDTO pregnancyDetailsDTO) {
        for (PregnancySymptomDTO pregnancySymptomDTO: pregnancyDetailsDTO.getPregnancySymptoms()) {
            Observation.ObservationComponentComponent pregnancySymptomComponent =
                    new Observation.ObservationComponentComponent();

            switch (pregnancySymptomDTO.getName()) {
                case MetaCodeConstants.VAGINAL_BLEEDING ->
                        pregnancySymptomComponent.setCode(fhirUtils.setCodes(
                                MetaCodeConstants.VAGINAL_BLEEDING_KEY));

                case MetaCodeConstants.CONVULSIONS ->
                        pregnancySymptomComponent.setCode(fhirUtils.setCodes(
                                MetaCodeConstants.CONVULSIONS_KEY));

                case MetaCodeConstants.HEADACHE ->
                        pregnancySymptomComponent.setCode(fhirUtils.setCodes(
                                MetaCodeConstants.HEADACHE_KEY));

                case MetaCodeConstants.BLURRED_VISION_DIFFICULTY_SEEING_CLEARLY ->
                        pregnancySymptomComponent.setCode(fhirUtils.setCodes(
                                MetaCodeConstants.BLURRED_VISION_DIFFICULTY_SEEING_CLEARLY_KEY));

                case MetaCodeConstants.REDUCED_ABSENT_BABY_MOVEMENTS ->
                        pregnancySymptomComponent.setCode(fhirUtils.setCodes(
                                MetaCodeConstants.REDUCED_ABSENT_BABY_MOVEMENTS_KEY));

                case MetaCodeConstants.FATIGUE_FEELING_TIRED_FEELING_ILL_WEAK ->
                        pregnancySymptomComponent.setCode(fhirUtils.setCodes(
                                MetaCodeConstants.FATIGUE_FEELING_TIRED_FEELING_ILL_WEAK_KEY));

                case MetaCodeConstants.DIFFICULTY_BREATHING_FAST_BREATHING_COUGH_CHEST_PAIN ->
                        pregnancySymptomComponent.setCode(fhirUtils.setCodes(
                                MetaCodeConstants.DIFFICULTY_BREATHING_FAST_BREATHING_COUGH_CHEST_PAIN_KEY));

                case MetaCodeConstants.BREAKING_OF_WATER ->
                        pregnancySymptomComponent.setCode(fhirUtils.setCodes(
                                MetaCodeConstants.BREAKING_OF_WATER_KEY));

                case MetaCodeConstants.PAIN_IN_THE_ABDOMEN ->
                        pregnancySymptomComponent.setCode(fhirUtils.setCodes(
                                MetaCodeConstants.PAIN_IN_THE_ABDOMEN_KEY));

                case MetaCodeConstants.FEVER_HOTNESS_OF_BODY ->
                        pregnancySymptomComponent.setCode(fhirUtils.setCodes(
                                MetaCodeConstants.FEVER_HOTNESS_OF_BODY_KEY));

                case MetaCodeConstants.SWELLING_OF_THE_LEGS_HANDS_FACE ->
                        pregnancySymptomComponent.setCode(fhirUtils.setCodes(
                                MetaCodeConstants.SWELLING_OF_THE_LEGS_HANDS_FACE_KEY));

                case MetaCodeConstants.PAINFUL_BURNING_FEELING_WHEN_PASSING_URINE ->
                        pregnancySymptomComponent.setCode(fhirUtils.setCodes(
                                MetaCodeConstants.PAINFUL_BURNING_FEELING_WHEN_PASSING_URINE_KEY));

                case MetaCodeConstants.VAGINAL_DISCHARGE_ITCHINESS ->
                        pregnancySymptomComponent.setCode(fhirUtils.setCodes(
                                MetaCodeConstants.VAGINAL_DISCHARGE_ITCHINESS_KEY));

                case MetaCodeConstants.NO_SYMPTOMS ->
                        pregnancySymptomComponent.setCode(fhirUtils.setCodes(
                                MetaCodeConstants.NO_SYMPTOMS_KEY));

                case MetaCodeConstants.OTHER ->
                        pregnancySymptomComponent.setCode(fhirUtils.setCodes(
                                MetaCodeConstants.OTHER_KEY));

                default -> Logger.logInfo(pregnancySymptomDTO.getName());
            }
            observation.addComponent(pregnancySymptomComponent);
        }
    }

    /**
     * Converts the observation to {@link PregnancyDetailsDTO}.
     *
     * @param pregnancyDetailsDTO {@link PregnancyDetailsDTO}
     * @param observation the observation to convert to the pregnancy details
     */
    public void convertObservationToPregnancyDetails(PregnancyDetailsDTO pregnancyDetailsDTO, Observation observation) {
        if (Observation.ObservationStatus.PRELIMINARY.equals(observation.getStatus())) {
            for (Observation.ObservationComponentComponent observationComponentComponent : observation.getComponent()) {
                switch (observationComponentComponent.getCode().getText()) {
                    case MetaCodeConstants.LAST_MENSTRUAL_PERIOD_DATE_KEY -> pregnancyDetailsDTO.setLastMenstrualPeriod(
                            observationComponentComponent.getValueDateTimeType().getValue());
                    case MetaCodeConstants.ESTIMATED_DELIVERY_DATE_KEY -> pregnancyDetailsDTO.setEstimatedDeliveryDate(
                            observationComponentComponent.getValueDateTimeType().getValue());
                    case MetaCodeConstants.GRAVIDA_KEY -> pregnancyDetailsDTO.setGravida(
                            observationComponentComponent.getValueStringType().getValue());
                    case MetaCodeConstants.PARITY_KEY -> pregnancyDetailsDTO.setParity(
                            observationComponentComponent.getValueStringType().getValue());
                    case MetaCodeConstants.PREGNANCY_FETUSES_NUMBER_KEY -> pregnancyDetailsDTO.setNoOfFetus(
                            observationComponentComponent.getValueStringType().getValue());
                    case MetaCodeConstants.MATERNAL_OUTCOMES_KEY -> pregnancyDetailsDTO.setMaternalOutcomes(
                            observationComponentComponent.getValueStringType().getValue());
                    case MetaCodeConstants.NEONATAL_OUTCOMES_KEY -> pregnancyDetailsDTO.setNeonatalOutcomes(
                            observationComponentComponent.getValueStringType().getValue());
                    case MetaCodeConstants.ACTUAL_DELIVERY_DATE -> pregnancyDetailsDTO.setActualDeliveryDate(
                            observationComponentComponent.getValueDateTimeType().getValue());
                    case MetaCodeConstants.GESTATIONAL_AGE_KEY -> pregnancyDetailsDTO.setGestationalAge(
                            observationComponentComponent.getValueStringType().getValue());
                    case MetaCodeConstants.IS_ON_TREATMENT_KEY -> pregnancyDetailsDTO.setIsOnTreatment(
                            Constants.YES.equals(observationComponentComponent.getValueCodeableConcept().getText()));
                    case MetaCodeConstants.IS_PREGNANT_KEY -> pregnancyDetailsDTO.setIsPregnant(
                            Constants.YES.equals(observationComponentComponent.getValueCodeableConcept().getText()));
                    case MetaCodeConstants.IS_PREGNANT_RISK_KEY ->
                            pregnancyDetailsDTO.setIsPregnancyRisk(
                                    observationComponentComponent.getValueBooleanType().getValue());
                }
            }
        }
    }

    public Observation updatePregnancyObservation(Observation oldPregnancyObservation,
                                                  PregnancyDetailsDTO pregnancyDetailsDTO) {

        Observation pregnancyObservation = new Observation();

        // id
        pregnancyObservation.setId(oldPregnancyObservation.getIdPart());

        // text
        pregnancyObservation.setText(commonConverter.getNarrative(FhirConstants.PREGNANCY));

        // status
        if (Boolean.TRUE.equals(pregnancyDetailsDTO.getIsPregnant())) {
            pregnancyObservation.setStatus(Observation.ObservationStatus.PRELIMINARY);
        } else {
            pregnancyObservation.setStatus(Observation.ObservationStatus.FINAL);
        }

        // code
        pregnancyObservation.setCode(fhirUtils.setCodes(MetaCodeConstants.PREGNANCY_KEY));

        // identifier
        Identifier identifier = new Identifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                .setValue(FhirConstants.PREGNANCY_DETAILS);
        pregnancyObservation.setIdentifier(List.of(identifier));

        // observation taken date
        DateTimeType effectiveDateTime;
        if (Objects.nonNull(pregnancyDetailsDTO.getProvenance().getModifiedDate())) {
            effectiveDateTime = new DateTimeType(pregnancyDetailsDTO.getProvenance().getModifiedDate());
        } else {
            effectiveDateTime = new DateTimeType(new Date());
        }
        pregnancyObservation.setEffective(effectiveDateTime);

        // component
        updatePregnancyComponent(pregnancyObservation, oldPregnancyObservation, pregnancyDetailsDTO);

        return pregnancyObservation;
    }

    /**
     * Update the pregnancy symptoms
     *
     * @param pregnancyObservation pregnancy observation
     * @param oldPregnancyObservation old pregnancy observation
     * @param pregnancyDetailsDTO contains pregnancy details
     */
    private void updatePregnancyComponent(Observation pregnancyObservation, Observation oldPregnancyObservation,
                                          PregnancyDetailsDTO pregnancyDetailsDTO) {

        Map<String, Observation.ObservationComponentComponent> componentMap = new HashMap<>();
        oldPregnancyObservation.getComponent().forEach(observationComponentComponent ->
            componentMap.put(observationComponentComponent.getCode().getText(), observationComponentComponent)
        );

        List<Observation.ObservationComponentComponent> components = new ArrayList<>();
        if (Objects.nonNull(pregnancyDetailsDTO.getIsInterestedToEnroll())) {
            components.add(fhirAssessmentMapper.createObservationComponent(pregnancyDetailsDTO.getIsInterestedToEnroll(),
                    MetaCodeConstants.IS_INTERESTED_TO_ENROLL_KEY));
        } else if (Objects.nonNull(
                fhirUtils.setCodes(MetaCodeConstants.IS_INTERESTED_TO_ENROLL_KEY).getText())) {
            components.add(componentMap.get(
                    fhirUtils.setCodes(MetaCodeConstants.IS_INTERESTED_TO_ENROLL_KEY).getText()));
        }
        componentMap.remove(fhirUtils.setCodes(MetaCodeConstants.IS_INTERESTED_TO_ENROLL_KEY).getText());

        if (Objects.nonNull(pregnancyDetailsDTO.getIsIptDrugProvided())) {
            components.add(fhirAssessmentMapper.createObservationComponent(pregnancyDetailsDTO.getIsIptDrugProvided(),
                    MetaCodeConstants.IS_IPT_DRUG_PROVIDED_KEY));
        } else if (Objects.nonNull(
                fhirUtils.setCodes(MetaCodeConstants.IS_IPT_DRUG_PROVIDED_KEY).getText())) {
            components.add(componentMap.get(
                    fhirUtils.setCodes(MetaCodeConstants.IS_IPT_DRUG_PROVIDED_KEY).getText()));
        }
        componentMap.remove(fhirUtils.setCodes(MetaCodeConstants.IS_IPT_DRUG_PROVIDED_KEY).getText());

        if (Objects.nonNull(pregnancyDetailsDTO.getIsIronFolateProvided())) {
            components.add(fhirAssessmentMapper.createObservationComponent(
                    pregnancyDetailsDTO.getIsIronFolateProvided(), MetaCodeConstants.IS_IRON_FOLATE_PROVIDED_KEY));
        } else if (Objects.nonNull(
                fhirUtils.setCodes(MetaCodeConstants.IS_IRON_FOLATE_PROVIDED_KEY).getText())) {
            components.add(componentMap.get(
                    fhirUtils.setCodes(MetaCodeConstants.IS_IRON_FOLATE_PROVIDED_KEY).getText()));
        }
        componentMap.remove(fhirUtils.setCodes(MetaCodeConstants.IS_IRON_FOLATE_PROVIDED_KEY).getText());

        if (Objects.nonNull(pregnancyDetailsDTO.getIsMosquitoNetProvided())) {
            components.add(fhirAssessmentMapper.createObservationComponent(pregnancyDetailsDTO.getIsMosquitoNetProvided(),
                    MetaCodeConstants.IS_MOSQUITO_NET_PROVIDED_KEY));
        } else if (Objects.nonNull(
                fhirUtils.setCodes(MetaCodeConstants.IS_MOSQUITO_NET_PROVIDED_KEY).getText())) {
            components.add(componentMap.get(
                    fhirUtils.setCodes(MetaCodeConstants.IS_MOSQUITO_NET_PROVIDED_KEY).getText()));
        }
        componentMap.remove(fhirUtils.setCodes(MetaCodeConstants.IS_MOSQUITO_NET_PROVIDED_KEY).getText());

        if (Objects.nonNull(pregnancyDetailsDTO.getAttendedAncClinic())) {
            components.add(fhirAssessmentMapper.createObservationComponent(pregnancyDetailsDTO.getAttendedAncClinic(),
                    MetaCodeConstants.ATTENDED_ANC_CLINIC_KEY));
        } else if (Objects.nonNull(
                fhirUtils.setCodes(MetaCodeConstants.ATTENDED_ANC_CLINIC_KEY).getText())) {
            components.add(componentMap.get(
                    fhirUtils.setCodes(MetaCodeConstants.ATTENDED_ANC_CLINIC_KEY).getText()));
        }
        componentMap.remove(fhirUtils.setCodes(MetaCodeConstants.ATTENDED_ANC_CLINIC_KEY).getText());

        if (Objects.nonNull(pregnancyDetailsDTO.getIsPregnant())) {
            components.add(fhirAssessmentMapper.createObservationComponent(pregnancyDetailsDTO.getIsPregnant(),
                    MetaCodeConstants.IS_PREGNANT_KEY));
        } else if (Objects.nonNull(
                fhirUtils.setCodes(MetaCodeConstants.IS_PREGNANT_KEY).getText())) {
            components.add(componentMap.get(
                    fhirUtils.setCodes(MetaCodeConstants.IS_PREGNANT_KEY).getText()));
        }
        componentMap.remove(fhirUtils.setCodes(MetaCodeConstants.IS_PREGNANT_KEY).getText());

        if (Objects.nonNull(pregnancyDetailsDTO.getIsOnTreatment())) {
            components.add(fhirAssessmentMapper.createObservationComponent(pregnancyDetailsDTO.getIsOnTreatment(),
                    MetaCodeConstants.IS_ON_TREATMENT_KEY));
        } else if (Objects.nonNull(
                fhirUtils.setCodes(MetaCodeConstants.IS_ON_TREATMENT_KEY).getText())) {
            components.add(componentMap.get(
                    fhirUtils.setCodes(MetaCodeConstants.IS_ON_TREATMENT_KEY).getText()));
        }
        componentMap.remove(fhirUtils.setCodes(MetaCodeConstants.IS_ON_TREATMENT_KEY).getText());

        if (Objects.nonNull(pregnancyDetailsDTO.getLastMenstrualPeriod())) {
            components.add(createDateComponent(pregnancyDetailsDTO.getLastMenstrualPeriod(),
                            MetaCodeConstants.LAST_MENSTRUAL_PERIOD_DATE_KEY));
        } else if (Objects.nonNull(
                fhirUtils.setCodes(MetaCodeConstants.LAST_MENSTRUAL_PERIOD_DATE_KEY).getText())) {
            components.add(componentMap.get(
                    fhirUtils.setCodes(MetaCodeConstants.LAST_MENSTRUAL_PERIOD_DATE_KEY).getText()));
        }
        componentMap.remove(fhirUtils.setCodes(MetaCodeConstants.LAST_MENSTRUAL_PERIOD_DATE_KEY).getText());

        if (Objects.nonNull(pregnancyDetailsDTO.getEstimatedDeliveryDate())) {
            components.add(createDateComponent(pregnancyDetailsDTO.getEstimatedDeliveryDate(),
                    MetaCodeConstants.ESTIMATED_DELIVERY_DATE_KEY));
        } else if (Objects.nonNull(
                fhirUtils.setCodes(MetaCodeConstants.ESTIMATED_DELIVERY_DATE_KEY).getText())) {
            components.add(componentMap.get(
                    fhirUtils.setCodes(MetaCodeConstants.ESTIMATED_DELIVERY_DATE_KEY).getText()));
        }
        componentMap.remove(fhirUtils.setCodes(MetaCodeConstants.ESTIMATED_DELIVERY_DATE_KEY).getText());

        if (Objects.nonNull(pregnancyDetailsDTO.getGravida())) {
            components.add(createStringComponent(pregnancyDetailsDTO.getGravida(),
                    MetaCodeConstants.GRAVIDA_KEY));
        } else if (Objects.nonNull(
                fhirUtils.setCodes(MetaCodeConstants.GRAVIDA_KEY).getText())) {
            components.add(componentMap.get(
                    fhirUtils.setCodes(MetaCodeConstants.GRAVIDA_KEY).getText()));
        }
        componentMap.remove(fhirUtils.setCodes(MetaCodeConstants.GRAVIDA_KEY).getText());

        if (Objects.nonNull(pregnancyDetailsDTO.getParity())) {
            components.add(createStringComponent(pregnancyDetailsDTO.getParity(),
                    MetaCodeConstants.PARITY_KEY));
        } else if (Objects.nonNull(
                fhirUtils.setCodes(MetaCodeConstants.PARITY_KEY).getText())) {
            components.add(componentMap.get(
                    fhirUtils.setCodes(MetaCodeConstants.PARITY_KEY).getText()));
        }
        componentMap.remove(fhirUtils.setCodes(MetaCodeConstants.PARITY_KEY).getText());

        if (Objects.nonNull(pregnancyDetailsDTO.getNoOfFetus())) {
            components.add(createStringComponent(pregnancyDetailsDTO.getNoOfFetus(),
                    MetaCodeConstants.PREGNANCY_FETUSES_NUMBER_KEY));
        } else if (Objects.nonNull(
                fhirUtils.setCodes(MetaCodeConstants.PREGNANCY_FETUSES_NUMBER_KEY).getText())) {
            components.add(componentMap.get(
                    fhirUtils.setCodes(MetaCodeConstants.PREGNANCY_FETUSES_NUMBER_KEY).getText()));
        }
        componentMap.remove(fhirUtils.setCodes(MetaCodeConstants.PREGNANCY_FETUSES_NUMBER_KEY).getText());

        if (Objects.nonNull(pregnancyDetailsDTO.getActualDeliveryDate())) {
            components.add(createDateComponent(pregnancyDetailsDTO.getActualDeliveryDate(),
                    MetaCodeConstants.ACTUAL_DELIVERY_DATE));
        } else if (Objects.nonNull(
                fhirUtils.setCodes(MetaCodeConstants.ACTUAL_DELIVERY_DATE).getText())) {
            components.add(componentMap.get(
                    fhirUtils.setCodes(MetaCodeConstants.ACTUAL_DELIVERY_DATE).getText()));
        }
        componentMap.remove(fhirUtils.setCodes(MetaCodeConstants.ACTUAL_DELIVERY_DATE).getText());

        if (Objects.nonNull(pregnancyDetailsDTO.getGestationalAge())) {
            components.add(createStringComponent(pregnancyDetailsDTO.getGestationalAge(),
                    MetaCodeConstants.GESTATIONAL_AGE_KEY));
        } else if (Objects.nonNull(
                fhirUtils.setCodes(MetaCodeConstants.GESTATIONAL_AGE_KEY).getText())) {
            components.add(componentMap.get(
                    fhirUtils.setCodes(MetaCodeConstants.GESTATIONAL_AGE_KEY).getText()));
        }
        componentMap.remove(fhirUtils.setCodes(MetaCodeConstants.GESTATIONAL_AGE_KEY).getText());

        if (Objects.nonNull(pregnancyDetailsDTO.getMaternalOutcomes())) {
            components.add(createStringComponent(pregnancyDetailsDTO.getMaternalOutcomes(),
                    MetaCodeConstants.MATERNAL_OUTCOMES_KEY));
        } else if (Objects.nonNull(
                fhirUtils.setCodes(MetaCodeConstants.MATERNAL_OUTCOMES_KEY).getText())) {
            components.add(componentMap.get(
                    fhirUtils.setCodes(MetaCodeConstants.MATERNAL_OUTCOMES_KEY).getText()));
        }
        componentMap.remove(fhirUtils.setCodes(MetaCodeConstants.MATERNAL_OUTCOMES_KEY).getText());

        if (Objects.nonNull(pregnancyDetailsDTO.getNeonatalOutcomes())) {
            components.add(createStringComponent(pregnancyDetailsDTO.getNeonatalOutcomes(),
                    MetaCodeConstants.NEONATAL_OUTCOMES_KEY));
        } else if (Objects.nonNull(
                fhirUtils.setCodes(MetaCodeConstants.NEONATAL_OUTCOMES_KEY).getText())) {
            components.add(componentMap.get(
                    fhirUtils.setCodes(MetaCodeConstants.NEONATAL_OUTCOMES_KEY).getText()));
        }
        componentMap.remove(fhirUtils.setCodes(MetaCodeConstants.NEONATAL_OUTCOMES_KEY).getText());

        if (Objects.nonNull(pregnancyDetailsDTO.getIsPregnancyRisk())) {
            components.add(createBooleanComponent(pregnancyDetailsDTO.getIsPregnancyRisk(),
                    MetaCodeConstants.IS_PREGNANT_RISK_KEY));
        } else if (Objects.nonNull(fhirUtils.setCodes(MetaCodeConstants.IS_PREGNANT_RISK_KEY).getText())) {
            components.add(componentMap.get(
                    fhirUtils.setCodes(MetaCodeConstants.IS_PREGNANT_RISK_KEY).getText()));
        }
        componentMap.remove(fhirUtils.setCodes(MetaCodeConstants.IS_PREGNANT_RISK_KEY).getText());

        if (Objects.nonNull(pregnancyDetailsDTO.getPregnancySymptoms()) &&
                !pregnancyDetailsDTO.getPregnancySymptoms().isEmpty()) {
            setPregnancySymptoms(pregnancyObservation, pregnancyDetailsDTO);
        } else {
            componentMap.forEach((key, component) -> pregnancyObservation.getComponent().add(component));
        }

        if (Objects.nonNull(pregnancyDetailsDTO.getPregnancyOtherSymptoms())) {
            commonConverter.setObservationNote(pregnancyObservation, MetaCodeConstants.PREGNANCY_OTHER_SYMPTOMS_KEY,
                    pregnancyDetailsDTO.getPregnancyOtherSymptoms());
        } else {
            pregnancyObservation.setNote(oldPregnancyObservation.getNote());
        }

        components.forEach(component -> pregnancyObservation.getComponent().add(component));
    }

}
