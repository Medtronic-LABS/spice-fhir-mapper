package com.mdtlabs.coreplatform.fhirmapper.screening.service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Group;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.ServiceRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.ResponseEntity;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaShebikaDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SubVillageDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserFhirSummaryDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Timezone;
import com.mdtlabs.coreplatform.fhirmapper.apiinterface.AdminServiceApiInterface;
import com.mdtlabs.coreplatform.fhirmapper.apiinterface.UserServiceApiInterface;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.FhirIdentifierConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DashboardDetailsRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SkDashboardServiceCountDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;
import com.mdtlabs.coreplatform.fhirmapper.screening.service.impl.ScreeningServiceImpl;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ScreeningServiceSkDashboardTest {

    private static final String USER_ID = "502713";
    private static final long SK_INTERNAL_ID = 167L;

    @Mock
    private FhirUtils fhirUtils;
    @Mock
    private RestApiUtil restApiUtil;
    @Mock
    private PatientService patientService;
    @Mock
    private AdminServiceApiInterface adminServiceApiInterface;
    @Mock
    private UserServiceApiInterface userServiceApiInterface;

    @InjectMocks
    private ScreeningServiceImpl screeningService;

    private MockedStatic<UserContextHolder> userContextHolder;
    private final List<String> fetchedUrls = new ArrayList<>();

    @BeforeEach
    void setUp() {
        userContextHolder = mockStatic(UserContextHolder.class);
        UserContextDTO userContextDTO = new UserContextDTO();
        userContextDTO.setTimezone(new Timezone());
        userContextDTO.getTimezone().setOffset("+00:00");
        userContextHolder.when(UserContextHolder::getUserDto).thenReturn(userContextDTO);
        when(fhirUtils.getIdFromReference(anyString())).thenAnswer(invocation -> {
            String[] parts = invocation.getArgument(0, String.class).split("/");
            return parts[parts.length - 1];
        });
        when(userServiceApiInterface.getUsersByFhirIds(any(), any(), any()))
                .thenReturn(ResponseEntity.ok(List.of(skUser())));
        when(adminServiceApiInterface.getShasthyaShebikasByShasthyaKormiId(any(), any(), anyLong()))
                .thenReturn(List.of(shasthyaShebika(1L, 10L), shasthyaShebika(2L, 20L)));
        // Records every paged URL and serves the given encounters for Encounter queries, no groups.
        stubPagedFetch(new Bundle(), new Bundle());
    }

    @AfterEach
    void tearDown() {
        userContextHolder.close();
    }

    @Test
    void withSsFilterScopesToThatSsSubVillagesOnly() {
        stubPagedFetch(bundleOf(encounter("100", "m1", "ncd", USER_ID)), new Bundle());

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(request(1L));

        Assertions.assertEquals(1L, response.getSsId());
        Assertions.assertEquals(1L, response.getTotalNcdServices());
        Assertions.assertEquals(1L, response.getNcdScreening());
        Assertions.assertFalse(fetchedUrls.isEmpty());
        fetchedUrls.stream().filter(url -> url.startsWith("Encounter")).forEach(url -> {
            Assertions.assertTrue(url.contains(FhirIdentifierConstants.VILLAGE_SYSTEM_URL + "|10"));
            Assertions.assertFalse(url.contains(FhirIdentifierConstants.VILLAGE_SYSTEM_URL + "|20"));
        });
    }

    @Test
    void withoutSsFilterAggregatesAllSubVillages() {
        screeningService.getSkDashboardServiceCount(request(null));

        Assertions.assertFalse(fetchedUrls.isEmpty());
        fetchedUrls.forEach(url -> {
            Assertions.assertTrue(url.contains(FhirIdentifierConstants.VILLAGE_SYSTEM_URL + "|10"));
            Assertions.assertTrue(url.contains(FhirIdentifierConstants.VILLAGE_SYSTEM_URL + "|20"));
        });
    }

    @Test
    void otherPractitionersEncountersAreNotCounted() {
        stubPagedFetch(bundleOf(encounter("100", "m1", "ncd", USER_ID),
                encounter("101", "m2", "ncd", "999999")), new Bundle());

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(request(null));

        Assertions.assertEquals(1L, response.getTotalNcdServices());
    }

    @Test
    void referredNcdEncounterIsCountedAndFollowUpIsSplitFromFirstContact() {
        Bundle bundle = bundleOf(encounter("100", "m1", "ncd", USER_ID), encounter("101", "m1", "ncd", USER_ID));
        ServiceRequest serviceRequest = new ServiceRequest();
        serviceRequest.setStatus(ServiceRequest.ServiceRequestStatus.ACTIVE);
        serviceRequest.setEncounter(new Reference("Encounter/101"));
        bundle.addEntry().setResource(serviceRequest);
        stubPagedFetch(bundle, new Bundle());

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(request(null));

        Assertions.assertEquals(2L, response.getTotalNcdServices());
        Assertions.assertEquals(1L, response.getNcdScreening());
        Assertions.assertEquals(1L, response.getNcdFollowUpAssessment());
        Assertions.assertEquals(1L, response.getNcdReferred());
    }

    @Test
    void householdsAreCountedByCreatedAtWithinDateRange() {
        Group inRange = group(new Date(System.currentTimeMillis() - 1000L * 60 * 60));
        Group outOfRange = group(new Date(0L));
        Bundle groups = new Bundle();
        groups.addEntry().setResource(inRange);
        groups.addEntry().setResource(outOfRange);
        stubPagedFetch(new Bundle(), groups);

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(request(null));

        Assertions.assertEquals(1L, response.getHouseHoldsRegistered());
    }

    @Test
    void emptyUserServiceResponseDegradesToZeroCounts() {
        when(userServiceApiInterface.getUsersByFhirIds(any(), any(), any()))
                .thenReturn(ResponseEntity.ok(List.of()));

        SkDashboardServiceCountDTO response = screeningService.getSkDashboardServiceCount(request(null));

        assertAllZero(response);
        verify(adminServiceApiInterface, never()).getShasthyaShebikasByShasthyaKormiId(any(), any(), anyLong());
        verify(restApiUtil, never()).getAllPagesForCurrentUser(anyString());
    }

    @Test
    void nullUserServiceResponseDegradesToZeroCounts() {
        when(userServiceApiInterface.getUsersByFhirIds(any(), any(), any())).thenReturn(null);

        assertAllZero(screeningService.getSkDashboardServiceCount(request(null)));
    }

    @Test
    void nullAdminServiceResponseDegradesToZeroCounts() {
        when(adminServiceApiInterface.getShasthyaShebikasByShasthyaKormiId(any(), any(), anyLong()))
                .thenReturn(null);

        assertAllZero(screeningService.getSkDashboardServiceCount(request(null)));
        verify(restApiUtil, never()).getAllPagesForCurrentUser(anyString());
    }

    @Test
    void ssWithNoMatchingIdDegradesToZeroCounts() {
        assertAllZero(screeningService.getSkDashboardServiceCount(request(999L)));
        verify(restApiUtil, never()).getAllPagesForCurrentUser(anyString());
    }

    /**
     * Regression for the silent single-page truncation: RestApiUtil only walks pages when the URL has
     * no {@code _getpagesoffset} of its own, so none of the dashboard queries may carry one.
     */
    @Test
    void everyPagedQueryLeavesPagingToRestApiUtil() {
        screeningService.getSkDashboardServiceCount(request(null));

        Assertions.assertEquals(3, fetchedUrls.size());
        fetchedUrls.forEach(url -> {
            Assertions.assertFalse(url.contains("_getpagesoffset"), url);
            Assertions.assertTrue(url.contains("_count=" + Constants.SK_DASHBOARD_COUNT_PAGE_SIZE), url);
        });
    }

    private void stubPagedFetch(Bundle encounters, Bundle groups) {
        fetchedUrls.clear();
        when(restApiUtil.getAllPagesForCurrentUser(anyString())).thenAnswer(invocation -> {
            String url = invocation.getArgument(0);
            fetchedUrls.add(url);
            return url.startsWith("Group") ? groups : encounters;
        });
    }

    private void assertAllZero(SkDashboardServiceCountDTO response) {
        Assertions.assertEquals(0L, response.getTotalNcdServices());
        Assertions.assertEquals(0L, response.getNcdScreening());
        Assertions.assertEquals(0L, response.getNcdFollowUpAssessment());
        Assertions.assertEquals(0L, response.getLinkedToCare());
        Assertions.assertEquals(0L, response.getHouseHoldsRegistered());
    }

    private DashboardDetailsRequestDTO request(Long ssId) {
        DashboardDetailsRequestDTO dto = new DashboardDetailsRequestDTO();
        dto.setUserId(USER_ID);
        dto.setSsId(ssId);
        Date now = new Date();
        dto.setCustomDate(Map.of(Constants.START_DATE, new Date(now.getTime() - 1000L * 60 * 60 * 24),
                Constants.END_DATE, new Date(now.getTime() + 1000L * 60 * 60 * 24)));
        return dto;
    }

    private UserFhirSummaryDTO skUser() {
        UserFhirSummaryDTO user = new UserFhirSummaryDTO();
        user.setId(SK_INTERNAL_ID);
        user.setFhirId(USER_ID);
        return user;
    }

    private ShasthyaShebikaDTO shasthyaShebika(Long id, Long subVillageId) {
        SubVillageDTO subVillage = new SubVillageDTO();
        subVillage.setId(subVillageId);
        ShasthyaShebikaDTO ss = new ShasthyaShebikaDTO();
        ss.setId(id);
        ss.setSubVillages(List.of(subVillage));
        return ss;
    }

    private Bundle bundleOf(Encounter... encounters) {
        Bundle bundle = new Bundle();
        for (Encounter encounter : encounters) {
            bundle.addEntry().setResource(encounter);
        }
        return bundle;
    }

    private Encounter encounter(String id, String memberId, String type, String practitionerId) {
        Encounter encounter = new Encounter();
        encounter.setId(id);
        encounter.setSubject(new Reference("RelatedPerson/" + memberId));
        encounter.addIdentifier().setSystem(FhirIdentifierConstants.ENCOUNTER_TYPE_SYSTEM_URL).setValue(type);
        encounter.getPeriod().setStart(new Date());
        encounter.addParticipant().setIndividual(new Reference("Practitioner/" + practitionerId));
        return encounter;
    }

    private Group group(Date createdAt) {
        Group group = new Group();
        group.addIdentifier().setSystem(FhirIdentifierConstants.CREATED_AT_SYSTEM_URL)
                .setValue(String.valueOf(createdAt.getTime()));
        return group;
    }
}
