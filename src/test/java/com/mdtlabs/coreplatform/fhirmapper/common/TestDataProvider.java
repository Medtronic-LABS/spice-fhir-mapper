package com.mdtlabs.coreplatform.fhirmapper.common;

import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.hl7.fhir.r4.model.Address;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.ContactPoint;
import org.hl7.fhir.r4.model.Device;
import org.hl7.fhir.r4.model.Enumerations;
import org.hl7.fhir.r4.model.Group;
import org.hl7.fhir.r4.model.HumanName;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Location;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.mockito.MockedStatic;
import org.modelmapper.ModelMapper;

import static org.mockito.Mockito.mockStatic;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserSelectedTenantContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserTenantsContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.District;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Organization;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Role;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Timezone;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.User;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AncDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.CoughDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DiarrhoeaDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FeverDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralDangerSignsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ICCMDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.NutritionalStatusDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SummaryDTO;

/**
 * This class used to set testData for unit Testcases
 *
 * @author Nandhakumar karthikeyan
 * @since Mar 4, 2024
 */
public class TestDataProvider {

    public static ModelMapper modelMapper = new ModelMapper();
    private static MockedStatic<CommonUtil> commonUtil;
    private static MockedStatic<UserContextHolder> userContextHolder;
    private static MockedStatic<UserSelectedTenantContextHolder> userSelectedTenantContextHolder;
    private static MockedStatic<UserTenantsContextHolder> userTenantsContextHolder;

    /**
     * Static Mock data initiate
     */
    public static void init() {
        commonUtil = mockStatic(CommonUtil.class);
        userSelectedTenantContextHolder = mockStatic(UserSelectedTenantContextHolder.class);
        userContextHolder = mockStatic(UserContextHolder.class);
        userTenantsContextHolder = mockStatic(UserTenantsContextHolder.class);
    }
    
    public static void cleanUp() {
        commonUtil.close();
        userSelectedTenantContextHolder.close();
        userTenantsContextHolder.close();
        userContextHolder.close();
    }
    
    public static UserDTO getUserDTO() {
        UserDTO userDTO = modelMapper.map(getUser(), UserDTO.class);
        return userDTO;
    }

    public static User getUser() {
        User user = new User();
        user.setId(TestConstants.ONE);
        user.setFirstName(TestConstants.NAME);
        user.setLastName(TestConstants.NAME);
        user.setPhoneNumber(TestConstants.PHONE_NUMBER);
        user.setUsername(TestConstants.USER_NAME);
        user.setForgetPasswordTime(new Date());
        user.setTenantId(TestConstants.ONE);
        user.setCountryCode(TestConstants.NAME);
        user.getRoles().add(getRole());
        user.setOrganizations(getSetOrganizations());
        user.getSuiteAccess().add(TestConstants.ADMIN);
        user.setTimezone(getTimezone());
        return user;
    }

    /**
     * Set Role Object For Test Data
     *
     * @return Role Object
     */
    public static Role getRole() {
        Role role = new Role();
        role.setId(TestConstants.ONE);
        role.setName(Constants.ROLE_SUPER_ADMIN);
        role.setLevel(1000l);
        role.setSuiteAccessName(TestConstants.ADMIN);
        return role;
    }

    /**
     * Set Organization Object For Test Data
     *
     * @return Organization Object
     */
    public static Set<Organization> getSetOrganizations() {
        Set<Organization> setOrganizations = new HashSet<>();
        setOrganizations.add(getOrganization());
        return setOrganizations;
    }

    /**
     * Set Organization Object For Test Data
     *
     * @return Organization Object
     */
    public static Organization getOrganization() {
        Organization organization = new Organization();
        organization.setId(TestConstants.ONE);
        organization.setFormName(TestConstants.NAME);
        organization.setFormDataId(TestConstants.ONE);
        organization.setName(TestConstants.NAME);
        organization.setFormDataId(TestConstants.ONE);
        organization.setActive(Boolean.TRUE);
        return organization;
    }

    /**
     * Set Timezone Object For Test Data
     *
     * @return Timezone Object
     */
    public static Timezone getTimezone() {
        Timezone timeZone = new Timezone();
        timeZone.setAbbreviation(TestConstants.NAME);
        timeZone.setDescription(TestConstants.NAME);
        timeZone.setOffset(TestConstants.NAME);
        return timeZone;
    }

