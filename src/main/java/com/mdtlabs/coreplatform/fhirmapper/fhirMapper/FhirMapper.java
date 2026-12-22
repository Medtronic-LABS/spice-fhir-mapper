package com.mdtlabs.coreplatform.fhirmapper.fhirMapper;


import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import jakarta.validation.constraints.NotNull;
import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.r4.model.Address;
import org.hl7.fhir.r4.model.Annotation;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.ContactPoint;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.DecimalType;
import org.hl7.fhir.r4.model.Device;
import org.hl7.fhir.r4.model.DomainResource;
import org.hl7.fhir.r4.model.Dosage;
import org.hl7.fhir.r4.model.Duration;
import org.hl7.fhir.r4.model.Enumerations;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.Group;
import org.hl7.fhir.r4.model.Group.GroupCharacteristicComponent;
import org.hl7.fhir.r4.model.Group.GroupType;
import org.hl7.fhir.r4.model.HumanName;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Location;
import org.hl7.fhir.r4.model.MedicationDispense;
import org.hl7.fhir.r4.model.MedicationRequest;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.ResourceType;
import org.hl7.fhir.r4.model.StringType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.util.DateUtil;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirAttribute;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirAttributes;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RelatedPersonIdentifiers;

/**
 * <p>
 * mapper file is utilized to convert requests into FHIR resources.
 * </p>
 *
 * @author Nandhakumar created on Jan 24, 2024
 */
@Component
public class FhirMapper {

    @Autowired
    private FhirUtils fhirUtils;

    /** UHIS-2960 attributes stored on a household Group; converted to extensions on every write. */
    private static final FhirAttribute[] GROUP_ATTRIBUTES = {
            FhirAttribute.UPDATED_AT, FhirAttribute.DISABILITY_PERSONS_COUNT};

    /** UHIS-2960 attributes stored on a member RelatedPerson; converted to extensions on every write. */
    private static final FhirAttribute[] MEMBER_ATTRIBUTES = {
            FhirAttribute.VILLAGE_NAME, FhirAttribute.UPDATED_AT, FhirAttribute.MARITAL_STATUS, FhirAttribute.DISABILITY};

    /**
     * Adds a Group identifier with the given system and value only if value is not null and not blank.
     */
    private void addGroupIdentifier(Group group, String system, String value) {
        if (StringUtils.isNotBlank(value)) {
            group.addIdentifier().setSystem(system).setValue(value);
        }
    }

    /**
     * Updates an existing Group identifier for the given system, or adds one if missing and value is present.
     */
    private void setOrAddGroupIdentifier(Group group, String system, String value) {
        String valueToSet = value != null ? value : "";
        group.getIdentifier().stream()
                .filter(identifier -> system.equals(identifier.getSystem()))
                .findFirst()
                .ifPresentOrElse(identifier -> identifier.setValue(valueToSet),
                        () -> addGroupIdentifier(group, system, value));
    }

    /**
     * Returns the value of the first Group identifier with the given system, or null if none.
     */
    private String getGroupIdentifierValue(Group group, String system) {
        return group.getIdentifier().stream()
                .filter(identifier -> system.equals(identifier.getSystem()))
                .findFirst()
                .map(identifier -> identifier.getValue())
                .orElse(null);
    }

    /**
     * Parses a Long value from a Group identifier, returning null if absent or not a valid number.
     */
    private Long parseLongIdentifier(Group group, String system) {
        String value = getGroupIdentifierValue(group, system);
        if (StringUtils.isNotBlank(value)) {
            try {
                return Long.parseLong(value);
            } catch (NumberFormatException _) {
                return null;
            }
        }
        return null;
    }

    /**
     * This method map householdRequestDTO to FHIR group.
     *
     * @param householdDTO households Details
     * @param group        FHIR group object
     * @return Group FHIR group object
     */
    public Group setGroup(HouseholdDTO householdDTO, Group group) {
        group.setActive(Boolean.TRUE);
        group.setName(householdDTO.getName());
        group.setType(GroupType.PERSON);
        group.setActual(Boolean.TRUE);
        group.setQuantity(householdDTO.getNoOfPeople());
        if (group.getIdentifier().isEmpty()) {
            addGroupIdentifier(group, FhirIdentifierConstants.HOUSEHOLD_NO_SYSTEM_URL, householdDTO.getHouseholdNo());
            FhirAttributes.setOrAddClearOnNull(group, FhirAttribute.DISABILITY_PERSONS_COUNT,
                    householdDTO.getDisabilityPersonsCount() != null ? String.valueOf(householdDTO.getDisabilityPersonsCount()) : null);
            addGroupIdentifier(group, FhirIdentifierConstants.HOUSEHOLD_HEAD_OCCUPATION_SYSTEM_URL, householdDTO.getHouseholdHeadOccupation());
            addGroupIdentifier(group, FhirIdentifierConstants.OTHER_OCCUPATION_SYSTEM_URL, householdDTO.getOtherOccupation());
            addGroupIdentifier(group, FhirIdentifierConstants.VILLAGE_SYSTEM_URL, householdDTO.getSubVillageId());
            addGroupIdentifier(group, FhirIdentifierConstants.UNION_SYSTEM_URL , householdDTO.getVillageId());
            addGroupIdentifier(group, FhirIdentifierConstants.MODIFIED_DATE_SYSTEM_URL,
                    String.valueOf(new Date().getTime()));
            addGroupIdentifier(group, FhirIdentifierConstants.HOUSEHOLD_TYPE_SYSTEM_URL, householdDTO.getHouseholdType());
            addGroupIdentifier(group, FhirIdentifierConstants.MONTHLY_INCOME_SYSTEM_URL,
                    householdDTO.getMonthlyIncome() != null ? String.valueOf(householdDTO.getMonthlyIncome()) : null);
            addGroupIdentifier(group, FhirIdentifierConstants.MONTHLY_INCOME_RANGE_SYSTEM_URL, householdDTO.getMonthlyIncomeRange());
            addGroupIdentifier(group, FhirIdentifierConstants.SHASTHYA_SHEBIKA_ID_SYSTEM_URL,
                    householdDTO.getShasthyaShebikaId() != null ? String.valueOf(householdDTO.getShasthyaShebikaId()) : null);
            addGroupIdentifier(group, FhirIdentifierConstants.CREATED_AT_SYSTEM_URL,
                    householdDTO.getCreatedAt() != null ? String.valueOf(householdDTO.getCreatedAt()) : null);
            FhirAttributes.setOrAddClearOnNull(group, FhirAttribute.UPDATED_AT,
                    householdDTO.getUpdatedAt() != null ? String.valueOf(householdDTO.getUpdatedAt()) : null);
            addGroupIdentifier(group, FhirIdentifierConstants.BASE_ENTITY_ID_SYSTEM_URL, householdDTO.getBaseEntityId());
        } else {
            if (group.getIdentifier().stream().noneMatch(i -> FhirIdentifierConstants.MODIFIED_DATE_SYSTEM_URL.equals(i.getSystem()))) {
                addGroupIdentifier(group, FhirIdentifierConstants.MODIFIED_DATE_SYSTEM_URL, String.valueOf(new Date().getTime()));
            }
            // UHIS-3362: a saved household number never changes - an update only fills it in when
            // the household has none yet.
            if (StringUtils.isBlank(getGroupIdentifierValue(group, FhirIdentifierConstants.HOUSEHOLD_NO_SYSTEM_URL))) {
                setOrAddGroupIdentifier(group, FhirIdentifierConstants.HOUSEHOLD_NO_SYSTEM_URL, householdDTO.getHouseholdNo());
            }
            FhirAttributes.setOrAddClearOnNull(group, FhirAttribute.DISABILITY_PERSONS_COUNT,
                    householdDTO.getDisabilityPersonsCount() != null ? String.valueOf(householdDTO.getDisabilityPersonsCount()) : null);
            setOrAddGroupIdentifier(group, FhirIdentifierConstants.HOUSEHOLD_HEAD_OCCUPATION_SYSTEM_URL, householdDTO.getHouseholdHeadOccupation());
            setOrAddGroupIdentifier(group, FhirIdentifierConstants.OTHER_OCCUPATION_SYSTEM_URL, householdDTO.getOtherOccupation());
            setOrAddGroupIdentifier(group, FhirIdentifierConstants.VILLAGE_SYSTEM_URL, householdDTO.getSubVillageId());
            setOrAddGroupIdentifier(group, FhirIdentifierConstants.UNION_SYSTEM_URL , householdDTO.getVillageId());
            setOrAddGroupIdentifier(group, FhirIdentifierConstants.MODIFIED_DATE_SYSTEM_URL, String.valueOf(new Date().getTime()));
            setOrAddGroupIdentifier(group, FhirIdentifierConstants.HOUSEHOLD_TYPE_SYSTEM_URL, householdDTO.getHouseholdType());
            setOrAddGroupIdentifier(group, FhirIdentifierConstants.MONTHLY_INCOME_SYSTEM_URL,
                    householdDTO.getMonthlyIncome() != null ? String.valueOf(householdDTO.getMonthlyIncome()) : null);
            setOrAddGroupIdentifier(group, FhirIdentifierConstants.MONTHLY_INCOME_RANGE_SYSTEM_URL, householdDTO.getMonthlyIncomeRange());
            setOrAddGroupIdentifier(group, FhirIdentifierConstants.SHASTHYA_SHEBIKA_ID_SYSTEM_URL,
                    householdDTO.getShasthyaShebikaId() != null ? String.valueOf(householdDTO.getShasthyaShebikaId()) : null);
            setOrAddGroupIdentifier(group, FhirIdentifierConstants.CREATED_AT_SYSTEM_URL,
                    householdDTO.getCreatedAt() != null ? String.valueOf(householdDTO.getCreatedAt()) : null);
            FhirAttributes.setOrAddClearOnNull(group, FhirAttribute.UPDATED_AT,
                    householdDTO.getUpdatedAt() != null ? String.valueOf(householdDTO.getUpdatedAt()) : null);
            setOrAddGroupIdentifier(group, FhirIdentifierConstants.BASE_ENTITY_ID_SYSTEM_URL, householdDTO.getBaseEntityId());
        }
        FhirAttributes.migrate(group, GROUP_ATTRIBUTES);
        FhirAssessmentMapper.tagFormVersions(group, householdDTO.getFormVersions());
        return group;
    }

