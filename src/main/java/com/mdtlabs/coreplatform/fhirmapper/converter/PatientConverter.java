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

import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioMetricsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;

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
    private final FhirUtils fhirUtils;

    @Autowired
    public PatientConverter(CommonConverter commonConverter, FhirUtils fhirUtils) {
        this.commonConverter = commonConverter;
        this.fhirUtils = fhirUtils;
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
                    .setSystem(FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID)
                    .setValue(bioDataDTO.getIdentityValue());
            patient.setActive(true);
            patient.addIdentifier()
                    .setSystem(FhirIdentifierConstants.PATIENT_REFERRAL_STATUS_SYSTEM_URL)
                    .setValue(Constants.NO);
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


    /**
     * Converts a FHIR Patient entity to a PatientDetailsDTO.
     *
     * @param patient The FHIR Patient entity to convert.
     * @param patientDTO The PatientDetailsDTO to populate with patient details.
     * @return The populated PatientDetailsDTO.
     */
    public PatientDetailsDTO convertToPatientDetails(Patient patient, PatientDetailsDTO patientDTO) {
        if (Objects.nonNull(patient.getName())
                && Objects.nonNull(patient.getName().getFirst())
                && Objects.nonNull(patient.getName().getFirst().getGiven())
                && !patient.getName().getFirst().getGiven().isEmpty()
                && Objects.nonNull(patient.getName().getFirst().getGiven().getFirst())
                && Objects.nonNull(patient.getName().getFirst().getGiven().getLast())) {
            patientDTO.setName(StringUtil.concatString(patient.getName().getFirst().getGiven().getFirst().asStringValue(),
                    Constants.EMPTY_SPACE,
                    patient.getName().getFirst().getGiven().getLast().asStringValue()));
        }
        patientDTO.setIsActive(patient.getActive());
        if (Objects.nonNull(patient.getId())) {
            patientDTO.setPatientId(patient.getIdPart());
        }
        if (Objects.nonNull(patient.getGender())) {
            patientDTO.setGender(patient.getGender().toCode());
        }
        if (Objects.nonNull(patient.getBirthDate())) {
            BioMetricsDTO bioMetricsDTO = new BioMetricsDTO();
            bioMetricsDTO.setDateOfBirth(patient.getBirthDate());
            patientDTO.setDateOfBirth(bioMetricsDTO.getDateOfBirth());
            patientDTO.setAge(bioMetricsDTO.getAge());
        }
        if (Objects.nonNull(patient.getIdentifier())) {
            patient.getIdentifier().forEach(identifier -> {
               if (identifier.getSystem().equals(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)) {
                    patientDTO.setPatientStatus(identifier.getValue());
                } else if (identifier.getSystem().equals(FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID)) {
                   patientDTO.setIdentityType(Constants.NATIONAL_ID);
                   patientDTO.setIdentityValue(identifier.getValue());
                } else if (identifier.getSystem().equals(FhirIdentifierConstants.PATIENT_REFERRAL_STATUS_SYSTEM_URL)) {
                    patientDTO.setIsReferred(Constants.YES.equals(identifier.getValue()));
                } else if (identifier.getSystem().equals(FhirIdentifierConstants.VIRTUAL_ID_SYSTEM_URL)) {
                    patientDTO.setProgramId(identifier.getValue());
                } else if (identifier.getSystem().equals(FhirIdentifierConstants.VILLAGE_SYSTEM_URL)) {
                    patientDTO.setVillageId(identifier.getValue());
                }
            });
        }
        if (Objects.nonNull(patient.getAddress())
                && !patient.getAddress().isEmpty()
                && Objects.nonNull(patient.getAddress().getFirst())
                && Objects.nonNull(patient.getAddress().getFirst().getText())) {
            patientDTO.setVillage(patient.getAddress().getFirst().getText());
        }
        if (Objects.nonNull(patient.getTelecom())
                && !patient.getTelecom().isEmpty()
                && Objects.nonNull(patient.getTelecom().getFirst())
                && Objects.nonNull(patient.getTelecom().getFirst().getValue())) {
            patientDTO.setPhoneNumber(patient.getTelecom().getFirst().getValue());
        }
        if (Objects.nonNull(patient.getLink())
                && !patient.getLink().isEmpty()
                && Objects.nonNull(patient.getLink().getFirst())
                && Objects.nonNull(patient.getLink().getFirst().getOther())
                && Objects.nonNull(patient.getLink().getFirst().getOther().getReference())) {
            patientDTO.setId(fhirUtils.getIdFromReference(patient.getLink().getFirst().getOther().getReference()));
        }
        return patientDTO;
    }

}
