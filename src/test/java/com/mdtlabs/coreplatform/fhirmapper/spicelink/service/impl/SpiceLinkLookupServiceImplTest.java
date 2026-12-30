package com.mdtlabs.coreplatform.fhirmapper.spicelink.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Organization;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.RelatedPerson;
import org.hl7.fhir.r4.model.Resource;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SpiceMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SpiceMemberLookupDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SpiceMemberLookupRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SpiceOrganizationLookupDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SpiceOrganizationLookupRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SpicePatientLookupDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SpicePatientLookupRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The SPICE link lookups: every match per SPICE patient, scoped to the requested district, national ids read from the
 * matched Patients, Organizations checked across districts, and members read by id with what a link needs to know of them.
 */
class SpiceLinkLookupServiceImplTest {

    private final RestApiUtil restApiUtil = mock(RestApiUtil.class);
    private final SpiceLinkLookupServiceImpl service = new SpiceLinkLookupServiceImpl(restApiUtil, 2);

    private static RelatedPerson member(String id, String baseEntityId) {
        RelatedPerson member = new RelatedPerson();
        member.setId(id);
        member.addIdentifier().setSystem(FhirIdentifierConstants.BASE_ENTITY_ID_SYSTEM_URL).setValue(baseEntityId);
        return member;
    }

    private static Patient patient(String id, String memberId, String nationalId) {
        Patient patient = new Patient();
        patient.setId(id);
        patient.addLink().setOther(new Reference("RelatedPerson/" + memberId));
        if (nationalId != null) {
            patient.addIdentifier().setSystem(FhirIdentifierConstants.IDENTITY_TYPE_NATIONAL_ID).setValue(nationalId);
        }
        return patient;
    }

    private static Bundle bundle(Resource... resources) {
        Bundle bundle = new Bundle();
        for (Resource resource : resources) {
            bundle.addEntry().setResource(resource);
        }
        return bundle;
    }

    @Test
    void everyPatientOfAMember_isReturned_withItsNationalId_scopedToTheDistrict() {
        when(restApiUtil.getAllPages(anyString(), eq("49"))).thenReturn(bundle(
                member("501", "2700011"), patient("100000000011", "501", "4191964792"),
                member("502", "2700013"), patient("100000000019", "502", null), patient("100000000020", "502", null)));

        SpicePatientLookupDTO result = service.patientsByBaseEntityId(new SpicePatientLookupRequestDTO(" 49 ",
                List.of("2700011", "2700013", "2700099", " ")));

        assertEquals(java.util.Set.of("100000000011"), result.getPatientIdsByBaseEntityId().get("2700011"));
        assertEquals(java.util.Set.of("100000000019", "100000000020"), result.getPatientIdsByBaseEntityId().get("2700013"));
        assertTrue(!result.getPatientIdsByBaseEntityId().containsKey("2700099"));
        assertEquals(java.util.Set.of("4191964792"), result.getNationalIdsByPatientId().get("100000000011"));
        ArgumentCaptor<String> url = ArgumentCaptor.forClass(String.class);
        verify(restApiUtil).getAllPages(url.capture(), eq("49"));
        assertTrue(url.getValue().startsWith("RelatedPerson?identifier=" + FhirIdentifierConstants.BASE_ENTITY_ID_SYSTEM_URL + "|"));
        assertTrue(url.getValue().contains("_revinclude=Patient:link"));
        verify(restApiUtil, never()).getAllPages(anyString());
    }

    @Test
    void aPatientLinkedToAnotherMember_orAMemberWithoutTheRequestedId_isNotAMatch() {
        RelatedPerson other = member("600", "999");
        when(restApiUtil.getAllPages(anyString(), eq("49"))).thenReturn(bundle(other, patient("7", "600", "1"),
                patient("8", "601", null)));

        SpicePatientLookupDTO result = service.patientsByBaseEntityId(new SpicePatientLookupRequestDTO("49", List.of("2700011")));

        assertTrue(result.getPatientIdsByBaseEntityId().isEmpty());
        assertTrue(result.getNationalIdsByPatientId().isEmpty());
    }

    @Test
    void aMemberThatCarriesTheId_isReturned_evenWhenNoPatientLinksToIt() {
        when(restApiUtil.getAllPages(anyString(), eq("49"))).thenReturn(bundle(member("501", "2700011"), member("502", "2700011"),
                patient("7", "502", null)));

        SpicePatientLookupDTO result = service.patientsByBaseEntityId(new SpicePatientLookupRequestDTO("49", List.of("2700011")));

        assertEquals(Set.of("501", "502"), result.getMemberIdsByBaseEntityId().get("2700011"));
        assertEquals(Set.of("7"), result.getPatientIdsByBaseEntityId().get("2700011"));
    }

    private static RelatedPerson activeMember(String id) {
        RelatedPerson member = new RelatedPerson();
        member.setId(id);
        member.setActive(true);
        return member;
    }

