package com.mdtlabs.coreplatform.fhirmapper.converter;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.StringType;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.MetaDataDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.MetaCodeDetails;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.MetaCodeConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DiabetesDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GlucoseLogDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SymptomDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;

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

    private final RedisTemplate<String, Map<String, List<MetaDataDTO>>> metaRedisTemplate;

    public SymptomConverter(FhirUtils fhirUtils, RedisTemplate<String, Map<String, List<MetaDataDTO>>> metaRedisTemplate) {
        this.fhirUtils = fhirUtils;
        this.metaRedisTemplate = metaRedisTemplate;
    }

    /**
     * Converts symptom to FHIR Observation entity.
     *
     * @param symptoms List of patient symptoms.
     * @return The FHIR Observation entity representing.
     */
    public Observation createSymptomObservation(List<SymptomDTO> symptoms, Date recorderDate, String type) {
        Observation symptomObservation = new Observation();
        symptomObservation.setStatus(Observation.ObservationStatus.FINAL);
        if (Objects.nonNull(type)) {
            symptomObservation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                    .setValue(Constants.OBSERVATION_PATIENT_SYMPTOM.concat(type));
        }
        DateTimeType effectiveDateTime;
        if (Objects.nonNull(recorderDate)) {
            effectiveDateTime = new DateTimeType(recorderDate);
        } else {
            effectiveDateTime = new DateTimeType(new Date());
        }
        for (SymptomDTO symptomDTO : symptoms) {
            if (Objects.nonNull(type) && type.equals(symptomDTO.getType())) {
                Observation.ObservationComponentComponent symptomComponent =
                        new Observation.ObservationComponentComponent();
                symptomComponent.setCode(fhirUtils.setCodes(symptomDTO.getValue()));
                if (MetaCodeConstants.OTHER_KEY.equals(symptomDTO.getValue())) {
                    symptomComponent.setCode(fhirUtils.setCodes(MetaCodeConstants.OTHER_KEY));
                    if (Objects.nonNull(symptomDTO.getOtherSymptom())) {
                        symptomComponent.setValue(new StringType(symptomDTO.getOtherSymptom()));
                    }
                }
                symptomObservation.addComponent(symptomComponent);
            }
        }
        symptomObservation.setEffective(effectiveDateTime);
        return symptomObservation;
    }

    /**
     * <p>
     * Creates an Observation object to record a symptom based on the given GlucoseLogDTO and recording date.
     * </p>
     *
     * This method takes a GlucoseLogDTO object, which contains details about a glucose log entry,
     * and a Date object representing the date when the observation is recorded. It then creates
     * and returns an Observation object that encapsulates this information for further processing
     * or storage.
     *
     * @param glucoseLogDTO the data transfer object containing details about the glucose log entry
     * @param recorderDate the date when the observation is recorded
     * @return an Observation object representing the recorded symptom
     */
    public Observation createSymptomObservation(GlucoseLogDTO glucoseLogDTO, Date recorderDate, String type) {
        List<DiabetesDTO> symptoms = glucoseLogDTO.getDiabetes();
        Observation symptomObservation = new Observation();
        if (Objects.nonNull(type)) {
            symptomObservation.addIdentifier().setSystem(FhirIdentifierConstants.OBSERVATION_TYPE_SYSTEM_URL)
                    .setValue(Constants.OBSERVATION_PATIENT_SYMPTOM.concat(type));
        }
        DateTimeType effectiveDateTime;
        if (Objects.nonNull(recorderDate)) {
            effectiveDateTime = new DateTimeType(recorderDate);
        } else {
            effectiveDateTime = new DateTimeType(new Date());
        }
        for (DiabetesDTO symptomDTO : symptoms) {
            Observation.ObservationComponentComponent symptomComponent =
                    new Observation.ObservationComponentComponent();

            if (Objects.equals(MetaCodeConstants.NO_SYMPTOMS_KEY, symptomDTO.getValue())) {
                symptomDTO.setName(MetaCodeConstants.NO_SYMPTOMS_DIABETES_KEY);
            }
            symptomComponent.setCode(fhirUtils.setCodes(symptomDTO.getValue()));
            if (MetaCodeConstants.OTHER_KEY.equals(symptomDTO.getValue())) {
                symptomComponent.setCode(fhirUtils.setCodes(MetaCodeConstants.OTHER_KEY));
                if (Objects.nonNull(glucoseLogDTO.getDiabetesOtherSymptoms())) {
                    symptomComponent.setValue(new StringType(glucoseLogDTO.getDiabetesOtherSymptoms()));
                }
            }
            symptomObservation.addComponent(symptomComponent);
        }
        symptomObservation.setEffective(effectiveDateTime);
        return symptomObservation;
    }


    /**
     * Get the symptom name list for the given bundle of observations.
     *
     * @param bundle the bundle of observations containing the patient symptoms
     * @return the list of symptoms
     */
    public List<String> getSymptomListByBundle(Bundle bundle, boolean isBpLog) {
        List<String> symptoms = new ArrayList<>();
        for (Bundle.BundleEntryComponent bundleEntryComponent : bundle.getEntry()) {
            Observation observation = ((Observation) bundleEntryComponent.getResource());
            for (Observation.ObservationComponentComponent observationComponent : observation.getComponent()) {
                String text =
                        observation.getIdentifier().stream().anyMatch(
                                identifier -> Constants.OBSERVATION_PATIENT_SYMPTOM.equals(identifier.getValue()))
                                ? getSymptomText(observationComponent.getCode().getText(), isBpLog ?
                                Constants.HYPERTENSION : Constants.DIABETES)
                                : fhirUtils.getText(observationComponent.getCode().getText());
                if (Objects.nonNull(text)) {
                    symptoms.add(text);
                }
            }
        }
        return symptoms;
    }

    /**
     * Retrieves and returns the display value of a symptom based on a given
     * key and type.
     *
     * @param key  to retrieve the corresponding text or display value.
     * @param type to specify the type of the symptom for which you want to retrieve the text.
     * @return returns a `String` value, specifically the display value of a
     * symptom based on the provided key and type parameters.
     */
    public String getSymptomText(String key, String type) {
        MetaCodeDetails codeDetails = fhirUtils.getCodeDetails().get(key);
        Map<String, List<MetaDataDTO>> valuesMap = metaRedisTemplate.opsForValue().get(Constants.META);
        if (Objects.nonNull(valuesMap) && !valuesMap.isEmpty()) {
            if (Objects.isNull(codeDetails)
                    || Objects.isNull(codeDetails.getFormName())
                    || !valuesMap.containsKey(codeDetails.getFormName())) {
                codeDetails = new MetaCodeDetails();
                codeDetails.setFormName(Constants.META);
            }
            for (MetaDataDTO metaDataDTO : valuesMap.get(codeDetails.getFormName())) {
                if (key.equals(metaDataDTO.getValue()) && type.equals(metaDataDTO.getType())) {
                    return metaDataDTO.getDisplayValue();
                }
            }
        }
        return null;
    }

    /**
     * Resolves a stored symptom code (e.g. {@code unableToSpeakSlurredSpeech}) to its display name
     * (e.g. {@code Unable to speak, Slurred speech}) using Redis meta {@code symptom} rows first,
     * then {@link FhirUtils#getText(String)}. Falls back to the raw code when no mapping exists.
     *
     * @param symptomValue symptom {@code value} code from FHIR Observation component text
     * @return human-readable symptom name, or the original code if unresolved
     */
    public String resolveSymptomDisplayName(String symptomValue) {
        if (Objects.isNull(symptomValue) || symptomValue.isBlank()) {
            return symptomValue;
        }
        String trimmed = symptomValue.trim();
        String fromSymptomTable = findSymptomDisplayNameInMeta(trimmed);
        if (Objects.nonNull(fromSymptomTable) && !fromSymptomTable.isBlank()) {
            return fromSymptomTable;
        }
        String fromMetaCode = fhirUtils.getText(trimmed);
        return Objects.nonNull(fromMetaCode) && !fromMetaCode.isBlank() ? fromMetaCode : trimmed;
    }

    private String findSymptomDisplayNameInMeta(String symptomValue) {
        Map<String, List<MetaDataDTO>> valuesMap = metaRedisTemplate.opsForValue().get(Constants.META);
        if (Objects.isNull(valuesMap) || valuesMap.isEmpty()) {
            return null;
        }
        List<MetaDataDTO> symptoms = valuesMap.get(Constants.SYMPTOM);
        if (Objects.isNull(symptoms) || symptoms.isEmpty()) {
            return null;
        }
        return findMatchingSymptomDisplay(symptoms, symptomValue);
    }

    /**
     * Prefers an NCD symptom display name when multiple meta rows match {@code symptomValue}.
     */
    private String findMatchingSymptomDisplay(List<MetaDataDTO> symptoms, String symptomValue) {
        String anyMatch = null;
        for (MetaDataDTO metaDataDTO : symptoms) {
            if (matchesSymptomValue(metaDataDTO, symptomValue)) {
                String display = resolveMetaSymptomName(metaDataDTO);
                if (Objects.nonNull(display) && !display.isBlank()) {
                    if (Constants.NCD_SYMPTOM.equals(metaDataDTO.getType())) {
                        return display;
                    }
                    if (Objects.isNull(anyMatch)) {
                        anyMatch = display;
                    }
                }
            }
        }
        return anyMatch;
    }

    private String resolveMetaSymptomName(MetaDataDTO metaDataDTO) {
        if (Objects.nonNull(UserContextHolder.getUserDto())) {
            String display = metaDataDTO.getDisplayValue();
            if (Objects.nonNull(display) && !display.isBlank()) {
                return display;
            }
        }
        return metaDataDTO.getName();
    }

    private boolean matchesSymptomValue(MetaDataDTO metaDataDTO, String symptomValue) {
        if (Objects.isNull(metaDataDTO.getValue())) {
            return false;
        }
        return symptomValue.equals(String.valueOf(metaDataDTO.getValue()));
    }
}
