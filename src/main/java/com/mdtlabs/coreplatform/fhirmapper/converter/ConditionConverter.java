package com.mdtlabs.coreplatform.fhirmapper.converter;


import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientHealthHistoryDTO;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Reference;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.MetaCodeConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;

/**
 * <p>
 * This condition converter helps to convert FHIR condition resource.
 * </p>
 *
 */
@Component
public class ConditionConverter {

    private final FhirUtils fhirUtils;

    @Autowired
    public ConditionConverter(FhirUtils fhirUtils) {
        this.fhirUtils = fhirUtils;
    }

    /**
     * Convert the diagnosis which given in the pregnancy to the FHIR condition resource.
     *
     * @param condition the FHIR condition
     * @param pregnancyDetailsDTO {@link PregnancyDetailsDTO} object containing the diagnosis details
     */
    public void convertPregnancyDiagnosisToCondition(Condition condition, PregnancyDetailsDTO pregnancyDetailsDTO) {

        // identifier for identify the condition associated with the pregnancy
        condition.setIdentifier(List.of(new Identifier().setSystem(FhirIdentifierConstants.PREGNANT_SYSTEM_URL)
                .setValue(FhirConstants.PREGNANCY)));

        // status
        condition.setClinicalStatus(fhirUtils.setCodes(FhirConstants.ACTIVE));
        condition.setVerificationStatus(fhirUtils.setCodes(FhirConstants.CONFIRMED));

        // list of diagnosis as a categories
        List<CodeableConcept> codeableConceptList = new ArrayList<>();
        for (Map<String, String> diagnosis : pregnancyDetailsDTO.getDiagnosis()) {
                CodeableConcept codeableConcept = fhirUtils.setCodes(Objects.isNull(diagnosis.get(Constants.VALUE))
                        ? diagnosis.get(Constants.NAME) : diagnosis.get(Constants.VALUE));
                codeableConceptList.add(codeableConcept);
        }
        condition.setCategory(codeableConceptList);

        // Diagnosis time
        condition.setOnset(new DateTimeType(pregnancyDetailsDTO.getDiagnosisTime()));
    }

    /**
     * Converts patient health history data into a FHIR Condition resource.
     *
     * <p>This method:
     * <ul>
     *     <li>Creates or updates a {@link Condition} resource</li>
     *     <li>Sets the identifier based on health history type</li>
     *     <li>Assigns clinical and verification status based on the given value</li>
     *     <li>Associates patient, member, and encounter references</li>
     *     <li>Sets the recorded date</li>
     * </ul>
     *
     * @param condition Existing FHIR Condition resource, or null to create a new one
     * @param healthHistory Health history identifier value
     * @param value Indicates whether the condition exists ("YES" / "NO")
     * @param visitReference Encounter reference; if present, condition is marked as confirmed
     * @param recordedDate Recorded date of the health history.
     * @return Updated {@link Condition} resource
     */
    public Condition convertHealthHistoryToCondition(Condition condition, String healthHistory, String value,
            String visitReference, Date recordedDate) {

        // Create new Condition resource if not provided
        Condition fhirCondition = Objects.nonNull(condition) ? condition : new Condition();

        // Set identifier to uniquely identify the patient's health history condition
        fhirCondition.setIdentifier(List.of(
                new Identifier()
                        .setSystem(FhirIdentifierConstants.PATIENT_HEALTH_HISTORY_SYSTEM_URL)
                        .setValue(healthHistory)
        ));

        // Set clinical and verification status based on health history value
        if (FhirConstants.YES.equalsIgnoreCase(value)) {

            // Condition is active if patient reports "YES"
            fhirCondition.setClinicalStatus(fhirUtils.setCodes(FhirConstants.ACTIVE));

            // If visit exists, condition is confirmed; otherwise unconfirmed
            String verificationStatus = Objects.nonNull(visitReference)
                    ? FhirConstants.CONFIRMED
                    : FhirConstants.UNCONFIRMED;

            fhirCondition.setVerificationStatus(fhirUtils.setCodes(verificationStatus));

        } else if (FhirConstants.NO.equalsIgnoreCase(value)) {

            // Condition is inactive and refuted if patient reports "NO"
            fhirCondition.setClinicalStatus(fhirUtils.setCodes(FhirConstants.INACTIVE));
            fhirCondition.setVerificationStatus(fhirUtils.setCodes(FhirConstants.REFUTED));
        }

        // Set Code details.
        fhirCondition.setCode(fhirUtils.setCodes(healthHistory));

        // Set the timestamp when this condition was recorded
        fhirCondition.setRecordedDate(recordedDate);

        return fhirCondition;
    }
}