    @Test
    void aMemberById_comesWithItsPatient_itsIdsAndTheNationalIds_fromTheLiveDistrictPartition() {
        RelatedPerson marked = member("502", "2700013");
        marked.setActive(true);
        when(restApiUtil.getAllPagesWithoutSearchCache(anyString(), eq("49"))).thenReturn(bundle(
                activeMember("501"), patient("100", "501", "4191964792"), marked, patient("101", "502", null)));

        SpiceMemberLookupDTO result = service.membersById(new SpiceMemberLookupRequestDTO(" 49 ", List.of("501", "502", "503")));

        assertEquals(new SpiceMemberDTO(true, Set.of(), Set.of("100")), result.getMembers().get("501"));
        assertEquals(new SpiceMemberDTO(true, Set.of("2700013"), Set.of("101")), result.getMembers().get("502"));
        assertFalse(result.getMembers().containsKey("503"), "a member the district does not have is absent");
        assertEquals(java.util.Map.of("100", Set.of("4191964792")), result.getNationalIdsByPatientId());
        verify(restApiUtil).getAllPagesWithoutSearchCache("RelatedPerson?_id=501,502,503&_sort=_id&_count="
                + Constants.SPICE_LINK_LOOKUP_PAGE_SIZE + "&_revinclude=Patient:link", "49");
        verify(restApiUtil, never()).getAllPages(anyString(), anyString());
        verify(restApiUtil, never()).getAllPages(anyString());
    }

    @Test
    void anInactiveMember_isReturnedAsInactive_andSoIsOneThatDoesNotSay() {
        RelatedPerson inactive = activeMember("501");
        inactive.setActive(false);
        RelatedPerson silent = new RelatedPerson();
        silent.setId("502");
        when(restApiUtil.getAllPagesWithoutSearchCache(anyString(), eq("49"))).thenReturn(bundle(inactive, silent, patient("100", "501", null)));

        SpiceMemberLookupDTO result = service.membersById(new SpiceMemberLookupRequestDTO("49", List.of("501", "502")));

        assertEquals(new SpiceMemberDTO(false, Set.of(), Set.of("100")), result.getMembers().get("501"));
        assertFalse(result.getMembers().get("502").isActive());
    }

    @Test
    void everyActivePatientOfAMember_isReturned_butNotAnInactiveOne_norOneOfAnotherMember() {
        Patient inactive = patient("102", "501", "999");
        inactive.setActive(false);
        Patient active = patient("101", "501", null);
        active.setActive(true);
        when(restApiUtil.getAllPagesWithoutSearchCache(anyString(), eq("49"))).thenReturn(bundle(activeMember("501"),
                patient("100", "501", null), active, inactive, activeMember("900"), patient("103", "900", "888")));

        SpiceMemberLookupDTO result = service.membersById(new SpiceMemberLookupRequestDTO("49", List.of("501")));

        assertEquals(Set.of("501"), result.getMembers().keySet());
        assertEquals(Set.of("100", "101"), result.getMembers().get("501").getPatientIds());
        assertTrue(result.getNationalIdsByPatientId().isEmpty());
    }

    @Test
    void membersAreSearchedInChunks_andAnIdThatIsNoFhirIdNeverReachesTheUrl() {
        List<String> ids = new ArrayList<>(IntStream.range(0, Constants.SPICE_LINK_MEMBER_BATCH_SIZE + 1).mapToObj(String::valueOf).toList());
        ids.add("1&_tag=x");
        ids.add("RelatedPerson/5");

        SpiceMemberLookupDTO result = service.membersById(new SpiceMemberLookupRequestDTO("49", ids));

        assertTrue(result.getMembers().isEmpty());
        ArgumentCaptor<String> urls = ArgumentCaptor.forClass(String.class);
        verify(restApiUtil, times(2)).getAllPagesWithoutSearchCache(urls.capture(), eq("49"));
        assertTrue(urls.getAllValues().stream().noneMatch(url -> url.contains("_tag") || url.contains("RelatedPerson/")));
    }

    @Test
    void aMemberLookupWithoutADistrict_orWithTooManyIds_isRefusedBeforeAnySearch_andAFhirFailureFailsIt() {
        SpiceMemberLookupRequestDTO noDistrict = new SpiceMemberLookupRequestDTO(" ", List.of("1"));
        SpiceMemberLookupRequestDTO tooMany = new SpiceMemberLookupRequestDTO("49", IntStream.range(0,
                Constants.SPICE_LINK_LOOKUP_MAX_REQUEST_SIZE + 1).mapToObj(String::valueOf).toList());

        assertThrows(BadRequestException.class, () -> service.membersById(null));
        assertThrows(BadRequestException.class, () -> service.membersById(noDistrict));
        assertThrows(BadRequestException.class, () -> service.membersById(tooMany));
        verify(restApiUtil, never()).getAllPagesWithoutSearchCache(anyString(), anyString());

        when(restApiUtil.getAllPagesWithoutSearchCache(anyString(), eq("49"))).thenThrow(new IllegalStateException("fhir down"));
        SpiceMemberLookupRequestDTO request = new SpiceMemberLookupRequestDTO("49", List.of("1"));
        assertThrows(IllegalStateException.class, () -> service.membersById(request));
    }

