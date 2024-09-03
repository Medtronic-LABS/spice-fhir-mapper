package com.mdtlabs.coreplatform.fhirmapper.converter;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientStatusDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;

import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.StringType;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * <p>
 *      This class used to convert the patient condition resource.
 * </p>
 *
 * @author - Gopinath
 */
@Component
public class PatientStatusConverter {

    private final FhirUtils fhirUtils;

    public PatientStatusConverter(FhirUtils fhirUtils) {
        this.fhirUtils = fhirUtils;
    }

    /**
     * <p>
     *     Used to create the diabetes patient status in condition resource.
     * <p/>
     *
     * @param patientStatusDto - Patient status details
     * @param condition - Patient condition resource
     * @return - {@link Condition} - Saved patient condition details.
     */
    public Condition createDiabetesStatus(PatientStatusDTO patientStatusDto, Condition condition) {
        condition = Objects.nonNull(condition) ? condition : new Condition();
        condition.setVerificationStatus(fhirUtils.setCodes(patientStatusDto.getNcdPatientStatus().getDiabetesStatus()));
        condition.setOnset(new StringType(patientStatusDto.getNcdPatientStatus().getDiabetesYearOfDiagnosis()));
        if (patientStatusDto.getNcdPatientStatus().getDiabetesStatus().equals(Constants.KNOWN_PATIENT)) {
            condition.setCode(fhirUtils.setCodes(patientStatusDto.getNcdPatientStatus().getDiabetesControlledType()));
        }
        condition.addIdentifier().setSystem(FhirConstants.PATIENT_STATUS_DIABETES_SYSTEM_URL).setValue(Constants.DIABETES);
        return condition;
    }

    /**
     * <p>
     *     Used to create the hypertension patient status in condition resource.
     * <p/>
     *
     * @param patientStatusDto - Patient status details
     * @param condition - Patient condition resource
     * @return - {@link Condition} - Saved patient condition details.
     */
    public Condition createHypertensionStatus(PatientStatusDTO patientStatusDto, Condition condition) {
        condition = Objects.nonNull(condition) ? condition : new Condition();
        condition.setVerificationStatus(fhirUtils.setCodes(patientStatusDto.getNcdPatientStatus().getHypertensionStatus()));
        condition.setOnset(new StringType(patientStatusDto.getNcdPatientStatus().getHypertensionYearOfDiagnosis()));
        condition.addIdentifier().setSystem(FhirConstants.PATIENT_STATUS_HYPERTENSION_SYSTEM_URL).setValue(Constants.HYPERTENSION);
        return condition;
    }

    /**
     * <p>
     *     Used set the patient reference in condition resource.
     * <p/>
     *
     * @param condition - Patient condition resource
     * @param patientId - Reference id for patient
     */
    public void setReference(Condition condition, String patientId) {
        if (Objects.nonNull(patientId)) {
            condition.setSubject(new Reference(
                    String.format(FhirConstants.PATIENT_ID, patientId)));
        } else {
            condition.setSubject(new Reference(FhirConstants.PATIENT_IDENTIFIER_URL));
        }
    }
}
