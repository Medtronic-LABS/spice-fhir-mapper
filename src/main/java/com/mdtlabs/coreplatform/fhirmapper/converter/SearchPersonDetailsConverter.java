package com.mdtlabs.coreplatform.fhirmapper.converter;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioMetricsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BpLogDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GlucoseLogDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.fhir.PersonDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.pregnancy.PregnancyAncDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDetailsResponseDTO;

import org.hl7.fhir.r4.model.Observation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * <p>
 * Converts FHIR Observation entity to Search person details DTO.
 * </p>
 *
 * @author Gokul
 * @version 1.0
 * @since 2024-08-23
 */
@Component
public class SearchPersonDetailsConverter {
    private final SpiceConverter spiceConverter;

    @Autowired
    public SearchPersonDetailsConverter(SpiceConverter spiceConverter) {
        this.spiceConverter = spiceConverter;
    }

    /**
     * <p>
     * Set blood pressure log details to search person details DTO using FHIR Observation entity.
     * </p>
     *
     * @param patientDetailsResponseDTO  The search person details DTO
     * @param observation             The FHIR Observation entity.
     *
     */
    private void setBpLogDetails(PatientDetailsResponseDTO patientDetailsResponseDTO,
                                 Observation observation) {
        if (Objects.nonNull(observation)) {
            BpLogDTO bpLogDTO = new BpLogDTO();
            spiceConverter.setBpLogDTO(observation, bpLogDTO);
            patientDetailsResponseDTO.setBpLogDetails(bpLogDTO.getBpLogDetails());
            patientDetailsResponseDTO.setIsHtnDiagnosis(bpLogDTO.getIsBeforeHtnDiagnosis());
            patientDetailsResponseDTO.setAvgSystolic(bpLogDTO.getAvgSystolic());
            patientDetailsResponseDTO.setAvgDiastolic(bpLogDTO.getAvgDiastolic());
        }
    }

    /**
     * <p>
     * Set blood glucose log details to search person details DTO using FHIR Observation entity.
     * </p>
     *
     * @param patientDetailsResponseDTO  The search person details DTO
     * @param observation             The FHIR Observation entity.
     *
     */
    private void setGlucoseLogDetails(PatientDetailsResponseDTO patientDetailsResponseDTO,
                                      Observation observation) {
        if (Objects.nonNull(observation)) {
            GlucoseLogDTO glucoseLogDTO = new GlucoseLogDTO();
            spiceConverter.setGlucoseLogDTO(observation, glucoseLogDTO);
            patientDetailsResponseDTO.setGlucoseUnit(glucoseLogDTO.getGlucoseUnit());
            patientDetailsResponseDTO.setGlucoseType(glucoseLogDTO.getGlucoseType());
            if (Constants.ZERO_DOUBLE < glucoseLogDTO.getGlucoseValue()) {
                patientDetailsResponseDTO.setGlucoseValue(glucoseLogDTO.getGlucoseValue());
                patientDetailsResponseDTO.setGlucoseDateTime(glucoseLogDTO.getGlucoseDateTime());
            }
            patientDetailsResponseDTO.setHba1c(glucoseLogDTO.getHba1c());
            patientDetailsResponseDTO.setHba1cUnit(glucoseLogDTO.getHba1cUnit());
            patientDetailsResponseDTO.setHba1cDateTime(glucoseLogDTO.getHba1cDateTime());
            patientDetailsResponseDTO.setIsDiabetesDiagnosis(glucoseLogDTO.getIsBeforeDiabetesDiagnosis());
            patientDetailsResponseDTO.setLastMealTime(glucoseLogDTO.getLastMealTime());
            patientDetailsResponseDTO.setDiabetes(glucoseLogDTO.getDiabetes());
            patientDetailsResponseDTO.setDiabetesOtherSymptoms(glucoseLogDTO.getDiabetesOtherSymptoms());
        }
    }