    /**
     * Set Location Object using household location and village
     *
     * @param location     FHIR Location Object
     * @param householdDTO Household DTO
     * @return Location Object
     */
    public Location setLocation(Location location, HouseholdDTO householdDTO) {
        location.setName(householdDTO.getName());
        Address address = new Address();
        address.setCity(householdDTO.getSubVillage());
        location.getPosition().setLatitude(householdDTO.getLatitude());
        location.getPosition().setLongitude(householdDTO.getLongitude());
        location.setAddress(address);
        return location;
    }

    /**
     * This method map HouseholdMemberDTO to FHIR RelatedPerson.
     *
     * @param member        member Details
     * @param relatedPerson FHIR group object
     * @return RelatedPerson FHIR group object
     */
    public RelatedPerson setRelatedPerson(HouseholdMemberDTO member, RelatedPerson relatedPerson) {
        return setRelatedPerson(member, relatedPerson, null);
    }

    /**
     * Maps a household member onto a RelatedPerson. {@code ownFullUrl} is the bundle fullUrl of this
     * member, used to drop a guardian reference that points at the member itself (UHIS-2725).
     */
    public RelatedPerson setRelatedPerson(HouseholdMemberDTO member, RelatedPerson relatedPerson, String ownFullUrl) {

        if (Objects.nonNull(member.getName())) {
            HumanName name = new HumanName();
            name.setText(member.getName());
            relatedPerson.setName(List.of(name));
        }

        if (!Objects.isNull(member.getPatientReference())) {
            relatedPerson.setPatient(new Reference(member.getPatientReference()));
        }

        relatedPerson.setGender(Enumerations.AdministrativeGender.fromCode(
                !Objects.isNull(member.getGender()) ? member.getGender().toLowerCase() : relatedPerson.getGender()
                        .toString()
                        .toLowerCase()));
        relatedPerson.setActive(Objects.isNull(member.getIsActive()) || member.getIsActive());
        relatedPerson.setBirthDate(!Objects.isNull(member.getDateOfBirth())
                ? member.getDateOfBirth() : relatedPerson.getBirthDate());

        applyPhoneContact(relatedPerson, member);
        applyMemberLifecycleIdentifiers(relatedPerson, member);
        applyCommunityMemberIdentifiers(relatedPerson, member);

        if (!Objects.isNull(member.getDeceasedReason())) {
            relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.DECEASED_REASON_URL)
                    .setValue(member.getDeceasedReason());
        }

