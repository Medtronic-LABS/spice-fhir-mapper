package com.mdtlabs.coreplatform.fhirmapper.converter;

import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioMetricsDTO;

import org.hl7.fhir.r4.model.ContactPoint;
import org.hl7.fhir.r4.model.Enumerations;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * <p>
 * Converts to FHIR Related Person based on given related person details
 * </p>
 *
 * @author Gokul
 * @version 1.0
 * @since 2024-08-12
 */
@Component
public class RelatedPersonConverter {
    private final CommonConverter commonConverter;

    @Autowired
    public RelatedPersonConverter(CommonConverter commonConverter) {
        this.commonConverter = commonConverter;
    }

    /**
     * Converts to FHIR Related Person entity based on given patient details
     *
     * @param relatedPerson     The related person details to convert
     * @param bioDataDTO        The related person bio data details
     * @param bioMetricsDTO     The related person biometrics details
     * @param dateOfBirth       The related person date of birth
     * @param status            The related person status
     *
     * @return Converted FHIR  Related Person entity.
     */
    public RelatedPerson createRelatedPerson(RelatedPerson relatedPerson,
                                             BioDataDTO bioDataDTO,
                                             BioMetricsDTO bioMetricsDTO,
                                             Date dateOfBirth, String status) {
        if (Objects.isNull(relatedPerson)) {
            relatedPerson = new RelatedPerson();
            relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.IDENTITY_TYPE_SYSTEM_URL)
            .setValue(bioDataDTO.getIdentityType());
            relatedPerson.addIdentifier().setSystem(FhirConstants.NATIONAL_ID_SYSTEM_URL)
                .setValue(bioDataDTO.getIdentityValue());
            relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)
                .setValue(status);
            relatedPerson.setActive(true);
        }
        if (Objects.nonNull(bioDataDTO.getVillage())) {
            relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.VILLAGE_SYSTEM_URL)
                    .setValue(bioDataDTO.getVillage().getId().toString());
        }
        relatedPerson.setName(List.of(commonConverter.createHumanName(bioDataDTO.getFirstName(),
                bioDataDTO.getMiddleName(), bioDataDTO.getLastName())));

        if (Objects.nonNull(bioDataDTO.getPhoneNumber())
                && Objects.nonNull(bioDataDTO.getPhoneNumberCategory())) {
            relatedPerson.addTelecom(commonConverter.createContactPoint(bioDataDTO.getPhoneNumber(), bioDataDTO.getPhoneNumberCategory().toLowerCase()));
        }
        if (Objects.nonNull(bioDataDTO.getPhoneNumber())
                && Objects.nonNull(bioDataDTO.getPhoneNumberCategory())) {
            relatedPerson.setTelecom(new ArrayList<>());
            relatedPerson.addTelecom()
                    .setSystem(ContactPoint.ContactPointSystem.PHONE)
                    .setValue(bioDataDTO.getPhoneNumber())
                    .setUse(this.commonConverter
                            .getFhirPhoneNumberCategory(bioDataDTO.getPhoneNumberCategory().toLowerCase()));
        }

        if (Objects.nonNull(bioMetricsDTO.getGender())) {
            Enumerations.AdministrativeGender gender = FhirConstants.GENDER_LIST.contains(bioMetricsDTO.getGender().toUpperCase())
                    ? Enumerations.AdministrativeGender.valueOf(bioMetricsDTO.getGender().toUpperCase())
                    : Enumerations.AdministrativeGender.OTHER;
            relatedPerson.setGender(gender);
        }
        if (Objects.nonNull(dateOfBirth)) {
            relatedPerson.setBirthDate(dateOfBirth);
        } else {
            relatedPerson.setBirthDate(commonConverter.calculateBirthDate(new Date(), bioMetricsDTO.getAge()));
        }
        return relatedPerson;
    }
}
