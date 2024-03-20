package com.mdtlabs.coreplatform.fhirmapper.fhirMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.parser.IParser;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;

import org.apache.commons.lang3.StringUtils;
import org.hl7.fhir.r4.model.Address;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.ContactPoint;
import org.hl7.fhir.r4.model.Device;
import org.hl7.fhir.r4.model.Enumerations;
import org.hl7.fhir.r4.model.Group;
import org.hl7.fhir.r4.model.Group.GroupCharacteristicComponent;
import org.hl7.fhir.r4.model.Group.GroupType;
import org.hl7.fhir.r4.model.HumanName;
import org.hl7.fhir.r4.model.Location;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;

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

    /**
     * This method map householdRequestDTO to FHIR group.
     *
     * @param householdRequestDTO households Details
     * @param group               FHIR group object
     * @return Group FHIR group object
     */
    public Group setGroup(HouseholdDTO householdRequestDTO, Group group) {
        group.setActive(Boolean.TRUE);
        group.setName(householdRequestDTO.getName());
        group.setType(GroupType.PERSON);
        group.setActual(Boolean.TRUE);
        group.setQuantity(householdRequestDTO.getNoOfPeople());
        if (group.getIdentifier().isEmpty()) {
            group.addIdentifier().setSystem(Constants.EXAMPLE_HOUSEHOLD_NO_SYSTEM_URL)
                    .setValue(householdRequestDTO.getHouseholdNo().toString());
            group.addIdentifier().setSystem(Constants.EXAMPLE_VILLAGE_SYSTEM_URL)
                    .setValue(householdRequestDTO.getVillage());
        } else {
            group.getIdentifier().stream().forEach(identifier -> {
                if (identifier.getSystem().equals(Constants.EXAMPLE_HOUSEHOLD_NO_SYSTEM_URL)) {
                    identifier.setValue(householdRequestDTO.getHouseholdNo().toString());
                }
            });
        }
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
        address.setCity(householdDTO.getVillage());
        address.setText(householdDTO.getLandmark());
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

        if (!Objects.isNull(member.getName())) {
            HumanName name = new HumanName();
            name.setText(member.getName());
            relatedPerson.setName(List.of(name));
        }

        if (!Objects.isNull(member.getPatientReference())) {
            relatedPerson.setPatient(new Reference(member.getPatientReference()));
        }

        relatedPerson.setGender(Enumerations.AdministrativeGender.fromCode(
                !Objects.isNull(member.getGender()) ? member.getGender() : relatedPerson.getGender()
                        .toString()
                        .toLowerCase()));
        relatedPerson.setActive(true);
        relatedPerson.setBirthDate(!Objects.isNull(member.getDateOfBirth())
                ? member.getDateOfBirth() : relatedPerson.getBirthDate());

        if (relatedPerson.getTelecom().isEmpty()) {
            //Add mobileNumber
            ContactPoint contactPoint = new ContactPoint();
            contactPoint.setSystem(ContactPoint.ContactPointSystem.PHONE);
            contactPoint.setValue(member.getPhoneNumber());
            relatedPerson.addTelecom(contactPoint);
        }

        if (relatedPerson.getIdentifier().isEmpty()) {
            relatedPerson.addIdentifier().setSystem(Constants.EXAMPLE_SYSTEM_URL)
                    .setValue(member.getPatientId());
        }

        if (!Objects.isNull(member.getHouseholdRelationship())) {
            // Set Codable Concept For Relationship
            CodeableConcept codeableConceptRelation = new CodeableConcept();
            Coding codingRelation = new Coding();
            codingRelation.setSystem(Constants.FHIR_CODE_SYSTEM_V3_ROLE_CODE);
            codingRelation.setCode(member.getHouseholdRelationship());
            codeableConceptRelation.addCoding(codingRelation);
            codeableConceptRelation.setText(member.getHouseholdRelationship());
            if (relatedPerson.getRelationship().isEmpty()) {
                relatedPerson.addRelationship(codeableConceptRelation);
            } else {
                relatedPerson.setRelationship(List.of(codeableConceptRelation));
            }
        }

        if (!Objects.isNull(member.getVillage())) {
            relatedPerson.setAddress(List.of(new Address().setCity(member.getVillage())));
        }

        return relatedPerson;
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
            coding.setSystem(Constants.EXAMPLE_SYSTEM_URL);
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
        if (device.getIdentifier().isEmpty()) {
            device.addIdentifier().setSystem(Constants.FHIR_DEVICE_TYPE)
                    .setValue(householdRequestDTO.getHeadPhoneNumber());
        } else {
            device.getIdentifier().stream().forEach(identifier -> {
                if (identifier.getSystem().equals(Constants.FHIR_DEVICE_TYPE)) {
                    identifier.setValue(householdRequestDTO.getHeadPhoneNumber());
                }
            });
        }
        return device;
    }

    /**
     * bundle
     * Map roup FHIR Object to Household Object
     *
     * @param bundle Fhir bundle
     * @return Household object
     */
    public HouseholdDTO mapGroupResourceIntoHouseHold(Bundle bundle) {
        HouseholdDTO householdDTO = new HouseholdDTO();
        List<HouseholdMemberDTO> HouseholdMemberDTOList = new ArrayList<>();
        FhirContext fhirContext = FhirContext.forR4();
        IParser parser = fhirContext.newJsonParser();
        String bundleDto = parser.encodeResourceToString(bundle);
        bundle.getEntry().forEach(entry -> {
            Group group = (Group) entry.getResource();
            householdDTO.setName(group.getName());
            householdDTO.setHouseholdNo(Long.valueOf(group.getIdentifier().get(Constants.ZERO).getValue()));
            householdDTO.setNoOfPeople(group.getQuantity());
            group.getCharacteristic().forEach(component -> {
                HouseholdMemberDTO householdMemberDTO = new HouseholdMemberDTO();
                householdMemberDTO.setPatientId(component.getCode().getText());
                HouseholdMemberDTOList.add(householdMemberDTO);
            });
        });
        householdDTO.setHouseholdMembers(HouseholdMemberDTOList);
        return householdDTO;
    }

    /**
     * bundle
     * Map group FHIR Object to Patient Object
     *
     * @param bundle Fhir bundle
     * @return Patient object
     */
    public List<PatientDTO> mapFhirPatientResourceIntoPatients(Bundle bundle) {
        List<PatientDTO> patientList = new ArrayList<>();
        bundle.getEntry().forEach(entry -> {
            PatientDTO patientDTO = new PatientDTO();
            Patient patient = (Patient) entry.getResource();
            if (null != patient.getName() && null != patient.getName().getFirst() && null != patient.getName().getFirst().getText()) {
                patientDTO.setName(patient.getName().getFirst().getText());
            }
            if (!StringUtils.isBlank(patient.getId())) {
                patientDTO.setId(fhirUtils.getIdFromReference(
                        StringUtil.concatString(Constants.FORWARD_SLASH, Constants.FHIR_RESOURCE_PATIENT,
                                Constants.FHIR_PATIENT_ID_REGEX), patient.getId()));
            }
            if (null != patient.getGender()) {
                patientDTO.setGender(patient.getGender().toString());
            }
            if (null != patient.getTelecom() && null != patient.getTelecom().getFirst()) {
                patientDTO.setPhoneNumber(patient.getTelecom().getFirst().getValue());
            }
            if (null != patient.getBirthDate()) {
                patientDTO.setBirthDate(patient.getBirthDate());
            }
            if (null != patient.getIdentifier() && null != patient.getIdentifier().getFirst()) {
                patientDTO.setPatientId(patient.getIdentifier().getFirst().getValue());
            }
            if (null != patient.getAddress() && null != patient.getAddress().getFirst() && null != patient.getAddress().getFirst().getCity()) {
                patientDTO.setVillage(patient.getAddress().getFirst().getCity());
            }
            patientList.add(patientDTO);
        });
        return patientList;
    }

    /**
     * Map RelatedPerson to household member
     *
     * @param relatedPerson -  Related person
     * @return - HouseholdMemberDTO
     */
    public HouseholdMemberDTO mapRelatedPersonToHouseholdMember(RelatedPerson relatedPerson) {
        HouseholdMemberDTO householdMemberDTO = new HouseholdMemberDTO();
        householdMemberDTO.setName((!Objects.isNull(relatedPerson.getName()) && !relatedPerson.getName().isEmpty())
                ? relatedPerson.getName().getFirst().getText() : null);
        householdMemberDTO.setGender(relatedPerson.getGender().toString().toLowerCase());
        householdMemberDTO.setDateOfBirth(relatedPerson.getBirthDate());
        householdMemberDTO.setHouseholdRelationship((!Objects.isNull(relatedPerson.getRelationship())
                && !relatedPerson.getRelationship().isEmpty()) ? relatedPerson.getRelationship().getFirst().getText() : null);
        householdMemberDTO.setPhoneNumber((!Objects.isNull(relatedPerson.getTelecom())
                && !relatedPerson.getTelecom().isEmpty()) ? relatedPerson.getTelecom().getFirst().getValue() : null);
        householdMemberDTO.setPatientId((!Objects.isNull(relatedPerson.getIdentifier())
                && !relatedPerson.getIdentifier().isEmpty()) ? relatedPerson.getIdentifier().getFirst().getValue() : null);
        householdMemberDTO.setId(fhirUtils.getIdFromHistoryUrl(relatedPerson.getId()));
        householdMemberDTO.setVillage((!Objects.isNull(relatedPerson.getAddress())
                && !relatedPerson.getAddress().isEmpty()) ? relatedPerson.getAddress().getFirst().getCity() : null);
        return householdMemberDTO;
    }

    /**
     * Map RelatedPerson to household members
     *
     * @param - bundle FHIR bundle object
     * @return - List of HouseholdMemberDTO
     */
    public List<HouseholdMemberDTO> mapRelatedPersonToHouseholdMembers(Bundle bundle) {
        List<HouseholdMemberDTO> householdMemberDTOList = new ArrayList<>();
        bundle.getEntry().forEach(entry -> {
            HouseholdMemberDTO householdMemberDTO = new HouseholdMemberDTO();
            RelatedPerson relatedPerson = (RelatedPerson) entry.getResource();
            householdMemberDTO.setName((!Objects.isNull(relatedPerson.getName()) && !relatedPerson.getName().isEmpty())
                    ? relatedPerson.getName().getFirst().getText() : null);
            if (null != relatedPerson.getGender()) {
                householdMemberDTO.setGender(relatedPerson.getGender().toString().toLowerCase());
            }
            householdMemberDTO.setDateOfBirth(relatedPerson.getBirthDate());
            householdMemberDTO.setHouseholdRelationship((!Objects.isNull(relatedPerson.getRelationship())
                    && !relatedPerson.getRelationship().isEmpty()) ? relatedPerson.getRelationship().getFirst().getText() : null);
            householdMemberDTO.setPhoneNumber((!Objects.isNull(relatedPerson.getTelecom())
                    && !relatedPerson.getTelecom().isEmpty()) ? relatedPerson.getTelecom().getFirst().getValue() : null);
            householdMemberDTO.setPatientId((!Objects.isNull(relatedPerson.getIdentifier())
                    && !relatedPerson.getIdentifier().isEmpty()) ? relatedPerson.getIdentifier().getFirst().getValue() : null);
            householdMemberDTO.setId(fhirUtils.getIdFromHistoryUrl(relatedPerson.getId()));
            householdMemberDTO.setVillage((!Objects.isNull(relatedPerson.getAddress())
                    && !relatedPerson.getAddress().isEmpty()) ? relatedPerson.getAddress().getFirst().getCity() : null);
            householdMemberDTOList.add(householdMemberDTO);
        });
        return householdMemberDTOList;
    }

}