    /**
     * Set Static Mock details
     */
    public static void getStaticMock() {
        UserDTO userDTO = TestDataProvider.getUserDTO();
        userDTO.setId(TestConstants.ONE);
        userDTO.setIsSuperUser(Boolean.FALSE);
        userDTO.setTenantId(TestConstants.ONE);
        commonUtil.when(CommonUtil::getAuthToken).thenReturn(TestConstants.BEARER_TEST);
        commonUtil.when(CommonUtil::getClient).thenReturn(TestConstants.ADMIN);
        userSelectedTenantContextHolder.when(UserSelectedTenantContextHolder::get).thenReturn(1L);
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userDTO);
    }

    /**
     * Set Household Object For Test Data
     *
     * @return HouseholdDTO Object
     */
    public static HouseholdDTO getHouseholdData() {
        HouseholdDTO householdDTO= new HouseholdDTO();
        householdDTO.setHouseholdNo(TestConstants.FIVE);
        householdDTO.setName(TestConstants.NAME);
        householdDTO.setHeadPhoneNumber(TestConstants.PHONE_NUMBER);
        householdDTO.setVillage(TestConstants.VILLAGE);
        householdDTO.setLandmark(TestConstants.LANDMARK);
        householdDTO.setNoOfPeople(TestConstants.TEN);
        householdDTO.setOwnedHandWashingFacilityWithSoap(true);
        householdDTO.setOwnedTreatedBedNet(true);
        householdDTO.setOwnedAnImprovedLatrine(false);
        householdDTO.setBedNetCount(TestConstants.TEN);
        householdDTO.setLatitude(13.347876786892543);
        householdDTO.setLongitude(17.803379331688296);
        householdDTO.setHouseholdMembers(List.of(getHouseHoldMember()));
        return householdDTO;
    }

    /**
     * Set Assessment Object For Test Data
     *
     * @return AssessmentDTO Object
     */
    public static AssessmentDTO getAssessmentDTO() {
        AssessmentDTO assessmentDTO = new AssessmentDTO();
        assessmentDTO.setAssessmentType(com.mdtlabs.coreplatform.fhirmapper.common.Constants.ICCM);
        assessmentDTO.setReferredSiteId(TestConstants.ONE.toString());
        assessmentDTO.setCodes(Map.of());
        assessmentDTO.setReferred(Boolean.TRUE);
        assessmentDTO.setPatientId(TestConstants.ONE_TWO_THREE_FOUR);
        assessmentDTO.setLatitude(TestConstants.ONE_DOUBLE);
        assessmentDTO.setLongitude(TestConstants.ONE_DOUBLE);
        assessmentDTO.setProvenance(getProvenance());
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        ICCMDTO iccmdto = new ICCMDTO();
        iccmdto.setFever(getFeverDTO());
        iccmdto.setCough(getCoughDTO());
        iccmdto.setDiarrhoea(getDiarrhoeaDTO());
        iccmdto.setGeneralDangerSigns(new GeneralDangerSignsDTO());
        iccmdto.setNutritionalStatusDetails(new NutritionalStatusDTO());
        assessmentDTO.setSummary(new SummaryDTO());
        assessmentDetailsDTO.setIccm(iccmdto);
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);
        return assessmentDTO;
    }

    /**
     * Set Assessment Object For Test Data
     *
     * @return AssessmentDTO Object
     */
    public static AssessmentDTO getAssessmentDTOAnc() {
        AssessmentDTO assessmentDTO = new AssessmentDTO();
        assessmentDTO.setAssessmentType(com.mdtlabs.coreplatform.fhirmapper.common.Constants.ICCM);
        assessmentDTO.setReferredSiteId(TestConstants.ONE.toString());
        assessmentDTO.setCodes(Map.of());
        assessmentDTO.setReferred(Boolean.TRUE);
        assessmentDTO.setPatientId(TestConstants.ONE_TWO_THREE_FOUR);
        assessmentDTO.setProvenance(getProvenance());
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        AncDTO ancDTO = new AncDTO();
        ancDTO.setBirthPlanMade(Boolean.TRUE);
        ancDTO.setDangerSigns(List.of(TestConstants.COUNTRY));
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);
        return assessmentDTO;
    }

    /**
     * Set Provenance Object For Test Data
     *
     * @return ProvenanceDTO Object
     */
    public static ProvenanceDTO getProvenance() {
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setCreatedDataTime(new Date());
        provenanceDTO.setUserId(TestConstants.TWO_STR);
        provenanceDTO.setOrganizationId(TestConstants.TWO_STR);
        return provenanceDTO;
    }

    /**
     * Set Fever Object For Test Data
     *
     * @return FeverDTO Object
     */
    public static FeverDTO getFeverDTO() {
        FeverDTO feverDTO = new FeverDTO();
        feverDTO.setHasFever(Boolean.TRUE);
        feverDTO.setTemperature(Double.valueOf(TestConstants.ONE));
        feverDTO.setNoOfDaysOfFever(TestConstants.ONE);
        feverDTO.setRdtTest(com.mdtlabs.coreplatform.fhirmapper.common.Constants.FHIR_RESOURCE_DIAGNOSTIC_REPORT);
        feverDTO.setAct(com.mdtlabs.coreplatform.fhirmapper.common.Constants.DISPENSED);
        return feverDTO;
    }

    /**
     * Set Cough Object For Test Data
     *
     * @return CoughDTO Object
     */
    public static CoughDTO getCoughDTO() {
        CoughDTO coughDTO = new CoughDTO();
        coughDTO.setHasCough(Boolean.TRUE);
        coughDTO.setChestInDrawing(Boolean.TRUE);
        coughDTO.setNoOfDaysOfCough(TestConstants.ONE);
        coughDTO.setAmoxicillin(com.mdtlabs.coreplatform.fhirmapper.common.Constants.DISPENSED);
        coughDTO.setBreathPerMinute(TestConstants.ONE);
        return coughDTO;
    }

    /**
     * Set Diarrhoea Object For Test Data
     *
     * @return Diarrhoea Object
     */
    public static DiarrhoeaDTO getDiarrhoeaDTO() {
        DiarrhoeaDTO diarrhoeaDTO = new DiarrhoeaDTO();
        diarrhoeaDTO.setHasDiarrhoea(Boolean.TRUE);
        diarrhoeaDTO.setIsBloodyDiarrhoea(Boolean.TRUE);
        diarrhoeaDTO.setZincDispensedStatus(com.mdtlabs.coreplatform.fhirmapper.common.Constants.DISPENSED);
        diarrhoeaDTO.setNumberOfDaysDiarrhoea(TestConstants.ONE);
        diarrhoeaDTO.setDiarrhoeaSigns(List.of(TestConstants.COUNTRY));
        diarrhoeaDTO.setOrsDispensedStatus(com.mdtlabs.coreplatform.fhirmapper.common.Constants.DISPENSED);
        return diarrhoeaDTO;
    }

    /**
     * Set Household Member for TestData
     *
     * @return HouseholdMember data
     */
    public static HouseholdMemberDTO getHouseHoldMember() {
        HouseholdMemberDTO householdMemberDTO= new HouseholdMemberDTO();
        householdMemberDTO.setGender(TestConstants.GENDER);
        householdMemberDTO.setName(TestConstants.NAME);
        householdMemberDTO.setHouseholdHeadRelationship(TestConstants.NAME);
        householdMemberDTO.setPhoneNumber(TestConstants.PHONE_NUMBER);
        householdMemberDTO.setPatientId(TestConstants.PATIENT_ID);
        householdMemberDTO.setPhoneNumberCategory(TestConstants.PHONE_NUMBER_CATEGORY);
        householdMemberDTO.setPatientReference(TestConstants.PATIENT_REFERENCE);
        householdMemberDTO.setVillage(TestConstants.VILLAGE);
        householdMemberDTO.setVillageId(TestConstants.VILLAGE_ID);
        return householdMemberDTO;
    }

    public static FhirResponseDTO getFhirResponse(String id, String type, Object obj) {
        FhirResponseDTO dto = new FhirResponseDTO();
        dto.setId(id);
        dto.setResourceType(type);
        dto.setEntry(List.of(obj));
        return dto;
    }

    public static UserRequestDTO getUserRequestDTO() {
        UserRequestDTO user = new UserRequestDTO();
        user.setId(TestConstants.ONE);
        user.setFirstName(TestConstants.FIRST_NAME);
        user.setLastName(TestConstants.LAST_NAME);
        user.setPhoneNumber(TestConstants.PHONE_NUMBER);
        user.setUsername(TestConstants.USER_NAME);
        user.setTenantId(TestConstants.ONE);
        user.setCountryCode(TestConstants.COUNTRY_CODE);
        user.setTimezone(getTimezone());
        user.setGender(TestConstants.GENDER);
        user.setFhirId(TestConstants.ONE_TWO_THREE);
        return user;
    }

    public static HealthFacilityRequestDTO getHealthFacilityRequestDTO() {
        HealthFacilityRequestDTO healthFacilityRequestDTO = new HealthFacilityRequestDTO();
        healthFacilityRequestDTO.setId(TestConstants.ONE);
        healthFacilityRequestDTO.setTenantId(TestConstants.ONE);
        healthFacilityRequestDTO.setFhirId(TestConstants.ONE_TWO_THREE);
        healthFacilityRequestDTO.setName(TestConstants.NAME);
        healthFacilityRequestDTO.setPhuFocalPersonNumber(TestConstants.PHONE_NUMBER);
        healthFacilityRequestDTO.setDistrict(new District(TestConstants.DISTRICT));
        healthFacilityRequestDTO.setCountry(new Country(TestConstants.COUNTRY));
        healthFacilityRequestDTO.setPostalCode(TestConstants.POSTAL_CODE);
        healthFacilityRequestDTO.setAddress(TestConstants.ADDRESS);
        healthFacilityRequestDTO.setUsers(List.of(getUserRequestDTO(), getUserRequestDTO()));
        return healthFacilityRequestDTO;
    }

    public static Group getGroup() {
        Group group = new Group();
        group.setActive(Boolean.TRUE);
        group.setName(getHouseholdData().getName());
        group.setType(Group.GroupType.PERSON);
        group.setActual(Boolean.TRUE);
        group.setQuantity(getHouseholdData().getNoOfPeople());
        group.addIdentifier()
                .setSystem(FhirIdentifierConstants.HOUSEHOLD_NO_SYSTEM_URL)
                .setValue(getHouseholdData().getHouseholdNo().toString());
        group.addIdentifier().setSystem(FhirIdentifierConstants.VILLAGE_SYSTEM_URL)
                .setValue(getHouseholdData().getVillageId());

        Coding coding = new Coding(TestConstants.URL, TestConstants.YES_CODE, TestConstants.YES);
        Group.GroupCharacteristicComponent groupCharacteristicComponent = new Group.GroupCharacteristicComponent();
        CodeableConcept codeableConcept = new CodeableConcept();
        codeableConcept.setText(CodeDetailsConstants.OWNED_HAND_WASHING_FACILITY_WITH_SOAP);
        groupCharacteristicComponent.setCode(codeableConcept);
        groupCharacteristicComponent.getValueCodeableConcept().addCoding(coding);
        group.getCharacteristic().add(groupCharacteristicComponent);

        groupCharacteristicComponent = new Group.GroupCharacteristicComponent();
        codeableConcept = new CodeableConcept();
        codeableConcept.setText(CodeDetailsConstants.OWNED_AN_IMPROVED_LATRINE);
        groupCharacteristicComponent.setCode(codeableConcept);
        groupCharacteristicComponent.getValueCodeableConcept().addCoding(coding);
        group.getCharacteristic().add(groupCharacteristicComponent);

        groupCharacteristicComponent = new Group.GroupCharacteristicComponent();
        codeableConcept = new CodeableConcept();
        codeableConcept.setText(CodeDetailsConstants.OWNED_TREATED_BED_NET);
        groupCharacteristicComponent.setCode(codeableConcept);
        groupCharacteristicComponent.getValueCodeableConcept().addCoding(coding);
        group.getCharacteristic().add(groupCharacteristicComponent);

        groupCharacteristicComponent = new Group.GroupCharacteristicComponent();
        codeableConcept = new CodeableConcept();
        codeableConcept.setText(CodeDetailsConstants.BED_NET_COUNT);
        groupCharacteristicComponent.setCode(codeableConcept);
        groupCharacteristicComponent.setValue(new Quantity(TestConstants.TEN));
        group.getCharacteristic().add(groupCharacteristicComponent);
        return group;
    }

    public static Patient getPatient() {
        Patient patient = new Patient();
        HumanName humanName = new HumanName();
        humanName.setText(TestConstants.NAME);
        patient.getName().add(humanName);
        patient.setId(TestConstants.TWO_STR);
        patient.setGender(Enumerations.AdministrativeGender.MALE);
        ContactPoint contactPoint = new ContactPoint();
        contactPoint.setValue(TestConstants.PHONE_NUMBER);
        patient.getTelecom().add(contactPoint);
        patient.setBirthDate(new Date());
        Identifier patientId = new Identifier();
        patientId.setSystem(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL);
        patientId.setValue(TestConstants.PATIENT_ID);
        patient.addIdentifier(patientId);
        Identifier villageId = new Identifier();
        villageId.setSystem(FhirIdentifierConstants.VILLAGE_SYSTEM_URL);
        villageId.setValue(TestConstants.VILLAGE_ID);
        patient.addIdentifier(villageId);
        Address address = new Address();
        address.setCity(TestConstants.VILLAGE);
        patient.getAddress().add(address);
        return patient;
    }


    public static RelatedPerson getRelatedPerson() {
        RelatedPerson relatedPerson = new RelatedPerson();
        relatedPerson.setId(TestConstants.UNIQUE_ID);
        HumanName name = new HumanName();
        name.setText(TestConstants.NAME);
        relatedPerson.setName(List.of(name));
        relatedPerson.setPatient(new Reference(TestConstants.PATIENT_REFERENCE));
        relatedPerson.setGender(Enumerations.AdministrativeGender.MALE);
        relatedPerson.setActive(true);
        relatedPerson.setBirthDate(new Date());
        ContactPoint contactPoint = new ContactPoint();
        contactPoint.setSystem(ContactPoint.ContactPointSystem.PHONE);
        contactPoint.setValue(TestConstants.PHONE_NUMBER);
        contactPoint.setUse(ContactPoint.ContactPointUse.HOME);
        relatedPerson.addTelecom(contactPoint);
        relatedPerson.addIdentifier()
                .setSystem(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL)
                .setValue(TestConstants.PATIENT_ID);
        relatedPerson.addIdentifier()
                .setSystem(FhirIdentifierConstants.VILLAGE_SYSTEM_URL)
                .setValue(TestConstants.VILLAGE_ID);
        CodeableConcept codeableConceptRelation = new CodeableConcept();
        Coding codingRelation = new Coding();
        codingRelation.setSystem(FhirIdentifierConstants.RELATIONSHIP_SYSTEM_URL);
        codingRelation.setCode(TestConstants.HOUSEHOLD_HEAD_RELATIONSHIP);
        codeableConceptRelation.addCoding(codingRelation);
        codeableConceptRelation.setText(TestConstants.HOUSEHOLD_HEAD_RELATIONSHIP);
        relatedPerson.setRelationship(List.of(codeableConceptRelation));
        relatedPerson.setAddress(List.of(new Address().setCity(TestConstants.VILLAGE)));
        return relatedPerson;
    }

    public  static Device getDevice() {
        Device device = new Device();
        device.addIdentifier()
                .setSystem(com.mdtlabs.coreplatform.fhirmapper.common.Constants.FHIR_DEVICE_TYPE)
                .setValue(TestConstants.PHONE_NUMBER);
        return device;
    }

    public  static Location getLocation() {
        Location location = new Location();
        Address address = new Address();
        address.setCity(TestConstants.CITY);
        address.setText(TestConstants.LANDMARK);
        Location.LocationPositionComponent positionComponent = new Location.LocationPositionComponent();
        positionComponent.setLatitude(12.09);
        positionComponent.setLongitude(12.09);
        location.setAddress(address);
        location.setPosition(positionComponent);
        return  location;
    }
}