    /**
     * <p>
     * Set pregnancy anc details to search person details DTO
     * using FHIR Observation entity.
     * </p>
     *
     * @param patientDetailsResponseDTO  The search person details DTO
     * @param observation             The FHIR Observation entity.
     *
     */
    private void setPregnancyAncDetails(PatientDetailsResponseDTO patientDetailsResponseDTO,
                                        Observation observation) {
        if (Objects.nonNull(observation)) {
            PregnancyAncDTO pregnancyAncDTO = new PregnancyAncDTO();
            spiceConverter.setPregnancyDetails(observation, pregnancyAncDTO);
            this.setPregnancyDetails(patientDetailsResponseDTO, pregnancyAncDTO);
        }
    }

    /**
     * <p>
     * Set pregnancy details to search person details DTO
     * using FHIR Observation entity.
     * </p>
     *
     * @param patientDetailsResponseDTO  The search person details DTO
     * @param pregnancyAncDTO         The pregnancy Anc DTO.
     *
     */
    private void setPregnancyDetails(PatientDetailsResponseDTO patientDetailsResponseDTO,
                                     PregnancyAncDTO pregnancyAncDTO) {
        if (Objects.nonNull(pregnancyAncDTO.getLastMenstrualPeriodDate())) {
            patientDetailsResponseDTO.setLastMenstrualPeriodDate(
                    pregnancyAncDTO.getLastMenstrualPeriodDate());
        }
    }

    /**
     * <p>
     * Checks whether the observation is taken last 24 hours or not
     * </p>
     *
     * @param observation  The FHIR Observation entity
     * @return             True if the observation is taken within 24 hours
     *
     */
    private boolean isEffectiveDateTimeWithinLast24Hours(Observation observation) {
        if (observation.hasEffectiveDateTimeType()) {
            Date effectiveDateTime = observation.getEffectiveDateTimeType().getValue();
            Instant effectiveInstant = effectiveDateTime.toInstant();
            Instant now = Instant.now();
            // Calculate the time 24 hours ago
            Instant twentyFourHoursAgo = now.minusSeconds(3600 * 24L);
            // Check if the effective time is within the last 24 hours
            return effectiveInstant.isAfter(twentyFourHoursAgo);
        }
        return false;
    }

