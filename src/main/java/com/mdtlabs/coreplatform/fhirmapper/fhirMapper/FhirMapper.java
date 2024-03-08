package com.mdtlabs.coreplatform.fhirmapper.fhirMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.parser.IParser;

import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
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
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;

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
    FhirUtils fhirUtils;

    /**
     * This method map householdRequestDTO to FHIR group.
     *
     * @param householdRequestDTO households Details
     * @param group    FHIR group object
     * @return Group FHIR group object
     */
    public Group setGroup(HouseholdDTO householdRequestDTO, Group group) {
        List<GroupCharacteristicComponent> groupList = new ArrayList<>();
        group.setActive(Boolean.TRUE);
        group.setName(householdRequestDTO.getVillageName());
        group.setType(GroupType.PERSON);
        group.setActual(Boolean.TRUE);
        group.setQuantity(householdRequestDTO.getNoOfPeople());
        if (group.getIdentifier().isEmpty()) {
            group.addIdentifier().setSystem(Constants.EXAMPLE_SYSTEM_URL)
                    .setValue(householdRequestDTO.getHouseholdNo().toString());
        } else {
            group.getIdentifier().get(Constants.ZERO).setValue(householdRequestDTO.getHouseholdNo().toString());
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
        address.setCity(householdDTO.getVillageName());
        address.setText(householdDTO.getLandmark());
        location.getPosition().setLatitude(householdDTO.getLatitude());
        location.getPosition().setLongitude(householdDTO.getLongitude());
        location.setAddress(address);
        return location;
    }

    /**
     * This method map HouseholdMemberDTO to FHIR RelatedPerson.
     *
     * @param member member Details
     * @param relatedPerson  FHIR group object
     * @return RelatedPerson FHIR group object
     */
    public RelatedPerson setRelatedPerson(HouseholdMemberDTO member, RelatedPerson relatedPerson) {
        HumanName name = new HumanName();
        name.setText(member.getName());
        relatedPerson.setGender(Enumerations.AdministrativeGender.fromCode(member.getGender()));
        relatedPerson.setName(List.of(name));
        relatedPerson.setActive(true);
        relatedPerson.setBirthDate(member.getDateOfBirth());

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
        } else {
            relatedPerson.getIdentifier().get(Constants.ZERO).setValue(member.getPatientId());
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
    public void setGroupCharacteristicComponent(List<GroupCharacteristicComponent> groupList, String url, HouseholdMemberDTO member) {
        List<GroupCharacteristicComponent> memberList = new ArrayList<>();
        groupList.forEach(group -> {
            if (!Objects.isNull(member.getPatientId()) && !member.getPatientId().equals(group.getCode().getText())) {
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
                memberList.add(groupCharacteristicComponent);
            }
        });
        groupList.addAll(memberList);
    }

    /**
     * This method creates a Device.
     *
     * @param householdRequestDTO List of household
     * @param device       bundle to add entry values
     */
    public Device setDeviceEntity(HouseholdDTO householdRequestDTO, Device device) {
        device.addIdentifier().setSystem(Constants.FHIR_DEVICE_TYPE)
                .setValue(householdRequestDTO.getHeadPhoneNumber());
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
            if (!patient.getName().isEmpty()) {
                patientDTO.setName(patient.getName().getFirst().getText());
            }
            if (!patient.getId().isEmpty()) {
                patientDTO.setId(fhirUtils.getIdFromReference(
                        StringUtil.concatString(Constants.BACK_SLASH, Constants.FHIR_RESOURCE_PATIENT,
                                Constants.FHIR_PATIENT_ID_REGEX), patient.getId()));
            }

            if (!patient.getTelecom().isEmpty()) {
                patientDTO.setPhoneNumber(patient.getTelecom().getFirst().getValue());
            }

            if (!patient.getIdentifier().isEmpty()) {
                patientDTO.setPatientId(patient.getIdentifier().get(0).getValue());
            }
            if (!patient.getAddress().getFirst().getCity().isEmpty()) {
                patientDTO.setVillage(patient.getAddress().getFirst().getCity());
            }
            patientList.add(patientDTO);
        });
        return patientList;

    }

    /**
     * Map RelatedPerson to household member
     *
     * @param bundle FHIR bundle object
     * @return List of HouseholdMemberDTO
     */
    public List<HouseholdMemberDTO> mapRelatedPersonToHouseholdmember(Bundle bundle) {
        List<HouseholdMemberDTO> householdMemberDTOList = new ArrayList<>();
        bundle.getEntry().forEach(entry -> {
                HouseholdMemberDTO householdMemberDTO = new HouseholdMemberDTO();
                RelatedPerson relatedPerson = (RelatedPerson) entry.getResource();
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
                householdMemberDTO.setId(fhirUtils.getIdFromReference(StringUtil.concatString(Constants.BACK_SLASH,
                        Constants.FHIR_RESOURCE_RELEATEDPERSON,
                        Constants.FHIR_PATIENT_ID_REGEX), relatedPerson.getId()));
                householdMemberDTO.setVillage((!Objects.isNull(relatedPerson.getAddress())
                            && !relatedPerson.getAddress().isEmpty()) ? relatedPerson.getAddress().getFirst().getCity() : null);
                householdMemberDTOList.add(householdMemberDTO);
        });
        return householdMemberDTOList;
    }

    /**
     * Map RelatedPerson to household member
     *
     * @param bundle FHIR bundle object
     * @return List of HouseholdMemberDTO
     */
    public List<HouseholdMemberDTO> mapRelatedPersonToHouseholdmember(Bundle bundle) {
        List<HouseholdMemberDTO> householdMemberDTOList = new ArrayList<>();
        bundle.getEntry().forEach(entry -> {
                HouseholdMemberDTO householdMemberDTO = new HouseholdMemberDTO();
                RelatedPerson relatedPerson = (RelatedPerson) entry.getResource();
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
                householdMemberDTO.setId(fhirUtils.getIdFromReference(StringUtil.concatString(Constants.BACK_SLASH,
                        Constants.FHIR_RESOURCE_RELEATEDPERSON,
                        Constants.FHIR_PATIENT_ID_REGEX), relatedPerson.getId()));
                householdMemberDTO.setVillage((!Objects.isNull(relatedPerson.getAddress())
                            && !relatedPerson.getAddress().isEmpty()) ? relatedPerson.getAddress().getFirst().getCity() : null);
                householdMemberDTOList.add(householdMemberDTO);
        });
        return householdMemberDTOList;
    }
}