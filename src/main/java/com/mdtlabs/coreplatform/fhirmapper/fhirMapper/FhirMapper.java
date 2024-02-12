package com.mdtlabs.coreplatform.fhirmapper.fhirMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.household.service.HouseholdService;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Device;
import org.hl7.fhir.r4.model.Enumerations;
import org.hl7.fhir.r4.model.Group;
import org.hl7.fhir.r4.model.HumanName;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.Group.GroupCharacteristicComponent;
import org.hl7.fhir.r4.model.Group.GroupMemberComponent;
import org.hl7.fhir.r4.model.Group.GroupType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdDTO;

/**
 * <p>
 * mapper file is utilized to convert requests into FHIR resources.
 * </p>
 *
 * @author Nandhakumar created on Jan 24, 2024
 */
@Component
public class FhirMapper {

    /**
     * This method map householdRequestDTO to FHIR group.
     *
     * @param householdRequestDTO households Details
     * @param Group               FHIR group object
     * @return Group FHIR group object
     */
    public Group setGroup(HouseholdDTO householdRequestDTO, Group group) {
        List<GroupCharacteristicComponent> groupList = new ArrayList<>();
        group.setActive(Boolean.TRUE);
        group.setName(householdRequestDTO.getName());
        group.setType(GroupType.PERSON);
        group.setActual(Boolean.TRUE);
        group.setCharacteristic(groupList);
        group.setQuantity(householdRequestDTO.getNoOfPeople());
        group.addIdentifier().setSystem(Constants.EXAMPLE_SYSTEM_URL)
                .setValue(householdRequestDTO.getHouseholdNo().toString());
        return group;
    }

    /**
     * This method map HouseholdMemberDTO to FHIR RelatedPerson.
     *
     * @param HouseholdMemberDTO member Details
     * @param RelatedPerson      FHIR group object
     * @return RelatedPerson FHIR group object
     */
    public RelatedPerson setRelatedPerson(HouseholdMemberDTO member, RelatedPerson relatedPerson) {
        HumanName name = new HumanName();
        name.setText(member.getName());
        relatedPerson.setGender(Enumerations.AdministrativeGender.fromCode(member.getGender()));
        relatedPerson.addName(name);
        relatedPerson.setActive(true);
        relatedPerson.addIdentifier().setSystem(Constants.EXAMPLE_SYSTEM_URL)
                .setValue(member.getNationalId());

        // Set Codable Concept For Relationship
        CodeableConcept codeableConceptRelation = new CodeableConcept();
        Coding codingRelation = new Coding();
        codingRelation.setSystem(Constants.FHIR_CODE_SYSTEM_V3_ROLE_CODE);
        codingRelation.setCode(member.getHouseholdRelationship());
        codeableConceptRelation.addCoding(codingRelation);
        relatedPerson.addRelationship(codeableConceptRelation);
        return relatedPerson;
    }

    /**
     * This method is to set GroupCharacteristicComponent and relatedPerson person reference
     *
     * @param HouseholdDTO Household and List of householdMembers
     * @param url          releatedPerson Reference
     */
    public void setGroupCharacteristicComponent(List<GroupCharacteristicComponent> groupList, String url, HouseholdMemberDTO member) {
        GroupCharacteristicComponent groupCharacteristicComponent = new GroupCharacteristicComponent();

        CodeableConcept codeableConcept = new CodeableConcept();
        Coding coding = new Coding();
        coding.setSystem(Constants.EXAMPLE_SYSTEM_URL);
        coding.setCode(Constants.ATTRIBUTED_TO);
        codeableConcept.setText(member.getNationalId());
        codeableConcept.addCoding(coding);
        groupCharacteristicComponent.setCode(codeableConcept);

        Reference reference = new Reference();
        reference.setReference(url);

        // set relatedPerson reference to group
        groupCharacteristicComponent.setValue(reference);
        groupList.add(groupCharacteristicComponent);
    }

    /**
     * This method creates a Device.
     *
     * @param HouseholdDTO List of household
     * @param Device       bundle to add entry values
     */
    public Device setDeviceEntity(HouseholdDTO householdRequestDTO, Device device) {
        device.addIdentifier().setSystem(Constants.FHIR_DEVICE_TYPE)
                .setValue(householdRequestDTO.getHeadPhoneNumber());
        return device;
    }

    /**
     * Map roup FHIR Object to Household Object
     * @param bundle Fhir bundle
     * @return Household object
     */
    public HouseholdDTO mapGroupResourceIntoHouseHold(Bundle bundle) {
        HouseholdDTO householdDTO = new HouseholdDTO();
        List<HouseholdMemberDTO> HouseholdMemberDTOList = new ArrayList<>();
        bundle.getEntry().forEach(entry -> {
            Group group = (Group) entry.getResource();
            householdDTO.setName(group.getName());
            householdDTO.setHouseholdNo(Long.valueOf(group.getIdentifier().get(0).getValue()));
            householdDTO.setNoOfPeople(group.getQuantity());
            group.getCharacteristic().forEach(component -> {
                HouseholdMemberDTO householdMemberDTO = new HouseholdMemberDTO();
                householdMemberDTO.setNationalId(component.getCode().getText());
                HouseholdMemberDTOList.add(householdMemberDTO);
            });
        });
        householdDTO.setHouseholdMembers(HouseholdMemberDTOList);
        return householdDTO;
    }

}
