package com.mdtlabs.coreplatform.fhirmapper.common;

import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;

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
        user.getSuiteAccess().add("Admin");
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
        role.setSuiteAccessName("Admin");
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
        commonUtil.when(CommonUtil::getAuthToken).thenReturn("BearerTest");
        commonUtil.when(CommonUtil::getClient).thenReturn("admin");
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
        householdDTO.setHouseholdMembers(List.of(getHouseHoldMember()));
        return householdDTO;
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
        householdMemberDTO.setPatientId("2");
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
}
