package com.mdtlabs.coreplatform.fhirservice.fhirMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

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
import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.fhirservice.common.Constants;
import com.mdtlabs.coreplatform.fhirservice.common.dto.HouseholdDTO;

/**
 * <p>
 * mapper file is utilized to convert requests into FHIR resources.
 * </p>
 *
 * @author VigneshKumar created on Jun 30, 2022
 */
@Component
public class FhirMapper {

    /**
     * This method creates a bundle for household create.
     *
     * @param householdRequestDTOList List of households
     */
    public Bundle setGroupAndRelatedPerson(List<HouseholdDTO> householdRequestDTOList) {
        Bundle bundle = new Bundle().setType(Bundle.BundleType.TRANSACTION);
        householdRequestDTOList.forEach(householdRequestDTO -> {
            UUID uuid = UUID.randomUUID();
            List<GroupCharacteristicComponent> groupList = new ArrayList<>();
            Group group = new Group();

            setHouseHoldMembers(householdRequestDTO, groupList, bundle);
            setDeviceEntity(householdRequestDTO, bundle, uuid.toString());
            group.setActive(Boolean.TRUE);
            group.setName(householdRequestDTO.getName());
            group.setType(GroupType.PERSON);
            group.setActual(Boolean.TRUE);
            group.setCharacteristic(groupList);
            group.setQuantity(householdRequestDTO.getNoOfPeople());
            group.addIdentifier().setSystem(Constants.EXAMPLE_SYSTEM_URL)
                    .setValue(householdRequestDTO.getHouseholdNo().toString());
            GroupMemberComponent memberComponent = new GroupMemberComponent();
            memberComponent.setEntity(new Reference(Constants.FHIR_RESOURCE_DEVICE + Constants.BACK_SLASH
                    + Constants.FHIR_BASE_URL + Constants.FHIR_RESOURCE_DEVICE + uuid));
            group.addMember(memberComponent);

            // Add Group entry to group
            bundle.addEntry().setFullUrl(Constants.FHIR_BASE_URL + Constants.FHIR_RESOURCE_GROUP + uuid)
                    .setResource(group).getRequest()
                    .setMethod(Bundle.HTTPVerb.POST)
                    .setUrl(Constants.FHIR_RESOURCE_GROUP + Constants.BACK_SLASH
                            + Constants.FHIR_BASE_URL + Constants.FHIR_RESOURCE_GROUP
                            + uuid);
        });
        return bundle;

    }

    /**
     * This method creates a bundle for householdMmber create.
     *
     * @param HouseholdDTO                 Household and List of householdMembers
     * @param GroupCharacteristicComponent List to add GroupCharacteristicComponent
     * @param Bundle                       bundle to add entry values
     */
    public void setHouseHoldMembers(HouseholdDTO householdRequestDTO, List<GroupCharacteristicComponent> groupList, Bundle bundle) {
        householdRequestDTO.getHouseholdMembers().stream().forEach(member -> {
            UUID uuidRelatedPerson = UUID.randomUUID();
            RelatedPerson relatedPerson = new RelatedPerson();
            String url = Constants.FHIR_RESOURCE_RELEATEDPERSON + Constants.BACK_SLASH
                    + Constants.FHIR_BASE_URL
                    + member.getHouseholdRelationship() + uuidRelatedPerson;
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

            setGroupCharacteristicComponent(groupList, url);

            // Create Bundle for ReleatedPerson Resouces
            bundle.addEntry()
                    .setFullUrl(Constants.FHIR_BASE_URL + member.getHouseholdRelationship()
                            + uuidRelatedPerson)
                    .setResource(relatedPerson).getRequest().setMethod(Bundle.HTTPVerb.POST)
                    .setUrl(url);
        });
    }

    /**
     * This method is to set GroupCharacteristicComponent and relatedPerson person reference
     *
     * @param HouseholdDTO Household and List of householdMembers
     * @param url          releatedPerson Reference
     */
    public void setGroupCharacteristicComponent(List<GroupCharacteristicComponent> groupList, String url) {
        GroupCharacteristicComponent groupCharacteristicComponent = new GroupCharacteristicComponent();

        CodeableConcept codeableConcept = new CodeableConcept();
        Coding coding = new Coding();
        coding.setSystem(Constants.EXAMPLE_SYSTEM_URL);
        coding.setCode(Constants.ATTRIBUTED_TO);
        codeableConcept.setText(Constants.PRIMARILY_ATTRIBUTED_TO);
        codeableConcept.addCoding(coding);
        groupCharacteristicComponent.setCode(codeableConcept);

        Reference reference = new Reference();
        reference.setReference(url);

        // set relatedPerson reference to group
        groupCharacteristicComponent.setValue(reference);
        groupList.add(groupCharacteristicComponent);
    }

    /**
     * This method creates a bundle for Device create.
     *
     * @param HouseholdDTO List of household
     * @param Bundle       bundle to add entry values
     */
    public Bundle setDeviceEntity(HouseholdDTO householdRequestDTO, Bundle bundle, String uuid) {
        Device device = new Device();
        device.addIdentifier().setSystem(Constants.FHIR_DEVICE_TYPE)
                .setValue(householdRequestDTO.getHeadPhoneNumber());

        // Add Device Entry in bundle
        bundle.addEntry().setFullUrl(Constants.FHIR_BASE_URL + Constants.FHIR_RESOURCE_DEVICE + uuid)
                .setResource(device).getRequest().setMethod(Bundle.HTTPVerb.POST)
                .setUrl(Constants.FHIR_RESOURCE_DEVICE
                        + Constants.BACK_SLASH + Constants.FHIR_BASE_URL
                        + Constants.FHIR_RESOURCE_DEVICE + uuid);
        return bundle;
    }

}
