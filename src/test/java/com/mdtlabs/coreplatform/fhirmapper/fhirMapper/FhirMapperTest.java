package com.mdtlabs.coreplatform.fhirmapper.fhirMapper;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

import org.hl7.fhir.r4.model.Address;
import org.hl7.fhir.r4.model.Annotation;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.ContactPoint;
import org.hl7.fhir.r4.model.DecimalType;
import org.hl7.fhir.r4.model.Device;
import org.hl7.fhir.r4.model.Dosage;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.Group;
import org.hl7.fhir.r4.model.HumanName;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Location;
import org.hl7.fhir.r4.model.MedicationDispense;
import org.hl7.fhir.r4.model.MedicationRequest;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Period;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.Timing;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.FhirConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionDTO;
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
        handWashingSoap.setText(TestConstants.OWNED_HAND_WASHING_FACILITY_WITH_SOAP);
        handWashingSoap.setCoding(List.of(new Coding(TestConstants.BLANK_STRING, TestConstants.BLANK_STRING, TestConstants.BLANK_STRING)));
        when(fhirUtils.setCodes(TestConstants.OWNED_HAND_WASHING_FACILITY_WITH_SOAP)).thenReturn(handWashingSoap);
        CodeableConcept improvedLatrine = new CodeableConcept();
        improvedLatrine.setText(TestConstants.OWNED_AN_IMPROVED_LATRINE);
        improvedLatrine.setCoding(List.of(new Coding(TestConstants.BLANK_STRING, TestConstants.BLANK_STRING, TestConstants.BLANK_STRING)));
        when(fhirUtils.setCodes(TestConstants.OWNED_AN_IMPROVED_LATRINE)).thenReturn(improvedLatrine);
        CodeableConcept treatedBedNet = new CodeableConcept();
        treatedBedNet.setText(TestConstants.OWNED_TREATED_BED_NET);
        treatedBedNet.setCoding(List.of(new Coding(TestConstants.BLANK_STRING, TestConstants.BLANK_STRING, TestConstants.BLANK_STRING)));
        when(fhirUtils.setCodes(TestConstants.OWNED_TREATED_BED_NET)).thenReturn(treatedBedNet);
        CodeableConcept bedNetCount = new CodeableConcept();
        bedNetCount.setText(TestConstants.BED_NET_COUNT);
        when(fhirUtils.setCodes(TestConstants.BED_NET_COUNT)).thenReturn(bedNetCount);
        CodeableConcept improvedWaterSource = new CodeableConcept();
        improvedWaterSource.setText(TestConstants.HAS_IMPROVED_WATER_RESOURCE);
        when(fhirUtils.setCodes(TestConstants.HAS_IMPROVED_WATER_RESOURCE)).thenReturn(improvedWaterSource);
        Group group = underTest.setGroup(householdDTO, new Group());
        Assertions.assertEquals(householdDTO.getName(), group.getName());
        Assertions.assertEquals(householdDTO.getNoOfPeople(), group.getQuantity());
        Assertions.assertEquals(householdDTO.getHouseholdType(), group.getIdentifier().stream()
                .filter(i -> FhirIdentifierConstants.HOUSEHOLD_TYPE_SYSTEM_URL.equals(i.getSystem()))
                .findFirst().map(Identifier::getValue).orElse(null));
        Assertions.assertEquals(String.valueOf(householdDTO.getMonthlyIncome()), group.getIdentifier().stream()
                .filter(i -> FhirIdentifierConstants.MONTHLY_INCOME_SYSTEM_URL.equals(i.getSystem()))
                .findFirst().map(Identifier::getValue).orElse(null));
        Assertions.assertEquals(householdDTO.getMonthlyIncomeRange(), group.getIdentifier().stream()
                .filter(i -> FhirIdentifierConstants.MONTHLY_INCOME_RANGE_SYSTEM_URL.equals(i.getSystem()))
                .findFirst().map(Identifier::getValue).orElse(null));
        Assertions.assertEquals(String.valueOf(householdDTO.getShasthyaShebikaId()), group.getIdentifier().stream()
                .filter(i -> FhirIdentifierConstants.SHASTHYA_SHEBIKA_ID_SYSTEM_URL.equals(i.getSystem()))
                .findFirst().map(Identifier::getValue).orElse(null));
        householdDTO.setHouseholdNo(TestConstants.ONE_STR);
        Group updatedGroup = underTest.setGroup(householdDTO, group);
        Assertions.assertEquals(householdDTO.getHouseholdNo(), updatedGroup.getIdentifier().getFirst().getValue());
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
        householdMemberDTO.setCreatedBySpiceUserId(TestConstants.ONE);
        householdMemberDTO.setCreatedByRoleName("SHASTIYA_KORMI");
        householdMemberDTO.setLatitude(TestConstants.ONE_DOUBLE);
        householdMemberDTO.setLongitude(TestConstants.ONE_DOUBLE);
        RelatedPerson relatedPerson = underTest.setRelatedPerson(householdMemberDTO, new RelatedPerson());
        Assertions.assertNotNull(relatedPerson);
        Assertions.assertTrue(relatedPerson.getIdentifier().stream()
                .anyMatch(i -> com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants.MEMBER_CREATED_BY_SPICE_USER_ID_SYSTEM_URL.equals(i.getSystem())
                        && String.valueOf(TestConstants.ONE).equals(i.getValue())));
        Assertions.assertTrue(relatedPerson.getIdentifier().stream()
                .anyMatch(i -> com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants.MEMBER_CREATED_BY_ROLE_NAME_SYSTEM_URL.equals(i.getSystem())
                        && "SHASTIYA_KORMI".equals(i.getValue())));
        householdMemberDTO.setGender(null);
        householdMemberDTO.setDateOfBirth(new Date());
        householdMemberDTO.setName(null);
        householdMemberDTO.setPatientReference(null);
        householdMemberDTO.setVillage(null);
        RelatedPerson nullRelatedPerson = underTest.setRelatedPerson(householdMemberDTO, relatedPerson);
        Assertions.assertNotNull(nullRelatedPerson);
    }

    @Test
    void setRelatedPerson_otherGuardian_writesGuardianExtension() {
        HouseholdMemberDTO member = memberWithLocation();
        member.setGuardianFhirId("mother-fhir-id");
        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.setId("child-fhir-id");

        RelatedPerson result = underTest.setRelatedPerson(member, relatedPerson);

        Assertions.assertEquals("RelatedPerson/mother-fhir-id", guardianReference(result));
    }

    @Test
    void setRelatedPerson_guardianFhirIdEqualsOwnId_skipsExtension() {
        HouseholdMemberDTO member = memberWithLocation();
        member.setGuardianFhirId("child-fhir-id");
        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.setId("child-fhir-id");

        RelatedPerson result = underTest.setRelatedPerson(member, relatedPerson);

        Assertions.assertNull(guardianReference(result));
    }

    @Test
    void setRelatedPerson_guardianFullUrlEqualsOwnFullUrl_skipsExtension() {
        HouseholdMemberDTO member = memberWithLocation();
        member.setGuardianFhirId("urn:uuid:memberchild");

        RelatedPerson result = underTest.setRelatedPerson(member, new RelatedPerson(), "urn:uuid:memberchild");

        Assertions.assertNull(guardianReference(result));
    }

    private HouseholdMemberDTO memberWithLocation() {
        HouseholdMemberDTO member = TestDataProvider.getHouseHoldMember();
        member.setLatitude(TestConstants.ONE_DOUBLE);
        member.setLongitude(TestConstants.ONE_DOUBLE);
        return member;
    }

    private String guardianReference(RelatedPerson relatedPerson) {
        return relatedPerson.getExtension().stream()
                .filter(ext -> FhirIdentifierConstants.GUARDIAN_EXTENSION_URL.equals(ext.getUrl()))
                .map(ext -> ((Reference) ext.getValue()).getReference())
                .findFirst()
                .orElse(null);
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
        Device trueDevice = underTest.setDeviceEntity(householdDTO, device);
        Assertions.assertNotNull(device);
        Assertions.assertNotNull(trueDevice);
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
    void toPatientWithEmptyCollectionsDoesNotThrow() {
        Patient patient = new Patient();
        patient.setId(TestConstants.TWO_STR);
        when(fhirUtils.getIdFromHistoryUrl(TestConstants.TWO_STR)).thenReturn(TestConstants.TWO_STR);

        PatientDTO patientDTO = underTest.toPatient(patient, new PatientDTO());

        Assertions.assertNotNull(patientDTO);
        Assertions.assertEquals(TestConstants.TWO_STR, patientDTO.getId());
        Assertions.assertNull(patientDTO.getName());
        Assertions.assertNull(patientDTO.getPhoneNumber());
        Assertions.assertNull(patientDTO.getSubVillage());
    }

    @Test
    void relatedPersonToPatient() {
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        PatientDTO patientDTO = underTest.relatedPersonToPatient(relatedPerson, new PatientDTO());
        Assertions.assertEquals(patientDTO.getId(), patientDTO.getMemberReference());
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
        relatedPerson.addIdentifier().setSystem(com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants.MEMBER_CREATED_BY_SPICE_USER_ID_SYSTEM_URL).setValue("99");
        relatedPerson.addIdentifier().setSystem(com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants.MEMBER_CREATED_BY_ROLE_NAME_SYSTEM_URL).setValue("PO");
        HouseholdMemberDTO householdMemberDTO = underTest.toHouseholdMember(relatedPerson);
        Assertions.assertNotNull(householdMemberDTO);
        Assertions.assertEquals(99L, householdMemberDTO.getCreatedBySpiceUserId());
        Assertions.assertEquals("PO", householdMemberDTO.getCreatedByRoleName());
        Assertions.assertEquals(FhirConstants.NATIONAL_ID, householdMemberDTO.getIdType());
        Assertions.assertEquals(TestConstants.NATIONAL_ID, householdMemberDTO.getNationalId());
        Assertions.assertEquals(TestConstants.BOOLEAN_TRUE, householdMemberDTO.getIsHouseholdHead());
        relatedPerson.setRelationship(null);
        relatedPerson.setIdentifier(null);
        relatedPerson.setAddress(null);
        HouseholdMemberDTO nullHouseholdMemberDTO = underTest.toHouseholdMember(relatedPerson);
        Assertions.assertNotNull(nullHouseholdMemberDTO);
    }

    @Test
    void toHouseholdMemberWithEmptyNameList() {
        RelatedPerson relatedPerson = TestDataProvider.getRelatedPerson();
        relatedPerson.setName(new ArrayList<>());
        HouseholdMemberDTO householdMemberDTO = underTest.toHouseholdMember(relatedPerson);
        Assertions.assertNotNull(householdMemberDTO);
        Assertions.assertNull(householdMemberDTO.getName());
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
    }

    @Test
    void mapHouseholdLocation() {
        HouseholdDTO householdDTO = TestDataProvider.getHouseholdData();
        Location location = TestDataProvider.getLocation();
        underTest.mapHousehold(householdDTO, location);
        Assertions.assertNotNull(location);
        Assertions.assertEquals(location.getAddress().getCity(), householdDTO.getSubVillage());
    }

    @Test
    void mapHouseholdGroup() {
        HouseholdDTO householdDTO = new HouseholdDTO();
        Group group = TestDataProvider.getGroup();
        underTest.mapHousehold(householdDTO, group);
        Assertions.assertNotNull(group);
        Assertions.assertEquals(TestDataProvider.getHouseholdData().getName(), householdDTO.getName());
        Assertions.assertEquals("Rural", householdDTO.getHouseholdType());
        Assertions.assertEquals(1500.0, householdDTO.getMonthlyIncome());
        Assertions.assertEquals("1-5000", householdDTO.getMonthlyIncomeRange());
        Assertions.assertEquals(10L, householdDTO.getShasthyaShebikaId());
    }

    @Test
    void mapPrescriptionDTO() {
        //given
        Identifier identifier = new Identifier();
        Reference reference = new Reference(TestConstants.PATIENT_REFERENCE);
        MedicationRequest.MedicationRequestDispenseRequestComponent component = new MedicationRequest.MedicationRequestDispenseRequestComponent();
        Dosage dosage = new Dosage();
        Timing timing = new Timing();
        Timing.TimingRepeatComponent timingRepeatComponent = new Timing.TimingRepeatComponent();
        MedicationRequest medicationRequest = TestDataProvider.getMedicationRequest();
//        medicationRequest.setDispenseRequest()
        identifier.setSystem(FhirIdentifierConstants.MEDICATION_ID_SYSTEM_URL);
        identifier.setValue(TestConstants.TWO_STR);
        medicationRequest.setIdentifier(List.of(identifier));
        medicationRequest.setStatus(MedicationRequest.MedicationRequestStatus.ACTIVE);
        reference.setReference("Reference");
        reference.setDisplay(TestConstants.TEXT);
        medicationRequest.setEncounter(reference);
        medicationRequest.setMedication(reference);
        component.setValidityPeriod(new Period());
        medicationRequest.setDispenseRequest(component);
        timingRepeatComponent.setPeriod(1L);
        timing.setRepeat(timingRepeatComponent);
        dosage.setTiming(timing);
        dosage.setText(TestConstants.TEXT);
        medicationRequest.setDosageInstruction(List.of(dosage));
        medicationRequest.getDispenseRequest().getValidityPeriod().setEnd(new Date());
        medicationRequest.getDispenseRequest().getValidityPeriod().setStart(new Date());

        //when
        when(fhirUtils.getIdFromReference(medicationRequest.getEncounter().getReference())).thenReturn(TestConstants.PATIENT_REFERENCE);

        //then
        PrescriptionDTO response = underTest.mapPrescriptionDTO(medicationRequest);
        Assertions.assertNotNull(response);

        //given
        Annotation annotation = new Annotation();
        annotation.setText(TestConstants.TEXT);
        annotation.setTime(new Date());
        medicationRequest.setNote(List.of(annotation));

        //when
        when(fhirUtils.getIdFromReference(medicationRequest.getEncounter().getReference())).thenReturn(TestConstants.PATIENT_REFERENCE);

        //then
        response = underTest.mapPrescriptionDTO(medicationRequest);
        Assertions.assertNotNull(response);
    }

    @Test
    void mapPrescriptionDTO_FallsBackToAuthoredOnWhenValidityStartAbsent() {
        MedicationRequest medicationRequest = TestDataProvider.getMedicationRequest();
        Date authoredOn = new Date(174_000_000_000L);
        medicationRequest.setAuthoredOn(authoredOn);
        MedicationRequest.MedicationRequestDispenseRequestComponent component =
                new MedicationRequest.MedicationRequestDispenseRequestComponent();
        component.setValidityPeriod(new Period());
        component.getValidityPeriod().setEnd(new Date());
        medicationRequest.setDispenseRequest(component);
        medicationRequest.setStatus(MedicationRequest.MedicationRequestStatus.ACTIVE);
        Reference reference = new Reference(TestConstants.PATIENT_REFERENCE);
        medicationRequest.setEncounter(reference);
        medicationRequest.setMedication(reference);
        Dosage dosage = new Dosage();
        Timing timing = new Timing();
        Timing.TimingRepeatComponent timingRepeatComponent = new Timing.TimingRepeatComponent();
        timingRepeatComponent.setPeriod(1L);
        timing.setRepeat(timingRepeatComponent);
        dosage.setTiming(timing);
        dosage.setText(TestConstants.TEXT);
        medicationRequest.setDosageInstruction(List.of(dosage));

        when(fhirUtils.getIdFromReference(medicationRequest.getEncounter().getReference()))
                .thenReturn(TestConstants.PATIENT_REFERENCE);

        PrescriptionDTO response = underTest.mapPrescriptionDTO(medicationRequest);
        Assertions.assertEquals(authoredOn, response.getPrescribedSince());
    }

    @Test
    void mapDispensePrescriptionDTO() {
        //given
        MedicationDispense medicationDispense = new MedicationDispense();
        List<Identifier> theIdentifier = new ArrayList<>();
        Identifier identifier1 = new Identifier().setSystem("nullmedication-id").setValue("12345");
        Identifier identifier2 = new Identifier().setSystem("nullprescription-id").setValue("98765");
        Identifier identifier3 = new Identifier().setSystem("nullprescription-filled-days").setValue("98765");
        Identifier identifier4 = new Identifier().setSystem("already-filled-days").setValue("98765");
        theIdentifier.add(identifier1);
        theIdentifier.add(identifier2);
        theIdentifier.add(identifier3);
        theIdentifier.add(identifier4);
        medicationDispense.setIdentifier(theIdentifier);
        List<Annotation> theNote = new ArrayList<>();
        theNote.add(new Annotation());
        theNote.add(new Annotation());
        medicationDispense.setNote(theNote);
        List<Dosage> theDosageInstruction = new ArrayList<>();
        Dosage dosage = new Dosage();
        dosage.setTiming(new Timing().setRepeat(new Timing.TimingRepeatComponent().setPeriod(TestConstants.ONE)));
        dosage.setPatientInstruction(TestConstants.TWO_STR);
        dosage.setAdditionalInstruction(new ArrayList<>());
        List<Dosage.DosageDoseAndRateComponent> theDoseAndRate = new ArrayList<>();
        theDoseAndRate.add(new Dosage.DosageDoseAndRateComponent());
        dosage.setDoseAndRate(theDoseAndRate);
        theDosageInstruction.add(dosage);
        medicationDispense.setDosageInstruction(theDosageInstruction);

        //then
        PrescriptionDTO result = underTest.mapDispensePrescriptionDTO(medicationDispense);
        Assertions.assertNotNull(result);
    }

    void testSetGeoLocationWhenExtensionDoesNotExist() {
        HouseholdMemberDTO member = new HouseholdMemberDTO();
        RelatedPerson resource = new RelatedPerson();
        member.setLatitude(12.3456);
        member.setLongitude(65.4321);

        underTest.setGeoLocation(member, resource);

        Assertions.assertEquals(TestConstants.INT_ONE, resource.getExtension().size());
        Extension geoLocationExtension = resource.getExtension().getFirst();
        Assertions.assertEquals(FhirIdentifierConstants.GEOLOCATION_EXTENSION_URL, geoLocationExtension.getUrl());
    }

    @Test
    void testSetGeoLocationWhenExtensionExists() {
        // Arrange
        RelatedPerson resource = new RelatedPerson();
        Extension existingGeoLocation = new Extension();
        existingGeoLocation.setUrl(FhirIdentifierConstants.GEOLOCATION_EXTENSION_URL);

        resource.addExtension(existingGeoLocation);

        Assertions.assertEquals(1, resource.getExtension().size());
        Assertions.assertEquals(FhirIdentifierConstants.GEOLOCATION_EXTENSION_URL, existingGeoLocation.getUrl());
    }

    @Test
    public void testCreateGeoLocationExtension_ValidLatitudeLongitude() {
        RelatedPerson resource = new RelatedPerson();
        HouseholdMemberDTO member = new HouseholdMemberDTO();
        member.setLatitude(37.7749);
        member.setLongitude(-122.4194);

        underTest.createGeoLocationExtension(resource, member);
        Assertions.assertEquals(TestConstants.INT_ONE, resource.getExtension().size());

        Extension geoLocationExtension = resource.getExtension().getFirst();
        Assertions.assertEquals(FhirIdentifierConstants.GEOLOCATION_EXTENSION_URL, geoLocationExtension.getUrl());
        Assertions.assertEquals(TestConstants.INT_TWO, geoLocationExtension.getExtension().size());
        assertGeoLocation(geoLocationExtension, 37.7749, -122.4194);
    }


    @Test
    public void testCreateGeoLocationExtension_MaxLatitude() {
        RelatedPerson resource = new RelatedPerson();
        HouseholdMemberDTO member = new HouseholdMemberDTO();
        member.setLatitude(90.0);
        member.setLongitude(0.0);

        underTest.createGeoLocationExtension(resource, member);

        Assertions.assertEquals(TestConstants.INT_ONE, resource.getExtension().size());
        Extension geoLocationExtension = resource.getExtension().getFirst();

        Assertions.assertEquals(FhirIdentifierConstants.GEOLOCATION_EXTENSION_URL, geoLocationExtension.getUrl());
        Assertions.assertEquals(TestConstants.INT_TWO, geoLocationExtension.getExtension().size());

        assertGeoLocation(geoLocationExtension, 90.0, 0.0);
    }

    @Test
    public void testCreateGeoLocationExtension_MinLatitude() {
        RelatedPerson resource = new RelatedPerson();
        HouseholdMemberDTO member = new HouseholdMemberDTO();
        member.setLatitude(-90.0);
        member.setLongitude(0.0);

        underTest.createGeoLocationExtension(resource, member);

        Assertions.assertEquals(TestConstants.INT_ONE, resource.getExtension().size());
        Extension geoLocationExtension = resource.getExtension().getFirst();
        Assertions.assertEquals(FhirIdentifierConstants.GEOLOCATION_EXTENSION_URL, geoLocationExtension.getUrl());
        Assertions.assertEquals(TestConstants.INT_TWO, geoLocationExtension.getExtension().size());

        assertGeoLocation(geoLocationExtension, -90, 0.0);
    }

    @Test
    public void testCreateGeoLocationExtension_MaxLongitude() {
        RelatedPerson resource = new RelatedPerson();
        HouseholdMemberDTO member = new HouseholdMemberDTO();
        member.setLatitude(0.0);
        member.setLongitude(180.0);

        underTest.createGeoLocationExtension(resource, member);

        Assertions.assertEquals(TestConstants.INT_ONE, resource.getExtension().size());
        Extension geoLocationExtension = resource.getExtension().getFirst();

        Assertions.assertEquals(FhirIdentifierConstants.GEOLOCATION_EXTENSION_URL, geoLocationExtension.getUrl());
        Assertions.assertEquals(TestConstants.INT_TWO, geoLocationExtension.getExtension().size());

        assertGeoLocation(geoLocationExtension, 0.0, 180);
    }

    @Test
    public void testCreateGeoLocationExtension_MinLongitude() {
        RelatedPerson resource = new RelatedPerson();
        HouseholdMemberDTO member = new HouseholdMemberDTO();
        member.setLatitude(0.0);
        member.setLongitude(-180.0);

        underTest.createGeoLocationExtension(resource, member);

        Assertions.assertEquals(TestConstants.INT_ONE, resource.getExtension().size());

        Extension geoLocationExtension = resource.getExtension().getFirst();

        Assertions.assertEquals(FhirIdentifierConstants.GEOLOCATION_EXTENSION_URL, geoLocationExtension.getUrl());

        Assertions.assertEquals(TestConstants.INT_TWO, geoLocationExtension.getExtension().size());

        assertGeoLocation(geoLocationExtension, 0.0, -180.0);
    }

    @Test
    public void testCreateLocationExtension_ValidInputs() {
        Extension result = underTest.createLocationExtension(TestConstants.LATITUDE, 12.34);
        Assertions.assertEquals(TestConstants.LATITUDE, result.getUrl());

        DecimalType actualLatitude = (DecimalType) result.getValue();
        Assertions.assertEquals(new DecimalType(12.34).getValue(), actualLatitude.getValue());
    }

    @Test
    public void testCreateLocationExtension_NullUrl() {
        Extension result = underTest.createLocationExtension(null, 10.0);
        Assertions.assertNull(result.getUrl());
        DecimalType actualLatitude = (DecimalType) result.getValue();
        Assertions.assertEquals(new DecimalType(10.0).getValue(), actualLatitude.getValue());
    }

    @Test
    public void testCreateLocationExtension_EmptyStringUrl() {
        Extension result = underTest.createLocationExtension(TestConstants.BLANK_STRING, 15.75);
        Assertions.assertEquals(TestConstants.BLANK_STRING, result.getUrl());
        DecimalType actualLatitude = (DecimalType) result.getValue();
        Assertions.assertEquals(new DecimalType(15.75).getValue(), actualLatitude.getValue());
    }

    // Helper method for asserting.
    private void assertGeoLocation(Extension geoLocationExtension, double expectedLatitudeValue, double expectedLongitudeValue) {
        if (Objects.nonNull(expectedLatitudeValue)) {
            Assertions.assertEquals(TestConstants.LATITUDE, geoLocationExtension.getExtension().getFirst().getUrl());
            DecimalType actualLatitude = (DecimalType) geoLocationExtension.getExtension().getFirst().getValue();
            Assertions.assertEquals(new DecimalType(expectedLatitudeValue).getValue(), actualLatitude.getValue());
        }

        if (Objects.nonNull(expectedLatitudeValue)) {
            Assertions.assertEquals(TestConstants.LONGITUDE, geoLocationExtension.getExtension().get(1).getUrl());
            DecimalType actualLongitude = (DecimalType) geoLocationExtension.getExtension().get(1).getValue();
            Assertions.assertEquals(new DecimalType(expectedLongitudeValue).getValue(), actualLongitude.getValue());
        }
    }
}