    /**
     * <p>
     * Construct search person details like bp log, glucose log, bio details, bio metrics,
     * pregnancy details and symptoms using patient details entity
     * </p>
     *
     * @param patientDetailsDTO   The patient details
     * @param type       The type of patient search
     *
     */
    public PatientDetailsResponseDTO constructSearchPersonDetails(PersonDetailsDTO patientDetailsDTO,
                                                                  String type) {
        PatientDetailsResponseDTO patientDetailsResponseDTO = new PatientDetailsResponseDTO();
        BioMetricsDTO bioMetricsDTO = new BioMetricsDTO();
        BioDataDTO bioDataDTO = new BioDataDTO();
        boolean isAssessment = type.equalsIgnoreCase(Constants.ASSESSMENT);
        boolean isEnrollment = type.equalsIgnoreCase(Constants.ENROLLMENT);

        spiceConverter.setRegularSmokerDetails(patientDetailsDTO.getRegularSmokerObservation(), bioMetricsDTO);
        spiceConverter.setBmiDetails(patientDetailsDTO.getBmiObservation(), bioMetricsDTO);
        spiceConverter.setHeightDetails(patientDetailsDTO.getHeightObservation(), bioMetricsDTO);
        spiceConverter.setWeightDetails(patientDetailsDTO.getWeightObservation(), bioMetricsDTO);

        if (Objects.nonNull(patientDetailsDTO.getRelatedPerson())) {
            spiceConverter.setBioDataDetails(patientDetailsDTO.getRelatedPerson(), bioMetricsDTO, bioDataDTO);
            this.setSearchPersonBioDataDetails(patientDetailsResponseDTO, bioMetricsDTO, bioDataDTO);
            this.setSearchPersonBioMetricsDetails(patientDetailsResponseDTO, bioMetricsDTO);
            patientDetailsResponseDTO.setId(Long.valueOf(patientDetailsDTO.getRelatedPerson().getIdPart()));
        }

        if (Objects.nonNull(patientDetailsDTO.getLocation())) {
            patientDetailsResponseDTO.setLandmark(patientDetailsDTO.getLocation().getName());
        }

        if (Objects.nonNull(patientDetailsDTO.getPatient())) {
            patientDetailsResponseDTO.setPatientId(Long.valueOf(patientDetailsDTO.getPatient().getIdPart()));
            patientDetailsResponseDTO.setEnrollmentAt(patientDetailsDTO.getPatient().getMeta()
                    .getLastUpdatedElement().getValueAsString());
            patientDetailsResponseDTO.setPatientStatus(FhirConstants.ENROLLED);
        } else {
            patientDetailsResponseDTO.setPatientStatus(FhirConstants.SCREENED);
        }

        if (Objects.isNull(patientDetailsDTO.getBpObservation())) {
            return patientDetailsResponseDTO;
        }

        this.setPregnancyAncDetails(patientDetailsResponseDTO, patientDetailsDTO.getPregnancyObservation());
        this.setSuicideDetails(patientDetailsResponseDTO, patientDetailsDTO.getSuicideScreenerObservation());
        this.setSubstanceDetails(patientDetailsResponseDTO, patientDetailsDTO.getSubstanceAbuseObservation());
        this.setRiskDetails(patientDetailsResponseDTO, patientDetailsDTO.getRiskDetailsObservation());

        if (isAssessment || isEnrollment) {
            if (isEffectiveDateTimeWithinLast24Hours(patientDetailsDTO.getBpObservation())) {
                this.setBpLogDetails(patientDetailsResponseDTO, patientDetailsDTO.getBpObservation());
            }
            if (isEffectiveDateTimeWithinLast24Hours(patientDetailsDTO.getBgObservation())) {
                this.setGlucoseLogDetails(patientDetailsResponseDTO, patientDetailsDTO.getBgObservation());
            }
        } else {
            this.setGlucoseLogDetails(patientDetailsResponseDTO, patientDetailsDTO.getBgObservation());
            this.setBpLogDetails(patientDetailsResponseDTO, patientDetailsDTO.getBpObservation());
        }

        return patientDetailsResponseDTO;
    }

    /**
     * <p>
     * Set search person bio metrics details using FHIR Observation entity.
     * </p>
     *
     * @param patientDetailsResponseDTO  The search person details DTO
     * @param bioMetricsDTO           The biometrics DTO.
     * @param bioDataDTO              The bio data DTO.
     *
     */
    private void setSearchPersonBioDataDetails(PatientDetailsResponseDTO patientDetailsResponseDTO,
                                               BioMetricsDTO bioMetricsDTO, BioDataDTO bioDataDTO) {

        patientDetailsResponseDTO.setGender(bioMetricsDTO.getGender().toLowerCase());
        patientDetailsResponseDTO.setAge(bioMetricsDTO.getAge());
        patientDetailsResponseDTO.setDateOfBirth(bioMetricsDTO.getDateOfBirth());
        patientDetailsResponseDTO.setFirstName(bioDataDTO.getFirstName());
        patientDetailsResponseDTO.setLastName(bioDataDTO.getLastName());
        patientDetailsResponseDTO.setMiddleName(bioDataDTO.getMiddleName());

        if (Objects.nonNull(bioDataDTO.getMiddleName())) {
            patientDetailsResponseDTO.setName(bioDataDTO.getFirstName() + Constants.EMPTY_SPACE +
                    bioDataDTO.getMiddleName() + Constants.EMPTY_SPACE + bioDataDTO.getLastName());
        } else {
            patientDetailsResponseDTO.setName(bioDataDTO.getFirstName() +
                    Constants.EMPTY_SPACE + bioDataDTO.getLastName());
        }
        patientDetailsResponseDTO.setIdentityType(bioDataDTO.getIdentityType());
        patientDetailsResponseDTO.setIdentityValue(bioDataDTO.getIdentityValue());
        patientDetailsResponseDTO.setPhoneNumber(bioDataDTO.getPhoneNumber());
        patientDetailsResponseDTO.setPhoneNumberCategory(bioDataDTO.getPhoneNumberCategory());
    }

