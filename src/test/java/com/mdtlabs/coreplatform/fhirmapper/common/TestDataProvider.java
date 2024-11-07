package com.mdtlabs.coreplatform.fhirmapper.common;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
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
import org.hl7.fhir.r4.model.MedicationRequest;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.ResourceType;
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
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserResponseDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Country;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.District;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Organization;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Role;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Timezone;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.User;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AncDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.AssessmentDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.BirthHistoryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ClinicalSummaryAndSignsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.CoughDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DiagnosisDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DiarrhoeaDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.EncounterDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FeverDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralDangerSignsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewSummaryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.GeneralMedicalReviewSummaryDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ICCMDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.IccmResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.LabTestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewHistoryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewPregnancyDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewPregnancySummaryDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MotherAndNeonateSummaryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MotherNeonateDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.NutritionalStatusDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ObservationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.OtherSymptomsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientFilterDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PatientRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PncChildDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PncChildMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PncMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PncMotherDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PncMotherMedicalReviewDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PncNeonatalDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyAncDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PregnancyInfo;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionHistoryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PrescriptionRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ProvenanceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralDetailsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ReferralTicketDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SignsAndSymptomsDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SummaryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.UnderFiveIccmDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.AnaemiaDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.BreastfeedingProblemDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.EarProblemDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.GeneralDangerSigns;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.HIVInfectionDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.HivRdtTestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.JaundiceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.NonBreastfeedingProblemDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.VerySevereDiseaseDTO;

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
        role.setLevel(1000L);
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
        Country country = new Country();
        country.setId(TestConstants.ONE);
        UserDTO userDTO = TestDataProvider.getUserDTO();
        userDTO.setId(TestConstants.ONE);
        userDTO.setIsSuperUser(Boolean.FALSE);
        userDTO.setTenantId(TestConstants.ONE);
        userDTO.setCountry(country);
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
        HouseholdDTO householdDTO = new HouseholdDTO();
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

    public static AncDTO getAncData() {
        AncDTO ancDTO = new AncDTO();
        ancDTO.setLastMenstrualPeriod(new Date());
        ancDTO.setEstimatedDeliveryDate(new Date());
        ancDTO.setIsMalePartnerPresent(true);
        ancDTO.setSleepsUnderBedNet(true);
        ancDTO.setEatsMoreThanBefore(true);
        ancDTO.setTakesIronFloatTablets(true);
        ancDTO.setTakesFancidarTablets(true);
        ancDTO.setPriorityPregnancy(true);
        ancDTO.setMiscarriage(false);
        ancDTO.setBirthPlanMade(true);
        ancDTO.setPlaceOfDelivery(TestConstants.NAME);
        ancDTO.setAncSigns(Arrays.asList(TestConstants.NAME, TestConstants.NAME));
        ancDTO.setOtherSigns(TestConstants.STRING_VALUE);
        ancDTO.setGestationalAge(TestConstants.ONE_DOUBLE.intValue());
        ancDTO.setEats4GroupIronVitARichFoods(true);
        ancDTO.setNextVisitDate(new Date());
        ancDTO.setVisitNo(1);
        return ancDTO;
    }

    /**
     * Set Assessment Object For Test Data
     *
     * @return AssessmentDTO Object
     */
    public static AssessmentDTO getAssessmentDTO() {
        AssessmentDTO assessmentDTO = new AssessmentDTO();
        assessmentDTO.setAssessmentType(com.mdtlabs.coreplatform.fhirmapper.common.Constants.ICCM);
        assessmentDTO.setEncounter(new EncounterDetailsDTO());
        assessmentDTO.getEncounter().setReferred(Boolean.TRUE);
        assessmentDTO.getEncounter().setLatitude(TestConstants.ONE_DOUBLE);
        assessmentDTO.getEncounter().setLongitude(TestConstants.ONE_DOUBLE);
        assessmentDTO.getEncounter().setProvenance(getProvenance());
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
    public static AssessmentDTO getAssessmentDTOOther() {
        AssessmentDTO assessmentDTO = new AssessmentDTO();
        assessmentDTO.setAssessmentType(com.mdtlabs.coreplatform.fhirmapper.common.Constants.ICCM);
        assessmentDTO.setEncounter(new EncounterDetailsDTO());
        assessmentDTO.getEncounter().setReferred(Boolean.TRUE);
        assessmentDTO.getEncounter().setLatitude(TestConstants.ONE_DOUBLE);
        assessmentDTO.getEncounter().setLongitude(TestConstants.ONE_DOUBLE);
        assessmentDTO.getEncounter().setProvenance(getProvenance());
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        OtherSymptomsDTO otherSymptomsDTO = new OtherSymptomsDTO();
        SignsAndSymptomsDTO signsAndSymptomsDTO = new SignsAndSymptomsDTO();
        signsAndSymptomsDTO.setSymptoms(List.of(TestConstants.PATIENT_ID));
        signsAndSymptomsDTO.setOtherConcerningSymptoms(TestConstants.FHIR_SERVER_URL);
        otherSymptomsDTO.setSignsAndSymptoms(new SignsAndSymptomsDTO());
        assessmentDetailsDTO.setOtherSymptoms(otherSymptomsDTO);
        otherSymptomsDTO.setFever(getFeverDTO());
        assessmentDTO.setSummary(new SummaryDTO());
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
        assessmentDTO.setAssessmentType(com.mdtlabs.coreplatform.fhirmapper.common.Constants.ANC);
        assessmentDTO.setEncounter(new EncounterDetailsDTO());
        assessmentDTO.getEncounter().setReferred(Boolean.TRUE);
        assessmentDTO.getEncounter().setProvenance(getProvenance());
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        AncDTO ancDTO = getAncData();
        assessmentDetailsDTO.setAnc(ancDTO);
        assessmentDTO.setSummary(new SummaryDTO());
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);
        return assessmentDTO;
    }

    /**
     * Set Assessment Object For Test Data
     *
     * @return AssessmentDTO Object
     */
    public static AssessmentDTO getAssessmentDTOPnc() {
        AssessmentDTO assessmentDTO = new AssessmentDTO();
        assessmentDTO.setAssessmentType(com.mdtlabs.coreplatform.fhirmapper.common.Constants.ANC);
        assessmentDTO.setEncounter(new EncounterDetailsDTO());
        assessmentDTO.getEncounter().setReferred(Boolean.TRUE);
        assessmentDTO.getEncounter().setProvenance(getProvenance());
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        PncMotherDTO pncMotherDTO = getPncMotherData();
        PncNeonatalDTO pncNeonatalDTO = getPncNeonatalData();
        assessmentDetailsDTO.setPncMother(getPncMotherData());
        assessmentDetailsDTO.setPncNeonatal(getPncNeonatalData());
        assessmentDTO.setSummary(new SummaryDTO());
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);
        return assessmentDTO;
    }

    public static PncNeonatalDTO getPncNeonatalData() {
        PncNeonatalDTO pncNeonatalDTO = new PncNeonatalDTO();
        pncNeonatalDTO.setLowBirthWeight(false);
        pncNeonatalDTO.setDeathOfNewborn(false);
        pncNeonatalDTO.setNewbornReferredToSBCU(false);
        pncNeonatalDTO.setPncNeonatalSigns(Arrays.asList(TestConstants.STRING_VALUE, TestConstants.STRING_VALUE));
        pncNeonatalDTO.setOtherSigns(TestConstants.STRING_VALUE);
        return pncNeonatalDTO;
    }

    /**
     * Set Assessment Object For Test Data
     *
     * @return AssessmentDTO Object
     */
    public static AssessmentDTO getAssessmentDTOPncChild() {
        AssessmentDTO assessmentDTO = new AssessmentDTO();
        assessmentDTO.setAssessmentType(com.mdtlabs.coreplatform.fhirmapper.common.Constants.ANC);
        assessmentDTO.setEncounter(new EncounterDetailsDTO());
        assessmentDTO.getEncounter().setReferred(Boolean.TRUE);
        assessmentDTO.getEncounter().setProvenance(getProvenance());
        AssessmentDetailsDTO assessmentDetailsDTO = new AssessmentDetailsDTO();
        assessmentDTO.setSummary(new SummaryDTO());
        assessmentDetailsDTO.setPncChild(getPncChildData());
        assessmentDTO.setAssessmentDetails(assessmentDetailsDTO);
        return assessmentDTO;
    }

    public static PncChildDTO getPncChildData() {
        PncChildDTO pncChildDTO = new PncChildDTO();
        pncChildDTO.setExclusivelyBreastfeeding(true);
        pncChildDTO.setFatherPresent(true);
        pncChildDTO.setMuac(TestConstants.STRING_VALUE);
        pncChildDTO.setSleepsUnderBedNet(true);
        pncChildDTO.setTakingMinimumMealsPerDay(true);
        pncChildDTO.setFedFrom4FoodGroups(true);
        pncChildDTO.setMotherOrPartnerUsingFamilyPlanning(true);
        pncChildDTO.setDeathOfBaby(false);
        pncChildDTO.setPncChildSigns(Arrays.asList(TestConstants.STRING_VALUE, TestConstants.STRING_VALUE));
        pncChildDTO.setOtherSigns(TestConstants.STRING_VALUE);
        return pncChildDTO;
    }

    public static PncMotherDTO getPncMotherData() {
        PncMotherDTO pncMotherDTO = new PncMotherDTO();
        pncMotherDTO.setPncMotherSigns(Arrays.asList(TestConstants.STRING_VALUE, TestConstants.STRING_VALUE));
        pncMotherDTO.setOtherSigns(TestConstants.STRING_VALUE);
        pncMotherDTO.setDateOfDelivery(new Date());
        pncMotherDTO.setNoOfNeonates(TestConstants.ONE.intValue());
        pncMotherDTO.setFatherPresent(true);
        pncMotherDTO.setExclusivelyBreastfeeding(true);
        pncMotherDTO.setSleepsUnderBedNet(true);
        pncMotherDTO.setChlorhexidine(true);
        pncMotherDTO.setVisitNo(1);
        return pncMotherDTO;
    }

    /**
     * Set Provenance Object For Test Data
     *
     * @return ProvenanceDTO Object
     */
    public static ProvenanceDTO getProvenance() {
        ProvenanceDTO provenanceDTO = new ProvenanceDTO();
        provenanceDTO.setModifiedDate(new Date());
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
        feverDTO.setRdtTest(String.valueOf(ResourceType.DiagnosticReport));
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
        HouseholdMemberDTO householdMemberDTO = new HouseholdMemberDTO();
        householdMemberDTO.setGender(TestConstants.MALE);
        householdMemberDTO.setName(TestConstants.NAME);
        householdMemberDTO.setHouseholdHeadRelationship(TestConstants.NAME);
        householdMemberDTO.setPhoneNumber(TestConstants.PHONE_NUMBER);
        householdMemberDTO.setPatientId(TestConstants.PATIENT_ID);
        householdMemberDTO.setPhoneNumberCategory(TestConstants.PHONE_NUMBER_CATEGORY);
        householdMemberDTO.setPatientReference(TestConstants.PATIENT_REFERENCE);
        householdMemberDTO.setVillage(TestConstants.VILLAGE);
        householdMemberDTO.setVillageId(TestConstants.VILLAGE_ID);
        householdMemberDTO.setHouseholdId(TestConstants.PATIENT_ID);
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
        user.setGender(TestConstants.MALE);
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
        group.addIdentifier().setSystem(FhirIdentifierConstants.HOUSEHOLD_NO_SYSTEM_URL)
                .setValue(getHouseholdData().getHouseholdNo().toString());
        group.addIdentifier().setSystem(FhirIdentifierConstants.VILLAGE_SYSTEM_URL)
                .setValue(getHouseholdData().getVillageId());

        Coding coding = new Coding(TestConstants.URL, TestConstants.YES_CODE, TestConstants.YES);
        Group.GroupCharacteristicComponent groupCharacteristicComponent = new Group.GroupCharacteristicComponent();
        CodeableConcept codeableConcept = new CodeableConcept();
        codeableConcept.setText(TestConstants.OWNED_HAND_WASHING_FACILITY_WITH_SOAP);
        groupCharacteristicComponent.setCode(codeableConcept);
        groupCharacteristicComponent.getValueCodeableConcept().addCoding(coding);
        group.getCharacteristic().add(groupCharacteristicComponent);

        groupCharacteristicComponent = new Group.GroupCharacteristicComponent();
        codeableConcept = new CodeableConcept();
        codeableConcept.setText(TestConstants.OWNED_AN_IMPROVED_LATRINE);
        groupCharacteristicComponent.setCode(codeableConcept);
        groupCharacteristicComponent.getValueCodeableConcept().addCoding(coding);
        group.getCharacteristic().add(groupCharacteristicComponent);

        groupCharacteristicComponent = new Group.GroupCharacteristicComponent();
        codeableConcept = new CodeableConcept();
        codeableConcept.setText(TestConstants.OWNED_TREATED_BED_NET);
        groupCharacteristicComponent.setCode(codeableConcept);
        groupCharacteristicComponent.getValueCodeableConcept().addCoding(coding);
        group.getCharacteristic().add(groupCharacteristicComponent);

        groupCharacteristicComponent = new Group.GroupCharacteristicComponent();
        codeableConcept = new CodeableConcept();
        codeableConcept.setText(TestConstants.BED_NET_COUNT);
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
        relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.PATIENT_ID_SYSTEM_URL)
                .setValue(TestConstants.PATIENT_ID);
        relatedPerson.addIdentifier().setSystem(FhirIdentifierConstants.VILLAGE_SYSTEM_URL)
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

    public static Device getDevice() {
        Device device = new Device();
        device.addIdentifier().setSystem(com.mdtlabs.coreplatform.fhirmapper.common.Constants.FHIR_DEVICE_TYPE)
                .setValue(TestConstants.PHONE_NUMBER);
        return device;
    }

    public static Location getLocation() {
        Location location = new Location();
        Address address = new Address();
        address.setCity(TestConstants.CITY);
        address.setText(TestConstants.LANDMARK);
        Location.LocationPositionComponent positionComponent = new Location.LocationPositionComponent();
        positionComponent.setLatitude(12.09);
        positionComponent.setLongitude(12.09);
        location.setAddress(address);
        location.setPosition(positionComponent);
        return location;
    }

    public static UnderFiveIccmDTO getUnderFiveIccmData() {
        UnderFiveIccmDTO underFiveIccmDTO = new UnderFiveIccmDTO();

        underFiveIccmDTO.setId(TestConstants.ONE_TWO_THREE);
        underFiveIccmDTO.setClinicalSummaryAndSigns(getClinicalSummaryAndSignsData());
        underFiveIccmDTO.setClinicalNotes(TestConstants.STRING_VALUE);
        underFiveIccmDTO.setPresentingComplaints(TestConstants.STRING_VALUE);
        underFiveIccmDTO.setSystemicExamination(Arrays.asList(TestConstants.STRING_VALUE,TestConstants.STRING_VALUE));
        underFiveIccmDTO.setSystemicExaminationNotes(TestConstants.STRING_VALUE);
        underFiveIccmDTO.setPatientId(TestConstants.STRING_VALUE);
        underFiveIccmDTO.setEncounter(TestDataProvider.getEncounterDetailsData());
        underFiveIccmDTO.setAssessmentName(TestConstants.STRING_VALUE);
        underFiveIccmDTO.setEncounter(getEncounterDetailsData());

        // Setting basic values for examination
        UnderFiveIccmDTO.Examination examination = new UnderFiveIccmDTO.Examination();
        examination.setVerySevereDisease(getVerySevereDiseaseData());
        examination.setJaundice(getJaundiceData());
        examination.setDiarrhoea(getDiarrhoeaData());
        examination.setHivInfection(getHIVInfectionData());
        examination.setBreastfeedingProblem(getBreastfeedingProblemData());
        examination.setNonBreastfeedingProblem(getNonBreastfeedingProblemData());
        examination.setGeneralDangerSigns(getGeneralDangerSignsData());
        examination.setCough(getCoughData());
        examination.setFever(getFeverData());
        examination.setEarProblem(getEarProblemData());
        examination.setAnaemia(getAnaemiaData());
        examination.setHivRDT(getHivRdtTestData());
        underFiveIccmDTO.setExamination(examination);
        return underFiveIccmDTO;
    }

    public static EncounterDetailsDTO getEncounterDetailsData() {
        EncounterDetailsDTO encounterDetailsDTO = new EncounterDetailsDTO();

        encounterDetailsDTO.setId(TestConstants.STRING_VALUE);
        encounterDetailsDTO.setPatientReference(TestConstants.STRING_VALUE);
        encounterDetailsDTO.setReferred(true);
        encounterDetailsDTO.setPatientId(TestConstants.STRING_VALUE);
        encounterDetailsDTO.setPatientStatus(TestConstants.STRING_VALUE);
        encounterDetailsDTO.setMemberId(TestConstants.STRING_VALUE);
        encounterDetailsDTO.setStartTime(new Date());
        encounterDetailsDTO.setEndTime(new Date());
        encounterDetailsDTO.setHouseholdId(TestConstants.ONE_TWO_THREE);
        encounterDetailsDTO.setLatitude(12.345678);
        encounterDetailsDTO.setLongitude(98.765432);
        encounterDetailsDTO.setVisitNumber(1);
        encounterDetailsDTO.setProvenance(new ProvenanceDTO());
        // Assuming ProvenanceDTO is initialized elsewhere, if needed

        return encounterDetailsDTO;
    }


    public static com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.DiarrhoeaDTO getDiarrhoeaData() {
        com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.DiarrhoeaDTO diarrhoeaDTO = new com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.DiarrhoeaDTO();
        diarrhoeaDTO.setTimePeriod(TestConstants.ONE_TWO_THREE);
        diarrhoeaDTO.setBloodInStool(true);
        diarrhoeaDTO.setMovementOnStimulation(true);
        diarrhoeaDTO.setNoMovementOnStimulation(false);
        diarrhoeaDTO.setRestlessOrIrritable(true);
        diarrhoeaDTO.setSunkenEyes(false);
        diarrhoeaDTO.setSkinPinch(TestConstants.STRING_VALUE);
        diarrhoeaDTO.setHasDiarrhoea(true);
        diarrhoeaDTO.setBloodyDiarrhoea(false);
        List<String> signs = new ArrayList<>();
        signs.add(TestConstants.STRING_VALUE);
        signs.add(TestConstants.STRING_VALUE);
        // Add more signs as needed
        diarrhoeaDTO.setSigns(signs);
        return diarrhoeaDTO;
    }


    public static com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.FeverDTO getFeverData() {
        com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.FeverDTO feverDTO = new com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.FeverDTO();
        feverDTO.setHasFever(true);
        feverDTO.setNoOfDays(3L);
        feverDTO.setIsMotherHasFever(TestConstants.YES);
        feverDTO.setMicroscopyResult("Positive");
        List<String> signs = new ArrayList<>();
        signs.add(TestConstants.STRING_VALUE);
        signs.add(TestConstants.STRING_VALUE);
        // Add more signs as needed
        feverDTO.setSigns(signs);
        return feverDTO;
    }


    public static com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.CoughDTO getCoughData() {
        com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.CoughDTO coughDTO = new com.mdtlabs.coreplatform.fhirmapper.common.dto.examinationdto.CoughDTO();
        coughDTO.setCoughOrDIfficultBreathing(true);
        coughDTO.setNoOfDays(5L);
        coughDTO.setChestIndrawing(false);
        coughDTO.setStridor(true);
        return coughDTO;
    }


    public static HivRdtTestDTO getHivRdtTestData() {
        HivRdtTestDTO hivRdtTestDTO = new HivRdtTestDTO();
        hivRdtTestDTO.setMother("Negative");
        hivRdtTestDTO.setChild("Positive");
        return hivRdtTestDTO;
    }


    public static AnaemiaDTO getAnaemiaData() {
        AnaemiaDTO anaemiaDTO = new AnaemiaDTO();
        anaemiaDTO.setAppetiteTest(true);
        List<String> signs = new ArrayList<>();
        signs.add(TestConstants.STRING_VALUE);
        signs.add(TestConstants.STRING_VALUE);
        signs.add(TestConstants.STRING_VALUE);
        // Add more signs as needed
        anaemiaDTO.setSigns(signs);
        return anaemiaDTO;
    }

    private static ClinicalSummaryAndSignsDTO getClinicalSummaryAndSignsData() {
        ClinicalSummaryAndSignsDTO clinicalSummaryAndSigns = new ClinicalSummaryAndSignsDTO();
        clinicalSummaryAndSigns.setWeight(15.5);
        clinicalSummaryAndSigns.setHeight(100.0);
        clinicalSummaryAndSigns.setHeightUnit(TestConstants.STRING_VALUE);
        clinicalSummaryAndSigns.setWeightUnit(TestConstants.STRING_VALUE);
        clinicalSummaryAndSigns.setTemperature(37.0);
        clinicalSummaryAndSigns.setTemperatureUnit(TestConstants.STRING_VALUE);
        clinicalSummaryAndSigns.setWaz(-1.0);
        clinicalSummaryAndSigns.setWhz(-1.0);
        clinicalSummaryAndSigns.setImmunisationStatus(TestConstants.STRING_VALUE);
        clinicalSummaryAndSigns.setRespirationRate(Arrays.asList(20.0, 22.0));
        clinicalSummaryAndSigns.setVitAForMother(true);
        clinicalSummaryAndSigns.setAlbendazole(true);
        clinicalSummaryAndSigns.setBreastFeeding(true);
        clinicalSummaryAndSigns.setExclusiveBreastFeeding(true);
        clinicalSummaryAndSigns.setMuacStatus(TestConstants.STRING_VALUE);

        return clinicalSummaryAndSigns;
    }

    public static VerySevereDiseaseDTO getVerySevereDiseaseData() {
        VerySevereDiseaseDTO verySevereDiseaseDTO = new VerySevereDiseaseDTO();

        verySevereDiseaseDTO.setStoppedFeeding(true);
        verySevereDiseaseDTO.setConvulsions(false);
        verySevereDiseaseDTO.setSevereChestIndrawing(true);
        verySevereDiseaseDTO.setMovementOnStimulation(false);
        verySevereDiseaseDTO.setLowBodyTemperature(true);
        verySevereDiseaseDTO.setUmbilicusRedOrDrainingPus(false);
        verySevereDiseaseDTO.setSkinPustules(true);

        return verySevereDiseaseDTO;
    }

    public static JaundiceDTO getJaundiceData() {
        JaundiceDTO jaundiceDTO = new JaundiceDTO();
        jaundiceDTO.setYellowSkinLessThan24hrs(true);
        jaundiceDTO.setYellowPalmsAndSoles(false);
        jaundiceDTO.setJaundiceAppearing(true);
        jaundiceDTO.setNoJaundice(false);
        jaundiceDTO.setSolesNotYellow(true);
        return jaundiceDTO;
    }

    public static HIVInfectionDTO getHIVInfectionData() {
        HIVInfectionDTO hivInfectionDTO = new HIVInfectionDTO();
        hivInfectionDTO.setHasPositiveVirologicalTestForInfant(true);
        hivInfectionDTO.setIsMotherPostiveAndChildNegative(false);
        hivInfectionDTO.setHasPositiveAntibodyTestForInfant(true);
        hivInfectionDTO.setIsMotherPostiveAndInfantNotTested(false);
        hivInfectionDTO.setHasNegativeForMotherAndChild(false);
        return hivInfectionDTO;
    }

    public static BreastfeedingProblemDTO getBreastfeedingProblemData() {
        BreastfeedingProblemDTO breastfeedingProblemDTO = new BreastfeedingProblemDTO();
        breastfeedingProblemDTO.setAnyBreastfeedingDifficulty(true);
        breastfeedingProblemDTO.setLessThan8BreastfeedIn24hrs(false);
        breastfeedingProblemDTO.setSwitchingBreastFrequently(true);
        breastfeedingProblemDTO.setNotIncreasingBFInIllness(false);
        breastfeedingProblemDTO.setReceivesOtherFoodsOrDrinks(true);
        breastfeedingProblemDTO.setMouthUlcersOrThrush(false);
        breastfeedingProblemDTO.setUnderweight(true);
        breastfeedingProblemDTO.setPositioning(TestConstants.STRING_VALUE);
        breastfeedingProblemDTO.setAttachment(TestConstants.STRING_VALUE);
        breastfeedingProblemDTO.setSuckling(TestConstants.STRING_VALUE);
        breastfeedingProblemDTO.setNoFeedingProblem(TestConstants.ONE_TWO_THREE);
        return breastfeedingProblemDTO;
    }

    public static NonBreastfeedingProblemDTO getNonBreastfeedingProblemData() {
        NonBreastfeedingProblemDTO nonBreastfeedingProblemDTO = new NonBreastfeedingProblemDTO();
        nonBreastfeedingProblemDTO.setInappropriateReplacementFeeds(true);
        nonBreastfeedingProblemDTO.setInsufficientReplacementFeeds(false);
        nonBreastfeedingProblemDTO.setIncorrectlyPreparedMilk(true);
        nonBreastfeedingProblemDTO.setUseOfFeedingBottle(false);
        nonBreastfeedingProblemDTO.setFeedFormHIVPositiveMother(true);
        nonBreastfeedingProblemDTO.setBottleFeeding(false);
        nonBreastfeedingProblemDTO.setLowWeightForAge(true);
        nonBreastfeedingProblemDTO.setThrush(TestConstants.STRING_VALUE);
        return nonBreastfeedingProblemDTO;
    }

    public static GeneralDangerSigns getGeneralDangerSignsData() {
        GeneralDangerSigns generalDangerSigns = new GeneralDangerSigns();
        generalDangerSigns.setUnableToDrinkOrBreastfeed(true);
        generalDangerSigns.setVomitingEverything(false);
        generalDangerSigns.setHistoryOfConvulsion(true);
        generalDangerSigns.setConvulsingNow(false);
        generalDangerSigns.setLethargicOrUnconscious(true);
        return generalDangerSigns;
    }

    public static EarProblemDTO getEarProblemData() {
        EarProblemDTO earProblemDTO = new EarProblemDTO();
        earProblemDTO.setHasEarPain(true);
        earProblemDTO.setNoOfDays(5L);
        earProblemDTO.setEarDischarge(TestConstants.STRING_VALUE);
        return earProblemDTO;
    }

    public static PncMotherMedicalReviewDTO getPncMotherMedicalReviewData() {
        PncMotherMedicalReviewDTO pncMotherMedicalReviewDTO = new PncMotherMedicalReviewDTO();

        pncMotherMedicalReviewDTO.setId(TestConstants.STRING_VALUE);
        pncMotherMedicalReviewDTO.setVisitNumber(1);
        pncMotherMedicalReviewDTO.getEncounter().setPatientReference(TestConstants.STRING_VALUE);
        pncMotherMedicalReviewDTO.setPatientStatus(TestConstants.STRING_VALUE);
        pncMotherMedicalReviewDTO.setIsMotherAlive(true);
        pncMotherMedicalReviewDTO.setBreastCondition(TestConstants.STRING_VALUE);
        pncMotherMedicalReviewDTO.setBreastConditionNotes(TestConstants.STRING_VALUE);
        pncMotherMedicalReviewDTO.setInvolutionsOfTheUterus(TestConstants.STRING_VALUE);
        pncMotherMedicalReviewDTO.setInvolutionsOfTheUterusNotes(TestConstants.STRING_VALUE);

        List<String> presentingComplaints = new ArrayList<>();
        presentingComplaints.add(TestConstants.STRING_VALUE);
        presentingComplaints.add(TestConstants.STRING_VALUE);
        pncMotherMedicalReviewDTO.setPresentingComplaints(presentingComplaints);
        pncMotherMedicalReviewDTO.setPresentingComplaintsNotes(TestConstants.STRING_VALUE);

        List<String> systemicExaminations = new ArrayList<>();
        systemicExaminations.add(TestConstants.STRING_VALUE);
        systemicExaminations.add(TestConstants.STRING_VALUE);
        pncMotherMedicalReviewDTO.setSystemicExaminations(systemicExaminations);
        pncMotherMedicalReviewDTO.setSystemicExaminationsNotes(TestConstants.STRING_VALUE);

        pncMotherMedicalReviewDTO.setClinicalNotes(TestConstants.STRING_VALUE);

        // Assuming getEncounterDetailsData() method exists to initialize EncounterDetailsDTO
        pncMotherMedicalReviewDTO.setEncounter(getEncounterDetailsData());

        return pncMotherMedicalReviewDTO;
    }

    public static PncMedicalReviewDTO getPncMedicatReviewDto() {
        PncMedicalReviewDTO pncMedicalReviewDTO = new PncMedicalReviewDTO();
        pncMedicalReviewDTO.setPncChild(getPncChildMedicalReviewData());
        pncMedicalReviewDTO.setPncMother(getPncMotherMedicalReviewData());
        return pncMedicalReviewDTO;
    }


    public static PncChildMedicalReviewDTO getPncChildMedicalReviewData() {
        PncChildMedicalReviewDTO pncChildMedicalReviewDTO = new PncChildMedicalReviewDTO();
        pncChildMedicalReviewDTO.setId(TestConstants.STRING_VALUE);
        pncChildMedicalReviewDTO.setVisitNumber(1);
        pncChildMedicalReviewDTO.getEncounter().setPatientReference(TestConstants.STRING_VALUE);
        pncChildMedicalReviewDTO.setIsChildAlive(true);
        pncChildMedicalReviewDTO.setPatientStatus(TestConstants.STRING_VALUE);

        List<String> presentingComplaints = new ArrayList<>();
        presentingComplaints.add(TestConstants.STRING_VALUE);
        presentingComplaints.add(TestConstants.STRING_VALUE);
        pncChildMedicalReviewDTO.setPresentingComplaints(presentingComplaints);
        pncChildMedicalReviewDTO.setPresentingComplaintsNotes(TestConstants.STRING_VALUE);

        List<String> physicalExaminations = new ArrayList<>();
        physicalExaminations.add(TestConstants.STRING_VALUE);
        physicalExaminations.add(TestConstants.STRING_VALUE);
        pncChildMedicalReviewDTO.setPhysicalExaminations(physicalExaminations);
        pncChildMedicalReviewDTO.setPhysicalExaminationNotes(TestConstants.STRING_VALUE);

        pncChildMedicalReviewDTO.setCongenitalDetect(TestConstants.STRING_VALUE);
        pncChildMedicalReviewDTO.setCordExamination(TestConstants.STRING_VALUE);
        pncChildMedicalReviewDTO.setBreastFeeding(true);
        pncChildMedicalReviewDTO.setExclusiveBreastFeeding(true);
        pncChildMedicalReviewDTO.setClinicalNotes(TestConstants.STRING_VALUE);

        // Assuming getEncounterDetailsData() method exists to initialize EncounterDetailsDTO
        pncChildMedicalReviewDTO.setEncounter(getEncounterDetailsData());

        return pncChildMedicalReviewDTO;
    }

    public static PrescriptionDTO getPrescriptionDTO() {
        PrescriptionDTO prescriptionDTO = new PrescriptionDTO();
        prescriptionDTO.setPrescribedDays(7L);
        prescriptionDTO.setMedicationName(TestConstants.STRING_VALUE);
        prescriptionDTO.setMedicationId(TestConstants.STRING_VALUE);
        prescriptionDTO.setFrequency(3);
        prescriptionDTO.setPrescribedSince(new Date()); // current date
        prescriptionDTO.setPrescriptionId(TestConstants.ONE_STR);

        return prescriptionDTO;
    }

    public static ObservationDTO getObservationDTO() {
        ObservationDTO observationDTO = new ObservationDTO();
        observationDTO.setPatientReference(TestConstants.STRING_VALUE);
        observationDTO.setWeight(70.5);
        observationDTO.setType(TestConstants.STRING_VALUE);
        observationDTO.setSystolic(120.0);
        observationDTO.setNumberValue(123456);
        observationDTO.setDateValue(new Date());
        observationDTO.setPulse(75.0);
        observationDTO.setDiastolic(80.0);
        observationDTO.setEncounter(getEncounterDetailsData());

        return observationDTO;
    }

    public static MedicalReviewPregnancyDTO getMedicalReviewPregnancyDTO() {
        MedicalReviewPregnancyDTO dto = new MedicalReviewPregnancyDTO();
        EncounterDetailsDTO encounterDetailsDTO = new EncounterDetailsDTO();
        encounterDetailsDTO.setId(TestConstants.TWO_STR);
        dto.setId(TestConstants.STRING_VALUE);
        dto.setPresentingComplaints(Arrays.asList(TestConstants.STRING_VALUE, TestConstants.STRING_VALUE));
        dto.setPresentingComplaintsNotes(TestConstants.STRING_VALUE);
        dto.setObstetricExaminations(Arrays.asList(TestConstants.STRING_VALUE, TestConstants.STRING_VALUE));
        dto.setObstetricExaminationNotes(TestConstants.STRING_VALUE);
        dto.setClinicalNotes(TestConstants.STRING_VALUE);
        dto.setEncounter(encounterDetailsDTO);
        dto.getEncounter().setPatientReference(TestConstants.STRING_VALUE);
        dto.setPatientId(TestConstants.STRING_VALUE);
        dto.setVisitNumber(5);
        dto.setFundalHeight(28.0);
        dto.setFetalHeartRate(140.0);
        PregnancyAncDetailsDTO pregnancyDetails = new PregnancyAncDetailsDTO();
        pregnancyDetails.setLastMenstrualPeriod(new Date());
        pregnancyDetails.setHeight(160.0);
        pregnancyDetails.setPulse(70.0);
        pregnancyDetails.setEstimatedDeliveryDate(new Date());
        pregnancyDetails.setGestationalAge(20);
        pregnancyDetails.setNoOfFetus(TestConstants.ONE.intValue());
        pregnancyDetails.setGravida(TestConstants.ONE.intValue());
        pregnancyDetails.setParity(TestConstants.ONE.intValue());
        pregnancyDetails.setPatientBloodGroup(TestConstants.STRING_VALUE);
        pregnancyDetails.setBmi(24.0);
        pregnancyDetails.setSystolic(120.0);
        pregnancyDetails.setDiastolic(80.0);
        pregnancyDetails.setWeight(65.0);
        dto.setPregnancyDetails(pregnancyDetails);
        dto.setPregnancyHistory(Arrays.asList(TestConstants.STRING_VALUE));
        dto.setPregnancyHistoryNotes(TestConstants.STRING_VALUE);
        dto.setDeliveryKit(true);
        dto.setEncounter(getEncounterDetailsData());
        return dto;
    }

    public static PatientRequestDTO getPatientRequestDTO() {
        PatientRequestDTO patientRequestDTO = new PatientRequestDTO();
        patientRequestDTO.setVillageIds(List.of("1L"));
        patientRequestDTO.setSkip(0);
        patientRequestDTO.setLimit(10);
        return patientRequestDTO;
    }

    public static RequestDTO getRequestDTO() {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setId(TestConstants.TWO_STR);
        return requestDTO;
    }

    public static PatientFilterDTO getPatientFilterDTO() {
        return new PatientFilterDTO();
    }

    public static ReferralDetailsDTO getReferralDetailsDTO() {
        return new ReferralDetailsDTO();
    }

    public static ReferralTicketDTO getReferralTicketDTO() {
        return new ReferralTicketDTO();
    }

    public static DiagnosisDTO getDiagnosisDTO() {
        return new DiagnosisDTO();
    }

    public static PrescriptionRequestDTO getPrescriptionRequestDTO() {
        return new PrescriptionRequestDTO();
    }

    public static PrescriptionHistoryDTO getPrescriptionHistoryDTO() {
        return new PrescriptionHistoryDTO();
    }

    public static GeneralMedicalReviewDTO getGeneralMedicalReviewDTO() {
        return new GeneralMedicalReviewDTO();
    }

    public static GeneralMedicalReviewSummaryDetailsDTO getGeneralMedicalReviewSummaryDetailsDTO() {
        return new GeneralMedicalReviewSummaryDetailsDTO();
    }

    public static MedicalReviewRequestDTO getMedicalReviewRequestDTO() {
        return new MedicalReviewRequestDTO();
    }

    public static IccmResponseDTO getIccmResponseDTO() {
        return new IccmResponseDTO();
    }

    public static GeneralMedicalReviewSummaryDTO getGeneralMedicalReviewSummaryDTO() {
        return new GeneralMedicalReviewSummaryDTO();
    }

    public static MotherAndNeonateSummaryDTO getMotherAndNeonateSummaryDTO() {
        return new MotherAndNeonateSummaryDTO();
    }

    public static MedicalReviewHistoryDTO getMedicalReviewHistoryDTO() {
        return new MedicalReviewHistoryDTO();
    }

    public static MedicalReviewPregnancySummaryDetailsDTO getMedicalReviewPregnancySummaryDetailsDTO() {
        return new MedicalReviewPregnancySummaryDetailsDTO();
    }

    public static MotherNeonateDTO getMotherNeonateDTO() {
        return new MotherNeonateDTO();
    }

    public static BirthHistoryDTO getBirthHistoryDTO() {
        return new BirthHistoryDTO();
    }

    public static MedicationRequest getMedicationRequest() {
        return new MedicationRequest();
    }

    public static PregnancyInfo getPregnancyInfo() {
        return new PregnancyInfo();
    }

    public static UserResponseDTO getUserResponseDTO() {
        UserResponseDTO user = new UserResponseDTO();
        user.setId(TestConstants.ONE);
        user.setPhoneNumber(TestConstants.PHONE_NUMBER);
        user.setTenantId(TestConstants.FIVE);
        user.setCountryCode(Constants.COUNTRY);
        user.setUsername(Constants.NAME);
        return user;
    }

    public static PatientDTO getPatientDTO() {
        PatientDTO patientDTO = new PatientDTO();
        patientDTO.setId(TestConstants.TWO_STR);
        patientDTO.setName(TestConstants.NAME);
        patientDTO.setBirthDate(new Date());
        patientDTO.setPhoneNumber(TestConstants.PHONE_NUMBER);
        return patientDTO;
    }

    public static LabTestDTO getLabTestDTO() {
        return new LabTestDTO();
    }

    public static VillageDTO getVillageDTO() {
        VillageDTO villageDTO = new VillageDTO();
        villageDTO.setId(1l);
        villageDTO.setName(TestConstants.NAME);
        villageDTO.setCode("1234");
        return villageDTO;
    }
}
