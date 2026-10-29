package com.mdtlabs.coreplatform.fhirmapper.membertransfer.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Date;
import java.util.List;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.RelatedPerson;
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

    @Test
    void searchesByUnionVillageAndSkCreatorRoleWithPagingAndNoOptionalFilters() {
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(new Bundle());

        service.getSkRegisteredMembers(30L, 40L, 20, 10, null, null, null);

        ArgumentCaptor<String> url = ArgumentCaptor.forClass(String.class);
        verify(restApiUtil).getBatchRequest(url.capture());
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
        verify(restApiUtil, never()).getAllPages(anyString());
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
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(page);
        when(restApiUtil.getAllPages(anyString())).thenReturn(bundleOf(headRp));

        MemberTransferPageDTO result = service.getSkRegisteredMembers(30L, 40L, 0, 20, null, null, null);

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
    void onlyExternalMembersDoesNotQueryHouseholdHeads() {
        RelatedPerson externalRp = new RelatedPerson();
        when(fhirMapper.toHouseholdMember(externalRp)).thenReturn(member("Karim", null, null));
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundleOf(externalRp));

        assertEquals(1, members(service.getSkRegisteredMembers(30L, 40L, 0, 20, null, null, null)).size());
        verify(restApiUtil, never()).getAllPages(anyString());
    }

    @Test
    void noMembersReturnsEmptyPage() {
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(new Bundle());

        MemberTransferPageDTO result = service.getSkRegisteredMembers(30L, 40L, 0, 20, null, null, null);
        assertTrue(members(result).isEmpty());
        assertEquals(0, result.getTotalCount());
    }

    @Test
    void invalidInputIsBadRequest() {
        assertThrows(BadRequestException.class,
                () -> service.getSkRegisteredMembers(null, 40L, 0, 20, null, null, null));
        assertThrows(BadRequestException.class,
                () -> service.getSkRegisteredMembers(30L, null, 0, 20, null, null, null));
        assertThrows(BadRequestException.class,
                () -> service.getSkRegisteredMembers(30L, 40L, -1, 20, null, null, null));
        assertThrows(BadRequestException.class,
                () -> service.getSkRegisteredMembers(30L, 40L, 0, 0, null, null, null));
        verify(restApiUtil, never()).getBatchRequest(anyString());
    }
}
