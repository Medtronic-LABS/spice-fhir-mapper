package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import ca.uhn.fhir.context.FhirContext;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Patient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.match.MockRestRequestMatchers;
import org.springframework.test.web.client.response.MockRestResponseCreators;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.RestTemplateConfig;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.InternalAssertionContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.commonservice.common.exception.DataNotFoundException;
import com.mdtlabs.coreplatform.commonservice.common.exception.ServicesException;
import com.mdtlabs.coreplatform.fhirmapper.common.config.FhirClientProperties;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import org.junit.jupiter.api.AfterEach;

/**
 * <p>
 * RestApiUtilTest class used to test all possible positive
 * and negative cases for all methods and conditions used in HouseholdController class.
 * </p>
 *
 * @author Nandhakumar
 * @since Feb 8, 2023
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class RestApiUtilTest {

    private static final String PERSON_NAME = "Rahima";
    private static final String PERSON_FAMILY = "Begum";
    private static final String PHONE_NUMBER = "01712345678";
    private static final String NATIONAL_ID = "1990123456789";
    private static final String RAW_BASE_URL = "http://fhirserver:8091/fhir/";
    private static final String RAW_PATIENT = "Patient/600";
    private static final String RAW_TENANT = "52";
    private static final String RAW_ASSERTION = "signed-internal-assertion";
    private static final String RAW_BODY = "{\"resourceType\":\"Patient\",\"id\":\"600\"}";

    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private RestApiUtil restApiUtil;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(restApiUtil, "restTemplate", restTemplate);
        ReflectionTestUtils.setField(restApiUtil, "fhirContext", FhirContext.forR4());
        ReflectionTestUtils.setField(restApiUtil, "fhirClientProperties", new FhirClientProperties());
        ReflectionTestUtils.setField(restApiUtil, "inFlightLimiter", new Semaphore(80));
        ReflectionTestUtils.setField(restApiUtil, "versionConflictMaxRetries", 3);
    }

    @AfterEach
    void tearDown() {
        UserContextHolder.clear();
        InternalAssertionContextHolder.clear();
    }

    /**
     * readRaw / putRaw build the request from {@code restTemplate.getRequestFactory()}, not through {@code exchange}. That
     * factory wraps the RestTemplate's interceptors, so common-service's internal-assertion interceptor must still add
     * {@code X-Internal-Assertion} for a caller whose context holds only the assertion placeholder (no Authorization).
     */
    @Test
    void readRaw_assertionOnlyCaller_sendsTheAssertionHeaderAndNoAuthorization() {
        MockRestServiceServer server = assertionOnlyCallerWithTheSharedInterceptor();
        server.expect(MockRestRequestMatchers.requestTo(RAW_BASE_URL + RAW_PATIENT))
                .andExpect(MockRestRequestMatchers.method(HttpMethod.GET))
                .andExpect(MockRestRequestMatchers.header(
                        com.mdtlabs.coreplatform.commonservice.common.Constants.HEADER_INTERNAL_ASSERTION, RAW_ASSERTION))
                .andExpect(MockRestRequestMatchers.headerDoesNotExist(HttpHeaders.AUTHORIZATION))
                .andRespond(MockRestResponseCreators.withSuccess(RAW_BODY, MediaType.APPLICATION_JSON));

        RestApiUtil.RawResponse response = restApiUtil.readRaw(RAW_PATIENT, null);

        server.verify();
        assertEquals(HttpStatus.OK.value(), response.status());
        assertEquals(RAW_BODY, response.body());
    }

    @Test
    void putRaw_assertionOnlyCaller_sendsTheAssertionHeaderAndNoAuthorization() {
        MockRestServiceServer server = assertionOnlyCallerWithTheSharedInterceptor();
        server.expect(MockRestRequestMatchers.requestTo(RAW_BASE_URL + RAW_PATIENT))
                .andExpect(MockRestRequestMatchers.method(HttpMethod.PUT))
                .andExpect(MockRestRequestMatchers.header(
                        com.mdtlabs.coreplatform.commonservice.common.Constants.HEADER_INTERNAL_ASSERTION, RAW_ASSERTION))
                .andExpect(MockRestRequestMatchers.headerDoesNotExist(HttpHeaders.AUTHORIZATION))
                .andExpect(MockRestRequestMatchers.content().string(RAW_BODY))
                .andRespond(MockRestResponseCreators.withSuccess(RAW_BODY, MediaType.APPLICATION_JSON));

        RestApiUtil.RawResponse response = restApiUtil.putRaw(RAW_PATIENT, RAW_TENANT, RAW_BODY);

        server.verify();
        assertTrue(response.isSuccess());
    }

    /** A real RestTemplate carrying the production interceptor, and a user context that holds only the assertion. */
    private MockRestServiceServer assertionOnlyCallerWithTheSharedInterceptor() {
        RestTemplate shared = new RestTemplate();
        shared.setInterceptors(List.of(new RestTemplateConfig().internalAssertionHeaderInterceptor()));
        MockRestServiceServer server = MockRestServiceServer.bindTo(shared).build();
        ReflectionTestUtils.setField(restApiUtil, "restTemplate", shared);
        ReflectionTestUtils.setField(restApiUtil, "fhirServerUrl", RAW_BASE_URL);
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", false);
        UserContextDTO user = new UserContextDTO();
        user.setAuthorization(com.mdtlabs.coreplatform.commonservice.common.Constants.INTERNAL_ASSERTION_AUTH_PLACEHOLDER);
        UserContextHolder.setUserDto(user);
        InternalAssertionContextHolder.set(RAW_ASSERTION);
        return server;
    }

    @Test
    void postBatchRequest() {
        ReflectionTestUtils.setField(restApiUtil, TestConstants.FHIR_SERVER_URL, TestConstants.FHIR_SERVER_URL);
        HttpHeaders headers = new HttpHeaders();
        HttpEntity requestEntity = new HttpEntity<>(headers);
        when(restTemplate.postForEntity(TestConstants.FHIR_SERVER_URL, requestEntity, FhirResponseDTO.class))
                .thenReturn(new ResponseEntity<FhirResponseDTO>(HttpStatus.OK));
        ResponseEntity<FhirResponseDTO> response = restApiUtil.postBatchRequest(TestConstants.FHIR_SERVER_URL, requestEntity);
        assertNotNull(response);
    }

    @Test
    void getReadBaseUrl_partitionModeDisabled_returnsPlainBaseUrl() {
        ReflectionTestUtils.setField(restApiUtil, "fhirServerUrl", "http://fhirserver:8091/fhir/");
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", false);

        org.junit.jupiter.api.Assertions.assertEquals("http://fhirserver:8091/fhir/", restApiUtil.getReadBaseUrl());
    }

    @Test
    void getReadBaseUrl_partitionModeEnabled_insertsAllPartitionsTenant() {
        // "_ALL" is HAPI's literal for cross-partition search under RequestTenantPartitionInterceptor
        // - verified against a live partitioned server (UHIS-1882/UHIS-1883). Never use it for writes.
        ReflectionTestUtils.setField(restApiUtil, "fhirServerUrl", "http://fhirserver:8091/fhir/");
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", true);

        org.junit.jupiter.api.Assertions.assertEquals("http://fhirserver:8091/fhir/_ALL/", restApiUtil.getReadBaseUrl());
    }

    @Test
    void getReadBaseUrl_partitionModeEnabled_baseWithoutTrailingSlashStillGetsExactlyOneSeparator() {
        ReflectionTestUtils.setField(restApiUtil, "fhirServerUrl", "http://fhirserver:8091/fhir");
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", true);

        org.junit.jupiter.api.Assertions.assertEquals("http://fhirserver:8091/fhir/_ALL/", restApiUtil.getReadBaseUrl());
    }

    @Test
    void getReadBaseUrlWithDistrict_partitionModeDisabled_returnsPlainBaseUrl() {
        ReflectionTestUtils.setField(restApiUtil, "fhirServerUrl", "http://fhirserver:8091/fhir/");
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", false);

        org.junit.jupiter.api.Assertions.assertEquals("http://fhirserver:8091/fhir/", restApiUtil.getReadBaseUrl("52"));
    }

    @Test
    void getReadBaseUrlWithDistrict_partitionModeEnabled_blankDistrictFallsBackToAllPartitions() {
        ReflectionTestUtils.setField(restApiUtil, "fhirServerUrl", "http://fhirserver:8091/fhir/");
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", true);

        org.junit.jupiter.api.Assertions.assertEquals("http://fhirserver:8091/fhir/_ALL/", restApiUtil.getReadBaseUrl(null));
        org.junit.jupiter.api.Assertions.assertEquals("http://fhirserver:8091/fhir/_ALL/", restApiUtil.getReadBaseUrl("  "));
    }

    @Test
    void getReadBaseUrlWithDistrict_partitionModeEnabled_usesGivenDistrict() {
        ReflectionTestUtils.setField(restApiUtil, "fhirServerUrl", "http://fhirserver:8091/fhir/");
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", true);

        org.junit.jupiter.api.Assertions.assertEquals("http://fhirserver:8091/fhir/52/", restApiUtil.getReadBaseUrl("52"));
    }

    /**
     * TeleCounsellor follow-up list: once {@code DistrictPartitionResolver.scopeTelecounselorToUpazila}
     * has set the Upazila's district on the user context, every current-user read (single page and
     * paged) targets that one partition, never {@code _ALL}.
     */
    @Test
    void currentUserReads_withScopedDistrict_targetOnlyThatPartition() {
        ReflectionTestUtils.setField(restApiUtil, "fhirServerUrl", "http://fhirserver:8091/fhir/");
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", true);
        UserContextDTO user = new UserContextDTO();
        user.setDistrictCode("52");
        UserContextHolder.setUserDto(user);
        List<String> requestedUrls = new java.util.ArrayList<>();
        when(restTemplate.exchange(any(String.class), any(HttpMethod.class), any(HttpEntity.class), any(Class.class)))
                .thenAnswer(invocation -> {
                    requestedUrls.add(invocation.getArgument(0));
                    return new ResponseEntity<>("{\"resourceType\":\"Bundle\",\"entry\":[]}", HttpStatus.OK);
                });

        restApiUtil.getBatchRequestForCurrentUser("RelatedPerson?_count=10");
        restApiUtil.getAllPagesForCurrentUser("Encounter?_count=10");

        org.junit.jupiter.api.Assertions.assertEquals(2, requestedUrls.size());
        for (String url : requestedUrls) {
            org.junit.jupiter.api.Assertions.assertTrue(url.startsWith("http://fhirserver:8091/fhir/52/"), url);
            org.junit.jupiter.api.Assertions.assertFalse(url.contains("_ALL"), url);
        }
    }

    @Test
    void constructRequestEntity() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        HttpEntity requestEntity = restApiUtil.constructRequestEntity(new Bundle());
        TestDataProvider.cleanUp();
        assertNotNull(requestEntity);
    }

    @Test
    void constructRequestEntity_logsCountsNotBundleJson() {
        Bundle bundle = bundleWithPersonalData();
        List<HttpEntity<?>> entities = new ArrayList<>();

        List<ILoggingEvent> logs = captureRestApiUtilLogs(Level.DEBUG,
                () -> entities.add(restApiUtil.constructRequestEntity(bundle)));

        String body = (String) entities.getFirst().getBody();
        assertTrue(body.contains(PERSON_NAME));
        assertEquals(1, logs.size());
        assertEquals(Level.DEBUG, logs.getFirst().getLevel());
        assertEquals("FHIR bundle entries=1 chars=" + body.length(), logs.getFirst().getFormattedMessage());
        assertNoneContain(logs, PERSON_NAME, PERSON_FAMILY, PHONE_NUMBER, NATIONAL_ID);
    }

    @Test
    void constructRequestEntity_debugOff_logsNothing() {
        Bundle bundle = bundleWithPersonalData();

        List<ILoggingEvent> logs = captureRestApiUtilLogs(Level.INFO,
                () -> restApiUtil.constructRequestEntity(bundle));

        assertTrue(logs.isEmpty());
    }

    @Test
    void getBatchRequest_logsAndPermitErrorsCarryNoSearchValues() {
        String searchUrl = "RelatedPerson?national-id-virtual-id-phone-search:contains=" + PHONE_NUMBER + "&_count=10";
        List<ServicesException> timeouts = new ArrayList<>();

        // UHIS-3149: the per-call GET/200 lines are DEBUG now, so capture at DEBUG to keep checking redaction.
        List<ILoggingEvent> logs = captureRestApiUtilLogs(Level.DEBUG, () -> {
            ReflectionTestUtils.setField(restApiUtil, TestConstants.FHIR_SERVER_URL, TestConstants.FHIR_SERVER_URL);
            stubExchangeResponse("{\"resourceType\":\"Bundle\",\"entry\":[]}");
            restApiUtil.getBatchRequest(searchUrl);

            // A permit wait that times out must not carry the search value into the exception message.
            FhirClientProperties properties = new FhirClientProperties();
            properties.setAcquireTimeoutMs(1);
            ReflectionTestUtils.setField(restApiUtil, "fhirClientProperties", properties);
            ReflectionTestUtils.setField(restApiUtil, "inFlightLimiter", new Semaphore(0));
            timeouts.add(assertThrows(ServicesException.class, () -> restApiUtil.getBatchRequest(searchUrl)));
        });

        assertTrue(logs.stream().anyMatch(event -> event.getFormattedMessage().contains("FHIR GET -> ")
                && event.getFormattedMessage().contains(
                        "RelatedPerson?national-id-virtual-id-phone-search:contains=***&_count=***")));
        assertTrue(logs.stream().anyMatch(event -> event.getFormattedMessage().contains("FHIR responded 200")));
        assertTrue(logs.stream().filter(event -> event.getFormattedMessage().contains("[getBatchRequest] FHIR"))
                .allMatch(event -> event.getLevel() == Level.DEBUG));
        assertNoneContain(logs, PHONE_NUMBER);
        String timeoutMessage = timeouts.getFirst().getMessage();
        assertTrue(timeoutMessage.contains("national-id-virtual-id-phone-search:contains=***"));
        assertFalse(timeoutMessage.contains(PHONE_NUMBER));
    }

    @Test
    void getBatchRequest_notFound_logsRedactedUrl() {
        String searchUrl = "RelatedPerson?name-national-id-search:contains=" + PERSON_NAME;
        List<Bundle> responses = new ArrayList<>();

        List<ILoggingEvent> logs = captureRestApiUtilLogs(Level.INFO, () -> {
            ReflectionTestUtils.setField(restApiUtil, TestConstants.FHIR_SERVER_URL, TestConstants.FHIR_SERVER_URL);
            when(restTemplate.exchange(any(String.class), any(HttpMethod.class), any(HttpEntity.class), any(Class.class)))
                    .thenThrow(DataNotFoundException.class);
            responses.add(restApiUtil.getBatchRequest(searchUrl));
        });

        assertTrue(responses.getFirst().getEntry().isEmpty());
        assertTrue(logs.stream().anyMatch(event -> event.getFormattedMessage().contains("FHIR returned 404")
                && event.getFormattedMessage().contains("name-national-id-search:contains=***")));
        assertNoneContain(logs, PERSON_NAME);
    }

    /** UHIS-3149: public so other classes (follow-up list, household) log FHIR URLs masked the same way. */
    @Test
    void redactQueryValues_masksEveryValueAndToleratesNull() {
        String url = "RelatedPerson?telecom=" + PHONE_NUMBER + "&identifier=http://x|" + PHONE_NUMBER + "&_count=10";

        String redacted = RestApiUtil.redactQueryValues(url);

        assertEquals("RelatedPerson?telecom=***&identifier=***&_count=***", redacted);
        assertFalse(redacted.contains(PHONE_NUMBER));
        assertNull(RestApiUtil.redactQueryValues(null));
    }

    @Test
    void getBatchRequest_slowCall_logsAtInfoWithRedactedUrl() {
        String searchUrl = "RelatedPerson?name-national-id-search:contains=" + PERSON_NAME;
        FhirClientProperties properties = new FhirClientProperties();
        properties.setSlowGetMs(0);
        ReflectionTestUtils.setField(restApiUtil, "fhirClientProperties", properties);

        List<ILoggingEvent> logs = captureRestApiUtilLogs(Level.INFO, () -> {
            ReflectionTestUtils.setField(restApiUtil, TestConstants.FHIR_SERVER_URL, TestConstants.FHIR_SERVER_URL);
            stubExchangeResponse("{\"resourceType\":\"Bundle\",\"entry\":[]}");
            restApiUtil.getBatchRequest(searchUrl);
        });

        // UHIS-3149: at or over the threshold the 200 line stays at INFO; the GET line is DEBUG either way.
        assertTrue(logs.stream().anyMatch(event -> event.getLevel() == Level.INFO
                && event.getFormattedMessage().contains("Slow FHIR GET responded 200")
                && event.getFormattedMessage().contains("name-national-id-search:contains=***")));
        assertFalse(logs.stream().anyMatch(event -> event.getFormattedMessage().contains("FHIR GET -> ")));
        assertNoneContain(logs, PERSON_NAME);
    }

    private static Bundle bundleWithPersonalData() {
        Patient patient = new Patient();
        patient.addName().setFamily(PERSON_FAMILY).addGiven(PERSON_NAME);
        patient.addTelecom().setValue(PHONE_NUMBER);
        patient.addIdentifier().setValue(NATIONAL_ID);
        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(patient);
        return bundle;
    }

    /**
     * Runs the action with the RestApiUtil logger at the given level and returns what it logged.
     */
    private List<ILoggingEvent> captureRestApiUtilLogs(Level level, Runnable action) {
        ch.qos.logback.classic.Logger logger =
                (ch.qos.logback.classic.Logger) LoggerFactory.getLogger(RestApiUtil.class);
        Level previousLevel = logger.getLevel();
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        logger.setLevel(level);
        try {
            TestDataProvider.init();
            TestDataProvider.getStaticMock();
            action.run();
        } finally {
            TestDataProvider.cleanUp();
            logger.detachAppender(appender);
            logger.setLevel(previousLevel);
        }
        return appender.list;
    }

    private static void assertNoneContain(List<ILoggingEvent> logs, String... values) {
        for (ILoggingEvent event : logs) {
            for (String value : values) {
                assertFalse(event.getFormattedMessage().contains(value), event.getFormattedMessage());
            }
        }
    }

    @Test
    void getBatchRequestParsesBundleResponse() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(restApiUtil, TestConstants.FHIR_SERVER_URL, TestConstants.FHIR_SERVER_URL);
        ResponseEntity<String> responseEntity = new ResponseEntity<>("{\"resourceType\":\"Bundle\",\"entry\":[]}", HttpStatus.OK);
        when(restTemplate.exchange(any(String.class), any(HttpMethod.class), any(HttpEntity.class), any(Class.class)))
                .thenReturn(responseEntity);

        Bundle response = restApiUtil.getBatchRequest("Observation?_count=1");
        assertNotNull(response);
        TestDataProvider.cleanUp();
    }

    @Test
    void getBatchRequestWithDistrict_scopesRequestUriToDistrict() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(restApiUtil, "fhirServerUrl", "http://fhirserver:8091/fhir/");
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", true);
        ResponseEntity<String> responseEntity = new ResponseEntity<>("{\"resourceType\":\"Bundle\",\"entry\":[]}", HttpStatus.OK);
        when(restTemplate.exchange(any(String.class), any(HttpMethod.class), any(HttpEntity.class), any(Class.class)))
                .thenReturn(responseEntity);

        Bundle response = restApiUtil.getBatchRequest("Observation?_count=1", "52");
        assertNotNull(response);
        org.mockito.Mockito.verify(restTemplate).exchange(
                org.mockito.ArgumentMatchers.eq("http://fhirserver:8091/fhir/52/Observation?_count=1"),
                any(HttpMethod.class), any(HttpEntity.class), any(Class.class));
        TestDataProvider.cleanUp();
    }

    /**
     * {@code getBatchRequestForCurrentUser} depends only on {@link CommonUtil} (request headers)
     * and the real (non-mocked) {@link UserContextHolder} ThreadLocal - deliberately not using
     * {@link TestDataProvider}'s shared {@code MockedStatic<UserContextHolder>} fixture here,
     * since that always returns a fixed, non-district-scoped user and would mask exactly the
     * behavior under test.
     */
    private org.mockito.MockedStatic<CommonUtil> mockCommonUtilHeaders() {
        org.mockito.MockedStatic<CommonUtil> commonUtil = org.mockito.Mockito.mockStatic(CommonUtil.class);
        commonUtil.when(CommonUtil::getClient).thenReturn(TestConstants.ADMIN);
        commonUtil.when(CommonUtil::getAuthToken).thenReturn(TestConstants.BEARER_TEST);
        return commonUtil;
    }

    @Test
    void getBatchRequestForCurrentUser_userHasDistrictCode_scopesRequestUriToItsDistrict() {
        ReflectionTestUtils.setField(restApiUtil, "fhirServerUrl", "http://fhirserver:8091/fhir/");
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", true);
        UserContextDTO userDto = new UserContextDTO();
        userDto.setDistrictCode("52");
        UserContextHolder.setUserDto(userDto);
        ResponseEntity<String> responseEntity = new ResponseEntity<>("{\"resourceType\":\"Bundle\",\"entry\":[]}", HttpStatus.OK);
        when(restTemplate.exchange(any(String.class), any(HttpMethod.class), any(HttpEntity.class), any(Class.class)))
                .thenReturn(responseEntity);

        try (var _ = mockCommonUtilHeaders()) {
            Bundle response = restApiUtil.getBatchRequestForCurrentUser("Observation?_count=1");
            assertNotNull(response);
            org.mockito.Mockito.verify(restTemplate).exchange(
                    org.mockito.ArgumentMatchers.eq("http://fhirserver:8091/fhir/52/Observation?_count=1"),
                    any(HttpMethod.class), any(HttpEntity.class), any(Class.class));
        }
    }

    @Test
    void getRelatedPerson_scopesRequestUriToCurrentUsersDistrict() {
        ReflectionTestUtils.setField(restApiUtil, "fhirServerUrl", "http://fhirserver:8091/fhir/");
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", true);
        UserContextDTO userDto = new UserContextDTO();
        userDto.setDistrictCode("52");
        UserContextHolder.setUserDto(userDto);
        ResponseEntity<String> responseEntity = new ResponseEntity<>("{\"resourceType\":\"Bundle\",\"entry\":[]}", HttpStatus.OK);
        when(restTemplate.exchange(any(String.class), any(HttpMethod.class), any(HttpEntity.class), any(Class.class)))
                .thenReturn(responseEntity);

        try (var _ = mockCommonUtilHeaders()) {
            assertNull(restApiUtil.getRelatedPerson("RelatedPerson?identifier=x|1"));
            org.mockito.Mockito.verify(restTemplate).exchange(
                    org.mockito.ArgumentMatchers.eq("http://fhirserver:8091/fhir/52/RelatedPerson?identifier=x|1"),
                    any(HttpMethod.class), any(HttpEntity.class), any(Class.class));
        }
    }

    @Test
    void getSiteDetails_scopesRequestUriToCurrentUsersDistrict() {
        ReflectionTestUtils.setField(restApiUtil, "fhirServerUrl", "http://fhirserver:8091/fhir/");
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", true);
        UserContextDTO userDto = new UserContextDTO();
        userDto.setDistrictCode("52");
        UserContextHolder.setUserDto(userDto);
        ResponseEntity<String> responseEntity = new ResponseEntity<>("{\"resourceType\":\"Bundle\",\"entry\":[]}", HttpStatus.OK);
        when(restTemplate.exchange(any(String.class), any(HttpMethod.class), any(HttpEntity.class), any(Class.class)))
                .thenReturn(responseEntity);

        try (var _ = mockCommonUtilHeaders()) {
            restApiUtil.getSiteDetails("Patient/1");
            org.mockito.Mockito.verify(restTemplate).exchange(
                    org.mockito.ArgumentMatchers.startsWith("http://fhirserver:8091/fhir/52/"),
                    any(HttpMethod.class), any(HttpEntity.class), any(Class.class));
        }
    }

    @Test
    void getBatchRequestForCurrentUserWithoutSearchCache_sendsNoCacheHeaderAndScopesToDistrict() {
        ReflectionTestUtils.setField(restApiUtil, "fhirServerUrl", "http://fhirserver:8091/fhir/");
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", true);
        UserContextDTO userDto = new UserContextDTO();
        userDto.setDistrictCode("52");
        UserContextHolder.setUserDto(userDto);
        ResponseEntity<String> responseEntity = new ResponseEntity<>("{\"resourceType\":\"Bundle\",\"entry\":[]}", HttpStatus.OK);
        when(restTemplate.exchange(any(String.class), any(HttpMethod.class), any(HttpEntity.class), any(Class.class)))
                .thenReturn(responseEntity);

        try (var _ = mockCommonUtilHeaders()) {
            Bundle response = restApiUtil.getBatchRequestForCurrentUserWithoutSearchCache("DiagnosticReport?status=registered");
            assertNotNull(response);
            org.mockito.ArgumentCaptor<HttpEntity> entityCaptor = org.mockito.ArgumentCaptor.forClass(HttpEntity.class);
            org.mockito.Mockito.verify(restTemplate).exchange(
                    org.mockito.ArgumentMatchers.eq("http://fhirserver:8091/fhir/52/DiagnosticReport?status=registered"),
                    any(HttpMethod.class), entityCaptor.capture(), any(Class.class));
            org.junit.jupiter.api.Assertions.assertEquals("no-cache",
                    entityCaptor.getValue().getHeaders().getCacheControl());
        }
    }

    @Test
    void getNextPage_sendsHapiLinkAsIsWithoutReEncoding() {
        String nextUrl = "http://fhirserver:8091/fhir/52?_getpages=abc&_getpagesoffset=200&_count=200"
                + "&_include=ServiceRequest%3Aperformer";
        Bundle currentPage = new Bundle();
        currentPage.addLink().setRelation(Bundle.LINK_NEXT).setUrl(nextUrl);
        ResponseEntity<String> responseEntity = new ResponseEntity<>("{\"resourceType\":\"Bundle\",\"entry\":[]}", HttpStatus.OK);
        when(restTemplate.exchange(any(URI.class), any(HttpMethod.class), any(HttpEntity.class), any(Class.class)))
                .thenReturn(responseEntity);

        try (var _ = mockCommonUtilHeaders()) {
            assertNotNull(restApiUtil.getNextPage(currentPage));
            verify(restTemplate).exchange(org.mockito.ArgumentMatchers.eq(URI.create(nextUrl)),
                    any(HttpMethod.class), any(HttpEntity.class), any(Class.class));
            verify(restTemplate, org.mockito.Mockito.never()).exchange(any(String.class), any(HttpMethod.class),
                    any(HttpEntity.class), any(Class.class));
        }
    }

    @Test
    void getBatchRequestForCurrentUser_doesNotSendNoCacheHeader() {
        ReflectionTestUtils.setField(restApiUtil, "fhirServerUrl", "http://fhirserver:8091/fhir/");
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", true);
        ResponseEntity<String> responseEntity = new ResponseEntity<>("{\"resourceType\":\"Bundle\",\"entry\":[]}", HttpStatus.OK);
        when(restTemplate.exchange(any(String.class), any(HttpMethod.class), any(HttpEntity.class), any(Class.class)))
                .thenReturn(responseEntity);

        try (var _ = mockCommonUtilHeaders()) {
            restApiUtil.getBatchRequestForCurrentUser("DiagnosticReport?status=registered");
            org.mockito.ArgumentCaptor<HttpEntity> entityCaptor = org.mockito.ArgumentCaptor.forClass(HttpEntity.class);
            org.mockito.Mockito.verify(restTemplate).exchange(any(String.class), any(HttpMethod.class),
                    entityCaptor.capture(), any(Class.class));
            org.junit.jupiter.api.Assertions.assertNull(entityCaptor.getValue().getHeaders().getCacheControl());
        }
    }

    @Test
    void getBatchRequestForCurrentUser_noUserContext_fallsBackToAllPartitions() {
        ReflectionTestUtils.setField(restApiUtil, "fhirServerUrl", "http://fhirserver:8091/fhir/");
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", true);
        ResponseEntity<String> responseEntity = new ResponseEntity<>("{\"resourceType\":\"Bundle\",\"entry\":[]}", HttpStatus.OK);
        when(restTemplate.exchange(any(String.class), any(HttpMethod.class), any(HttpEntity.class), any(Class.class)))
                .thenReturn(responseEntity);

        try (var _ = mockCommonUtilHeaders()) {
            Bundle response = restApiUtil.getBatchRequestForCurrentUser("Observation?_count=1");
            assertNotNull(response);
            org.mockito.Mockito.verify(restTemplate).exchange(
                    org.mockito.ArgumentMatchers.eq("http://fhirserver:8091/fhir/_ALL/Observation?_count=1"),
                    any(HttpMethod.class), any(HttpEntity.class), any(Class.class));
        }
    }

    @Test
    void getBatchRequestForCurrentUser_userHasNoDistrictCode_fallsBackToAllPartitions() {
        ReflectionTestUtils.setField(restApiUtil, "fhirServerUrl", "http://fhirserver:8091/fhir/");
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", true);
        UserContextHolder.setUserDto(new UserContextDTO());
        ResponseEntity<String> responseEntity = new ResponseEntity<>("{\"resourceType\":\"Bundle\",\"entry\":[]}", HttpStatus.OK);
        when(restTemplate.exchange(any(String.class), any(HttpMethod.class), any(HttpEntity.class), any(Class.class)))
                .thenReturn(responseEntity);

        try (var _ = mockCommonUtilHeaders()) {
            Bundle response = restApiUtil.getBatchRequestForCurrentUser("Observation?_count=1");
            assertNotNull(response);
            org.mockito.Mockito.verify(restTemplate).exchange(
                    org.mockito.ArgumentMatchers.eq("http://fhirserver:8091/fhir/_ALL/Observation?_count=1"),
                    any(HttpMethod.class), any(HttpEntity.class), any(Class.class));
        }
    }

    @Test
    void getBatchRequestForCurrentUser_jobUserWithDistrictCodeAlreadySet_trustsItLikeAnyOtherUser() {
        // This method itself is agnostic of JOB_USER - JobUserDistrictOverrideFilter is the one
        // place responsible for deciding whether JOB_USER's districtCode is trustworthy (the real
        // target user's own district, or explicitly cleared) *before* this method ever runs. By
        // the time it's here, a non-blank value must be trusted the same as any real user's.
        ReflectionTestUtils.setField(restApiUtil, "fhirServerUrl", "http://fhirserver:8091/fhir/");
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", true);
        UserContextDTO userDto = new UserContextDTO();
        userDto.setDistrictCode("27");
        userDto.setIsJobUser(true);
        UserContextHolder.setUserDto(userDto);
        ResponseEntity<String> responseEntity = new ResponseEntity<>("{\"resourceType\":\"Bundle\",\"entry\":[]}", HttpStatus.OK);
        when(restTemplate.exchange(any(String.class), any(HttpMethod.class), any(HttpEntity.class), any(Class.class)))
                .thenReturn(responseEntity);

        try (var _ = mockCommonUtilHeaders()) {
            Bundle response = restApiUtil.getBatchRequestForCurrentUser("Observation?_count=1");
            assertNotNull(response);
            org.mockito.Mockito.verify(restTemplate).exchange(
                    org.mockito.ArgumentMatchers.eq("http://fhirserver:8091/fhir/27/Observation?_count=1"),
                    any(HttpMethod.class), any(HttpEntity.class), any(Class.class));
        }
    }

    /** Reads back the offset the production code strided to, so stubs can be keyed on it. */
    private static final Pattern OFFSET_PATTERN = Pattern.compile("_getpagesoffset=(\\d+)");

    /**
     * The regression this guards: terminating on a short page. The offset=2 page here carries fewer
     * entries than the requested _count but is NOT the last page, which is exactly what HAPI is allowed
     * to do since _count is only a hint. Anything that breaks on {@code size < pageLimit} loses obs-3 on.
     */
    @Test
    void getAllPagesWalksEveryPageIncludingAPartialMiddleOne() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(restApiUtil, TestConstants.FHIR_SERVER_URL, TestConstants.FHIR_SERVER_URL);
        stubPagesByOffset(Map.of(
                0, page("obs-1", "obs-2"),
                2, page("obs-3"),
                4, page("obs-4", "obs-5"),
                6, page()));

        Bundle merged = restApiUtil.getAllPages("Observation?_count=2");
        TestDataProvider.cleanUp();

        assertEquals(List.of("Observation/obs-1", "Observation/obs-2", "Observation/obs-3",
                "Observation/obs-4", "Observation/obs-5"), idsOf(merged));
    }

    /**
     * A single unpaged response returns an _include'd resource once, because the server de-duplicates
     * within a page. Paging strides over matched resources only, so a shared included resource comes
     * back on every page that references it. Paging must not start returning it twice.
     */
    @Test
    void getAllPagesDeduplicatesResourcesRepeatedAcrossPages() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(restApiUtil, TestConstants.FHIR_SERVER_URL, TestConstants.FHIR_SERVER_URL);
        stubPagesByOffset(Map.of(
                0, page("obs-1", "shared-practitioner"),
                2, page("obs-2", "shared-practitioner"),
                4, page()));

        Bundle merged = restApiUtil.getAllPages("Observation?_count=2&_include=Observation:performer");
        TestDataProvider.cleanUp();

        assertEquals(List.of("Observation/obs-1", "Observation/shared-practitioner", "Observation/obs-2"),
                idsOf(merged));
    }

    /** A server that never returns an empty page must not hold the request thread indefinitely. */
    @Test
    void getAllPagesStopsAtThePageCapWhenTheServerNeverReportsExhaustion() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(restApiUtil, TestConstants.FHIR_SERVER_URL, TestConstants.FHIR_SERVER_URL);
        // Always answers with the same single entry, whatever offset is asked for.
        when(restTemplate.exchange(any(String.class), any(HttpMethod.class), any(HttpEntity.class), any(Class.class)))
                .thenReturn(page("obs-1"));

        Bundle merged = restApiUtil.getAllPages("Observation?_count=1");
        TestDataProvider.cleanUp();

        // Deduplication collapses the repeats, and the cap bounds the number of requests.
        assertEquals(1, merged.getEntry().size());
        verify(restTemplate, times(Constants.FHIR_MAX_SEARCH_PAGES)).exchange(any(String.class),
                any(HttpMethod.class), any(HttpEntity.class), any(Class.class));
    }

    /**
     * A reported total the offset has already passed is a reliable end-of-results, so a result that
     * fits in one page must still cost exactly the one GET it cost before paging existed.
     */
    @Test
    void getAllPagesDoesNotSpendAnExtraRequestWhenTheServerReportsTheResultIsComplete() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(restApiUtil, TestConstants.FHIR_SERVER_URL, TestConstants.FHIR_SERVER_URL);
        when(restTemplate.exchange(any(String.class), any(HttpMethod.class), any(HttpEntity.class), any(Class.class)))
                .thenReturn(pageWithTotal(2, "obs-1", "obs-2"));

        Bundle merged = restApiUtil.getAllPages("Observation?_count=500");
        TestDataProvider.cleanUp();

        assertEquals(2, merged.getEntry().size());
        verify(restTemplate, times(1)).exchange(any(String.class), any(HttpMethod.class), any(HttpEntity.class),
                any(Class.class));
    }

    /**
     * Callers that paginate for themselves (the patient/member list endpoints) already carry their own
     * _count and _getpagesoffset. Striding those would silently fetch everything instead of one page.
     */
    @Test
    void getAllPagesFetchesASinglePageWhenTheCallerAlreadyPinnedTheWindow() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(restApiUtil, TestConstants.FHIR_SERVER_URL, TestConstants.FHIR_SERVER_URL);
        when(restTemplate.exchange(any(String.class), any(HttpMethod.class), any(HttpEntity.class), any(Class.class)))
                .thenReturn(page("pat-1", "pat-2"));

        Bundle merged = restApiUtil.getAllPages("Patient?_count=2&_getpagesoffset=40&active=true");
        TestDataProvider.cleanUp();

        assertEquals(2, merged.getEntry().size());
        verify(restTemplate, times(1)).exchange(any(String.class), any(HttpMethod.class), any(HttpEntity.class),
                any(Class.class));
    }

    /** An empty first page ends the walk, and the server's reported total is carried through. */
    @Test
    void getAllPagesHandlesAnEmptyFirstPage() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(restApiUtil, TestConstants.FHIR_SERVER_URL, TestConstants.FHIR_SERVER_URL);
        when(restTemplate.exchange(any(String.class), any(HttpMethod.class), any(HttpEntity.class), any(Class.class)))
                .thenReturn(page());

        Bundle merged = restApiUtil.getAllPages("Observation?_count=100");
        TestDataProvider.cleanUp();

        assertEquals(0, merged.getEntry().size());
        verify(restTemplate, times(1)).exchange(any(String.class), any(HttpMethod.class), any(HttpEntity.class),
                any(Class.class));
    }

    /**
     * A search with no {@code _count} cannot be strided by offset, so it stays a single request rather
     * than looping. Guards the {@code pageSize <= 0} branch.
     */
    @Test
    void getAllPagesFetchesASinglePageWhenTheUrlCarriesNoCount() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(restApiUtil, TestConstants.FHIR_SERVER_URL, TestConstants.FHIR_SERVER_URL);
        when(restTemplate.exchange(any(String.class), any(HttpMethod.class), any(HttpEntity.class), any(Class.class)))
                .thenReturn(page("obs-1"));

        Bundle merged = restApiUtil.getAllPages("Observation?subject=Patient/1");
        TestDataProvider.cleanUp();

        assertEquals(1, merged.getEntry().size());
        verify(restTemplate, times(1)).exchange(any(String.class), any(HttpMethod.class), any(HttpEntity.class),
                any(Class.class));
    }

    /**
     * Paging must not widen a district-scoped read back to cross-partition: the district segment has to
     * be on the URL of *every* page, not just the first.
     */
    @Test
    void getAllPagesWithDistrictKeepsTheDistrictOnEveryPage() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        ReflectionTestUtils.setField(restApiUtil, "fhirServerUrl", "http://fhirserver:8091/fhir/");
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", true);
        stubPagesByOffset(Map.of(
                0, page("obs-1"),
                1, page()));

        restApiUtil.getAllPages("Observation?_count=1", "52");
        TestDataProvider.cleanUp();

        verify(restTemplate).exchange(
                org.mockito.ArgumentMatchers.eq("http://fhirserver:8091/fhir/52/Observation?_count=1&_getpagesoffset=0"),
                any(HttpMethod.class), any(HttpEntity.class), any(Class.class));
        verify(restTemplate).exchange(
                org.mockito.ArgumentMatchers.eq("http://fhirserver:8091/fhir/52/Observation?_count=1&_getpagesoffset=1"),
                any(HttpMethod.class), any(HttpEntity.class), any(Class.class));
    }

    /**
     * Routes each request to its stubbed page by the {@code _getpagesoffset} in the requested URL, which
     * is what lets a test assert the walk rather than just the first request.
     */
    private void stubPagesByOffset(Map<Integer, ResponseEntity<String>> pagesByOffset) {
        when(restTemplate.exchange(any(String.class), any(HttpMethod.class), any(HttpEntity.class), any(Class.class)))
                .thenAnswer(invocation -> {
                    String url = invocation.getArgument(0);
                    Matcher matcher = OFFSET_PATTERN.matcher(url);
                    int offset = matcher.find() ? Integer.parseInt(matcher.group(1)) : 0;
                    return pagesByOffset.getOrDefault(offset, page());
                });
    }

    /** A FHIR search-set page holding one Observation per given id, with no reported total. */
    private static ResponseEntity<String> page(String... ids) {
        return buildPage(null, ids);
    }

    /** A FHIR search-set page that also reports {@code total}. */
    private static ResponseEntity<String> pageWithTotal(int total, String... ids) {
        return buildPage(total, ids);
    }

    private static ResponseEntity<String> buildPage(Integer total, String... ids) {
        StringBuilder json = new StringBuilder("{\"resourceType\":\"Bundle\",\"type\":\"searchset\"");
        if (total != null) {
            json.append(",\"total\":").append(total);
        }
        json.append(",\"entry\":[");
        for (int i = 0; i < ids.length; i++) {
            if (i > 0) {
                json.append(",");
            }
            json.append("{\"resource\":{\"resourceType\":\"Observation\",\"id\":\"").append(ids[i]).append("\"}}");
        }
        return new ResponseEntity<>(json.append("]}").toString(), HttpStatus.OK);
    }

    private static List<String> idsOf(Bundle bundle) {
        List<String> ids = new ArrayList<>();
        bundle.getEntry().forEach(entry ->
                ids.add(entry.getResource().getIdElement().toUnqualifiedVersionless().getValue()));
        return ids;
    }

    private void usePartitionedServerWithUserDistrict(String districtCode) {
        ReflectionTestUtils.setField(restApiUtil, "fhirServerUrl", "http://fhirserver:8091/fhir/");
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", true);
        if (districtCode != null) {
            UserContextDTO userDto = new UserContextDTO();
            userDto.setDistrictCode(districtCode);
            UserContextHolder.setUserDto(userDto);
        }
    }

    private void stubExchangeResponse(String body) {
        when(restTemplate.exchange(any(String.class), any(HttpMethod.class), any(HttpEntity.class), any(Class.class)))
                .thenReturn(new ResponseEntity<>(body, HttpStatus.OK));
    }

    private void verifyExchange(String expectedUrl, HttpMethod expectedMethod) {
        verify(restTemplate).exchange(org.mockito.ArgumentMatchers.eq(expectedUrl),
                org.mockito.ArgumentMatchers.eq(expectedMethod), any(HttpEntity.class), any(Class.class));
    }

    @Test
    void getReadBaseUrlForCurrentUser_userHasDistrictCode_scopesToItsDistrict() {
        usePartitionedServerWithUserDistrict("52");
        assertEquals("http://fhirserver:8091/fhir/52/", restApiUtil.getReadBaseUrlForCurrentUser());
    }

    @Test
    void getReadBaseUrlForCurrentUser_noUserContext_fallsBackToAllPartitions() {
        usePartitionedServerWithUserDistrict(null);
        assertEquals("http://fhirserver:8091/fhir/_ALL/", restApiUtil.getReadBaseUrlForCurrentUser());
    }

    @Test
    void getReadBaseUrlForCurrentUser_partitionModeDisabled_returnsPlainBaseUrl() {
        ReflectionTestUtils.setField(restApiUtil, "fhirServerUrl", "http://fhirserver:8091/fhir/");
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", false);
        UserContextDTO userDto = new UserContextDTO();
        userDto.setDistrictCode("52");
        UserContextHolder.setUserDto(userDto);
        assertEquals("http://fhirserver:8091/fhir/", restApiUtil.getReadBaseUrlForCurrentUser());
    }

    @Test
    void getEncounterByIdForCurrentUser_scopesRequestUriToUsersDistrict() {
        usePartitionedServerWithUserDistrict("52");
        stubExchangeResponse("{\"resourceType\":\"Encounter\",\"id\":\"7\"}");
        try (var _ = mockCommonUtilHeaders()) {
            assertEquals("7", restApiUtil.getEncounterByIdForCurrentUser("7").getIdElement().getIdPart());
            verifyExchange("http://fhirserver:8091/fhir/52/Encounter/7", HttpMethod.GET);
        }
    }

    @Test
    void getEncounterById_staysCrossPartition() {
        usePartitionedServerWithUserDistrict("52");
        stubExchangeResponse("{\"resourceType\":\"Encounter\",\"id\":\"7\"}");
        try (var _ = mockCommonUtilHeaders()) {
            assertNotNull(restApiUtil.getEncounterById("7"));
            verifyExchange("http://fhirserver:8091/fhir/_ALL/Encounter/7", HttpMethod.GET);
        }
    }

    @Test
    void getObservationByIdForCurrentUser_scopesRequestUriToUsersDistrict() {
        usePartitionedServerWithUserDistrict("52");
        stubExchangeResponse("{\"resourceType\":\"Observation\",\"id\":\"9\"}");
        try (var _ = mockCommonUtilHeaders()) {
            assertEquals("9", restApiUtil.getObservationByIdForCurrentUser("9").getIdElement().getIdPart());
            verifyExchange("http://fhirserver:8091/fhir/52/Observation/9", HttpMethod.GET);
        }
    }

    @Test
    void getObservationById_staysCrossPartition() {
        usePartitionedServerWithUserDistrict("52");
        stubExchangeResponse("{\"resourceType\":\"Observation\",\"id\":\"9\"}");
        try (var _ = mockCommonUtilHeaders()) {
            assertNotNull(restApiUtil.getObservationById("9"));
            verifyExchange("http://fhirserver:8091/fhir/_ALL/Observation/9", HttpMethod.GET);
        }
    }

    @Test
    void getBundleForCurrentUser_postsToUsersDistrict() {
        usePartitionedServerWithUserDistrict("52");
        stubExchangeResponse("{\"resourceType\":\"Bundle\",\"type\":\"batch-response\"}");
        try (var _ = mockCommonUtilHeaders()) {
            assertNotNull(restApiUtil.getBundleForCurrentUser(new Bundle()));
            verifyExchange("http://fhirserver:8091/fhir/52/", HttpMethod.POST);
        }
    }

    @Test
    void getBundle_staysCrossPartition() {
        usePartitionedServerWithUserDistrict("52");
        stubExchangeResponse("{\"resourceType\":\"Bundle\",\"type\":\"batch-response\"}");
        try (var _ = mockCommonUtilHeaders()) {
            assertNotNull(restApiUtil.getBundle(new Bundle()));
            verifyExchange("http://fhirserver:8091/fhir/_ALL/", HttpMethod.POST);
        }
    }

    /**
     * UHIS-3119/3223: concurrent offline-sync consumers upserting the same per-member Observation
     * both compute res_ver = N+1 and the loser gets 409/HAPI-0550. The header below asks
     * fhir-server to resolve that race server-side instead. Asserted on the bundle path, which
     * carries every clinical write.
     */
    @Test
    void constructRequestEntity_sendsRetryOnVersionConflictHeader() {
        try (var _ = mockCommonUtilHeaders()) {
            HttpEntity entity = restApiUtil.constructRequestEntity(new Bundle());

            assertEquals("retry; max-retries=3",
                    entity.getHeaders().getFirst("X-Retry-On-Version-Conflict"));
        }
    }

    /**
     * delete() and other body-less calls never go through constructRequestEntity(Bundle), so the
     * header has to be set on the shared buildHeaders() seam to cover them too.
     */
    @Test
    void constructRequestEntityWithoutBundle_sendsRetryOnVersionConflictHeader() {
        try (var _ = mockCommonUtilHeaders()) {
            HttpEntity entity = restApiUtil.constructRequestEntityWithoutBundle();

            assertEquals("retry; max-retries=3",
                    entity.getHeaders().getFirst("X-Retry-On-Version-Conflict"));
        }
    }

    @Test
    void constructRequestEntity_retryHeaderUsesConfiguredMaxRetries() {
        ReflectionTestUtils.setField(restApiUtil, "versionConflictMaxRetries", 5);
        try (var _ = mockCommonUtilHeaders()) {
            HttpEntity entity = restApiUtil.constructRequestEntity(new Bundle());

            assertEquals("retry; max-retries=5",
                    entity.getHeaders().getFirst("X-Retry-On-Version-Conflict"));
        }
    }

    // ---- SimpleApp synchronisation helpers (UHIS-3461) ------------------------------------------------------------------

    private org.springframework.http.client.ClientHttpRequest rawRequest(int status, String body,
            java.io.ByteArrayOutputStream sent) throws java.io.IOException {
        org.springframework.http.client.ClientHttpRequestFactory factory =
                org.mockito.Mockito.mock(org.springframework.http.client.ClientHttpRequestFactory.class);
        org.springframework.http.client.ClientHttpRequest request =
                org.mockito.Mockito.mock(org.springframework.http.client.ClientHttpRequest.class);
        org.springframework.http.client.ClientHttpResponse response =
                org.mockito.Mockito.mock(org.springframework.http.client.ClientHttpResponse.class);
        HttpHeaders headers = new HttpHeaders();
        when(restTemplate.getRequestFactory()).thenReturn(factory);
        when(factory.createRequest(any(java.net.URI.class), any(HttpMethod.class))).thenReturn(request);
        when(request.getHeaders()).thenReturn(headers);
        when(request.getBody()).thenReturn(sent);
        when(request.execute()).thenReturn(response);
        when(response.getStatusCode()).thenReturn(org.springframework.http.HttpStatusCode.valueOf(status));
        when(response.getBody()).thenReturn(new java.io.ByteArrayInputStream(body.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        return request;
    }

    @Test
    void readRaw_returnsAGoneStatusAsAnAnswer_inTheDistrictsPartition() throws Exception {
        ReflectionTestUtils.setField(restApiUtil, "fhirServerUrl", "http://fhirserver:8091/fhir/");
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", true);
        org.springframework.http.client.ClientHttpRequest request = rawRequest(410, "gone", new java.io.ByteArrayOutputStream());

        try (var _ = mockCommonUtilHeaders()) {
            RestApiUtil.RawResponse response = restApiUtil.readRaw("Patient/600", "49");

            assertEquals(410, response.status());
            assertEquals("gone", response.body());
            org.junit.jupiter.api.Assertions.assertFalse(response.isSuccess());
            org.mockito.Mockito.verify(restTemplate.getRequestFactory())
                    .createRequest(java.net.URI.create("http://fhirserver:8091/fhir/49/Patient/600"), HttpMethod.GET);
            org.junit.jupiter.api.Assertions.assertNotNull(request.getHeaders().getFirst("client"));
        }
    }

    @Test
    void putRaw_writesTheBodyIntoTheTenant_andNeverToAll() throws Exception {
        ReflectionTestUtils.setField(restApiUtil, "fhirServerUrl", "http://fhirserver:8091/fhir");
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", true);
        java.io.ByteArrayOutputStream sent = new java.io.ByteArrayOutputStream();
        rawRequest(200, "{}", sent);

        try (var _ = mockCommonUtilHeaders()) {
            org.junit.jupiter.api.Assertions.assertTrue(restApiUtil.putRaw("Subscription/s1", "DEFAULT", "{\"resourceType\":\"Subscription\"}").isSuccess());
            org.mockito.Mockito.verify(restTemplate.getRequestFactory())
                    .createRequest(java.net.URI.create("http://fhirserver:8091/fhir/DEFAULT/Subscription/s1"), HttpMethod.PUT);
            assertEquals("{\"resourceType\":\"Subscription\"}", sent.toString(java.nio.charset.StandardCharsets.UTF_8));
        }
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> restApiUtil.getWriteBaseUrl("_ALL"));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> restApiUtil.getWriteBaseUrl(" "));
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", false);
        assertEquals("http://fhirserver:8091/fhir/", restApiUtil.getWriteBaseUrl("49"));
    }

    @Test
    void anIoFailureOfARawCall_isAnError_notAnAnswer() throws Exception {
        ReflectionTestUtils.setField(restApiUtil, "fhirServerUrl", "http://fhirserver:8091/fhir/");
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", false);
        org.springframework.http.client.ClientHttpRequest request = rawRequest(200, "{}", new java.io.ByteArrayOutputStream());
        when(request.execute()).thenThrow(new java.io.IOException("connection refused"));

        try (var _ = mockCommonUtilHeaders()) {
            org.junit.jupiter.api.Assertions.assertThrows(java.io.UncheckedIOException.class,
                    () -> restApiUtil.readRaw("Patient/600", null));
        }
    }

    @Test
    void aRawCall_logsOnlyTheMaskedUrl_atDebug_andNeverPutsAQueryValueInAnError() throws Exception {
        ReflectionTestUtils.setField(restApiUtil, "fhirServerUrl", "http://fhirserver:8091/fhir/");
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", false);
        String search = "Patient?telecom=01712345678&name=Rahima";
        org.springframework.http.client.ClientHttpRequest request = rawRequest(200, "{}", new java.io.ByteArrayOutputStream());
        ch.qos.logback.classic.Logger logger = (ch.qos.logback.classic.Logger) LoggerFactory.getLogger(RestApiUtil.class);
        Level previousLevel = logger.getLevel();
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try (var _ = mockCommonUtilHeaders()) {
            logger.setLevel(Level.INFO);
            restApiUtil.readRaw(search, null);
            assertTrue(appender.list.stream().noneMatch(event -> event.getFormattedMessage().contains("[exchangeRaw]")),
                    "nothing at INFO");

            logger.setLevel(Level.DEBUG);
            restApiUtil.readRaw(search, null);
            assertTrue(appender.list.stream().anyMatch(event -> event.getFormattedMessage()
                    .equals("[exchangeRaw] FHIR GET -> http://fhirserver:8091/fhir/Patient?telecom=***&name=***")));
            assertNoneContain(appender.list, "01712345678", "Rahima");

            when(request.execute()).thenThrow(new java.io.IOException("connection refused"));
            java.io.UncheckedIOException failure = org.junit.jupiter.api.Assertions.assertThrows(java.io.UncheckedIOException.class,
                    () -> restApiUtil.readRaw(search, null));
            assertFalse(failure.getMessage().contains("01712345678"), failure.getMessage());
            assertTrue(failure.getMessage().endsWith("Patient?telecom=***&name=***"), failure.getMessage());
        } finally {
            logger.detachAppender(appender);
            logger.setLevel(previousLevel);
        }
    }

    @Test
    void getBatchRequestWithoutSearchCache_sendsNoCache_inTheGivenDistrict_orAcrossPartitions() {
        ReflectionTestUtils.setField(restApiUtil, "fhirServerUrl", "http://fhirserver:8091/fhir/");
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", true);
        when(restTemplate.exchange(any(String.class), any(HttpMethod.class), any(HttpEntity.class), any(Class.class)))
                .thenReturn(new ResponseEntity<>("{\"resourceType\":\"Bundle\",\"entry\":[]}", HttpStatus.OK));

        try (var _ = mockCommonUtilHeaders()) {
            assertNotNull(restApiUtil.getBatchRequestWithoutSearchCache("Condition?_count=1", "49"));
            assertNotNull(restApiUtil.getAllPagesWithoutSearchCache("Condition?_count=1", null));
            org.mockito.ArgumentCaptor<HttpEntity> entity = org.mockito.ArgumentCaptor.forClass(HttpEntity.class);
            org.mockito.Mockito.verify(restTemplate).exchange(
                    org.mockito.ArgumentMatchers.eq("http://fhirserver:8091/fhir/49/Condition?_count=1"),
                    any(HttpMethod.class), entity.capture(), any(Class.class));
            assertEquals("no-cache", entity.getValue().getHeaders().getCacheControl());
            org.mockito.Mockito.verify(restTemplate).exchange(
                    org.mockito.ArgumentMatchers.eq("http://fhirserver:8091/fhir/_ALL/Condition?_count=1&_getpagesoffset=0"),
                    any(HttpMethod.class), any(HttpEntity.class), any(Class.class));
        }
    }
}