    @Test
    void theIdsAreSearchedInChunks() {
        when(restApiUtil.getAllPages(anyString(), eq("49"))).thenReturn(new Bundle());
        List<String> ids = new ArrayList<>(IntStream.range(0, Constants.SPICE_LINK_LOOKUP_BATCH_SIZE * 2 + 1)
                .mapToObj(String::valueOf).toList());

        service.patientsByBaseEntityId(new SpicePatientLookupRequestDTO("49", ids));

        verify(restApiUtil, times(3)).getAllPages(anyString(), eq("49"));
    }

    @Test
    void aMissingDistrict_orTooManyIds_isRefusedBeforeAnySearch() {
        SpicePatientLookupRequestDTO noDistrict = new SpicePatientLookupRequestDTO(" ", List.of("1"));
        SpicePatientLookupRequestDTO tooMany = new SpicePatientLookupRequestDTO("49", IntStream.range(0,
                Constants.SPICE_LINK_LOOKUP_MAX_REQUEST_SIZE + 1).mapToObj(String::valueOf).toList());

        assertThrows(BadRequestException.class, () -> service.patientsByBaseEntityId(null));
        assertThrows(BadRequestException.class, () -> service.patientsByBaseEntityId(noDistrict));
        assertThrows(BadRequestException.class, () -> service.patientsByBaseEntityId(tooMany));
        verify(restApiUtil, never()).getAllPages(anyString(), anyString());
    }

    @Test
    void aFhirFailure_failsTheLookup() {
        when(restApiUtil.getAllPages(anyString(), eq("49"))).thenThrow(new IllegalStateException("fhir down"));
        SpicePatientLookupRequestDTO request = new SpicePatientLookupRequestDTO("49", List.of("1"));

        assertThrows(IllegalStateException.class, () -> service.patientsByBaseEntityId(request));
    }

    @Test
    void liveOrganizations_areReadAcrossDistricts() {
        Organization live = new Organization();
        live.setId("861606");
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundle(live));

        SpiceOrganizationLookupDTO result = service.liveOrganizations(new SpiceOrganizationLookupRequestDTO(List.of("861606", "861607")));

        assertEquals(java.util.Set.of("861606"), result.getLiveOrganizationIds());
        ArgumentCaptor<String> url = ArgumentCaptor.forClass(String.class);
        verify(restApiUtil).getBatchRequest(url.capture());
        assertTrue(url.getValue().startsWith("Organization?_id=") && url.getValue().contains("_elements=id"));
        assertTrue(service.liveOrganizations(null).getLiveOrganizationIds().isEmpty());
    }

    @Test
    void aFullLiveOrganizationRequest_isTenSearchesOfAHundredIds_eachOnePage() {
        List<String> ids = IntStream.range(0, Constants.SPICE_LINK_LOOKUP_MAX_REQUEST_SIZE).mapToObj(i -> String.valueOf(800000 + i)).toList();
        when(restApiUtil.getBatchRequest(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            String first = url.substring("Organization?_id=".length(), url.indexOf(','));
            Organization organization = new Organization();
            organization.setId(first);
            return bundle(organization);
        });

        SpiceOrganizationLookupDTO result = service.liveOrganizations(new SpiceOrganizationLookupRequestDTO(ids));

        ArgumentCaptor<String> urls = ArgumentCaptor.forClass(String.class);
        verify(restApiUtil, times(10)).getBatchRequest(urls.capture());
        for (String url : urls.getAllValues()) {
            String idList = url.substring("Organization?_id=".length(), url.indexOf('&'));
            assertEquals(Constants.SPICE_LINK_ORGANIZATION_BATCH_SIZE, idList.split(",").length);
            assertTrue(url.endsWith("&_count=" + Constants.SPICE_LINK_LOOKUP_PAGE_SIZE));
        }
        assertEquals(10, result.getLiveOrganizationIds().size(), "every chunk's answer is kept");
        verify(restApiUtil, never()).getAllPages(anyString());
    }

    @Test
    void aFailedOrganizationChunk_failsTheWholeLookup() {
        List<String> ids = IntStream.range(0, 250).mapToObj(String::valueOf).toList();
        when(restApiUtil.getBatchRequest(anyString())).thenThrow(new IllegalStateException("fhir down"));
        SpiceOrganizationLookupRequestDTO request = new SpiceOrganizationLookupRequestDTO(ids);

        assertThrows(IllegalStateException.class, () -> service.liveOrganizations(request));
    }
}
