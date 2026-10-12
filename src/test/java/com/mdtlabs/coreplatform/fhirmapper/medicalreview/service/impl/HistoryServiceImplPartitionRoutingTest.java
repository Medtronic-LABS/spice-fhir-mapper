package com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.rest.client.api.ServerValidationModeEnum;
import com.sun.net.httpserver.HttpServer;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Encounter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.config.FhirClientProperties;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewHistoryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicalReviewRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.NeonateDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;
import com.mdtlabs.coreplatform.fhirmapper.hiv.service.impl.HIVServiceImpl;
import com.mdtlabs.coreplatform.fhirmapper.household.service.HouseholdService;
import com.mdtlabs.coreplatform.fhirmapper.immunisation.service.ImmunisationService;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.GeneralMedicalReviewService;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.IccmMedicalReviewService;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.MedicalReviewPregnancyANCService;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.MedicalReviewPregnancyPNCService;
import com.mdtlabs.coreplatform.fhirmapper.medicalreview.service.TbMedicalReviewService;
import com.mdtlabs.coreplatform.fhirmapper.ncdmedicalreview.service.NcdMedicalReviewService;
import com.mdtlabs.coreplatform.fhirmapper.patient.service.PatientService;

/**
 * Verifies that every HAPI client {@link HistoryServiceImpl} opens targets the partition-aware base URL.
 * <p>
 * The service runs against a real {@link RestApiUtil} (so the URL is really resolved) and a real HAPI client
 * that talks to a loopback {@link HttpServer} standing in for fhir-server. Asserting the path that server
 * actually received proves the URL the client requested, not just that a helper was invoked.
 * </p>
 */
class HistoryServiceImplPartitionRoutingTest {

    private static final String FHIR_PATH_PREFIX = "/fhir/";
    private static final String DISTRICT_CODE = "district-under-test";
    private static final String OTHER_DISTRICT_CODE = "another-district-under-test";
    private static final String CLIENT_VALUE = "client-under-test";
    private static final String AUTHORIZATION_VALUE = "authorization-under-test";
    private static final String PATIENT_REFERENCE = "patient-under-test";
    private static final String ENCOUNTER_ID = "encounter-under-test";
    private static final String MEMBER_ID = "member-under-test";
    private static final String MOTHER_PATIENT_ID = "mother-under-test";
    private static final String EMPTY_SEARCH_SET = "{\"resourceType\":\"Bundle\",\"type\":\"searchset\",\"total\":0}";
    private static final String FHIR_JSON = "application/fhir+json";
    private static final String CONTENT_TYPE = "Content-Type";

    private HttpServer fhirServer;
    private final List<String> requestedPaths = new CopyOnWriteArrayList<>();
    private String fhirServerUrl;
    private FhirUtils fhirUtils;
    private RestApiUtil restApiUtil;
    private HouseholdService householdService;
    private LabourServiceImpl labourService;
    private HistoryServiceImpl historyService;

