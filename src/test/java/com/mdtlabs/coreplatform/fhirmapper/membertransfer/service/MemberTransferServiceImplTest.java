package com.mdtlabs.coreplatform.fhirmapper.membertransfer.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Date;
import java.util.List;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MemberTransferMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MemberTransferPageDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.DistrictPartitionResolver;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.fhirMapper.FhirMapper;
import com.mdtlabs.coreplatform.fhirmapper.membertransfer.service.impl.MemberTransferServiceImpl;

@ExtendWith(MockitoExtension.class)
class MemberTransferServiceImplTest {

    @InjectMocks
    private MemberTransferServiceImpl service;

    @Mock
    private RestApiUtil restApiUtil;

    @Mock
    private FhirMapper fhirMapper;

    @Mock
    private DistrictPartitionResolver districtPartitionResolver;

    @BeforeEach
    void districtResolves() {
        lenient().when(districtPartitionResolver.resolveDistrictCodeByDistrictId(5L)).thenReturn("D1");
    }

    private static Bundle bundleOf(RelatedPerson... people) {
        Bundle bundle = new Bundle();
        for (RelatedPerson person : people) {
            bundle.addEntry().setResource(person);
        }
        return bundle;
    }

    private static HouseholdMemberDTO member(String name, String householdId, Boolean head) {
        HouseholdMemberDTO dto = new HouseholdMemberDTO();
        dto.setId(name + "-id");
        dto.setName(name);
        dto.setGender("female");
        dto.setDateOfBirth(new Date(0));
        dto.setHouseholdId(householdId);
        dto.setIsHouseholdHead(head);
        dto.setVillageId(30L);
        dto.setSubVillageId(40L);
        dto.setShasthyaShebikaId(7L);
        dto.setCreatedBySpiceUserId(99L);
        dto.setPhoneNumber("017" + name);
        dto.setNationalId("NID-" + name);
        return dto;
    }

    private static List<MemberTransferMemberDTO> members(MemberTransferPageDTO page) {
        return page.getMembers();
    }

    private MemberTransferPageDTO search(Long unionId, Long villageId, int skip, int limit, String text) {
        return service.getSkRegisteredMembers(new MemberTransferQuery(5L, unionId, villageId, skip, limit,
                new MemberTransferQuery.Filters(null, null, null, text)));
    }

    @Test
    void searchesByUnionVillageAndSkCreatorRoleWithPagingAndNoOptionalFilters() {
        when(restApiUtil.getBatchRequest(anyString(), eq("D1"))).thenReturn(new Bundle());

        search(30L, 40L, 20, 10, null);

        ArgumentCaptor<String> url = ArgumentCaptor.forClass(String.class);
        verify(restApiUtil).getBatchRequest(url.capture(), eq("D1"));
        String query = url.getValue();
        assertTrue(query.contains("identifier=" + FhirIdentifierConstants.UNION_SYSTEM_URL + "|30"));
        assertTrue(query.contains("identifier=" + FhirIdentifierConstants.VILLAGE_SYSTEM_URL + "|40"));
        assertTrue(query.contains("identifier=" + FhirIdentifierConstants.MEMBER_CREATED_BY_ROLE_NAME_SYSTEM_URL
                + "|SHASTIYA_KORMI"));
        assertTrue(query.contains("_getpagesoffset=20"));
        assertTrue(query.contains("_count=10"));
        assertTrue(query.contains("_total=accurate"));
        assertFalse(query.contains("gender"));
        assertFalse(query.contains("birthdate"));
        verify(restApiUtil, never()).getAllPages(anyString(), eq("D1"));
        verify(restApiUtil, never()).getAllPagesForCurrentUser(anyString());
    }

