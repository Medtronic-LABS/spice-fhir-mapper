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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.apiinterface.AuthServiceApiInterface;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ContextsDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.TestDataProvider;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SearchParamBootstrapTest {

    private static final String FHIR_BASE_URL = "http://fhir-test/";
    private static final String JOB_USERNAME = "job-user";
    private static final String JOB_PASSWORD = "encrypted-password";

    @Mock
    private RestApiUtil restApiUtil;

    @Mock
    private FhirUtils fhirUtils;

    @Mock
    private AuthServiceApiInterface authServiceApiInterface;

    @InjectMocks
    private SearchParamBootstrap searchParamBootstrap;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(searchParamBootstrap, "username", JOB_USERNAME);
        ReflectionTestUtils.setField(searchParamBootstrap, "encryptedPassword", JOB_PASSWORD);
        ReflectionTestUtils.setField(FhirUtils.class, "fhirIdentifierUrl", FHIR_BASE_URL);
        when(fhirUtils.getFhirBaseUrl()).thenReturn(FHIR_BASE_URL);
        mockSuccessfulLogin();
        TestDataProvider.init();
        TestDataProvider.getStaticMock();
    }

    @AfterEach
    void cleanUp() {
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
        verify(restApiUtil, never()).constructRequestEntity(any());
        verify(restApiUtil, never()).postBatchRequest(anyString(), any());
        verify(restApiUtil, never()).constructRequestEntityWithoutBundle();
    }

    @Test
    void init_createsSearchParametersAndTriggersReindexWhenMissing() {
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(emptyBundle());
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(new Bundle()));
        when(restApiUtil.constructRequestEntityWithoutBundle()).thenReturn(new HttpEntity<>(""));
        when(restApiUtil.postBatchRequest(anyString(), any(HttpEntity.class)))
                .thenReturn(new ResponseEntity<>(new FhirResponseDTO(), HttpStatus.OK));

        searchParamBootstrap.init();

        verify(restApiUtil, times(4)).getBatchRequest(anyString());
        verify(restApiUtil, times(4)).constructRequestEntity(any(Bundle.class));
        verify(restApiUtil, times(5)).postBatchRequest(anyString(), any(HttpEntity.class));
        verify(restApiUtil).constructRequestEntityWithoutBundle();
        verify(restApiUtil).postBatchRequest(eq(FHIR_BASE_URL + "$mark-all-resources-for-reindexing"), any(HttpEntity.class));
    }

    @Test
    void init_doesNotTriggerReindexWhenCreationFails() {
        when(restApiUtil.getBatchRequest(anyString())).thenReturn(emptyBundle());
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(new Bundle()));
        when(restApiUtil.postBatchRequest(anyString(), any(HttpEntity.class))).thenReturn(null);

        searchParamBootstrap.init();

        verify(restApiUtil, times(4)).constructRequestEntity(any(Bundle.class));
        verify(restApiUtil, times(4)).postBatchRequest(anyString(), any(HttpEntity.class));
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
        when(restApiUtil.constructRequestEntity(any(Bundle.class))).thenReturn(new HttpEntity<>(new Bundle()));
        when(restApiUtil.constructRequestEntityWithoutBundle()).thenReturn(new HttpEntity<>(""));
        when(restApiUtil.postBatchRequest(anyString(), any(HttpEntity.class)))
                .thenReturn(new ResponseEntity<>(new FhirResponseDTO(), HttpStatus.OK));

        searchParamBootstrap.init();

        ArgumentCaptor<Bundle> bundleCaptor = ArgumentCaptor.forClass(Bundle.class);
        verify(restApiUtil, times(4)).constructRequestEntity(bundleCaptor.capture());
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
