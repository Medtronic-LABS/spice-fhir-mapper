package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import java.util.concurrent.Semaphore;

import ca.uhn.fhir.context.FhirContext;
import org.hl7.fhir.r4.model.Bundle;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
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
    }

    @AfterEach
    void tearDown() {
        UserContextHolder.clear();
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

    @Test
    void constructRequestEntity() {
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
        HttpEntity requestEntity = restApiUtil.constructRequestEntity(new Bundle());
        TestDataProvider.cleanUp();
        assertNotNull(requestEntity);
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

        try (org.mockito.MockedStatic<CommonUtil> commonUtil = mockCommonUtilHeaders()) {
            Bundle response = restApiUtil.getBatchRequestForCurrentUser("Observation?_count=1");
            assertNotNull(response);
            org.mockito.Mockito.verify(restTemplate).exchange(
                    org.mockito.ArgumentMatchers.eq("http://fhirserver:8091/fhir/52/Observation?_count=1"),
                    any(HttpMethod.class), any(HttpEntity.class), any(Class.class));
        }
    }

    @Test
    void getBatchRequestForCurrentUser_noUserContext_fallsBackToAllPartitions() {
        ReflectionTestUtils.setField(restApiUtil, "fhirServerUrl", "http://fhirserver:8091/fhir/");
        ReflectionTestUtils.setField(restApiUtil, "partitionModeEnabled", true);
        ResponseEntity<String> responseEntity = new ResponseEntity<>("{\"resourceType\":\"Bundle\",\"entry\":[]}", HttpStatus.OK);
        when(restTemplate.exchange(any(String.class), any(HttpMethod.class), any(HttpEntity.class), any(Class.class)))
                .thenReturn(responseEntity);

        try (org.mockito.MockedStatic<CommonUtil> commonUtil = mockCommonUtilHeaders()) {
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

        try (org.mockito.MockedStatic<CommonUtil> commonUtil = mockCommonUtilHeaders()) {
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

        try (org.mockito.MockedStatic<CommonUtil> commonUtil = mockCommonUtilHeaders()) {
            Bundle response = restApiUtil.getBatchRequestForCurrentUser("Observation?_count=1");
            assertNotNull(response);
            org.mockito.Mockito.verify(restTemplate).exchange(
                    org.mockito.ArgumentMatchers.eq("http://fhirserver:8091/fhir/27/Observation?_count=1"),
                    any(HttpMethod.class), any(HttpEntity.class), any(Class.class));
        }
    }

}
