package com.mdtlabs.coreplatform.fhirmapper.converter;

import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.MetaCodeConstants;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.pregnancy.PregnancyAncDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.pregnancy.PregnancySymptomDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;

import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.StringType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Date;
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
    public Observation createPregnancyObservation(PregnancyAncDTO pregnancyAncDTO, Date recorderDate) {
        Observation pregnancyObservation = new Observation();
        pregnancyObservation.setStatus(Observation.ObservationStatus.FINAL);
        DateTimeType effectiveDateTime;
        pregnancyObservation.setCode(fhirUtils.setCodes(MetaCodeConstants.PREGNANCY_ANC_KEY));

        if (pregnancyAncDTO.getIsPregnant().booleanValue()) {
            pregnancyObservation.getCode().addCoding(fhirUtils.setCodes(
                    MetaCodeConstants.IS_PREGNANT_KEY).getCoding().getFirst());
        }
        if (pregnancyAncDTO.getIsIptDrugProvided().booleanValue()) {
            pregnancyObservation.getCode().addCoding(fhirUtils.setCodes(
                    MetaCodeConstants.IS_IPT_DRUG_PROVIDED_KEY).getCoding().getFirst());
        }
        if (pregnancyAncDTO.getIsMosquitoNetProvided().booleanValue()) {
            pregnancyObservation.getCode().addCoding(fhirUtils.setCodes(
                    MetaCodeConstants.IS_MOSQUITO_NET_PROVIDED_KEY).getCoding().getFirst());
        }
        if (pregnancyAncDTO.getIsInterestedToEnroll().booleanValue()) {
            commonConverter.setObservationNote(pregnancyObservation, MetaCodeConstants.IS_INTERESTED_TO_ENROLL_KEY,
                    pregnancyAncDTO.getIsInterestedToEnroll().toString());
        }
        if (pregnancyAncDTO.getIsIronFolateProvided().booleanValue()) {
            pregnancyObservation.getCode().addCoding(fhirUtils.setCodes
                    (MetaCodeConstants.IS_IRON_FOLATE_PROVIDED_KEY).getCoding().getFirst());
        }
        if (pregnancyAncDTO.getAttendedAncClinic().booleanValue()) {
            pregnancyObservation.getCode().addCoding(fhirUtils.setCodes(
                    MetaCodeConstants.ATTENDED_ANC_CLINIC_KEY).getCoding().getFirst());
        }

        if (Objects.nonNull(recorderDate)) {
            effectiveDateTime = new DateTimeType(recorderDate);
        } else {
            effectiveDateTime = new DateTimeType(new Date());
        }

        if (Objects.nonNull(pregnancyAncDTO.getPregnancySymptoms()) &&
             ! pregnancyAncDTO.getPregnancySymptoms().isEmpty()) {
            setPregnancySymptoms(pregnancyObservation, pregnancyAncDTO);
        }
        setPregnancyCommonComponent(pregnancyObservation, pregnancyAncDTO);
        pregnancyObservation.setEffective(effectiveDateTime);
        return pregnancyObservation;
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
}