        if (Objects.nonNull(member.getHouseholdId()) && (relatedPerson.getIdentifier().stream().noneMatch(i -> i.getSystem().equals(FhirIdentifierConstants.HOUSEHOLD_ID_SYSTEM_URL)))) {
            relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.HOUSEHOLD_ID_SYSTEM_URL)
                    .setValue(member.getHouseholdId());
        }

        applyRelationship(relatedPerson, member);

        if (!Objects.isNull(member.getSubVillage())) {
            relatedPerson.setAddress(List.of(new Address().setCity(member.getSubVillage())));
        }

        setOrAddExtension(relatedPerson, FhirIdentifierConstants.MARITAL_STATUS_EXTENSION_URL, member.getMaritalStatus());
        setOrAddExtension(relatedPerson, FhirIdentifierConstants.DISABILITY_EXTENSION_URL, member.getDisability());

        applyGuardian(relatedPerson, member, ownFullUrl);

        RelatedPersonIdentifiers.applySharedCrossPathIdentifiers(relatedPerson, member);

        setGeoLocation(member, relatedPerson);
        FhirAttributes.migrate(relatedPerson, MEMBER_ATTRIBUTES);
        FhirAssessmentMapper.tagFormVersions(relatedPerson, member.getFormVersions());
        return relatedPerson;
    }

    private void applyPhoneContact(RelatedPerson relatedPerson, HouseholdMemberDTO member) {
        ContactPoint.ContactPointUse contactPointUse = StringUtils.isNotBlank(member.getPhoneNumberCategory())
                ? getContactPointUse(member.getPhoneNumberCategory())
                : ContactPoint.ContactPointUse.MOBILE;
        if (contactPointUse == null) {
            contactPointUse = ContactPoint.ContactPointUse.MOBILE;
        }
        if (relatedPerson.getTelecom().isEmpty()) {
            ContactPoint contactPoint = new ContactPoint();
            contactPoint.setSystem(ContactPoint.ContactPointSystem.PHONE);
            contactPoint.setValue(member.getPhoneNumber());
            contactPoint.setUse(contactPointUse);
            relatedPerson.addTelecom(contactPoint);
        } else {
            relatedPerson.getTelecom().getFirst().setValue(member.getPhoneNumber());
            relatedPerson.getTelecom().getFirst().setUse(contactPointUse);
        }
    }

    private void applyRelationship(RelatedPerson relatedPerson, HouseholdMemberDTO member) {
        if (StringUtils.isBlank(member.getRelationship())) {
            return;
        }
        CodeableConcept codeableConceptRelation = new CodeableConcept();
        Coding codingRelation = new Coding();
        codingRelation.setSystem(Constants.FHIR_CODE_SYSTEM_V3_ROLE_CODE);
        codingRelation.setCode(member.getRelationship());
        codeableConceptRelation.addCoding(codingRelation);
        codeableConceptRelation.setText(member.getRelationship());
        if (relatedPerson.getRelationship().isEmpty()) {
            relatedPerson.addRelationship(codeableConceptRelation);
        } else {
            relatedPerson.setRelationship(List.of(codeableConceptRelation));
        }
    }

    private void applyGuardian(RelatedPerson relatedPerson, HouseholdMemberDTO member, String ownFullUrl) {
        if (StringUtils.isBlank(member.getGuardianFhirId())) {
            return;
        }
        String ref = member.getGuardianFhirId();
        if (!ref.contains("/") && !ref.startsWith("urn:")) {
            ref = StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson), Constants.FORWARD_SLASH, ref);
        }
        setOrAddGuardianExtension(relatedPerson, ref, ownFullUrl);
    }

    private void applyMemberLifecycleIdentifiers(RelatedPerson relatedPerson, HouseholdMemberDTO member) {
        boolean isNewMember = relatedPerson.getIdentifier().isEmpty();
        touchModifiedDate(relatedPerson);
        if (isNewMember && Boolean.TRUE.equals(member.getIsChild()) && Objects.nonNull(member.getMotherPatientId())) {
            RelatedPersonIdentifiers.setOrAdd(relatedPerson, FhirIdentifierConstants.MOTHER_PATIENT_ID_SYSTEM_URL,
                    member.getMotherPatientId());
        }
    }

    private void touchModifiedDate(RelatedPerson relatedPerson) {
        RelatedPersonIdentifiers.setOrAdd(relatedPerson, FhirIdentifierConstants.MODIFIED_DATE_SYSTEM_URL,
                String.valueOf(new Date().getTime()));
    }

    private void applyCommunityMemberIdentifiers(RelatedPerson relatedPerson, HouseholdMemberDTO member) {
        FhirAttributes.setOrAddKeepOnNull(relatedPerson, FhirAttribute.VILLAGE_NAME, member.getVillage());
        RelatedPersonIdentifiers.setOrAdd(relatedPerson, FhirIdentifierConstants.HOUSEHOLD_REFERENCE_ID_SYSTEM_URL,
                member.getHouseholdReferenceId());
        if (member.getIsHouseholdHead() != null) {
            RelatedPersonIdentifiers.setOrAdd(relatedPerson, FhirIdentifierConstants.IS_HOUSEHOLD_HEAD_SYSTEM_URL,
                    String.valueOf(member.getIsHouseholdHead()));
        }
        // marital-status / disability are also written as extensions in setRelatedPerson; the legacy
        // identifier copy is only kept while phase 1 is off (UHIS-3089).
        if (!FhirAttributes.isWriteEnabled(FhirAttribute.MARITAL_STATUS)) {
            RelatedPersonIdentifiers.setOrAdd(relatedPerson, FhirIdentifierConstants.MARITAL_STATUS_SYSTEM_URL,
                    member.getMaritalStatus());
            RelatedPersonIdentifiers.setOrAdd(relatedPerson, FhirIdentifierConstants.DISABILITY_SYSTEM_URL,
                    member.getDisability());
        }
        if (member.getShasthyaShebikaId() != null) {
            RelatedPersonIdentifiers.setOrAdd(relatedPerson,
                    FhirIdentifierConstants.MEMBER_SHASTHYA_SHEBIKA_ID_SYSTEM_URL,
                    String.valueOf(member.getShasthyaShebikaId()));
        }
        RelatedPersonIdentifiers.applyShasthyaKormiIdIfAbsent(relatedPerson, member.getShasthyaKormiId(),
                member.getCreatedBySpiceUserId(), member.getCreatedByRoleName());
        if (member.getCreatedAt() != null) {
            RelatedPersonIdentifiers.setOrAdd(relatedPerson, FhirIdentifierConstants.CREATED_AT_SYSTEM_URL,
                    String.valueOf(member.getCreatedAt()));
        }
        if (member.getUpdatedAt() != null) {
            FhirAttributes.setOrAddKeepOnNull(relatedPerson, FhirAttribute.UPDATED_AT,
                    String.valueOf(member.getUpdatedAt()));
        }
    }

    /**
     * Sets or adds the guardian extension (valueReference to RelatedPerson) on a RelatedPerson (child).
     * Skips the write when the guardian is this same person, so a device-supplied guardianFhirId
     * cannot create the self-reference that makes HAPI recurse (UHIS-2725).
     */
    private void setOrAddGuardianExtension(RelatedPerson relatedPerson, String guardianReference, String ownFullUrl) {
        if (StringUtils.isBlank(guardianReference)) {
            return;
        }
        if (isSelfGuardianReference(relatedPerson, guardianReference, ownFullUrl)) {
            Logger.logWarn("Skipping self-referencing guardian extension for relatedPersonId="
                    + relatedPerson.getIdPart() + ", guardianReference=" + guardianReference);
            return;
        }
        boolean found = false;
        for (Extension ext : relatedPerson.getExtension()) {
            if (FhirIdentifierConstants.GUARDIAN_EXTENSION_URL.equals(ext.getUrl())) {
                ext.setValue(new Reference(guardianReference));
                found = true;
                break;
            }
        }
        if (!found) {
            relatedPerson.addExtension().setUrl(FhirIdentifierConstants.GUARDIAN_EXTENSION_URL).setValue(new Reference(guardianReference));
        }
    }

    private boolean isSelfGuardianReference(RelatedPerson relatedPerson, String guardianReference, String ownFullUrl) {
        if (sameReference(guardianReference, ownFullUrl)) {
            return true;
        }
        if (!relatedPerson.hasId() || StringUtils.isBlank(relatedPerson.getIdPart())) {
            return false;
        }
        String idPart = relatedPerson.getIdPart();
        return sameReference(guardianReference, idPart)
                || sameReference(guardianReference, relatedPerson.getId())
                || sameReference(guardianReference, StringUtil.concatString(String.valueOf(ResourceType.RelatedPerson),
                Constants.FORWARD_SLASH, idPart))
                || sameReference(guardianReference, StringUtil.concatString(Constants.FHIR_BASE_URL, idPart));
    }

    private boolean sameReference(String left, String right) {
        if (StringUtils.isBlank(left) || StringUtils.isBlank(right)) {
            return false;
        }
        return left.equals(right) || referenceKey(left).equals(referenceKey(right));
    }

    private String referenceKey(String reference) {
        String value = reference;
        if (value.startsWith(Constants.FHIR_BASE_URL)) {
            value = value.substring(Constants.FHIR_BASE_URL.length());
        }
        int slash = value.lastIndexOf(Constants.FORWARD_SLASH);
        if (slash >= 0 && slash < value.length() - 1) {
            value = value.substring(slash + 1);
        }
        return value;
    }

    /**
     * Sets or adds a simple string extension on a RelatedPerson. If the extension URL already exists, updates its value; otherwise adds a new extension.
     */
    private void setOrAddExtension(RelatedPerson relatedPerson, String url, String value) {
        if (StringUtils.isBlank(value)) {
            return;
        }
        boolean found = false;
        for (Extension extension : relatedPerson.getExtension()) {
            if (url.equals(extension.getUrl())) {
                extension.setValue(new StringType(value));
                found = true;
                break;
            }
        }
        if (!found) {
            relatedPerson.addExtension().setUrl(url).setValue(new StringType(value));
        }
    }

    /**
     * Maps a given phone number category to a corresponding
     * ContactPointUse enum value.
     *
     * @param phoneNumberCategory The `phoneNumberCategory` parameter is a string that represents the
     *                            category of a phone number. It can have values like "PERSONAL", "FAMILY_MEMBER", or "FRIEND".
     * @return Returns the ContactPointUse enum value associated with the given phoneNumberCategory.
     */
    private ContactPoint.ContactPointUse getContactPointUse(String phoneNumberCategory) {
        Map<String, ContactPoint.ContactPointUse> map = new HashMap<>();
        map.put(Constants.PERSONAL, ContactPoint.ContactPointUse.MOBILE);
        map.put(Constants.FAMILY_MEMBER, ContactPoint.ContactPointUse.HOME);
        map.put(Constants.FRIEND, ContactPoint.ContactPointUse.TEMP);
        return map.get(phoneNumberCategory);
    }

    /**
     * Maps a ContactPointUse enum to corresponding category strings using a HashMap.
     *
     * @param contactPointUse ContactPoint.ContactPointUse is an enum representing the possible uses of a
     *                        contact point, such as MOBILE, HOME, or TEMP. The method getPhoneNumberCategory takes a
     *                        ContactPoint.ContactPointUse as input and returns a category based on the mapping defined in the
     *                        method.
     * @return Returns the category associated with the given ContactPointUse enum value.
     */
    public String getPhoneNumberCategory(ContactPoint.ContactPointUse contactPointUse) {
        Map<ContactPoint.ContactPointUse, String> map = new HashMap<>();
        map.put(ContactPoint.ContactPointUse.MOBILE, Constants.PERSONAL);
        map.put(ContactPoint.ContactPointUse.HOME, Constants.FAMILY_MEMBER);
        map.put(ContactPoint.ContactPointUse.TEMP, Constants.FRIEND);
        return map.get(contactPointUse);
    }

    /**
     * Set the pregnancy status of a Patient or a RelatedPerson resource.
     * It checks if the resource already has a pregnancy status extension. If it does, it updates the value.
     * If it doesn't, it creates a new extension and adds it to the resource.
     *
     * @param status   The pregnancy status to be set. It is a Boolean value.
     * @param resource The FHIR resource (RelatedPerson) to which the pregnancy status is to be set.
     */
    public void setPregnancyStatus(Boolean status, RelatedPerson resource) {
        boolean hasPregnantExtension = false;
        String value = fhirUtils.convertPregnancyType(status);
        for (Extension extension : resource.getExtension()) {
            if (FhirIdentifierConstants.IS_PREGNANT_EXTENSION_URL.equals(extension.getUrl())) {
                extension.setValue(new StringType(value));
                hasPregnantExtension = true;
            }
        }
        if (!hasPregnantExtension) {
            Extension extension = createIsPregnantExtension();
            extension.setValue(new StringType(value));
            resource.addExtension(extension);
        }
    }

    /**
     * Method used to add the geolocation extension to related person from household member if not exist.
     *
     * @param member - carry the Household member dto values to set in extension.
     * @param resource - Related Person resource to which the geolocation is to be set.
     */
    public void setGeoLocation(HouseholdMemberDTO member, RelatedPerson resource) {
        // Find the geolocation extension
        Extension geoLocationExtension = resource.getExtension().stream()
                .filter(ext -> FhirIdentifierConstants.GEOLOCATION_EXTENSION_URL.equals(ext.getUrl()))
                .findFirst()
                .orElse(null);

        if (Objects.isNull(geoLocationExtension)) {
            createGeoLocationExtension(resource, member);
        }
    }

    /**
     * Create geolocation extension and add the location extension.
     *
     * @param member - carry the Household member dto values to set in extension.
     * @param resource - Related Person resource to which the geolocation is to be set.
     */
    public void createGeoLocationExtension(RelatedPerson resource, HouseholdMemberDTO member) {
        // Create the geolocation extension
        Extension geoLocationExtension = new Extension();
        geoLocationExtension.setUrl(FhirIdentifierConstants.GEOLOCATION_EXTENSION_URL);

        // Create and add latitude and longitude extensions in one step
        geoLocationExtension.addExtension(createLocationExtension(Constants.LATITUDE, member.getLatitude()));
        geoLocationExtension.addExtension(createLocationExtension(Constants.LONGITUDE, member.getLongitude()));

        // Add the geolocation extension to the RelatedPerson resource
        resource.addExtension(geoLocationExtension);
    }

    /**
     * Create Location extension for the geolocation.
     *
     * @param url - Url to create the extension
     * @param value - Value of the extension
     * @return - Returns the location extension.
     */
    public Extension createLocationExtension(String url, Double value) {
        Extension locationExtension = new Extension();
        locationExtension.setUrl(url);
        locationExtension.setValue(new DecimalType(value));
        return locationExtension;
    }

    /**
     * Converts pregnancy type String to Boolean.
     *
     * @param value The pregnancy value to be converted. It is a String value.
     * @return Returns the Boolean value based on the pregnancy vale.
     */
    private Boolean convertPregnancyType(String value) {
        return Constants.YES.equals(value) ? Boolean.TRUE : Constants.NO.equals(value) ? Boolean.FALSE : null;
    }

    /**
     * Create a new FHIR extension for indicating pregnancy status.
     *
     * @return The newly created FHIR extension.
     */
    private Extension createIsPregnantExtension() {
        Extension extension = new Extension();
        extension.setUrl(FhirIdentifierConstants.IS_PREGNANT_EXTENSION_URL);
        return extension;
    }

    /**
     * This method is to set GroupCharacteristicComponent and relatedPerson person reference
     *
     * @param member Household and List of householdMembers
     * @param url    Related Person Reference
     */
    public void setGroupCharacteristicComponent(List<GroupCharacteristicComponent> groupList,
                                                String url,
                                                HouseholdMemberDTO member) {
        List<String> idList = new ArrayList<>();
        groupList.forEach(group -> {
            idList.add(group.getCode().getText());
        });

        if (!Objects.isNull(member.getPatientId()) && !idList.contains(member.getPatientId())) {
            GroupCharacteristicComponent groupCharacteristicComponent = new GroupCharacteristicComponent();
            CodeableConcept codeableConcept = new CodeableConcept();
            Coding coding = new Coding();
            coding.setSystem(FhirIdentifierConstants.RELATIONSHIP_SYSTEM_URL);
            coding.setCode(Constants.ATTRIBUTED_TO);
            codeableConcept.setText(member.getPatientId());
            codeableConcept.addCoding(coding);
            groupCharacteristicComponent.setCode(codeableConcept);

            Reference reference = new Reference();
            reference.setReference(url);

            // set relatedPerson reference to group
            groupCharacteristicComponent.setValue(reference);
            groupList.add(groupCharacteristicComponent);
        }
    }

    /**
     * This method creates a Device.
     *
     * @param householdRequestDTO List of household
     * @param device              bundle to add entry values
     */
    public Device setDeviceEntity(HouseholdDTO householdRequestDTO, Device device) {
        return device;
    }

    /**
     * bundle
     * Map group FHIR Object to Household Object
     *
     * @param group Fhir bundle
     * @return Household object
     */
    public HouseholdDTO toHousehold(Group group, HouseholdDTO householdDTO) {
        householdDTO.setId(fhirUtils.getIdFromHistoryUrl(group.getId()));
        householdDTO.setName(group.getName());
        group.getIdentifier().forEach(identifier -> {
            if (FhirIdentifierConstants.HOUSEHOLD_NO_SYSTEM_URL.equals(identifier.getSystem())) {
                householdDTO.setHouseholdNo(identifier.getValue());
            } else if (FhirIdentifierConstants.HOUSEHOLD_HEAD_OCCUPATION_SYSTEM_URL.equals(identifier.getSystem())) {
                householdDTO.setHouseholdHeadOccupation(identifier.getValue());
            } else if (FhirIdentifierConstants.OTHER_OCCUPATION_SYSTEM_URL.equals(identifier.getSystem())) {
                householdDTO.setOtherOccupation(identifier.getValue());
            }
        });
        householdDTO.setDisabilityPersonsCount(FhirAttributes.getInteger(group, FhirAttribute.DISABILITY_PERSONS_COUNT));
        householdDTO.setCreatedAt(parseLongIdentifier(group, FhirIdentifierConstants.CREATED_AT_SYSTEM_URL));
        householdDTO.setUpdatedAt(FhirAttributes.getLong(group, FhirAttribute.UPDATED_AT));
        householdDTO.setBaseEntityId(getGroupIdentifierValue(group, FhirIdentifierConstants.BASE_ENTITY_ID_SYSTEM_URL));
        householdDTO.setNoOfPeople(group.getQuantity());
        return householdDTO;
    }

    /**
     * bundle
     * Map group FHIR Object to Patient Object
     *
     * @param patient    Fhir bundle
     * @param patientDTO details
     * @return Patient object
     */
    public PatientDTO toPatient(Patient patient, PatientDTO patientDTO) {
        if (!CollectionUtils.isEmpty(patient.getName()) && null != patient.getName().getFirst()
                && null != patient.getName().getFirst().getText()) {
            patientDTO.setName(patient.getName().getFirst().getText());
        }
        patientDTO.setIsActive(patient.getActive());
        if (!StringUtils.isBlank(patient.getId())) {
            patientDTO.setId(fhirUtils.getIdFromHistoryUrl(patient.getId()));
            patientDTO.setPatientReference(patientDTO.getId());
        }
        if (null != patient.getGender()) {
            patientDTO.setGender(patient.getGender().toString());
        }
        if (!CollectionUtils.isEmpty(patient.getTelecom()) && null != patient.getTelecom().getFirst()) {
            patientDTO.setPhoneNumber(patient.getTelecom().getFirst().getValue());
            patientDTO.setPhoneNumberCategory(getPhoneNumberCategory(patient.getTelecom().getFirst().getUse()));
        }
        if (null != patient.getBirthDate()) {
            patientDTO.setBirthDate(patient.getBirthDate());
            patientDTO.setAge(((Number) DateUtil.yearsSincePast(patient.getBirthDate())).longValue());
        }
        if (null != patient.getIdentifier()) {
            patient.getIdentifier().forEach(identifier -> {
                if (identifier.getSystem().equals(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL)) {
                    patientDTO.setPatientId(identifier.getValue());
                } else if (identifier.getSystem().equals(FhirIdentifierConstants.UNION_SYSTEM_URL)) {
                    patientDTO.setVillageId(identifier.getValue());
                } else if (identifier.getSystem().equals(FhirIdentifierConstants.VILLAGE_SYSTEM_URL)) {
                    patientDTO.setSubVillageId(identifier.getValue());
                } else if (identifier.getSystem().equals(FhirIdentifierConstants.MOTHER_PATIENT_ID_SYSTEM_URL)) {
                    patientDTO.setMotherPatientId(identifier.getValue());
                } else if (identifier.getSystem().equals(FhirIdentifierConstants.IDENTITY_TYPE_SYSTEM_URL)) {
                    patientDTO.setIdentityType(identifier.getValue());
                } else if (identifier.getSystem().contains(Constants.SP_NATIONAL_ID)) {
                    patientDTO.setIdentityValue(identifier.getValue());
                } else if (identifier.getSystem().contains(FhirIdentifierConstants.TB_CONFIRM_PATIENT)) {
                    patientDTO.setTbConfirmationStatus(identifier.getValue());
                } else if (identifier.getSystem().contains(FhirIdentifierConstants.PATIENT_REGISTERED_SYSTEM_URL) && Constants.STRING_TRUE.equals(identifier.getValue())) {
                    patientDTO.setIsConfirmDiagnosis(Boolean.TRUE);
                } else if (identifier.getSystem().contains(FhirIdentifierConstants.PATIENT_STATUS_SYSTEM_URL)) {
                    patientDTO.setPatientStatus(identifier.getValue());
                } else if (identifier.getSystem().contains(FhirIdentifierConstants.PATIENT_QR_CODE_SYSTEM_URL)) {
                    patientDTO.setQrCode(identifier.getValue());
                } else if (identifier.getSystem().equals(FhirIdentifierConstants.VIRTUAL_ID_SYSTEM_URL)) {
                    patientDTO.setProgramId(identifier.getValue());
                }
            });
        }
        if (!CollectionUtils.isEmpty(patient.getAddress()) && null != patient.getAddress().getFirst()
                && null != patient.getAddress().getFirst().getCity()) {
            patientDTO.setSubVillage(patient.getAddress().getFirst().getCity());
        }

        if (!CollectionUtils.isEmpty(patient.getLink())) {
            patient.getLink().forEach(link -> {
                if (Objects.nonNull(link.getOther()) && StringUtils.isNotBlank(link.getOther().getReference())) {
                    if (link.getOther().getReference().contains(ResourceType.RelatedPerson.name())) {
                        patientDTO.setMemberReference(link.getOther().getReference().split("/")[1]);
                    }
                }
            });
        }
        if (Objects.nonNull(patient.getManagingOrganization()) && Objects.nonNull(patient.getManagingOrganization().getReference())) {
            patientDTO.setHealthFacilityId(fhirUtils.getIdFromReference(patient.getManagingOrganization().getReference()));
        }
        setPregnancyExtension(patient, patientDTO);
        return patientDTO;
    }

    /**
     * Set the pregnancy extension from a given FHIR resource (Patient or RelatedPerson)
     * to a given object (PatientDTO or HouseholdMemberDTO).
     *
     * @param resource The FHIR resource (Patient or RelatedPerson) from which to retrieve the extension.
     * @param object   The object (PatientDTO or HouseholdMemberDTO) to which to set the isPregnant property.
     */
    private void setPregnancyExtension(DomainResource resource, Object object) {
        if (resource instanceof Patient && object instanceof PatientDTO) {
            if (Objects.nonNull(resource.getExtension()) && !resource.getExtension().isEmpty()) {
                resource.getExtension().forEach(extension -> {
                    if (extension.getUrl().equals(FhirIdentifierConstants.IS_PREGNANT_EXTENSION_URL)) {
                        ((PatientDTO) object).setIsPregnant(convertPregnancyType(((StringType) extension.getValue()).getValue()));
                    } else if (extension.getUrl().equals(Constants.EXTENSION_ENROLLMENT_URL)
                            && extension.getValue() instanceof DateTimeType enrollmentAt) {
                        ((PatientDTO) object).setEnrollmentAt(DateUtil.ConvertDateToString(enrollmentAt.getValue()));
                    }
                });
            }
        }
    }

    /**
     * bundle
     * Map group FHIR Object to Patient Object
     *
     * @param relatedPerson relatedPerson bundle
     * @param patientDTO    details object
     * @return Patient object
     */
    public PatientDTO relatedPersonToPatient(RelatedPerson relatedPerson, PatientDTO patientDTO) {
        if (!CollectionUtils.isEmpty(relatedPerson.getName()) && null != relatedPerson.getName().getFirst()
                && null != relatedPerson.getName().getFirst().getText()) {
            patientDTO.setName(relatedPerson.getName().getFirst().getText());
        }
        patientDTO.setIsActive(relatedPerson.getActive());
        if (!StringUtils.isBlank(relatedPerson.getId())) {
            String memberId = fhirUtils.getIdFromHistoryUrl(relatedPerson.getId());
            patientDTO.setId(memberId);
            patientDTO.setMemberReference(memberId);
        }
        if (relatedPerson.hasPatient() && relatedPerson.getPatient() != null
                && StringUtils.isNotBlank(relatedPerson.getPatient().getReference())) {
            patientDTO.setPatientReference(fhirUtils.getIdFromReference(relatedPerson.getPatient().getReference()));
        }
        if (null != relatedPerson.getGender()) {
            patientDTO.setGender(relatedPerson.getGender().toString());
        }
        if (!CollectionUtils.isEmpty(relatedPerson.getTelecom()) && null != relatedPerson.getTelecom().getFirst()) {
            patientDTO.setPhoneNumber(relatedPerson.getTelecom().getFirst().getValue());
        }
        if (null != relatedPerson.getBirthDate()) {
            patientDTO.setBirthDate(relatedPerson.getBirthDate());
            patientDTO.setAge(((Number) DateUtil.yearsSincePast(relatedPerson.getBirthDate())).longValue());
        }
        if (null != relatedPerson.getIdentifier()) {
            relatedPerson.getIdentifier().forEach(identifier -> {
                if (identifier.getSystem().equals(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL)) {
                    patientDTO.setPatientId(identifier.getValue());
                } else if (identifier.getSystem().equals(FhirIdentifierConstants.UNION_SYSTEM_URL)) {
                    patientDTO.setVillageId(identifier.getValue());
                } else if (identifier.getSystem().equals(FhirIdentifierConstants.VILLAGE_SYSTEM_URL)) {
                    patientDTO.setSubVillageId(identifier.getValue());
                } else if (identifier.getSystem().equals(FhirIdentifierConstants.HOUSEHOLD_ID_SYSTEM_URL)) {
                    patientDTO.setHouseholdId(identifier.getValue());
                } else if (identifier.getSystem().equals(FhirIdentifierConstants.MOTHER_PATIENT_ID_SYSTEM_URL)) {
                    patientDTO.setMotherPatientId(identifier.getValue());
                } else if (identifier.getSystem().equals(FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID)) {
                    patientDTO.setIdentityValue(identifier.getValue());
                } else if (identifier.getSystem().equals(FhirIdentifierConstants.IDENTITY_TYPE_SYSTEM_URL)) {
                    patientDTO.setIdentityType(identifier.getValue());
                } else if (identifier.getSystem().equals(FhirIdentifierConstants.PATIENT_REGISTERED_SYSTEM_URL)) {
                    patientDTO.setIsConfirmDiagnosis(Boolean.valueOf(identifier.getValue()));
                } else if (identifier.getSystem().contains(FhirIdentifierConstants.PATIENT_QR_CODE_SYSTEM_URL)) {
                    patientDTO.setQrCode(identifier.getValue());
                }
            });
        }
        if (!CollectionUtils.isEmpty(relatedPerson.getAddress()) && null != relatedPerson.getAddress().getFirst()
                && null != relatedPerson.getAddress().getFirst().getCity()) {
            patientDTO.setSubVillage(relatedPerson.getAddress().getFirst().getCity());
        }
        if (!CollectionUtils.isEmpty(relatedPerson.getTelecom())) {
            patientDTO.setPhoneNumberCategory(getPhoneNumberCategory(relatedPerson.getTelecom().getFirst().getUse()));
        }

        setPregnancyExtension(relatedPerson, patientDTO);
        return patientDTO;
    }

    /**
     * Map RelatedPerson to household member
     *
     * @param relatedPerson -  Related person
     * @return - HouseholdMemberDTO
     */
    public HouseholdMemberDTO toHouseholdMember(RelatedPerson relatedPerson) {
        HouseholdMemberDTO householdMemberDTO = new HouseholdMemberDTO();
        mapMemberCoreFields(relatedPerson, householdMemberDTO);
        mapMemberNameFields(relatedPerson, householdMemberDTO);
        mapMemberContactAndLocation(relatedPerson, householdMemberDTO);
        if (!CollectionUtils.isEmpty(relatedPerson.getIdentifier())) {
            relatedPerson.getIdentifier().forEach(id -> applyIdentifierToMember(householdMemberDTO, id));
        }
        if (!CollectionUtils.isEmpty(relatedPerson.getExtension())) {
            relatedPerson.getExtension().forEach(ext -> applyExtensionToMember(householdMemberDTO, ext));
        }
        applyMovedMemberAttributes(relatedPerson, householdMemberDTO);
        if (relatedPerson.hasPatient() && relatedPerson.getPatient() != null
                && StringUtils.isNotBlank(relatedPerson.getPatient().getReference())) {
            householdMemberDTO.setPatientReference(relatedPerson.getPatient().getReference());
        }
        setPregnancyExtension(relatedPerson, householdMemberDTO);
        return householdMemberDTO;
    }

    private void mapMemberCoreFields(RelatedPerson relatedPerson, HouseholdMemberDTO householdMemberDTO) {
        householdMemberDTO.setIsActive(relatedPerson.getActive());
        householdMemberDTO.setVersion(relatedPerson.getMeta().getVersionId());
        householdMemberDTO.setLastUpdated(relatedPerson.getMeta().getLastUpdated());
        householdMemberDTO.setGender(relatedPerson.getGender().toString().toLowerCase());
        householdMemberDTO.setDateOfBirth(relatedPerson.getBirthDate());
        householdMemberDTO.setRelationship(!CollectionUtils.isEmpty(relatedPerson.getRelationship())
                ? relatedPerson.getRelationship().getFirst().getText() : null);
        householdMemberDTO.setId(fhirUtils.getIdFromHistoryUrl(relatedPerson.getId()));
    }

    private void mapMemberNameFields(RelatedPerson relatedPerson, HouseholdMemberDTO householdMemberDTO) {
        HumanName name = !CollectionUtils.isEmpty(relatedPerson.getName()) ? relatedPerson.getName().getFirst() : null;
        householdMemberDTO.setName(Objects.nonNull(name) ? name.getText() : null);
        if (Objects.isNull(name)) {
            Logger.logWarn("RelatedPerson " + relatedPerson.getIdElement().getIdPart()
                    + " has no name entries; mapping member name as null");
            return;
        }
        List<StringType> givenParts = name.getGiven();
        if (!CollectionUtils.isEmpty(givenParts)) {
            applyMemberNameFromGivenParts(householdMemberDTO, givenParts);
            return;
        }
        if (StringUtils.isNotBlank(householdMemberDTO.getName())) {
            applyMemberNameFromFullName(householdMemberDTO);
        }
    }

    private void applyMemberNameFromGivenParts(HouseholdMemberDTO householdMemberDTO, List<StringType> givenParts) {
        householdMemberDTO.setFirstName(givenParts.get(0).getValue());
        if (givenParts.size() >= 2) {
            householdMemberDTO.setLastName(givenParts.get(givenParts.size() - 1).getValue());
        }
        if (givenParts.size() >= 3) {
            householdMemberDTO.setMiddleName(givenParts.get(1).getValue());
        }
    }

    private void applyMemberNameFromFullName(HouseholdMemberDTO householdMemberDTO) {
        String[] parts = householdMemberDTO.getName().trim().split("\\s+");
        if (parts.length > 0) {
            householdMemberDTO.setFirstName(parts[0]);
        }
        if (parts.length >= 2) {
            householdMemberDTO.setLastName(parts[parts.length - 1]);
        }
        if (parts.length >= 3) {
            householdMemberDTO.setMiddleName(parts[1]);
        }
    }

    private void mapMemberContactAndLocation(RelatedPerson relatedPerson, HouseholdMemberDTO householdMemberDTO) {
        if (!CollectionUtils.isEmpty(relatedPerson.getTelecom())) {
            householdMemberDTO.setPhoneNumber(relatedPerson.getTelecom().getFirst().getValue());
            if (relatedPerson.getTelecom().getFirst().getUse() != null) {
                householdMemberDTO.setPhoneNumberCategory(
                        getPhoneNumberCategory(relatedPerson.getTelecom().getFirst().getUse()));
            }
        }
        householdMemberDTO.setSubVillage(!CollectionUtils.isEmpty(relatedPerson.getAddress())
                ? relatedPerson.getAddress().getFirst().getCity() : null);
    }

    /**
     * Apply a single FHIR Identifier to a HouseholdMemberDTO.
     *
     * @param member     - target DTO
     * @param identifier - FHIR Identifier
     */
    private void applyIdentifierToMember(HouseholdMemberDTO member, Identifier identifier) {
        String system = identifier.getSystem();
        String value = identifier.getValue();
        if (!applyMemberIdentifierPatientLocationAndHousehold(member, system, value)) {
            applyMemberIdentifierIdentityProfileAndCreator(member, system, value);
        }
    }

    /** @return true if the identifier system was handled here */
    private boolean applyMemberIdentifierPatientLocationAndHousehold(HouseholdMemberDTO member, String system,
            String value) {
        if (system.equals(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL)) {
            member.setPatientId(value);
        } else if (system.equals(FhirIdentifierConstants.VILLAGE_SYSTEM_URL)) {
            parseLongSafely(value).ifPresent(member::setSubVillageId);
        } else if (system.equals(FhirIdentifierConstants.UNION_SYSTEM_URL)) {
            parseLongSafely(value).ifPresent(member::setVillageId);
        } else if (system.equals(FhirIdentifierConstants.HOUSEHOLD_REFERENCE_ID_SYSTEM_URL)) {
            member.setHouseholdReferenceId(value);
        } else if (system.equals(FhirIdentifierConstants.HOUSEHOLD_ID_SYSTEM_URL)) {
            member.setHouseholdId(value);
        } else if (system.equals(FhirIdentifierConstants.HOUSE_NUMBER_SYSTEM_URL)) {
            member.setHouseNumber(value);
        } else if (system.equals(FhirIdentifierConstants.MOTHER_PATIENT_ID_SYSTEM_URL)) {
            member.setMotherPatientId(value);
        } else if (system.equals(FhirIdentifierConstants.DECEASED_REASON_URL)) {
            member.setDeceasedReason(value);
        } else {
            return false;
        }
        return true;
    }


    /** Handle identity profile and creator identifiers */
    private void applyMemberIdentifierIdentityProfileAndCreator(HouseholdMemberDTO member, String system,
            String value) {
        if (system.equals(FhirIdentifierConstants.IDENTITY_TYPE_SYSTEM_URL)) {
            member.setIdType(value);
        } else if (system.equals(FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID)) {
            member.setNationalId(value);
        } else if (system.equals(FhirIdentifierConstants.IS_HOUSEHOLD_HEAD_SYSTEM_URL)) {
            member.setIsHouseholdHead(Boolean.parseBoolean(value));
        } else if (system.equals(FhirIdentifierConstants.MARITAL_STATUS_SYSTEM_URL)) {
            member.setMaritalStatus(value);
        } else if (system.equals(FhirIdentifierConstants.DISABILITY_SYSTEM_URL)) {
            member.setDisability(value);
        } else if (system.equals(FhirIdentifierConstants.MEMBER_SHASTHYA_SHEBIKA_ID_SYSTEM_URL)) {
            parseLongSafely(value).ifPresent(member::setShasthyaShebikaId);
        } else if (system.equals(FhirIdentifierConstants.MEMBER_SHASTHYA_KORMI_ID_SYSTEM_URL)) {
            parseLongSafely(value).ifPresent(member::setShasthyaKormiId);
        } else if (system.equals(FhirIdentifierConstants.MEMBER_CREATED_BY_SPICE_USER_ID_SYSTEM_URL)) {
            parseLongSafely(value).ifPresent(member::setCreatedBySpiceUserId);
        } else if (system.equals(FhirIdentifierConstants.MEMBER_CREATED_BY_ROLE_NAME_SYSTEM_URL)) {
            member.setCreatedByRoleName(value);
        } else if (system.equals(FhirIdentifierConstants.PATIENT_QR_CODE_SYSTEM_URL)) {
            member.setQrCode(value);
        } else {
            applyRemainingIdentifiers(member, system, value);
        }
    }

    /**
     * Apply BASE_ENTITY_ID, CREATED_AT, and UPDATED_AT identifiers to a HouseholdMemberDTO.
     *
     * @param member - target DTO
     * @param system - identifier system URL
     * @param value  - identifier value
     */
    private void applyRemainingIdentifiers(HouseholdMemberDTO member, String system, String value) {
        if (system.equals(FhirIdentifierConstants.BASE_ENTITY_ID_SYSTEM_URL)) {
            member.setBaseEntityId(value);
        } else if (system.equals(FhirIdentifierConstants.CREATED_AT_SYSTEM_URL)) {
            parseLongSafely(value).ifPresent(member::setCreatedAt);
        }
    }

    /**
     * Attributes moved from identifier to extension (UHIS-2960): read extension first, identifier fallback.
     */
    private void applyMovedMemberAttributes(RelatedPerson relatedPerson, HouseholdMemberDTO member) {
        String village = FhirAttributes.getString(relatedPerson, FhirAttribute.VILLAGE_NAME);
        if (village != null) {
            member.setVillage(village);
        }
        Long updatedAt = FhirAttributes.getLong(relatedPerson, FhirAttribute.UPDATED_AT);
        if (updatedAt != null) {
            member.setUpdatedAt(updatedAt);
        }
    }

    /**
     * Apply a single FHIR Extension to a HouseholdMemberDTO.
     *
     * @param member    - target DTO
     * @param extension - FHIR Extension
     */
    private void applyExtensionToMember(HouseholdMemberDTO member, Extension extension) {
        if (applyGeolocationExtension(member, extension)) {
            return;
        }
        if (applyMaritalStatusExtension(member, extension)) {
            return;
        }
        if (applyDisabilityExtension(member, extension)) {
            return;
        }
        if (applyGuardianExtension(member, extension)) {
            return;
        }
        applyPregnancyExtension(member, extension);
    }

    private boolean applyGeolocationExtension(HouseholdMemberDTO member, Extension extension) {
        if (!extension.getUrl().equals(FhirIdentifierConstants.GEOLOCATION_EXTENSION_URL)) {
            return false;
        }
        extension.getExtension().forEach(loc -> applyGeolocationCoordinate(member, loc));
        return true;
    }

    private void applyGeolocationCoordinate(HouseholdMemberDTO member, Extension loc) {
        if (loc.getUrl().equals(Constants.LATITUDE)) {
            member.setLatitude(((DecimalType) loc.getValue()).getValue().doubleValue());
        } else if (loc.getUrl().equals(Constants.LONGITUDE)) {
            member.setLongitude(((DecimalType) loc.getValue()).getValue().doubleValue());
        }
    }

    private boolean applyMaritalStatusExtension(HouseholdMemberDTO member, Extension extension) {
        if (!extension.getUrl().equals(FhirIdentifierConstants.MARITAL_STATUS_EXTENSION_URL)
                || !(extension.getValue() instanceof StringType maritalStatusValue)) {
            return false;
        }
        member.setMaritalStatus(maritalStatusValue.getValue());
        return true;
    }

    private boolean applyDisabilityExtension(HouseholdMemberDTO member, Extension extension) {
        if (!extension.getUrl().equals(FhirIdentifierConstants.DISABILITY_EXTENSION_URL)
                || !(extension.getValue() instanceof StringType disabilityValue)) {
            return false;
        }
        member.setDisability(disabilityValue.getValue());
        return true;
    }

    private boolean applyGuardianExtension(HouseholdMemberDTO member, Extension extension) {
        if (!extension.getUrl().equals(FhirIdentifierConstants.GUARDIAN_EXTENSION_URL)
                || !(extension.getValue() instanceof Reference guardianRef)
                || guardianRef.getReference() == null) {
            return false;
        }
        String ref = guardianRef.getReference();
        member.setGuardianFhirId(ref.contains("/") ? ref.substring(ref.lastIndexOf('/') + 1) : ref);
        return true;
    }

    private void applyPregnancyExtension(HouseholdMemberDTO member, Extension extension) {
        if (extension.getUrl().equals(FhirIdentifierConstants.IS_PREGNANT_EXTENSION_URL)
                && extension.getValue() instanceof StringType pregnantValue) {
            member.setIsPregnant(convertPregnancyType(pregnantValue.getValue()));
        }
    }

    /**
     * Parse a string to Long, returning empty if the value is not a valid number.
     *
     * @param value - string to parse
     * @return Optional containing the parsed Long, or empty
     */
    private static Optional<Long> parseLongSafely(String value) {
        try {
            return Optional.of(Long.parseLong(value));
        } catch (NumberFormatException _) {
            return Optional.empty();
        }
    }

    /**
     * Map RelatedPerson to household members
     *
     * @param bundle - bundle FHIR bundle object
     * @return - List of HouseholdMemberDTO
     */
    public List<HouseholdMemberDTO> toHouseholdMembers(Bundle bundle) {
        List<HouseholdMemberDTO> householdMemberDTOList = new ArrayList<>();
        bundle.getEntry().forEach(entry -> {
            RelatedPerson relatedPerson = (RelatedPerson) entry.getResource();
            householdMemberDTOList.add(toHouseholdMember(relatedPerson));
        });
        return householdMemberDTOList;
    }

    /**
     * Map HouseholdHead Phonenumber from Device(FHIR) resource
     *
     * @param householdDTO - HouseholdDTO
     * @param device       - Device FHIR Resource
     */
    public void mapHousehold(HouseholdDTO householdDTO, Device device) {
        // Head phone fields removed from HouseholdDTO - no-op
    }

    /**
     * Map Household's Village, Landmark, Latitude, Longitude from Location(FHIR) resource
     *
     * @param householdDTO - HouseholdDTO
     * @param location     - Location FHIR Resource
     */
    public void mapHousehold(HouseholdDTO householdDTO, Location location) {
        householdDTO.setSubVillage(location.getAddress().getCity());

        //get to fetch the village name from the village id
        householdDTO.setSubVillage(location.getAddress().getCity());
        householdDTO.setLatitude(location.getPosition().getLatitude().doubleValue());
        householdDTO.setLongitude(location.getPosition().getLongitude().doubleValue());
    }

    /**
     * Map Household's Name, No., VillageId and some yes/no questions
     * from Group(FHIR) resource
     *
     * @param householdDTO - HouseholdDTO
     * @param group        - Group FHIR Resource
     */
    public void mapHousehold(HouseholdDTO householdDTO, Group group) {
        String householdId = fhirUtils.getIdFromHistoryUrl(group.getId());
        householdDTO.setId(householdId);
        householdDTO.setName(group.getName());
        householdDTO.setVersion(group.getMeta().getVersionId());
        householdDTO.setLastUpdated(group.getMeta().getLastUpdated());
        householdDTO.setNoOfPeople(group.getQuantity());
        String householdNoValue = getGroupIdentifierValue(group, FhirIdentifierConstants.HOUSEHOLD_NO_SYSTEM_URL);
        if (StringUtils.isNotBlank(householdNoValue)) {
            householdDTO.setHouseholdNo(householdNoValue);
        }
        Integer disabilityPersonsCount = FhirAttributes.getInteger(group, FhirAttribute.DISABILITY_PERSONS_COUNT);
        if (disabilityPersonsCount != null) {
            householdDTO.setDisabilityPersonsCount(disabilityPersonsCount);
        }
        householdDTO.setHouseholdHeadOccupation(getGroupIdentifierValue(group, FhirIdentifierConstants.HOUSEHOLD_HEAD_OCCUPATION_SYSTEM_URL));
        householdDTO.setOtherOccupation(getGroupIdentifierValue(group, FhirIdentifierConstants.OTHER_OCCUPATION_SYSTEM_URL));
        householdDTO.setSubVillageId(getGroupIdentifierValue(group, FhirIdentifierConstants.VILLAGE_SYSTEM_URL));
        householdDTO.setVillageId(getGroupIdentifierValue(group, FhirIdentifierConstants.UNION_SYSTEM_URL));
        String householdTypeValue = getGroupIdentifierValue(group, FhirIdentifierConstants.HOUSEHOLD_TYPE_SYSTEM_URL);
        if (StringUtils.isNotBlank(householdTypeValue)) {
            householdDTO.setHouseholdType(householdTypeValue);
        }
        String monthlyIncomeValue = getGroupIdentifierValue(group, FhirIdentifierConstants.MONTHLY_INCOME_SYSTEM_URL);
        if (StringUtils.isNotBlank(monthlyIncomeValue)) {
            try {
                householdDTO.setMonthlyIncome(Double.parseDouble(monthlyIncomeValue));
            } catch (NumberFormatException _) {
                // leave monthlyIncome null
            }
        }
        String monthlyIncomeRangeValue = getGroupIdentifierValue(group, FhirIdentifierConstants.MONTHLY_INCOME_RANGE_SYSTEM_URL);
        if (StringUtils.isNotBlank(monthlyIncomeRangeValue)) {
            householdDTO.setMonthlyIncomeRange(monthlyIncomeRangeValue);
        }
        householdDTO.setShasthyaShebikaId(parseLongIdentifier(group, FhirIdentifierConstants.SHASTHYA_SHEBIKA_ID_SYSTEM_URL));
        householdDTO.setCreatedAt(parseLongIdentifier(group, FhirIdentifierConstants.CREATED_AT_SYSTEM_URL));
        householdDTO.setUpdatedAt(FhirAttributes.getLong(group, FhirAttribute.UPDATED_AT));
        householdDTO.setBaseEntityId(getGroupIdentifierValue(group, FhirIdentifierConstants.BASE_ENTITY_ID_SYSTEM_URL));
    }

    /**
     * This method maps the medicationRequest from bundle.
     *
     * @param medicationRequest Bundle Object
     * @return PrescriptionRequestDTO
     */
    public @NotNull PrescriptionDTO mapPrescriptionDTO(MedicationRequest medicationRequest) {
        PrescriptionDTO prescriptionDTO = new PrescriptionDTO();
        medicationRequest.getIdentifier().forEach(identifier -> {
            if (identifier.getSystem().equals(FhirIdentifierConstants.MEDICATION_ID_SYSTEM_URL)) {
                prescriptionDTO.setMedicationId(identifier.getValue());
            }
            if (identifier.getSystem().equals(FhirIdentifierConstants.MEDICATION_GROUP_UNIQUE_ID_URL)) {
                prescriptionDTO.setGroupUniqueId(identifier.getValue());
            }
            if (identifier.getSystem().equals(FhirIdentifierConstants.MEDICATION_GROUP_NAME_URL)) {
                prescriptionDTO.setGroupName(identifier.getValue());
            }
            if (identifier.getSystem().equals(FhirIdentifierConstants.PRESCRIBED_CATEGORY_URL)) {
                prescriptionDTO.setCategoryName(identifier.getValue());
            }
            if (identifier.getSystem().equals(FhirIdentifierConstants.PRESCRIBED_INSTRUCTION)) {
                prescriptionDTO.setInstruction(identifier.getValue());
            }
            if (identifier.getSystem().equals(FhirIdentifierConstants.MEDICATION_REASON_FOR_CHANGE)) {
                prescriptionDTO.setReasonsForChange(identifier.getValue());
            }
            if (identifier.getSystem().equals(FhirIdentifierConstants.MEDICATION_REGIMEN_LINE) && !Objects.isNull(identifier.getValue())) {
                prescriptionDTO.setRegimenLine(Integer.valueOf(identifier.getValue()));
            }
            if (identifier.getSystem().equals(FhirIdentifierConstants.SPICE_PRESCRIPTION_ID_SYSTEM_URL)) {
                prescriptionDTO.setSpicePrescriptionId(identifier.getValue());
            }
        });
        prescriptionDTO.setIsActive(medicationRequest.getStatus().equals(MedicationRequest.MedicationRequestStatus.ACTIVE));
        if (!medicationRequest.getNote().isEmpty()) {
            Annotation annotation = medicationRequest.getNote().getFirst();
            prescriptionDTO.setDiscontinuedReason(annotation.getText());
            prescriptionDTO.setDiscontinuedDate(annotation.getTime());
        }
        prescriptionDTO.setEncounterId(fhirUtils.getIdFromReference(medicationRequest.getEncounter().getReference()));
        prescriptionDTO.setMedicationName(medicationRequest.getMedication() instanceof Reference ?
                medicationRequest.getMedicationReference().getDisplay() : medicationRequest.getMedicationCodeableConcept().getText());
        prescriptionDTO.setPrescribedSince(resolvePrescribedSinceFromMedicationRequest(medicationRequest));
        if (Objects.nonNull(medicationRequest.getDispenseRequest())
                && Objects.nonNull(medicationRequest.getDispenseRequest().getValidityPeriod())) {
            prescriptionDTO.setEndDate(medicationRequest.getDispenseRequest().getValidityPeriod().getEnd());
        }
        prescriptionDTO.setFrequency(medicationRequest.getDosageInstructionFirstRep().getTiming().getRepeat().getFrequency());
        prescriptionDTO.setFrequencyName(medicationRequest.getDosageInstructionFirstRep().getText());
        prescriptionDTO.setPrescribedDays(medicationRequest.getDosageInstructionFirstRep().getTiming().getRepeat().getPeriod().longValue());
        if (!medicationRequest.getDosageInstruction().isEmpty()) {
            setDosageDetails(medicationRequest, prescriptionDTO);
        }
        setDispenseRemainingDays(medicationRequest, prescriptionDTO);
        return prescriptionDTO;
    }

    /**
     * <p>
     * Sets prescription details from FHIR medication dispense entity
     *</p>
     *
     * @param medicationDispense The FHIR medication dispense entity
     *
     * @return PrescriptionRequestDTO contains dispensed prescription details
     */
    public @NotNull PrescriptionDTO mapDispensePrescriptionDTO(MedicationDispense medicationDispense) {
        PrescriptionDTO prescriptionDTO = new PrescriptionDTO();
        medicationDispense.getIdentifier().forEach(identifier -> {
            if (identifier.getSystem().equals(FhirIdentifierConstants.MEDICATION_ID_SYSTEM_URL)) {
                prescriptionDTO.setMedicationId(identifier.getValue());
            } else if (identifier.getSystem().equals(FhirIdentifierConstants.PRESCRIBED_ID_URL)) {
                prescriptionDTO.setPrescriptionId(identifier.getValue());
            } else if (identifier.getSystem().equals(FhirIdentifierConstants.PRESCRIPTION_FILLED_DAYS_URL)) {
                prescriptionDTO.setPrescriptionFilledDays(Integer.valueOf(identifier.getValue()));
            }
        });
        int alreadyFilledDays = medicationDispense.getIdentifier().stream()
                .filter(identifier -> FhirIdentifierConstants.PRESCRIPTION_ALL_READY_FILLED_DAYS_URL.equals(identifier.getSystem()))
                .map(identifier -> Integer.valueOf(identifier.getValue()))
                .findFirst()
                .orElse(Constants.ZERO);
        if (!medicationDispense.getNote().isEmpty()) {
            Annotation annotation = medicationDispense.getNote().getFirst();
            prescriptionDTO.setReason(annotation.getText());
        }
        prescriptionDTO.setMedicationName(medicationDispense.getMedication() instanceof Reference ?
                medicationDispense.getMedicationReference().getDisplay() : medicationDispense.getMedicationCodeableConcept().getText());
        prescriptionDTO.setFrequency(medicationDispense.getDosageInstructionFirstRep().getTiming().getRepeat().getFrequency());
        prescriptionDTO.setFrequencyName(medicationDispense.getDosageInstructionFirstRep().getText());
        prescriptionDTO.setPrescribedDays(medicationDispense.getDosageInstructionFirstRep().getTiming().getRepeat().getPeriod().longValue());
        if (!medicationDispense.getDosageInstruction().isEmpty()) {
            setDispensedDosageDetails(medicationDispense, prescriptionDTO);
        }
        prescriptionDTO.setDispenseRemainingDays(prescriptionDTO.getPrescribedDays().intValue()
                - alreadyFilledDays);
        prescriptionDTO.setLastReFillDate(medicationDispense.getMeta().getLastUpdated());
        return prescriptionDTO;
    }

    /**
     * <p>
     * Sets FHIR dosage details in MedicationRequest entity
     * based on given prescription details
     * </p>
     *
     * @param medicationRequest  The Fhir MedicationRequest entity.
     * @param prescriptionDTO    The PrescriptionDTO entity.
     *
     */
    private void setDosageDetails(MedicationRequest medicationRequest, PrescriptionDTO prescriptionDTO) {
        Dosage dosage = medicationRequest.getDosageInstruction().getFirst();
        if (Objects.nonNull(dosage.getPatientInstruction())) {
            prescriptionDTO.setInstructionNote(dosage.getPatientInstruction());
        }
        if (Objects.nonNull(dosage.getAdditionalInstruction()) &&
                !dosage.getAdditionalInstruction().isEmpty()) {
            prescriptionDTO.setDosageFrequencyName(
                    dosage.getAdditionalInstruction().getFirst().getText());
        }
        int prescriptionRemainingDays = getRemainingPrescriptionDays(prescriptionDTO.getEndDate());
        prescriptionDTO.setPrescriptionRemainingDays(prescriptionRemainingDays);
        prescriptionDTO.getDispenseRemainingDays();
        if (Objects.nonNull(dosage.getAdditionalInstruction()) &&
                !dosage.getDoseAndRate().isEmpty()) {
            Dosage.DosageDoseAndRateComponent dosageDoseAndRateComponent
                    = dosage.getDoseAndRate().getFirst();
            if (Objects.nonNull(dosageDoseAndRateComponent.getDose()) &&
                    dosageDoseAndRateComponent.getDose() instanceof Quantity quantity) {
                prescriptionDTO.setDosageUnitName(quantity.getUnit());
                prescriptionDTO.setDosageUnitValue(Objects.isNull(quantity.getValue()) ? null :  String.valueOf(quantity.getValue().doubleValue()));            }
            if (Objects.nonNull(dosageDoseAndRateComponent.getType())) {
                prescriptionDTO.setDosageFormName(dosageDoseAndRateComponent.getType().getText());
            }
        }
        prescriptionDTO.setIsActive(medicationRequest.getStatus()
                .equals(MedicationRequest.MedicationRequestStatus.ACTIVE));
        prescriptionDTO.setIsDeleted(medicationRequest.getStatus()
                .equals(MedicationRequest.MedicationRequestStatus.CANCELLED));

    }

    /**
     * <p>
     * Sets dispense dosage details from FHIR medication dispense entity
     * </p>
     *
     * @param medicationDispense The FHIR medication dispense entity
     * @param prescriptionDTO    The PrescriptionDTO entity
     *
     */
    private void setDispensedDosageDetails(MedicationDispense medicationDispense,
                                           PrescriptionDTO prescriptionDTO) {
        Dosage dosage = medicationDispense.getDosageInstruction().getFirst();
        if (Objects.nonNull(dosage.getPatientInstruction())) {
            prescriptionDTO.setInstructionNote(dosage.getPatientInstruction());
        }
        if (Objects.nonNull(dosage.getAdditionalInstruction()) &&
                !dosage.getAdditionalInstruction().isEmpty()) {
            prescriptionDTO.setDosageFrequencyName(
                    dosage.getAdditionalInstruction().getFirst().getText());
        }
        if (Objects.nonNull(dosage.getAdditionalInstruction()) &&
                !dosage.getDoseAndRate().isEmpty()) {
            Dosage.DosageDoseAndRateComponent dosageDoseAndRateComponent
                    = dosage.getDoseAndRate().getFirst();
            if (Objects.nonNull(dosageDoseAndRateComponent.getDose()) &&
                    dosageDoseAndRateComponent.getDose() instanceof Quantity quantity) {
                prescriptionDTO.setDosageUnitName(quantity.getUnit());
                prescriptionDTO.setDosageUnitValue(Objects.isNull(quantity.getValue()) ? null :  String.valueOf(quantity.getValue().doubleValue()));
            }
            if (Objects.nonNull(dosageDoseAndRateComponent.getType())) {
                prescriptionDTO.setDosageFormName(dosageDoseAndRateComponent.getType().getText());
            }
        }
    }

    /**
     * <p>
     * This method used to get remaining prescription details based on
     * given prescription end date
     * </p>
     *
     * @param endDate The prescription end date
     *
     * @return remaining prescription days
     */
    public int getRemainingPrescriptionDays(Date endDate) {
        int prescriptionRemainingDays = Constants.ZERO;
        if (DateUtil.isSameDate(new Date(), endDate)) {
            prescriptionRemainingDays = Constants.ONE;
        } else if (endDate.after(new Date())) {
            prescriptionRemainingDays = DateUtil.getCalendarDiff(new Date(), endDate)
                    + Constants.TWO;
        }
        return prescriptionRemainingDays;
    }

    /**
     * <p>
     * This method used to set remaining dispense details in
     *  prescriptionDTO entity
     * </p>
     *
     * @param medicationRequest The FHIR medication request entity
     * @param prescriptionDTO   The prescriptionDTO entity
     *
     */
    public void setDispenseRemainingDays(MedicationRequest medicationRequest,
                                         PrescriptionDTO prescriptionDTO) {
        int dispensedDays = Constants.ZERO;
        Duration dispensedDuration = null;
        if (Objects.nonNull(medicationRequest.getDispenseRequest().getInitialFill())) {
            dispensedDuration = medicationRequest.getDispenseRequest().getInitialFill()
                    .getDuration();
        }
        if (Objects.nonNull(dispensedDuration) && Objects.nonNull(dispensedDuration.getValue())) {
            dispensedDays = dispensedDuration.getValue().intValue();
        }
        int prescriedDays = medicationRequest.getDosageInstructionFirstRep()
                .getTiming().getRepeat().getPeriod().intValue();
        prescriptionDTO.setDispenseRemainingDays(prescriedDays - dispensedDays);
    }

    /**
     * Reads the prescribed date from validity period start, falling back to authoredOn
     * when the start was not persisted (e.g. legacy resources).
     */
    private Date resolvePrescribedSinceFromMedicationRequest(MedicationRequest medicationRequest) {
        if (Objects.nonNull(medicationRequest.getDispenseRequest())
                && Objects.nonNull(medicationRequest.getDispenseRequest().getValidityPeriod())
                && Objects.nonNull(medicationRequest.getDispenseRequest().getValidityPeriod().getStart())) {
            return medicationRequest.getDispenseRequest().getValidityPeriod().getStart();
        }
        return medicationRequest.getAuthoredOn();
    }
}