    @Test
    void appendsGenderAndBirthdateBoundsForAgeRange() {
        LocalDate today = LocalDate.of(2026, 10, 28);
        StringBuilder adult = new StringBuilder();
        MemberTransferServiceImpl.appendFilters(adult, " Female ", 19, 35, today);
        assertEquals("&gender=female&birthdate=le2007-10-28&birthdate=gt1990-10-28", adult.toString());

        StringBuilder child = new StringBuilder();
        MemberTransferServiceImpl.appendFilters(child, null, null, 18, today);
        assertEquals("&birthdate=gt2007-10-28", child.toString());

        StringBuilder senior = new StringBuilder();
        MemberTransferServiceImpl.appendFilters(senior, null, 61, null, today);
        assertEquals("&birthdate=le1965-10-28", senior.toString());
    }

    @Test
    void returnsHouseholdMemberWithHeadNameAndExternalMemberWithoutHousehold() {
        RelatedPerson memberRp = new RelatedPerson();
        RelatedPerson externalRp = new RelatedPerson();
        RelatedPerson headRp = new RelatedPerson();
        HouseholdMemberDTO memberDto = member("Amina", "H1", false);
        HouseholdMemberDTO externalDto = member("Karim", null, null);
        HouseholdMemberDTO headDto = member("Rahim", "H1", true);
        when(fhirMapper.toHouseholdMember(memberRp)).thenReturn(memberDto);
        when(fhirMapper.toHouseholdMember(externalRp)).thenReturn(externalDto);
        when(fhirMapper.toHouseholdMember(headRp)).thenReturn(headDto);
        Bundle page = bundleOf(memberRp, externalRp);
        page.setTotal(57);
        when(restApiUtil.getBatchRequest(anyString(), eq("D1"))).thenReturn(page);
        when(restApiUtil.getAllPages(anyString(), eq("D1"))).thenReturn(bundleOf(headRp));

        MemberTransferPageDTO result = search(30L, 40L, 0, 20, null);

        assertEquals(57, result.getTotalCount());
        assertEquals(2, members(result).size());
        MemberTransferMemberDTO household = members(result).get(0);
        assertEquals("Amina", household.getMemberName());
        assertEquals("Rahim", household.getHouseholdHeadName());
        assertFalse(household.isExternalMember());
        assertEquals("female", household.getGender());
        assertEquals(new Date(0), household.getDateOfBirth());
        assertEquals(99L, household.getShasthyaKormiId());
        assertEquals("017Amina", household.getPhoneNumber());
        assertEquals("NID-Amina", household.getNationalId());
        MemberTransferMemberDTO external = members(result).get(1);
        assertTrue(external.isExternalMember());
        assertNull(external.getHouseholdHeadName());
    }

    @Test
    void picksTheHeadFromAllHouseholdMembersWithoutSearchingByTheHeadFlag() {
        RelatedPerson memberRp = new RelatedPerson();
        RelatedPerson siblingRp = new RelatedPerson();
        RelatedPerson headRp = new RelatedPerson();
        when(fhirMapper.toHouseholdMember(memberRp)).thenReturn(member("Amina", "H1", false));
        when(fhirMapper.toHouseholdMember(siblingRp)).thenReturn(member("Sumi", "H1", null));
        when(fhirMapper.toHouseholdMember(headRp)).thenReturn(member("Rahim", "H1", true));
        when(restApiUtil.getBatchRequest(anyString(), eq("D1"))).thenReturn(bundleOf(memberRp));
        when(restApiUtil.getAllPages(anyString(), eq("D1"))).thenReturn(bundleOf(siblingRp, memberRp, headRp));

        MemberTransferPageDTO result = search(30L, 40L, 0, 20, null);

        assertEquals("Rahim", members(result).get(0).getHouseholdHeadName());
        ArgumentCaptor<String> url = ArgumentCaptor.forClass(String.class);
        verify(restApiUtil).getAllPages(url.capture(), eq("D1"));
        assertTrue(url.getValue().contains("identifier=" + FhirIdentifierConstants.HOUSEHOLD_ID_SYSTEM_URL + "|H1"));
        assertFalse(url.getValue().contains("is-household-head"));
    }

