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
import org.hl7.fhir.r4.model.DomainResource;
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
import org.junit.jupiter.api.AfterEach;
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
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirAttribute;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirAttributes;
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
        // UHIS-3362: an update never changes a saved household number.
        String savedHouseholdNo = householdDTO.getHouseholdNo();
        householdDTO.setHouseholdNo(TestConstants.ONE_STR);
        Group updatedGroup = underTest.setGroup(householdDTO, group);
        Assertions.assertEquals(savedHouseholdNo, getHouseholdNo(updatedGroup));
    }

    @Test
    void setGroup_update_addsHouseholdNoWhenGroupHasNone() {
        Group group = new Group();
        group.addIdentifier().setSystem(FhirIdentifierConstants.HOUSEHOLD_TYPE_SYSTEM_URL).setValue("REGULAR");
        HouseholdDTO householdDTO = TestDataProvider.getHouseholdData();
        householdDTO.setHouseholdNo("HH47");

        Group updatedGroup = underTest.setGroup(householdDTO, group);

        Assertions.assertEquals("HH47", getHouseholdNo(updatedGroup));
    }

    @Test
    void setGroup_update_keepsHouseholdNoWhenRequestHasNone() {
        HouseholdDTO householdDTO = TestDataProvider.getHouseholdData();
        householdDTO.setHouseholdNo("HH47");
        Group group = underTest.setGroup(householdDTO, new Group());
        householdDTO.setHouseholdNo(null);

        Group updatedGroup = underTest.setGroup(householdDTO, group);

        Assertions.assertEquals("HH47", getHouseholdNo(updatedGroup));
    }

    private static String getHouseholdNo(Group group) {
        return group.getIdentifier().stream()
                .filter(i -> FhirIdentifierConstants.HOUSEHOLD_NO_SYSTEM_URL.equals(i.getSystem()))
                .findFirst().map(Identifier::getValue).orElse(null);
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

    /**
     * household-id is written from member.householdId, written once, and an existing value is never
     * overwritten or duplicated (the backfill relies on the same rule).
     */
    @Test
    void setRelatedPerson_householdId_addedOnceAndNotOverwritten() {
        HouseholdMemberDTO member = memberWithLocation();
        member.setHouseholdId("6000002612972");

        RelatedPerson relatedPerson = underTest.setRelatedPerson(member, new RelatedPerson());
        member.setHouseholdId("other-household");
        underTest.setRelatedPerson(member, relatedPerson);

        List<String> householdIds = relatedPerson.getIdentifier().stream()
                .filter(i -> FhirIdentifierConstants.HOUSEHOLD_ID_SYSTEM_URL.equals(i.getSystem()))
                .map(Identifier::getValue)
                .toList();
        Assertions.assertEquals(List.of("6000002612972"), householdIds);
    }

    @Test
    void setRelatedPerson_nullHouseholdId_addsNoHouseholdIdIdentifier() {
        HouseholdMemberDTO member = memberWithLocation();
        member.setHouseholdId(null);

        RelatedPerson relatedPerson = underTest.setRelatedPerson(member, new RelatedPerson());

        Assertions.assertTrue(relatedPerson.getIdentifier().stream()
                .noneMatch(i -> FhirIdentifierConstants.HOUSEHOLD_ID_SYSTEM_URL.equals(i.getSystem())));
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

    // ---------------------------------------------------------------- UHIS-3089 phase 1

    @AfterEach
    void resetPhaseFlags() {
        FhirAttributes.setPhase1Enabled(false);
        FhirAttributes.setPhase2Enabled(false);
    }

    private static boolean hasIdentifier(List<Identifier> identifiers, String system) {
        return identifiers.stream().anyMatch(identifier -> system.equals(identifier.getSystem()));
    }

    private static HouseholdMemberDTO phase1Member() {
        HouseholdMemberDTO member = TestDataProvider.getHouseHoldMember();
        member.setVillage("BHELAGURI");
        member.setMaritalStatus("married");
        member.setDisability("absent");
        member.setUpdatedAt(1757183400000L);
        member.setLatitude(TestConstants.ONE_DOUBLE);
        member.setLongitude(TestConstants.ONE_DOUBLE);
        return member;
    }

    @Test
    void setRelatedPerson_phase1Off_keepsLegacyIdentifiers() {
        RelatedPerson relatedPerson = underTest.setRelatedPerson(phase1Member(), new RelatedPerson());

        Assertions.assertTrue(hasIdentifier(relatedPerson.getIdentifier(), FhirIdentifierConstants.VILLAGE_NAME_SYSTEM_URL));
        Assertions.assertTrue(hasIdentifier(relatedPerson.getIdentifier(), FhirIdentifierConstants.UPDATED_AT_SYSTEM_URL));
        Assertions.assertTrue(hasIdentifier(relatedPerson.getIdentifier(), FhirIdentifierConstants.MARITAL_STATUS_SYSTEM_URL));
        Assertions.assertTrue(hasIdentifier(relatedPerson.getIdentifier(), FhirIdentifierConstants.DISABILITY_SYSTEM_URL));
        Assertions.assertNull(relatedPerson.getExtensionByUrl(FhirAttribute.VILLAGE_NAME.getExtensionUrl()));
    }

    @Test
    void setRelatedPerson_phase1On_writesExtensions_andRoundTrips() {
        FhirAttributes.setPhase1Enabled(true);
        RelatedPerson relatedPerson = underTest.setRelatedPerson(phase1Member(), new RelatedPerson());

        Assertions.assertFalse(hasIdentifier(relatedPerson.getIdentifier(), FhirIdentifierConstants.VILLAGE_NAME_SYSTEM_URL));
        Assertions.assertFalse(hasIdentifier(relatedPerson.getIdentifier(), FhirIdentifierConstants.UPDATED_AT_SYSTEM_URL));
        Assertions.assertFalse(hasIdentifier(relatedPerson.getIdentifier(), FhirIdentifierConstants.MARITAL_STATUS_SYSTEM_URL));
        Assertions.assertFalse(hasIdentifier(relatedPerson.getIdentifier(), FhirIdentifierConstants.DISABILITY_SYSTEM_URL));
        Assertions.assertTrue(hasIdentifier(relatedPerson.getIdentifier(), FhirIdentifierConstants.MODIFIED_DATE_SYSTEM_URL));

        HouseholdMemberDTO mapped = underTest.toHouseholdMember(relatedPerson);
        Assertions.assertEquals("BHELAGURI", mapped.getVillage());
        Assertions.assertEquals(1757183400000L, mapped.getUpdatedAt());
        Assertions.assertEquals("married", mapped.getMaritalStatus());
        Assertions.assertEquals("absent", mapped.getDisability());
    }

    @Test
    void setRelatedPerson_phase1On_convertsExistingLegacyMember() {
        RelatedPerson legacy = underTest.setRelatedPerson(phase1Member(), new RelatedPerson());
        FhirAttributes.setPhase1Enabled(true);
        HouseholdMemberDTO update = phase1Member();
        update.setVillage(null);
        update.setUpdatedAt(null);

        RelatedPerson converted = underTest.setRelatedPerson(update, legacy);

        Assertions.assertFalse(hasIdentifier(converted.getIdentifier(), FhirIdentifierConstants.VILLAGE_NAME_SYSTEM_URL));
        Assertions.assertEquals("BHELAGURI", FhirAttributes.getString(converted, FhirAttribute.VILLAGE_NAME));
        Assertions.assertEquals(1757183400000L, FhirAttributes.getLong(converted, FhirAttribute.UPDATED_AT));
    }

    @Test
    void toHouseholdMember_readsLegacyIdentifiers() {
        RelatedPerson legacy = underTest.setRelatedPerson(phase1Member(), new RelatedPerson());
        HouseholdMemberDTO mapped = underTest.toHouseholdMember(legacy);
        Assertions.assertEquals("BHELAGURI", mapped.getVillage());
        Assertions.assertEquals(1757183400000L, mapped.getUpdatedAt());
    }

    @Test
    void setGroup_phase1On_writesExtensions_andRoundTrips() {
        FhirAttributes.setPhase1Enabled(true);
        HouseholdDTO householdDTO = TestDataProvider.getHouseholdData();
        householdDTO.setDisabilityPersonsCount(2);
        householdDTO.setUpdatedAt(1757183400000L);

        Group group = underTest.setGroup(householdDTO, new Group());

        Assertions.assertFalse(hasIdentifier(group.getIdentifier(), FhirIdentifierConstants.UPDATED_AT_SYSTEM_URL));
        Assertions.assertFalse(hasIdentifier(group.getIdentifier(), FhirIdentifierConstants.DISABILITY_PERSONS_COUNT_SYSTEM_URL));
        Assertions.assertTrue(hasIdentifier(group.getIdentifier(), FhirIdentifierConstants.HOUSEHOLD_TYPE_SYSTEM_URL));
        HouseholdDTO mapped = underTest.toHousehold(group, new HouseholdDTO());
        Assertions.assertEquals(2, mapped.getDisabilityPersonsCount());
        Assertions.assertEquals(1757183400000L, mapped.getUpdatedAt());
    }

    @Test
    void setGroup_phase1On_convertsExistingLegacyGroup() {
        HouseholdDTO householdDTO = TestDataProvider.getHouseholdData();
        householdDTO.setDisabilityPersonsCount(3);
        householdDTO.setUpdatedAt(1745346600000L);
        Group legacy = underTest.setGroup(householdDTO, new Group());
        Assertions.assertTrue(hasIdentifier(legacy.getIdentifier(), FhirIdentifierConstants.DISABILITY_PERSONS_COUNT_SYSTEM_URL));

        FhirAttributes.setPhase1Enabled(true);
        Group converted = underTest.setGroup(householdDTO, legacy);

        Assertions.assertFalse(hasIdentifier(converted.getIdentifier(), FhirIdentifierConstants.DISABILITY_PERSONS_COUNT_SYSTEM_URL));
        HouseholdDTO mapped = new HouseholdDTO();
        underTest.mapHousehold(mapped, converted);
        Assertions.assertEquals(3, mapped.getDisabilityPersonsCount());
        Assertions.assertEquals(1745346600000L, mapped.getUpdatedAt());
    }

    // ---------------------------------------------------------------- UHIS-2964 phase 2

    private static final FhirAttribute[] PHASE2_GROUP = {FhirAttribute.CREATED_AT, FhirAttribute.MODIFIED_TIME,
            FhirAttribute.HOUSEHOLD_TYPE, FhirAttribute.MONTHLY_INCOME, FhirAttribute.HOUSEHOLD_HEAD_OCCUPATION};
    private static final FhirAttribute[] PHASE2_MEMBER = {FhirAttribute.CREATED_AT, FhirAttribute.MODIFIED_TIME,
            FhirAttribute.IS_HOUSEHOLD_HEAD, FhirAttribute.HOUSEHOLD_REFERENCE_ID};

    private static HouseholdDTO phase2Household() {
        HouseholdDTO household = TestDataProvider.getHouseholdData();
        household.setHouseholdType("BRACVO");
        household.setMonthlyIncome(8000.0);
        household.setHouseholdHeadOccupation("Farmer");
        household.setCreatedAt(1745346600000L);
        return household;
    }

    private static HouseholdMemberDTO phase2Member() {
        HouseholdMemberDTO member = phase1Member();
        member.setCreatedAt(1745346600000L);
        member.setIsHouseholdHead(Boolean.TRUE);
        member.setHouseholdReferenceId("3");
        return member;
    }

    private static void assertStoredAsIdentifiers(DomainResource resource, List<Identifier> identifiers,
            FhirAttribute[] attributes) {
        for (FhirAttribute attribute : attributes) {
            Assertions.assertTrue(hasIdentifier(identifiers, attribute.getLegacySystem()), attribute.name());
            Assertions.assertNull(resource.getExtensionByUrl(attribute.getExtensionUrl()), attribute.name());
        }
    }

    private static void assertStoredAsExtensions(DomainResource resource, List<Identifier> identifiers,
            FhirAttribute[] attributes) {
        for (FhirAttribute attribute : attributes) {
            Assertions.assertFalse(hasIdentifier(identifiers, attribute.getLegacySystem()), attribute.name());
            Assertions.assertNotNull(resource.getExtensionByUrl(attribute.getExtensionUrl()), attribute.name());
        }
    }

    private void assertHouseholdValues(Group group) {
        HouseholdDTO mapped = new HouseholdDTO();
        underTest.mapHousehold(mapped, group);
        Assertions.assertEquals("BRACVO", mapped.getHouseholdType());
        Assertions.assertEquals(8000.0, mapped.getMonthlyIncome());
        Assertions.assertEquals("Farmer", mapped.getHouseholdHeadOccupation());
        Assertions.assertEquals(1745346600000L, mapped.getCreatedAt());
        HouseholdDTO other = underTest.toHousehold(group, new HouseholdDTO());
        Assertions.assertEquals("Farmer", other.getHouseholdHeadOccupation());
        Assertions.assertEquals(1745346600000L, other.getCreatedAt());
    }

    private void assertMemberValues(RelatedPerson relatedPerson) {
        HouseholdMemberDTO mapped = underTest.toHouseholdMember(relatedPerson);
        Assertions.assertEquals(1745346600000L, mapped.getCreatedAt());
        Assertions.assertEquals(Boolean.TRUE, mapped.getIsHouseholdHead());
        Assertions.assertEquals("3", mapped.getHouseholdReferenceId());
    }

    @Test
    void setGroup_phase2Off_keepsLegacyIdentifiers() {
        Group group = underTest.setGroup(phase2Household(), new Group());
        underTest.setGroup(phase2Household(), group);

        assertStoredAsIdentifiers(group, group.getIdentifier(), PHASE2_GROUP);
        assertHouseholdValues(group);
    }

    @Test
    void setGroup_phase2On_writesExtensions_andRoundTrips() {
        FhirAttributes.setPhase2Enabled(true);
        Group group = underTest.setGroup(phase2Household(), new Group());

        assertStoredAsExtensions(group, group.getIdentifier(), PHASE2_GROUP);
        assertHouseholdValues(group);
    }

    @Test
    void setGroup_phase2On_convertsExistingLegacyGroup() {
        Group legacy = underTest.setGroup(phase2Household(), new Group());
        FhirAttributes.setPhase2Enabled(true);

        Group converted = underTest.setGroup(phase2Household(), legacy);

        assertStoredAsExtensions(converted, converted.getIdentifier(), PHASE2_GROUP);
        assertHouseholdValues(converted);
    }

    @Test
    void setGroup_flagTurnedOffAgain_keepsWritingTheExtensions() {
        FhirAttributes.setPhase2Enabled(true);
        Group group = underTest.setGroup(phase2Household(), new Group());
        FhirAttributes.setPhase2Enabled(false);

        underTest.setGroup(phase2Household(), group);

        assertStoredAsExtensions(group, group.getIdentifier(), PHASE2_GROUP);
        assertHouseholdValues(group);
    }

    @Test
    void setRelatedPerson_phase2Off_keepsLegacyIdentifiers() {
        RelatedPerson relatedPerson = underTest.setRelatedPerson(phase2Member(), new RelatedPerson());

        assertStoredAsIdentifiers(relatedPerson, relatedPerson.getIdentifier(), PHASE2_MEMBER);
        assertMemberValues(relatedPerson);
    }

    @Test
    void setRelatedPerson_phase2On_writesExtensions_andRoundTrips() {
        FhirAttributes.setPhase2Enabled(true);
        RelatedPerson relatedPerson = underTest.setRelatedPerson(phase2Member(), new RelatedPerson());

        assertStoredAsExtensions(relatedPerson, relatedPerson.getIdentifier(), PHASE2_MEMBER);
        assertMemberValues(relatedPerson);
    }

    @Test
    void setRelatedPerson_phase2On_convertsLegacyMember_evenWhenUpdateOmitsValues() {
        RelatedPerson legacy = underTest.setRelatedPerson(phase2Member(), new RelatedPerson());
        FhirAttributes.setPhase2Enabled(true);
        HouseholdMemberDTO update = phase2Member();
        update.setCreatedAt(null);
        update.setIsHouseholdHead(null);
        update.setHouseholdReferenceId(null);

        RelatedPerson converted = underTest.setRelatedPerson(update, legacy);

        assertStoredAsExtensions(converted, converted.getIdentifier(), PHASE2_MEMBER);
        assertMemberValues(converted);
    }

    @Test
    void toHouseholdMember_duplicateLegacyIdentifiers_lastOneStillWins() {
        RelatedPerson legacy = underTest.setRelatedPerson(phase2Member(), new RelatedPerson());
        legacy.addIdentifier().setSystem(FhirIdentifierConstants.HOUSEHOLD_REFERENCE_ID_SYSTEM_URL).setValue("208");

        Assertions.assertEquals("208", underTest.toHouseholdMember(legacy).getHouseholdReferenceId());
    }

    /** A legacy member carrying the household reference id as "3", "208" and then a blank. */
    private RelatedPerson memberWithRepeatedReferenceId() {
        RelatedPerson legacy = underTest.setRelatedPerson(phase2Member(), new RelatedPerson());
        String system = FhirIdentifierConstants.HOUSEHOLD_REFERENCE_ID_SYSTEM_URL;
        legacy.getIdentifier().removeIf(identifier -> system.equals(identifier.getSystem()));
        legacy.addIdentifier().setSystem(system).setValue("3");
        legacy.addIdentifier().setSystem(system).setValue("208");
        legacy.addIdentifier().setSystem(system).setValue(" ");
        return legacy;
    }

    @Test
    void toHouseholdMember_duplicateLegacyIdentifiers_blankCopyIsIgnored() {
        Assertions.assertEquals("208",
                underTest.toHouseholdMember(memberWithRepeatedReferenceId()).getHouseholdReferenceId());
    }

    @Test
    void setRelatedPerson_phase2On_duplicateLegacyIdentifiers_keepTheValueShownBeforeConversion() {
        RelatedPerson legacy = memberWithRepeatedReferenceId();
        FhirAttributes.setPhase2Enabled(true);
        HouseholdMemberDTO update = phase2Member();
        update.setHouseholdReferenceId(null);

        RelatedPerson converted = underTest.setRelatedPerson(update, legacy);

        Assertions.assertFalse(hasIdentifier(converted.getIdentifier(),
                FhirIdentifierConstants.HOUSEHOLD_REFERENCE_ID_SYSTEM_URL));
        Assertions.assertEquals("208", underTest.toHouseholdMember(converted).getHouseholdReferenceId());
    }

    /** A legacy household whose type occurs twice: the value the app wrote, then "OLD". */
    private Group groupWithRepeatedType() {
        Group group = underTest.setGroup(phase2Household(), new Group());
        group.addIdentifier().setSystem(FhirIdentifierConstants.HOUSEHOLD_TYPE_SYSTEM_URL).setValue("OLD");
        return group;
    }

    private String mappedHouseholdType(Group group) {
        HouseholdDTO mapped = new HouseholdDTO();
        underTest.mapHousehold(mapped, group);
        return mapped.getHouseholdType();
    }

    @Test
    void setGroup_phase2Off_duplicateLegacyIdentifiers_updateReachesEveryCopy() {
        Group group = groupWithRepeatedType();
        HouseholdDTO update = phase2Household();
        update.setHouseholdType("NEW");

        underTest.setGroup(update, group);

        Assertions.assertEquals("NEW", mappedHouseholdType(group));
        Assertions.assertEquals(List.of("NEW", "NEW"), group.getIdentifier().stream()
                .filter(id -> FhirIdentifierConstants.HOUSEHOLD_TYPE_SYSTEM_URL.equals(id.getSystem()))
                .map(Identifier::getValue)
                .toList());
    }

    @Test
    void mapHousehold_duplicateLegacyIdentifiers_firstOneWins_beforeAndAfterConversion() {
        Group group = groupWithRepeatedType();
        Assertions.assertEquals("BRACVO", mappedHouseholdType(group));

        FhirAttributes.setPhase2Enabled(true);
        FhirAttributes.migrate(group, FhirAttribute.HOUSEHOLD_TYPE);

        Assertions.assertEquals("BRACVO", mappedHouseholdType(group));
    }

    @Test
    void setRelatedPerson_phase2Off_duplicateLegacyIdentifiers_updateIsVisible() {
        RelatedPerson legacy = memberWithRepeatedReferenceId();
        HouseholdMemberDTO update = phase2Member();
        update.setHouseholdReferenceId("999");

        RelatedPerson updated = underTest.setRelatedPerson(update, legacy);

        Assertions.assertEquals("999", underTest.toHouseholdMember(updated).getHouseholdReferenceId());
    }
}
