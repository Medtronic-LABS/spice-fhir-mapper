package com.mdtlabs.coreplatform.fhirmapper.converter;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

import org.hl7.fhir.r4.model.ContactPoint;
import org.hl7.fhir.r4.model.Enumerations;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioMetricsDTO;

/**
 * <p>
 * Converts to FHIR Patient based on given patient details
 * </p>
 *
 * @author Gokul
 * @version 1.0
 * @since 2024-08-12
 */
@Component
public class PatientConverter {
    private final CommonConverter commonConverter;

    @Autowired
    public PatientConverter(CommonConverter commonConverter) {
        this.commonConverter = commonConverter;
    }

    /**
     * Converts to FHIR Patient entity based on given patient details
     *
     * @param patient       The patient details to convert
     * @param bioDataDTO    The patient bio data details
     * @param bioMetricsDTO The patient biometrics details
     * @param dateOfBirth   The patient date of birth
     *
     * @return Converted FHIR Patient entity.
     */
    public Patient createPatient(Patient patient, BioDataDTO bioDataDTO,
                                  BioMetricsDTO bioMetricsDTO,
                                  Date dateOfBirth) {
        if (Objects.isNull(patient)) {
            patient = new Patient();
            patient.addIdentifier()
                    .setSystem(FhirConstants.NATIONAL_ID_SYSTEM_URL)
                    .setValue(bioDataDTO.getIdentityValue());
            patient.setActive(true);
        }
        patient.setName(List.of(commonConverter.createHumanName(bioDataDTO.getFirstName(),
                bioDataDTO.getMiddleName(), bioDataDTO.getLastName())));
        patient.setActive(true);
        if (Objects.nonNull(bioDataDTO.getPhoneNumber())
                && Objects.nonNull(bioDataDTO.getPhoneNumberCategory())) {
            patient.setTelecom(new ArrayList<>());
            patient.addTelecom()
                    .setSystem(ContactPoint.ContactPointSystem.PHONE)
                    .setValue(bioDataDTO.getPhoneNumber())
                    .setUse(this.commonConverter
                            .getFhirPhoneNumberCategory(bioDataDTO.getPhoneNumberCategory().toLowerCase()));
        }
        
        if (Objects.nonNull(bioMetricsDTO.getGender())) {
            Enumerations.AdministrativeGender gender = FhirConstants.GENDER_LIST.contains(bioMetricsDTO.getGender().toUpperCase())
                    ? Enumerations.AdministrativeGender.valueOf(bioMetricsDTO.getGender().toUpperCase())
                    : Enumerations.AdministrativeGender.OTHER;
            patient.setGender(gender);
        }
        if (Objects.nonNull(dateOfBirth)) {
            patient.setBirthDate(dateOfBirth);
        } else {
            patient.setBirthDate(commonConverter.calculateBirthDate(new Date(), bioMetricsDTO.getAge()));
        }
        return patient;
    }

    /**
     * Creats patient from releted person.
     * 
     * @param member
     * @return
     */
    public Patient createPatientFromReletedPerson(RelatedPerson member) {
        Patient patient = new Patient();
        patient.setName(member.getName());
        patient.setActive(true);
        patient.setIdentifier(member.getIdentifier());
        patient.setTelecom(member.getTelecom());
        patient.setBirthDate(member.getBirthDate());
        return patient;
    }
}