    @Test
    void onlyExternalMembersDoesNotQueryHouseholdHeads() {
        RelatedPerson externalRp = new RelatedPerson();
        when(fhirMapper.toHouseholdMember(externalRp)).thenReturn(member("Karim", null, null));
        when(restApiUtil.getBatchRequest(anyString(), eq("D1"))).thenReturn(bundleOf(externalRp));

        assertEquals(1, members(search(30L, 40L, 0, 20, null)).size());
        verify(restApiUtil, never()).getAllPages(anyString(), eq("D1"));
    }

    @Test
    void noMembersReturnsEmptyPage() {
        when(restApiUtil.getBatchRequest(anyString(), eq("D1"))).thenReturn(new Bundle());

        MemberTransferPageDTO result = search(30L, 40L, 0, 20, null);
        assertTrue(members(result).isEmpty());
        assertEquals(0, result.getTotalCount());
    }

    @Test
    void invalidInputIsBadRequest() {
        assertThrows(BadRequestException.class, () -> search(null, 40L, 0, 20, null));
        assertThrows(BadRequestException.class, () -> search(30L, null, 0, 20, null));
        assertThrows(BadRequestException.class, () -> search(30L, 40L, -1, 20, null));
        assertThrows(BadRequestException.class, () -> search(30L, 40L, 0, 0, null));
        verify(restApiUtil, never()).getBatchRequest(anyString(), eq("D1"));
    }

    @Test
    void nameSearchAddsNameContainsAndKeepsPaging() {
        when(restApiUtil.getBatchRequest(anyString(), eq("D1"))).thenReturn(new Bundle());

        search(30L, 40L, 0, 20, "Amina Begum");

        ArgumentCaptor<String> url = ArgumentCaptor.forClass(String.class);
        verify(restApiUtil).getBatchRequest(url.capture(), eq("D1"));
        assertTrue(url.getValue().contains("&name:contains=Amina Begum"));
        assertTrue(url.getValue().contains("_getpagesoffset=0"));
    }

    @Test
    void numericSearchRunsNidAndPhoneQueriesAndMergesWithoutDuplicates() {
        RelatedPerson both = new RelatedPerson();
        both.setId("RelatedPerson/1");
        both.getMeta().setLastUpdated(new Date(2000));
        RelatedPerson phoneOnly = new RelatedPerson();
        phoneOnly.setId("RelatedPerson/2");
        phoneOnly.getMeta().setLastUpdated(new Date(3000));
        when(restApiUtil.getBatchRequest(anyString(), eq("D1"))).thenReturn(bundleOf(both), bundleOf(both, phoneOnly));
        when(fhirMapper.toHouseholdMember(both)).thenReturn(member("Amina", null, null));
        when(fhirMapper.toHouseholdMember(phoneOnly)).thenReturn(member("Karim", null, null));

        MemberTransferPageDTO result = search(30L, 40L, 0, 20, "+880 1712-345678");

        ArgumentCaptor<String> url = ArgumentCaptor.forClass(String.class);
        verify(restApiUtil, org.mockito.Mockito.times(2)).getBatchRequest(url.capture(), eq("D1"));
        assertTrue(url.getAllValues().get(0).contains("&identifier=" + FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID
                + "|8801712345678"));
        assertTrue(url.getAllValues().get(1).contains("&telecom=8801712345678,01712345678"));
        assertEquals(2, result.getTotalCount());
        assertEquals("Karim", members(result).get(0).getMemberName());
    }

    @Test
    void numericSearchHelpers() {
        assertEquals("01712", MemberTransferServiceImpl.toDigitsIfNumeric("01-712"));
        assertNull(MemberTransferServiceImpl.toDigitsIfNumeric("Amina 1"));
        assertEquals(2, MemberTransferServiceImpl.numericSearchParams("1234567890123").size());
    }
}