    @BeforeEach
    void setUp() throws IOException {
        fhirServer = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        fhirServer.createContext("/", exchange -> {
            requestedPaths.add(exchange.getRequestURI().getPath());
            byte[] body = EMPTY_SEARCH_SET.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add(CONTENT_TYPE, FHIR_JSON);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        fhirServer.start();
        fhirServerUrl = "http://" + fhirServer.getAddress().getHostString() + ":" + fhirServer.getAddress().getPort()
                + FHIR_PATH_PREFIX;

        FhirContext fhirContext = FhirContext.forR4();
        fhirContext.getRestfulClientFactory().setServerValidationMode(ServerValidationModeEnum.NEVER);

        fhirUtils = mock(FhirUtils.class);
        when(fhirUtils.getClient(anyString(), any(), any()))
                .thenAnswer(invocation -> fhirContext.newRestfulGenericClient(invocation.getArgument(0)));

        restApiUtil = spy(new RestApiUtil(fhirContext, new FhirClientProperties()));
        ReflectionTestUtils.setField(restApiUtil, "fhirServerUrl", fhirServerUrl);

        householdService = mock(HouseholdService.class);
        labourService = mock(LabourServiceImpl.class);
        historyService = new HistoryServiceImpl(mock(ImmunisationService.class), restApiUtil,
                mock(NcdMedicalReviewService.class), mock(PatientService.class), labourService,
                mock(MedicalReviewPregnancyPNCService.class), mock(MedicalReviewPregnancyANCService.class),
                mock(IccmMedicalReviewService.class), mock(GeneralMedicalReviewService.class), fhirUtils,
                mock(TbMedicalReviewService.class), householdService,
                mock(FamilyPlanningMedicalReviewServiceImpl.class), mock(HIVServiceImpl.class));

        setUserContext(DISTRICT_CODE);
    }

    @AfterEach
    void tearDown() {
        fhirServer.stop(0);
        UserContextHolder.clear();
    }

    // ---- partition mode enabled -------------------------------------------------------------------------------

    @Test
    void getHistoryByPatient_partitionEnabled_searchesEncounterInCallersDistrict() {
        enablePartitionMode(true);

        MedicalReviewHistoryDTO result = historyService.getHistory(patientRequest());

        assertNotNull(result);
        assertEquals(List.of(districtPath(DISTRICT_CODE, "Encounter")), requestedPaths);
    }

    @Test
    void getHistoryByEncounterId_partitionEnabled_searchesEncounterInCallersDistrict() {
        enablePartitionMode(true);

        MedicalReviewHistoryDTO result = historyService.getHistory(encounterRequest());

        assertNotNull(result);
        assertEquals(List.of(districtPath(DISTRICT_CODE, "Encounter")), requestedPaths);
    }

    @Test
    void getChildEncounterByMotherEncounterId_partitionEnabled_searchesEncounterInCallersDistrict() {
        enablePartitionMode(true);

        ReflectionTestUtils.invokeMethod(historyService, "getChildEncounterByMotherEncounterId", ENCOUNTER_ID);

        assertEquals(List.of(districtPath(DISTRICT_CODE, "Encounter")), requestedPaths);
    }

    @Test
    void getServiceRequestByEncounterId_partitionEnabled_searchesServiceRequestInCallersDistrict() {
        enablePartitionMode(true);

        ReflectionTestUtils.invokeMethod(historyService, "getServiceRequestByEncounterId", ENCOUNTER_ID);

        assertEquals(List.of(districtPath(DISTRICT_CODE, "ServiceRequest")), requestedPaths);
    }

    @Test
    void getBirthDetails_partitionEnabled_runsEverythingOperationInCallersDistrict() {
        enablePartitionMode(true);
        stubBirthDetailsLookups();

        NeonateDTO result = historyService.getBirthDetails(birthDetailsRequest());

        assertNotNull(result);
        assertEquals(List.of(districtPath(DISTRICT_CODE, "Encounter/" + ENCOUNTER_ID + "/$everything")),
                requestedPaths);
    }

    @Test
    void partitionEnabled_urlIsDerivedFromTheCallersDistrict() {
        enablePartitionMode(true);

        historyService.getHistory(patientRequest());
        setUserContext(OTHER_DISTRICT_CODE);
        historyService.getHistory(patientRequest());

        assertEquals(List.of(districtPath(DISTRICT_CODE, "Encounter"),
                districtPath(OTHER_DISTRICT_CODE, "Encounter")), requestedPaths);
        assertNotEquals(requestedPaths.get(0), requestedPaths.get(1));
    }

    @Test
    void partitionEnabled_neverUsesTenantLessUrlForDistrictScopedRequest() {
        enablePartitionMode(true);
        stubBirthDetailsLookups();

        historyService.getHistory(patientRequest());
        historyService.getHistory(encounterRequest());
        ReflectionTestUtils.invokeMethod(historyService, "getChildEncounterByMotherEncounterId", ENCOUNTER_ID);
        ReflectionTestUtils.invokeMethod(historyService, "getServiceRequestByEncounterId", ENCOUNTER_ID);
        historyService.getBirthDetails(birthDetailsRequest());

        assertEquals(5, requestedPaths.size());
        requestedPaths.forEach(path -> assertTrue(path.startsWith(FHIR_PATH_PREFIX + DISTRICT_CODE + "/"),
                "expected a district-scoped path but was " + path));
    }

    @Test
    void partitionEnabled_callerWithoutDistrictFallsBackToExistingCrossPartitionBase() {
        enablePartitionMode(true);
        setUserContext(null);

        historyService.getHistory(patientRequest());

        // Same fallback RestApiUtil applies to every other read for a user with no single district.
        assertEquals(List.of(FHIR_PATH_PREFIX + "_ALL/Encounter"), requestedPaths);
    }

    @Test
    void partitionEnabled_clientAndAuthorizationOfTheCallerAreHandedToTheHapiClient() {
        enablePartitionMode(true);

        historyService.getHistory(patientRequest());

        ArgumentCaptor<String> url = ArgumentCaptor.forClass(String.class);
        verify(fhirUtils).getClient(url.capture(), eq(CLIENT_VALUE), eq(CommonUtil.getAuthToken()));
        assertEquals(fhirServerUrl + DISTRICT_CODE + "/", url.getValue());
        assertNotNull(CommonUtil.getAuthToken());
    }

    // ---- partition mode disabled ------------------------------------------------------------------------------

    @Test
    void getHistoryByPatient_partitionDisabled_keepsConfiguredBaseUrl() {
        enablePartitionMode(false);

        MedicalReviewHistoryDTO result = historyService.getHistory(patientRequest());

        assertNotNull(result);
        assertEquals(List.of(FHIR_PATH_PREFIX + "Encounter"), requestedPaths);
    }

    @Test
    void getHistoryByEncounterId_partitionDisabled_keepsConfiguredBaseUrl() {
        enablePartitionMode(false);

        MedicalReviewHistoryDTO result = historyService.getHistory(encounterRequest());

        assertNotNull(result);
        assertEquals(List.of(FHIR_PATH_PREFIX + "Encounter"), requestedPaths);
    }

    @Test
    void remainingClientSites_partitionDisabled_keepConfiguredBaseUrl() {
        enablePartitionMode(false);
        stubBirthDetailsLookups();

        ReflectionTestUtils.invokeMethod(historyService, "getChildEncounterByMotherEncounterId", ENCOUNTER_ID);
        ReflectionTestUtils.invokeMethod(historyService, "getServiceRequestByEncounterId", ENCOUNTER_ID);
        historyService.getBirthDetails(birthDetailsRequest());

        assertEquals(List.of(FHIR_PATH_PREFIX + "Encounter", FHIR_PATH_PREFIX + "ServiceRequest",
                FHIR_PATH_PREFIX + "Encounter/" + ENCOUNTER_ID + "/$everything"), requestedPaths);
        requestedPaths.forEach(path -> assertFalse(path.contains(DISTRICT_CODE)));
    }

    @Test
    void getHistory_withoutPatientOrEncounter_makesNoFhirCall() {
        enablePartitionMode(true);

        assertNull(historyService.getHistory(new MedicalReviewRequestDTO()));

        assertTrue(requestedPaths.isEmpty());
        verify(fhirUtils, never()).getClient(anyString(), any(), any());
    }

    // ---- helpers ----------------------------------------------------------------------------------------------

    private void enablePartitionMode(boolean enabled) {
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", enabled);
    }

    private void setUserContext(String districtCode) {
        UserContextDTO userDto = new UserContextDTO();
        userDto.setDistrictCode(districtCode);
        userDto.setClient(CLIENT_VALUE);
        userDto.setAuthorization(AUTHORIZATION_VALUE);
        UserContextHolder.setUserDto(userDto);
    }

    private String districtPath(String districtCode, String resourcePath) {
        return FHIR_PATH_PREFIX + districtCode + "/" + resourcePath;
    }

    private MedicalReviewRequestDTO patientRequest() {
        MedicalReviewRequestDTO requestDTO = new MedicalReviewRequestDTO();
        requestDTO.setPatientReference(PATIENT_REFERENCE);
        return requestDTO;
    }

    private MedicalReviewRequestDTO encounterRequest() {
        MedicalReviewRequestDTO requestDTO = new MedicalReviewRequestDTO();
        requestDTO.setEncounterId(ENCOUNTER_ID);
        return requestDTO;
    }

    private RequestDTO birthDetailsRequest() {
        RequestDTO requestDTO = new RequestDTO();
        requestDTO.setMemberId(MEMBER_ID);
        requestDTO.setPatientReference(PATIENT_REFERENCE);
        return requestDTO;
    }

    /**
     * {@code getBirthDetails} first looks the mother up in the household service and finds the latest encounter
     * through the (already district-scoped) {@code getBatchRequestForCurrentUser}; only the follow-up
     * {@code $everything} call goes through the client under test.
     */
    private void stubBirthDetailsLookups() {
        HouseholdMemberDTO member = new HouseholdMemberDTO();
        member.setMotherPatientId(MOTHER_PATIENT_ID);
        when(householdService.getHouseholdMemberById(MEMBER_ID)).thenReturn(member);

        Encounter encounter = new Encounter();
        encounter.setId(ENCOUNTER_ID);
        Bundle latestEncounter = new Bundle();
        latestEncounter.addEntry().setResource(encounter);
        doReturn(latestEncounter).when(restApiUtil).getBatchRequestForCurrentUser(anyString());
    }
}