    /**
     * <p>
     * Set search person bio metrics details using FHIR Observation entity.
     * </p>
     *
     * @param patientDetailsResponseDTO  The search person details DTO
     * @param bioMetricsDTO           The biometrics DTO.
     *
     */
    private void setSearchPersonBioMetricsDetails(PatientDetailsResponseDTO patientDetailsResponseDTO,
                                                  BioMetricsDTO bioMetricsDTO) {
        patientDetailsResponseDTO.setBmi(bioMetricsDTO.getBmi());
        patientDetailsResponseDTO.setBmiCategory(bioMetricsDTO.getBmiCategory());
        patientDetailsResponseDTO.setHeight(bioMetricsDTO.getHeight());
        patientDetailsResponseDTO.setWeight(bioMetricsDTO.getWeight());
        patientDetailsResponseDTO.setIsPregnant(bioMetricsDTO.getIsPregnant());
        patientDetailsResponseDTO.setIsRegularSmoker(bioMetricsDTO.getIsRegularSmoker());
    }

    /**
     * <p>
     * Set risk details to search person details dto using FHIR
     * Observation entity.
     * </p>
     *
     * @param patientDetailsResponseDTO  The search person details DTO
     * @param observation             The FHIR Observation entity.
     *
     */
    private void setRiskDetails(PatientDetailsResponseDTO patientDetailsResponseDTO,
                                Observation observation) {
        if (Objects.nonNull(observation)) {
            Map<String, String> riskDetails = new HashMap<>();
            spiceConverter.setRiskDetails(observation, riskDetails);
            patientDetailsResponseDTO.setCvdRiskLevel(riskDetails.get(FhirConstants.CVD_RISK_LEVEL));
            patientDetailsResponseDTO.setCvdRiskScore(riskDetails.get(FhirConstants.CVD_RISK_SCORE));
            patientDetailsResponseDTO.setCvdRiskScoreDisplay(riskDetails.get(FhirConstants.CVD_RISK_SCORE_DISPLAY));
            patientDetailsResponseDTO.setPhq4RiskLevel(riskDetails.get(FhirConstants.PHQ4_RISK_LEVEL));
            patientDetailsResponseDTO.setPhq4score(riskDetails.get(FhirConstants.PHQ4_SCORE));
        }
    }

    /**
     * <p>
     * Set substance details to search person details dto using FHIR
     * Observation entity.
     * </p>
     *
     * @param patientDetailsResponseDTO  The search person details DTO
     * @param observation             The FHIR Observation entity.
     *
     */
    private void setSubstanceDetails(PatientDetailsResponseDTO patientDetailsResponseDTO,
                                     Observation observation) {
        if (Objects.nonNull(observation)) {
            Map<String, String> suicideDetails = new HashMap<>();
            spiceConverter.setSubstanceDetails(observation, suicideDetails);

            if (!observation.getCode().getCoding().isEmpty()) {
                patientDetailsResponseDTO.setCageAid(observation.getValueStringType().getValueAsString());
            }
        }
    }

    /**
     * <p>
     * Set suicide details to search person details dto using FHIR
     * Observation entity.
     * </p>
     *
     * @param patientDetailsResponseDTO  The search person details DTO
     * @param observation             The FHIR Observation entity.
     *
     */
    private void setSuicideDetails(PatientDetailsResponseDTO patientDetailsResponseDTO,
                                   Observation observation) {
        if (Objects.nonNull(observation)) {
            Map<String, String> suicideDetails = new HashMap<>();
            spiceConverter.setSuicideScreenerDetails(observation, suicideDetails);

            if (!suicideDetails.isEmpty()) {
                patientDetailsResponseDTO.setSuicidalIdeation(Constants.YES.toLowerCase());
            } else {
                patientDetailsResponseDTO.setSuicidalIdeation(Constants.NO.toLowerCase());
            }
        }
    }
}
