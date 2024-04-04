package com.mdtlabs.coreplatform.fhirmapper.fhirMapper;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.hl7.fhir.r4.model.Address;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.ContactPoint;
import org.hl7.fhir.r4.model.Device;
import org.hl7.fhir.r4.model.Group;
import org.hl7.fhir.r4.model.HumanName;
import org.hl7.fhir.r4.model.Location;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.fhirmapper.common.CodeDetailsConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FhirMapperTest {

    @Mock
    private FhirUtils fhirUtils;
    @InjectMocks
    private FhirMapper underTest;

    @Test
    void setGroup() {
        HouseholdDTO householdDTO = TestDataProvider.getHouseholdData();
        CodeableConcept handWashingSoap = new CodeableConcept();
        handWashingSoap.setText(CodeDetailsConstants.OWNED_HAND_WASHING_FACILITY_WITH_SOAP);
        handWashingSoap.setCoding(List.of(new Coding(TestConstants.BLANK_STRING, TestConstants.BLANK_STRING, TestConstants.BLANK_STRING)));
        when(fhirUtils.setCodes(CodeDetailsConstants.OWNED_HAND_WASHING_FACILITY_WITH_SOAP)).thenReturn(handWashingSoap);
        CodeableConcept improvedLatrine = new CodeableConcept();
        improvedLatrine.setText(CodeDetailsConstants.OWNED_AN_IMPROVED_LATRINE);
        improvedLatrine.setCoding(List.of(new Coding(TestConstants.BLANK_STRING, TestConstants.BLANK_STRING, TestConstants.BLANK_STRING)));
        when(fhirUtils.setCodes(CodeDetailsConstants.OWNED_AN_IMPROVED_LATRINE)).thenReturn(improvedLatrine);
        CodeableConcept treatedBedNet = new CodeableConcept();
        treatedBedNet.setText(CodeDetailsConstants.OWNED_TREATED_BED_NET);
        treatedBedNet.setCoding(List.of(new Coding(TestConstants.BLANK_STRING, TestConstants.BLANK_STRING, TestConstants.BLANK_STRING)));
        when(fhirUtils.setCodes(CodeDetailsConstants.OWNED_TREATED_BED_NET)).thenReturn(treatedBedNet);
        CodeableConcept bedNetCount = new CodeableConcept();
        bedNetCount.setText(CodeDetailsConstants.BED_NET_COUNT);
        when(fhirUtils.setCodes(CodeDetailsConstants.BED_NET_COUNT)).thenReturn(bedNetCount);
        Group group = underTest.setGroup(householdDTO, new Group());
        Assertions.assertEquals(householdDTO.getName(), group.getName());
        Assertions.assertEquals(householdDTO.getNoOfPeople(), group.getQuantity());
        householdDTO.setHouseholdNo(TestConstants.ONE);
        Group updatedGroup = underTest.setGroup(householdDTO, group);
        Assertions.assertEquals(householdDTO.getHouseholdNo().toString(), updatedGroup.getIdentifier().getFirst().getValue());
    }


    @Test
    void setLocation() {
        HouseholdDTO householdDTO = TestDataProvider.getHouseholdData();
        Location location = underTest.setLocation(new Location(), householdDTO);
        Assertions.assertNotNull(location);
    }

    @Test
    void setRelatedPerson() {
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        RelatedPerson relatedPerson = underTest.setRelatedPerson(householdMemberDTO, new RelatedPerson());
        Assertions.assertNotNull(relatedPerson);
        householdMemberDTO.setGender(null);
        householdMemberDTO.setDateOfBirth(new Date());
        householdMemberDTO.setName(null);
        householdMemberDTO.setPatientReference(null);
        householdMemberDTO.setVillage(null);
        RelatedPerson nullRelatedPerson = underTest.setRelatedPerson(householdMemberDTO, relatedPerson);
        Assertions.assertNotNull(nullRelatedPerson);
    }

    @Test
    void setGroupCharacteristicComponent() {
        HouseholdMemberDTO householdMemberDTO = TestDataProvider.getHouseHoldMember();
        List<Group.GroupCharacteristicComponent> groupCharacteristicComponents = new ArrayList<>();
        Group.GroupCharacteristicComponent groupCharacteristicComponent = new Group.GroupCharacteristicComponent();
        groupCharacteristicComponent.getCode().setText(TestConstants.TEXT);
        groupCharacteristicComponents.add(groupCharacteristicComponent);
        underTest.setGroupCharacteristicComponent(groupCharacteristicComponents, TestConstants.URL, householdMemberDTO);
        Assertions.assertNotNull(groupCharacteristicComponents);
    }

    @Test
    void setDeviceEntity() {
        HouseholdDTO householdDTO = TestDataProvider.getHouseholdData();
        Device device = underTest.setDeviceEntity(householdDTO, new Device());
        householdDTO.setHeadPhoneNumber(TestConstants.PHONE_NUMBER);
        Device trueDevice = underTest.setDeviceEntity(householdDTO, device);
        device.getIdentifier().getFirst().setSystem(TestConstants.BLANK_STRING);
        Device falseDevice = underTest.setDeviceEntity(householdDTO, device);
        Assertions.assertNotNull(device);
        Assertions.assertNotNull(trueDevice);
        Assertions.assertNotNull(falseDevice);
    }


    @Test
    void toHousehold() {
        Group group = TestDataProvider.getGroup();
        HouseholdDTO householdDTO = underTest.toHousehold(group, new HouseholdDTO());
        Assertions.assertNotNull(householdDTO);
    }

    @Test
    void toPatient() {
        Patient patient = TestDataProvider.getPatient();
        PatientDTO patientDTO = underTest.toPatient(patient, new PatientDTO());
        patient.setId(TestConstants.BLANK_STRING);
        patient.setGender(null);
        patient.setBirthDate(null);
        PatientDTO nullPatientDTO = underTest.toPatient(patient, new PatientDTO());
        Assertions.assertNotNull(patientDTO);
        Assertions.assertNotNull(nullPatientDTO);
    }

    @Test
    void relatedPersonToPatient() {
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        PatientDTO patientDTO = underTest.relatedPersonToPatient(relatedPerson, new PatientDTO());
        HumanName humanName = new HumanName();
        humanName.setText(null);
        relatedPerson.setName(List.of(humanName));
        relatedPerson.setId(TestConstants.BLANK_STRING);
        relatedPerson.setBirthDate(null);
        relatedPerson.setGender(null);
        ContactPoint telecom = new ContactPoint();
        relatedPerson.addTelecom(telecom);
        relatedPerson.setRelationship(null);
        relatedPerson.setIdentifier(null);
        Address address = new Address();
        address.setCity(null);
        relatedPerson.setAddress(List.of(address));
        PatientDTO nullPatientDTO = underTest.relatedPersonToPatient(relatedPerson, new PatientDTO());
        Assertions.assertNotNull(patientDTO);
        Assertions.assertNotNull(nullPatientDTO);
    }

    @Test
    void toHouseholdMember() {
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        HouseholdMemberDTO householdMemberDTO = underTest.toHouseholdMember(relatedPerson);
        relatedPerson.setName(null);
        relatedPerson.setRelationship(null);
        relatedPerson.setIdentifier(null);
        relatedPerson.setAddress(null);
        HouseholdMemberDTO nullHouseholdMemberDTO = underTest.toHouseholdMember(relatedPerson);
        Assertions.assertNotNull(householdMemberDTO);
        Assertions.assertNotNull(nullHouseholdMemberDTO);
    }

    @Test
    void toHouseholdMembers() {
        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(TestDataProvider.getRelatedPerson());
        List<HouseholdMemberDTO> householdMemberDTOs = underTest.toHouseholdMembers(bundle);
        Assertions.assertNotNull(householdMemberDTOs);
    }

    @Test
    void mapHouseholdDevice() {
        HouseholdDTO householdDTO = TestDataProvider.getHouseholdData();
        Device device = TestDataProvider.getDevice();
        underTest.mapHousehold(householdDTO, device);
        Assertions.assertNotNull(device);
        Assertions.assertEquals(householdDTO.getHeadPhoneNumber(), device.getIdentifier().getFirst().getValue());
    }

    @Test
    void mapHouseholdLocation() {
        HouseholdDTO householdDTO = TestDataProvider.getHouseholdData();
        Location location = TestDataProvider.getLocation();
        underTest.mapHousehold(householdDTO, location);
        Assertions.assertNotNull(location);
        Assertions.assertEquals(householdDTO.getVillage(), location.getAddress().getCity());
    }

    @Test
    void mapHouseholdGroup() {
        HouseholdDTO householdDTO = TestDataProvider.getHouseholdData();
        Group group = TestDataProvider.getGroup();
        underTest.mapHousehold(householdDTO, group);
        Assertions.assertNotNull(group);
        Assertions.assertEquals(householdDTO.getName(), group.getName());
    }


}