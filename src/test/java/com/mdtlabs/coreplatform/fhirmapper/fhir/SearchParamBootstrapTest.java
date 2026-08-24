package com.mdtlabs.coreplatform.fhirmapper.fhir;

import java.util.List;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.SearchParameter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.ResourceAccessException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.apiinterface.AuthServiceApiInterface;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ContextsDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirBundlePoster;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SearchParamBootstrapTest {

    /**
     * Production code that needs a complete result set calls a {@code getAllPages*} variant, which
     * pages the same FHIR search rather than issuing a different one. Delegating each variant to its
     * unpaged counterpart keeps every URL stub in this class meaningful without having to write it
     * twice, and preserves the district scoping the unpaged call had. Paging itself is covered by
     * {@code RestApiUtilTest}.
     */
    @BeforeEach
    void stubPagedFhirFetch() {
        lenient().doAnswer(invocation -> restApiUtil.getBatchRequest(invocation.getArgument(0)))
                .when(restApiUtil).getAllPages(anyString());
        lenient().doAnswer(invocation -> restApiUtil.getBatchRequestForCurrentUser(invocation.getArgument(0)))
                .when(restApiUtil).getAllPagesForCurrentUser(anyString());
        lenient().doAnswer(invocation -> restApiUtil.getBatchRequest(invocation.getArgument(0),
                        invocation.getArgument(1)))
                .when(restApiUtil).getAllPages(anyString(), any());
    }

    private static final String FHIR_BASE_URL = "http://fhir-test/";
    private static final String JOB_USERNAME = "job-user";
    private static final String JOB_PASSWORD = "encrypted-password";

    @Mock
    private RestApiUtil restApiUtil;

    @Mock
    private FhirUtils fhirUtils;

    @Mock
    private AuthServiceApiInterface authServiceApiInterface;

    @Mock
    private FhirBundlePoster fhirBundlePoster;

    @InjectMocks
    private SearchParamBootstrap searchParamBootstrap;

    // FhirUtils.fhirIdentifierUrl is a global static that FhirIdentifierConstants.BASE_URL freezes
    // into its *_SYSTEM_URL constants on first class-load. These tests deliberately set it to
    // non-null bases, so it must be restored after each test - otherwise the pollution leaks into
    // whichever test class first loads FhirIdentifierConstants, whose stubs assume a null base
    // (e.g. PatientServiceImplTest's "nullunion-id" URLs), and that class fails order-dependently.
    private Object originalFhirIdentifierUrl;

    @BeforeEach
    void setUp() {
        originalFhirIdentifierUrl = ReflectionTestUtils.getField(FhirUtils.class, "fhirIdentifierUrl");
        ReflectionTestUtils.setField(searchParamBootstrap, "username", JOB_USERNAME);
        ReflectionTestUtils.setField(searchParamBootstrap, "encryptedPassword", JOB_PASSWORD);
        // @Value defaults don't apply in unit tests; a single attempt with a negligible delay keeps
        // the pre-retry tests exercising exactly one bootstrap pass. Retry tests override these.
        ReflectionTestUtils.setField(searchParamBootstrap, "maxAttempts", 1);
        ReflectionTestUtils.setField(searchParamBootstrap, "initialRetryDelayMillis", 1L);
        ReflectionTestUtils.setField(FhirUtils.class, "fhirIdentifierUrl", FHIR_BASE_URL);
        when(fhirUtils.getFhirBaseUrl()).thenReturn(FHIR_BASE_URL);
        mockSuccessfulLogin();
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
    }

    @AfterEach
    void cleanUp() {
        ReflectionTestUtils.setField(FhirUtils.class, "fhirIdentifierUrl", originalFhirIdentifierUrl);
        TestDataProvider.cleanUp();
    }

    @Test
    void loginJobUser_setsUserContextWhenAuthorizationHeaderPresent() {
        UserContextDTO userContextDTO = new UserContextDTO();
        userContextDTO.setId(TestConstants.ONE);
        when(authServiceApiInterface.validateToken(anyString(), eq(Constants.JOB_CLIENT), eq(null)))
                .thenReturn(new ContextsDTO(userContextDTO, null));

        searchParamBootstrap.loginJobUser();

        verify(authServiceApiInterface).login(any(LinkedMultiValueMap.class), eq(Constants.JOB_CLIENT));
        verify(authServiceApiInterface).validateToken("Bearer token", Constants.JOB_CLIENT, null);
    }

    @Test
    void loginJobUser_doesNotSetUserContextWhenAuthorizationHeaderAbsent() {
        when(authServiceApiInterface.login(any(LinkedMultiValueMap.class), eq(Constants.JOB_CLIENT)))
                .thenReturn(ResponseEntity.ok(""));

            searchParamBootstrap.loginJobUser();

            verify(authServiceApiInterface, never()).validateToken(anyString(), anyString(), any());
    }

    @Test
    void init_skipsCreationAndReindexWhenAllSearchParametersExist() {
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundleWithAllExistingSearchParameters());

        searchParamBootstrap.init();

        verify(restApiUtil, times(4)).getBatchRequest(anyString());
        verify(fhirBundlePoster, never()).post(any());
        verify(restApiUtil, never()).postBatchRequest(anyString(), any());
        verify(restApiUtil, never()).constructRequestEntityWithoutBundle();
    }

    @Test
    void init_createsSearchParametersAndTriggersReindexWhenMissing() {
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(emptyBundle());
        when(restApiUtil.constructRequestEntityWithoutBundle()).thenReturn(new HttpEntity<>(""));
        when(fhirBundlePoster.post(any(Bundle.class)))
                .thenReturn(new ResponseEntity<>(new FhirResponseDTO(), HttpStatus.OK));
        when(restApiUtil.postBatchRequest(anyString(), any(HttpEntity.class)))
                .thenReturn(new ResponseEntity<>(new FhirResponseDTO(), HttpStatus.OK));

        searchParamBootstrap.init();

        verify(restApiUtil, times(4)).getBatchRequest(anyString());
        verify(fhirBundlePoster, times(4)).post(any(Bundle.class));
        verify(restApiUtil).constructRequestEntityWithoutBundle();
        verify(restApiUtil).postBatchRequest(eq(FHIR_BASE_URL + "$mark-all-resources-for-reindexing"), any(HttpEntity.class));
    }

    @Test
    void init_doesNotTriggerReindexWhenCreationFails() {
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(emptyBundle());
        when(fhirBundlePoster.post(any(Bundle.class))).thenReturn(null);

        searchParamBootstrap.init();

        verify(fhirBundlePoster, times(4)).post(any(Bundle.class));
        verify(restApiUtil, never()).constructRequestEntityWithoutBundle();
    }

    @Test
    void init_handlesExceptionGracefully() {
        when(authServiceApiInterface.login(any(LinkedMultiValueMap.class), eq(Constants.JOB_CLIENT)))
                .thenThrow(new RuntimeException("login failed"));

        searchParamBootstrap.init();

        verify(restApiUtil, never()).getBatchRequest(anyString());
    }

    @Test
    void init_failsFastWhenIdentifierBaseIsBlank() {
        ReflectionTestUtils.setField(FhirUtils.class, "fhirIdentifierUrl", "");

        // A blank identifier base would corrupt every system as "null<name>" (e.g. nullvillage-id),
        // so startup must fail loudly rather than register broken params or serve broken lookups.
        Assertions.assertThrows(IllegalStateException.class, () -> searchParamBootstrap.init());

        verify(restApiUtil, never()).getBatchRequest(anyString());
        verify(restApiUtil, never()).constructRequestEntity(any());
        verify(restApiUtil, never()).postBatchRequest(anyString(), any());
        verify(restApiUtil, never()).constructRequestEntityWithoutBundle();
    }

    @Test
    void init_retriesUntilFhirServerBecomesReachable() {
        ReflectionTestUtils.setField(searchParamBootstrap, "maxAttempts", 5);
        // Attempt 1 hits a fhirserver that is not accepting connections yet; attempt 2 finds all
        // SearchParameters already registered.
        when(restApiUtil.getBatchRequest(anyString()))
                .thenThrow(new ResourceAccessException("Failed to connect to fhirserver:8091"))
                .thenReturn(bundleWithAllExistingSearchParameters());

        searchParamBootstrap.init();

        // 1 failed existence check on attempt 1, then one successful check per SearchParameter
        // file (4) on attempt 2.
        verify(restApiUtil, times(5)).getBatchRequest(anyString());
        verify(restApiUtil, never()).constructRequestEntity(any());
        verify(restApiUtil, never()).postBatchRequest(anyString(), any());
    }

    @Test
    void init_retriesWhenConnectionDropsDuringCreation() {
        ReflectionTestUtils.setField(searchParamBootstrap, "maxAttempts", 5);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(emptyBundle());
        when(restApiUtil.constructRequestEntityWithoutBundle()).thenReturn(new HttpEntity<>(""));
        // The first creation POST fails at the connection level; the whole pass must be retried
        // (not just skipped as a bad file), and the second pass completes with a reindex.
        when(fhirBundlePoster.post(any(Bundle.class)))
                .thenThrow(new ResourceAccessException("Failed to connect to fhirserver:8091"))
                .thenReturn(new ResponseEntity<>(new FhirResponseDTO(), HttpStatus.OK));
        when(restApiUtil.postBatchRequest(anyString(), any(HttpEntity.class)))
                .thenReturn(new ResponseEntity<>(new FhirResponseDTO(), HttpStatus.OK));

        searchParamBootstrap.init();

        // Attempt 1: 1 existence check + 1 failed create. Attempt 2: one check + one create per
        // SearchParameter file (4 each) + reindex.
        verify(restApiUtil, times(5)).getBatchRequest(anyString());
        verify(fhirBundlePoster, times(5)).post(any(Bundle.class));
        verify(restApiUtil).constructRequestEntityWithoutBundle();
        verify(restApiUtil).postBatchRequest(eq(FHIR_BASE_URL + "$mark-all-resources-for-reindexing"), any(HttpEntity.class));
    }

    @Test
    void init_retriesConnectivityFailureWrappedInAnotherException() {
        ReflectionTestUtils.setField(searchParamBootstrap, "maxAttempts", 5);
        when(restApiUtil.getBatchRequest(anyString()))
                .thenThrow(new RuntimeException("wrapper",
                        new ResourceAccessException("Failed to connect to fhirserver:8091")))
                .thenReturn(bundleWithAllExistingSearchParameters());

        searchParamBootstrap.init();

        // 1 failed check on attempt 1, then one successful check per SearchParameter file (4).
        verify(restApiUtil, times(5)).getBatchRequest(anyString());
    }

    @Test
    void init_retriesWhenLoginDependencyIsNotUpYet() {
        ReflectionTestUtils.setField(searchParamBootstrap, "maxAttempts", 5);
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.AUTHORIZATION, "Bearer token");
        when(authServiceApiInterface.login(any(LinkedMultiValueMap.class), eq(Constants.JOB_CLIENT)))
                .thenThrow(new RuntimeException("auth-service not reachable"))
                .thenReturn(ResponseEntity.ok().headers(headers).body(""));
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(bundleWithAllExistingSearchParameters());

        searchParamBootstrap.init();

        verify(authServiceApiInterface, times(2)).login(any(LinkedMultiValueMap.class), eq(Constants.JOB_CLIENT));
        // Login fails on attempt 1 before any check; attempt 2 checks each SearchParameter file (4).
        verify(restApiUtil, times(4)).getBatchRequest(anyString());
    }

    @Test
    void init_givesUpAfterMaxAttemptsWhenFhirServerStaysDown() {
        ReflectionTestUtils.setField(searchParamBootstrap, "maxAttempts", 3);
        when(restApiUtil.getBatchRequest(anyString()))
                .thenThrow(new ResourceAccessException("Failed to connect to fhirserver:8091"));

        // Bounded retry: after the last attempt the failure is logged, not thrown.
        Assertions.assertDoesNotThrow(() -> searchParamBootstrap.init());

        verify(restApiUtil, times(3)).getBatchRequest(anyString());
        verify(restApiUtil, never()).constructRequestEntity(any());
        verify(restApiUtil, never()).constructRequestEntityWithoutBundle();
    }

    @Test
    void init_doesNotRetryOnNonConnectivityFileErrors() {
        ReflectionTestUtils.setField(searchParamBootstrap, "maxAttempts", 3);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(emptyBundle());
        // A non-connectivity failure on a single file keeps today's lenient behavior: log, move on,
        // finish in one pass - no retry loop.
        when(fhirBundlePoster.post(any(Bundle.class)))
                .thenThrow(new IllegalArgumentException("bad payload"));

        searchParamBootstrap.init();

        // Single pass: one check + one create per SearchParameter file (4 each).
        verify(restApiUtil, times(4)).getBatchRequest(anyString());
        verify(fhirBundlePoster, times(4)).post(any(Bundle.class));
        verify(restApiUtil, never()).constructRequestEntityWithoutBundle();
    }

    @Test
    void init_failsFastWhenIdentifierBaseIsLiterallyNull() {
        ReflectionTestUtils.setField(FhirUtils.class, "fhirIdentifierUrl", "null");

        Assertions.assertThrows(IllegalStateException.class, () -> searchParamBootstrap.init());

        verify(restApiUtil, never()).getBatchRequest(anyString());
    }

    @Test
    void init_resolvesIdentifierPlaceholderWithEnvironmentSpecificBase() {
        String bracBase = "http://uhis.brac.net/";
        ReflectionTestUtils.setField(FhirUtils.class, "fhirIdentifierUrl", bracBase);
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(emptyBundle());
        when(restApiUtil.constructRequestEntityWithoutBundle()).thenReturn(new HttpEntity<>(""));
        when(fhirBundlePoster.post(any(Bundle.class)))
                .thenReturn(new ResponseEntity<>(new FhirResponseDTO(), HttpStatus.OK));
        when(restApiUtil.postBatchRequest(anyString(), any(HttpEntity.class)))
                .thenReturn(new ResponseEntity<>(new FhirResponseDTO(), HttpStatus.OK));

        searchParamBootstrap.init();

        ArgumentCaptor<Bundle> bundleCaptor = ArgumentCaptor.forClass(Bundle.class);
        verify(fhirBundlePoster, times(4)).post(bundleCaptor.capture());
        List<SearchParameter> created = bundleCaptor.getAllValues().stream()
                .map(bundle -> (SearchParameter) bundle.getEntryFirstRep().getResource())
                .toList();

        // Every rewritten field uses the env base; the disguised mdtlabs.com placeholder is gone.
        for (SearchParameter sp : created) {
            Assertions.assertTrue(sp.getUrl().startsWith(bracBase), "url should use env base: " + sp.getUrl());
            Assertions.assertFalse(sp.getUrl().contains("mdtlabs.com"));
            Assertions.assertFalse(sp.getExpression().contains("mdtlabs.com"));
            Assertions.assertFalse(sp.getExpression().contains("${"), "placeholder must be resolved");
        }

        SearchParameter patientNationalId = created.stream()
                .filter(sp -> "national-id-search".equals(sp.getCode())
                        && "Patient".equals(sp.getBase().getFirst().getCode()))
                .findFirst().orElseThrow();
        Assertions.assertEquals(
                "Patient.identifier.where(system='" + bracBase + "national-id').value",
                patientNationalId.getExpression());
    }

    private void mockSuccessfulLogin() {
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.AUTHORIZATION, "Bearer token");
        when(authServiceApiInterface.login(any(LinkedMultiValueMap.class), eq(Constants.JOB_CLIENT)))
                .thenReturn(ResponseEntity.ok().headers(headers).body(""));
        when(authServiceApiInterface.validateToken(anyString(), eq(Constants.JOB_CLIENT), eq(null)))
                .thenReturn(new ContextsDTO(new UserContextDTO(), null));
    }

    private Bundle emptyBundle() {
        return new Bundle();
    }

    private Bundle bundleWithAllExistingSearchParameters() {
        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(searchParameter("national-id-search", "Patient"));
        bundle.addEntry().setResource(searchParameter("national-id-search", "RelatedPerson"));
        bundle.addEntry().setResource(searchParameter("enrollment-at", "Patient"));
        bundle.addEntry().setResource(searchParameter("active-diagnosis", "Condition"));
        return bundle;
    }

    private SearchParameter searchParameter(String code, String base) {
        SearchParameter searchParameter = new SearchParameter();
        searchParameter.setCode(code);
        searchParameter.addBase(base);
        return searchParameter;
    }
}
