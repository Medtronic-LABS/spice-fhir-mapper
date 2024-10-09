package com.mdtlabs.coreplatform.fhirmapper.converter;

import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.MetaCodeConstants;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.pregnancy.PregnancyAncDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.pregnancy.PregnancySymptomDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;

import org.hl7.fhir.r4.model.BooleanType;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.IntegerType;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.StringType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;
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

    @Autowired
    public PregnancyConverter(FhirUtils fhirUtils, CommonConverter commonConverter) {
        this.fhirUtils = fhirUtils;
        this.commonConverter = commonConverter;
    }

    /**
     * <p>
     * Converts the Patient Pregnancy DTO to FHIR Observation entity.
     * </p>
     *
     * @param pregnancyAncDTO   The pregnancy details to convert.
     *
     * @return The FHIR Observation entity representing the Pregnancy observation.
     */
    public Observation createPregnancyAncObservation(PregnancyAncDTO pregnancyAncDTO, Date recorderDate) {
        Observation pregnancyObservation = new Observation();
        pregnancyObservation.setStatus(Observation.ObservationStatus.FINAL);
        pregnancyObservation.setCode(fhirUtils.setCodes(MetaCodeConstants.PREGNANCY_KEY));

        // identifier
        pregnancyObservation.addIdentifier().setSystem(StringUtil.concatString(FhirConstants.MDT_LABS_SYSTEM_URL,
                FhirConstants.PREGNANCY_IDENTIFIER)).setValue(FhirConstants.PREGNANCY_ANC);

        if (Boolean.TRUE.equals(pregnancyAncDTO.getIsPregnant())) {
            commonConverter.setObservationCode(pregnancyObservation, fhirUtils.setCodes(
                    MetaCodeConstants.IS_PREGNANT_KEY));
        }
        if (Boolean.TRUE.equals(pregnancyAncDTO.getIsIptDrugProvided())) {
            commonConverter.setObservationCode(pregnancyObservation, fhirUtils.setCodes(
                    MetaCodeConstants.IS_IPT_DRUG_PROVIDED_KEY));
        }
        if (Boolean.TRUE.equals(pregnancyAncDTO.getIsMosquitoNetProvided())) {
            commonConverter.setObservationCode(pregnancyObservation, fhirUtils.setCodes(
                    MetaCodeConstants.IS_MOSQUITO_NET_PROVIDED_KEY));
        }
        if (Boolean.TRUE.equals(pregnancyAncDTO.getIsInterestedToEnroll())) {
            commonConverter.setObservationNote(pregnancyObservation, MetaCodeConstants.IS_INTERESTED_TO_ENROLL_KEY,
                    pregnancyAncDTO.getIsInterestedToEnroll().toString());
        }
        if (Boolean.TRUE.equals(pregnancyAncDTO.getIsIronFolateProvided())) {
            commonConverter.setObservationCode(pregnancyObservation, fhirUtils.setCodes(
                    MetaCodeConstants.IS_IRON_FOLATE_PROVIDED_KEY));
        }
        if (Boolean.TRUE.equals(pregnancyAncDTO.getAttendedAncClinic())) {
            commonConverter.setObservationCode(pregnancyObservation, fhirUtils.setCodes(
                    MetaCodeConstants.ATTENDED_ANC_CLINIC_KEY));
        }

        DateTimeType effectiveDateTime;
        if (Objects.nonNull(recorderDate)) {
            effectiveDateTime = new DateTimeType(recorderDate);
        } else {
            effectiveDateTime = new DateTimeType(new Date());
        }
        pregnancyObservation.setEffective(effectiveDateTime);

        if (Objects.nonNull(pregnancyAncDTO.getPregnancySymptoms()) &&
             ! pregnancyAncDTO.getPregnancySymptoms().isEmpty()) {
            setPregnancySymptoms(pregnancyObservation, pregnancyAncDTO);
        }
        setPregnancyCommonComponent(pregnancyObservation, pregnancyAncDTO);
        return pregnancyObservation;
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
        pregnancyObservation.setStatus(Observation.ObservationStatus.FINAL);

        // code
        pregnancyObservation.setCode(fhirUtils.setCodes(MetaCodeConstants.PREGNANCY_KEY));

        // identifier
        Identifier identifier = new Identifier().setSystem(StringUtil.concatString(FhirConstants.MDT_LABS_SYSTEM_URL,
                FhirConstants.PREGNANCY_IDENTIFIER))
                .setValue(Boolean.TRUE.equals(pregnancyDetailsDTO.getIsPregnancyAnc())
                ? FhirConstants.PREGNANCY_ANC : FhirConstants.PREGNANCY);
        pregnancyObservation.setIdentifier(List.of(identifier));

        // observation taken date
        DateTimeType effectiveDateTime;
        if (Objects.nonNull(pregnancyDetailsDTO.getProvenance().getModifiedDate())) {
            effectiveDateTime = new DateTimeType(pregnancyDetailsDTO.getProvenance().getModifiedDate());
        } else {
            effectiveDateTime = new DateTimeType(new Date());
        }
        pregnancyObservation.setEffective(effectiveDateTime);

        if (Boolean.TRUE.equals(pregnancyDetailsDTO.getIsPregnant())) {
            commonConverter.setObservationCode(pregnancyObservation, fhirUtils.setCodes(
                    MetaCodeConstants.IS_PREGNANT_KEY));
        }

        setLastMenstrualPeriodComponent(pregnancyObservation, pregnancyDetailsDTO.getLastMenstrualPeriod());
        setEstimatedDeliveryDateComponent(pregnancyObservation, pregnancyDetailsDTO.getEstimatedDeliveryDate());
        setGravidaComponent(pregnancyObservation, pregnancyDetailsDTO.getGravida());
        setParityComponent(pregnancyObservation, pregnancyDetailsDTO.getParity());
        setPregnancyFetusesNumberComponent(pregnancyObservation, pregnancyDetailsDTO.getNoOfFetus());
        setActualDeliveryDateComponent(pregnancyObservation, pregnancyDetailsDTO.getActualDeliveryDate());
        setGestationalAgeComponent(pregnancyObservation, pregnancyDetailsDTO.getGestationalAge());
        setMaternalOutcomesComponent(pregnancyObservation, pregnancyDetailsDTO.getMaternalOutcomes());
        setNeonatalOutcomesComponent(pregnancyObservation, pregnancyDetailsDTO.getNeonatalOutcomes());
        setIsOnTreatmentComponent(pregnancyObservation, pregnancyDetailsDTO.getIsOnTreatment());
        setDiagnosisTimeComponent(pregnancyObservation, pregnancyDetailsDTO.getDiagnosisTime());

        return pregnancyObservation;
    }

    /**
     * Set the diagnosis time component in the pregnancy observation
     *
     * @param pregnancyObservation pregnancy observation to set the diagnosis time component
     * @param diagnosisTime diagnosis time to create the component
     */
    private void setDiagnosisTimeComponent(Observation pregnancyObservation, Date diagnosisTime) {
        // diagnosis time
        if (Objects.nonNull(diagnosisTime)) {
            Observation.ObservationComponentComponent diagnosisTimeComponent
                    = new Observation.ObservationComponentComponent();
            diagnosisTimeComponent.setCode(fhirUtils.setCodes(MetaCodeConstants.DIAGNOSIS_TIME_KEY));
            diagnosisTimeComponent.setValue(new DateTimeType(diagnosisTime));
            pregnancyObservation.addComponent(diagnosisTimeComponent);
        }
    }

    /**
     * Set the is on treatment component in the pregnancy observation
     *
     * @param pregnancyObservation pregnancy observation to set the is on treatment component
     * @param isOnTreatment isOnTreatment to create the component
     */
    private void setIsOnTreatmentComponent(Observation pregnancyObservation, Boolean isOnTreatment) {
        // is on treatment
        if (Objects.nonNull(isOnTreatment)) {
            Observation.ObservationComponentComponent isOnTreatmentComponent
                    = new Observation.ObservationComponentComponent();
            isOnTreatmentComponent.setCode(fhirUtils.setCodes(MetaCodeConstants.IS_ON_TREATMENT_KEY));
            isOnTreatmentComponent.setValue(new BooleanType(isOnTreatment));
            pregnancyObservation.addComponent(isOnTreatmentComponent);
        }
    }

    /**
     * Set the gestational age component in the pregnancy observation
     *
     * @param pregnancyObservation pregnancy observation to set the gestational age component
     * @param gestationalAge gestational age to create the component
     */
    private void setGestationalAgeComponent(Observation pregnancyObservation, Integer gestationalAge) {
        // gestational age
        if (Objects.nonNull(gestationalAge)) {
            Observation.ObservationComponentComponent gestationalAgeComponent
                    = new Observation.ObservationComponentComponent();
            gestationalAgeComponent.setCode(fhirUtils.setCodes(MetaCodeConstants.GESTATIONAL_AGE_KEY));
            gestationalAgeComponent.setValue(new IntegerType(gestationalAge));
            pregnancyObservation.addComponent(gestationalAgeComponent);
        }
    }

    /**
     * Set the actual delivery date component in the pregnancy observation
     *
     * @param pregnancyObservation pregnancy observation to set the actual delivery date component
     * @param actualDeliveryDate actual delivery date to create the component
     */
    private void setActualDeliveryDateComponent(Observation pregnancyObservation, Date actualDeliveryDate) {
        // actual deliveryDate
        if (Objects.nonNull(actualDeliveryDate)) {
            Observation.ObservationComponentComponent actualDeliveryDateComponent
                    = new Observation.ObservationComponentComponent();
            actualDeliveryDateComponent.setCode(fhirUtils.setCodes(MetaCodeConstants.ACTUAL_DELIVERY_DATE));
            actualDeliveryDateComponent.setValue(new DateTimeType(actualDeliveryDate));
            pregnancyObservation.addComponent(actualDeliveryDateComponent);
        }
    }

    /**
     * Set the maternal outcomes component in the pregnancy observation
     *
     * @param pregnancyObservation pregnancy observation to set the maternal outcomes component
     * @param maternalOutcomes maternal outcomes to create the component
     */
    private void setMaternalOutcomesComponent(Observation pregnancyObservation, String maternalOutcomes) {
        // maternal outcomes
        if (Objects.nonNull(maternalOutcomes)) {
            Observation.ObservationComponentComponent maternalOutcomesComponent
                    = new Observation.ObservationComponentComponent();
            maternalOutcomesComponent.setCode(fhirUtils.setCodes(MetaCodeConstants.MATERNAL_OUTCOMES_KEY));
            maternalOutcomesComponent.setValue(new StringType(maternalOutcomes));
            pregnancyObservation.addComponent(maternalOutcomesComponent);
        }
    }

    /**
     * Set the neonatel outcomes component in the pregnancy observation
     *
     * @param pregnancyObservation pregnancy observation to set the neonatal outcomes component
     * @param neonatalOutcomes neonatal outcomes to create the component
     */
    private void setNeonatalOutcomesComponent(Observation pregnancyObservation, String neonatalOutcomes) {
        // neonatal outcomes
        if (Objects.nonNull(neonatalOutcomes)) {
            Observation.ObservationComponentComponent neonatalOutcomesComponent
                    = new Observation.ObservationComponentComponent();
            neonatalOutcomesComponent.setCode(fhirUtils.setCodes(MetaCodeConstants.NEONATAL_OUTCOMES_KEY));
            neonatalOutcomesComponent.setValue(new StringType(neonatalOutcomes));
            pregnancyObservation.addComponent(neonatalOutcomesComponent);
        }
    }

    /**
     * Set the no of fetus component in the pregnancy observation
     *
     * @param pregnancyObservation pregnancy observation to set the no of fetus component
     * @param noOfFetus no of fetus component to create
     */
    private void setPregnancyFetusesNumberComponent(Observation pregnancyObservation, String noOfFetus) {
        // pregnancy fetuses number
        if (Objects.nonNull(noOfFetus)) {
            Observation.ObservationComponentComponent pregnancyFetusesNumberComponent
                    = new Observation.ObservationComponentComponent();
            pregnancyFetusesNumberComponent.setCode(fhirUtils.setCodes(MetaCodeConstants.PREGNANCY_FETUSES_NUMBER_KEY));
            pregnancyFetusesNumberComponent.setValue(new StringType(noOfFetus));
            pregnancyObservation.addComponent(pregnancyFetusesNumberComponent);
        }
    }

    /**
     * Set the parity component in the pregnancy observation
     *
     * @param pregnancyObservation pregnancy observation to set the parity component
     * @param parity parity to create the component
     */
    private void setParityComponent(Observation pregnancyObservation, String parity) {
        // parity
        if (Objects.nonNull(parity)) {
            Observation.ObservationComponentComponent parityComponent = new Observation.ObservationComponentComponent();
            parityComponent.setCode(fhirUtils.setCodes(MetaCodeConstants.PARITY_KEY));
            parityComponent.setValue(new StringType(parity));
            pregnancyObservation.addComponent(parityComponent);
        }
    }

    /**
     * Set the gravida component in the pregnancy observation
     *
     * @param pregnancyObservation pregnancy observation to set the gravida component
     * @param gravida gravida to create the component
     */
    private void setGravidaComponent(Observation pregnancyObservation, String gravida) {
        // gravida
        if (Objects.nonNull(gravida)) {
            Observation.ObservationComponentComponent gravidaComponent = new Observation.ObservationComponentComponent();
            gravidaComponent.setCode(fhirUtils.setCodes(MetaCodeConstants.GRAVIDA_KEY));
            gravidaComponent.setValue(new StringType(gravida));
            pregnancyObservation.addComponent(gravidaComponent);
        }
    }

    /**
     * Set the estimated delivery date component in the pregnancy observation
     *
     * @param pregnancyObservation pregnancy observation to set the estimated delivery date component
     * @param estimatedDeliveryDate estimated delivery date to create the component
     */
    private void setEstimatedDeliveryDateComponent(Observation pregnancyObservation, Date estimatedDeliveryDate) {
        // estimated delivery date
        if (Objects.nonNull(estimatedDeliveryDate)) {
            Observation.ObservationComponentComponent estimatedDeliveryDateComponent
                    = new Observation.ObservationComponentComponent();
            estimatedDeliveryDateComponent.setCode(fhirUtils.setCodes(MetaCodeConstants.ESTIMATED_DELIVERY_DATE_KEY));
            estimatedDeliveryDateComponent.setValue(new DateTimeType(estimatedDeliveryDate));
            pregnancyObservation.addComponent(estimatedDeliveryDateComponent);
        }
    }

    /**
     * Set the last menstrual period component in the observation.
     *
     * @param pregnancyObservation pregnancy observation to set the menstrual period component
     * @param lastMenstrualPeriod menstrual period date
     */
    private void setLastMenstrualPeriodComponent(Observation pregnancyObservation, Date lastMenstrualPeriod) {
        // last menstrual period
        if (Objects.nonNull(lastMenstrualPeriod)) {
            Observation.ObservationComponentComponent lastMenstrualPeriodComponent
                    = new Observation.ObservationComponentComponent();
            lastMenstrualPeriodComponent.setCode(fhirUtils.setCodes(MetaCodeConstants.LAST_MENSTRUAL_PERIOD_DATE_KEY));
            lastMenstrualPeriodComponent.setValue(new DateTimeType(lastMenstrualPeriod));
            pregnancyObservation.addComponent(lastMenstrualPeriodComponent);
        }
    }

    /**
     * <p>
     * Set pregnant symptoms to FHIR observation entity using pregnancy details.
     * </p>
     *
     * @param observation       The FHIR Observation entity.
     * @param pregnancyAncDTO   The pregnancy details DTO.
     *
     */
    private void setPregnancySymptoms(Observation observation,
                                     PregnancyAncDTO pregnancyAncDTO) {
        for (PregnancySymptomDTO pregnancySymptomDTO: pregnancyAncDTO.getPregnancySymptoms()) {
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
     * <p>
     * Set pregnant common components to FHIR observation entity using
     * patient pregnancy details.
     * </p>
     *
     * @param observation       The FHIR Observation entity.
     * @param pregnancyAncDTO   The pregnancy details DTO.
     *
     */
    private void setPregnancyCommonComponent(Observation observation,
                                      PregnancyAncDTO pregnancyAncDTO) {
        if (Objects.nonNull(pregnancyAncDTO.getGestationalPeriod())) {
            Observation.ObservationComponentComponent gestationalPeriodComponent =
                    new Observation.ObservationComponentComponent();
            gestationalPeriodComponent.setCode(fhirUtils.setCodes(
                    MetaCodeConstants.GESTATIONAL_PERIOD_KEY
            ));
            gestationalPeriodComponent.setValue(new StringType(
                    pregnancyAncDTO.getGestationalPeriod()));
            observation.addComponent(gestationalPeriodComponent);
        }
        if (Objects.nonNull(pregnancyAncDTO.getLastMenstrualPeriodDate())) {
            Observation.ObservationComponentComponent lastMenstrualPeriodComponent =
                    new Observation.ObservationComponentComponent();
            lastMenstrualPeriodComponent.setCode(fhirUtils.setCodes(
                    MetaCodeConstants.LAST_MENSTRUAL_PERIOD_DATE_KEY
            ));
            lastMenstrualPeriodComponent.setValue(new DateTimeType(
                    pregnancyAncDTO.getLastMenstrualPeriodDate()));
            observation.addComponent(lastMenstrualPeriodComponent);
        }
        if (Objects.nonNull(pregnancyAncDTO.getPregnancyOtherSymptoms())) {
            commonConverter.setObservationNote(observation, MetaCodeConstants.PREGNANCY_OTHER_SYMPTOMS_KEY,
                    pregnancyAncDTO.getPregnancyOtherSymptoms());
        }
    }

    /**
     * Converts the observation to {@link PregnancyDetailsDTO}.
     *
     * @param pregnancyDetailsDTO {@link PregnancyDetailsDTO}
     * @param observation the observation to convert to the pregnancy details
     */
    public void convertObservationToPregnancyDetails(PregnancyDetailsDTO pregnancyDetailsDTO, Observation observation) {
        for (Coding coding : observation.getCode().getCoding()) {
            if (fhirUtils.getCodeDetails().get(MetaCodeConstants.IS_PREGNANT_KEY).getCodes().getFirst().getDisplay()
                    .equals(coding.getDisplay())) {
                pregnancyDetailsDTO.setIsPregnant(true);
            }
        }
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
                        observationComponentComponent.getValueIntegerType().getValue());
                case MetaCodeConstants.DIAGNOSIS_TIME_KEY -> pregnancyDetailsDTO.setDiagnosisTime(
                        observationComponentComponent.getValueDateTimeType().getValue());
                case MetaCodeConstants.IS_ON_TREATMENT_KEY -> pregnancyDetailsDTO.setIsOnTreatment(
                        observationComponentComponent.getValueBooleanType().getValue());
            }
        }
    }

}
