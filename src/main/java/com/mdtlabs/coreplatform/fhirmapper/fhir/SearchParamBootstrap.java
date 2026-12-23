package com.mdtlabs.coreplatform.fhirmapper.fhir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.parser.IParser;
import lombok.RequiredArgsConstructor;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeType;
import org.hl7.fhir.r4.model.SearchParameter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.PropertyPlaceholderHelper;

import com.mdtlabs.coreplatform.commonservice.apiinterface.AuthServiceApiInterface;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirBundlePoster;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.FhirUtils;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.RestApiUtil;

@Component
@RequiredArgsConstructor
public class SearchParamBootstrap {

    /**
     * Config property holding the environment-specific FHIR identifier base (backed by the
     * HAPI_IDENTIFIER_URL env var). Search-param templates reference it as a ${...} placeholder.
     */
    private static final String FHIR_IDENTIFIER_URL_PROPERTY = "app.fhir-identifier-url";

    private static final PropertyPlaceholderHelper PLACEHOLDER_HELPER =
            new PropertyPlaceholderHelper("${", "}");

    private static final long MAX_RETRY_DELAY_MILLIS = 30_000L;

    private final RestApiUtil restApiUtil;

    private final FhirUtils fhirUtils;

    private final FhirBundlePoster fhirBundlePoster;

    private final FhirContext fhirContext = FhirContext.forR4();

    private final AuthServiceApiInterface authServiceApiInterface;

    @Value("${app.jobUserPassword}")
    private String encryptedPassword;

    @Value("${app.jobUserName}")
    private String username;

    @Value("${app.search-param-bootstrap.max-attempts:10}")
    private int maxAttempts;

    @Value("${app.search-param-bootstrap.initial-retry-delay-millis:2000}")
    private long initialRetryDelayMillis;

    @EventListener(ApplicationReadyEvent.class)
    public void init() {
        // Fail fast if the identifier base is missing/blank - otherwise every identifier system is
        // silently corrupted as "null<name>" (e.g. nullvillage-id) and all lookups by identifier
        // return nothing. Better to refuse startup than to write/query broken systems. This is a
        // config error, so it stays outside the retry loop - retrying can never fix it.
        String identifierBase = FhirUtils.getFhirIdentifierUrl();
        if (StringUtil.isBlank(identifierBase) || "null".equalsIgnoreCase(identifierBase)) {
            throw new IllegalStateException("FHIR identifier base URL is not configured ("
                    + FHIR_IDENTIFIER_URL_PROPERTY + " / env HAPI_IDENTIFIER_URL); refusing to start - "
                    + "identifier systems would resolve to 'null<name>'.");
        }
        // fhir-mapper often comes up before fhirserver (or auth-service) is ready to accept
        // connections, and a bootstrap that fails then would leave custom SearchParameters like
        // national-id-search unregistered until a manual restart. Retry the whole bootstrap with
        // bounded exponential backoff so a slow dependency only delays registration instead of
        // silently skipping it. Re-running is safe: existing params are detected and skipped.
        long delay = initialRetryDelayMillis;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                bootstrapSearchParameters();
                return;
            } catch (Exception e) {
                if (attempt == maxAttempts) {
                    Logger.logError("SearchParameter bootstrap failed after " + maxAttempts
                            + " attempts; custom SearchParameters may be unregistered until fhir-mapper"
                            + " is restarted", e);
                    return;
                }
                Logger.logError("SearchParameter bootstrap attempt " + attempt + "/" + maxAttempts
                        + " failed; retrying in " + delay + " ms", e);
                if (!sleepBeforeRetry(delay)) {
                    return;
                }
                delay = Math.min(delay * 2, MAX_RETRY_DELAY_MILLIS);
            }
        }
    }

    /**
     * Runs one full bootstrap pass: login, register missing SearchParameters, reindex if needed.
     * Throws on failures that should abort the pass (so the caller can retry).
     */
    private void bootstrapSearchParameters() throws IOException {
        Resource[] resources =
                new PathMatchingResourcePatternResolver().getResources("classpath:fhir/searchparams/*.json");
        Logger.logInfo("Found " + resources.length + " SearchParameter files");
        loginJobUser();

        boolean reindexRequired = isReindexRequired(resources, false);

        // Trigger reindex only once
        if (reindexRequired) {
            triggerReindexing();
        } else {
            Logger.logInfo("No new SearchParameters created. Reindex not required.");
        }
    }

    /**
     * Waits between bootstrap attempts.
     *
     * @return false if the wait was interrupted (e.g. shutdown), in which case retrying must stop.
     */
    private boolean sleepBeforeRetry(long delayMillis) {
        try {
            Thread.sleep(delayMillis);
            return true;
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            Logger.logError("SearchParameter bootstrap retry interrupted; giving up", interrupted);
            return false;
        }
    }

    /**
     * Rethrows connection-level failures (e.g. fhirserver not accepting connections yet) so they
     * abort the current bootstrap pass and reach the retry loop, instead of being swallowed by the
     * per-file/per-check handlers that exist for bad data in a single SearchParameter.
     */
    private static void rethrowIfConnectivityFailure(Exception e) {
        for (Throwable cause = e; Objects.nonNull(cause); cause = cause.getCause()) {
            if (cause instanceof ResourceAccessException resourceAccessException) {
                throw resourceAccessException;
            }
        }
    }

    /**
     * Process the search parameter creation.
     * @param resources search parameter.
     * @param reindexRequired reindexing tag.
     * @return true if search param created
     */
    private boolean isReindexRequired(Resource[] resources, boolean reindexRequired) {
        for (Resource resource : resources) {
            try {
                String created = processSearchParameter(resource);
                if (Objects.nonNull(created)) {
                    reindexRequired = true;
                }
            } catch (Exception e) {
                rethrowIfConnectivityFailure(e);
                Logger.logError("Failed processing file: " + resource.getFilename(), e);
            }
        }
        return reindexRequired;
    }

    /**
     * Process single SearchParameter JSON
     */
    private String processSearchParameter(Resource resource) throws IOException {

        // Search-param templates carry the ${app.fhir-identifier-url} placeholder for the identifier
        // base so they line up with the system URLs resources are actually stored under (see
        // FhirIdentifierConstants). Resolve it from the same source the rest of the app uses, and
        // refuse to run with a blank base, which would otherwise silently strip the identifier system.
        String baseUrl = FhirUtils.getFhirIdentifierUrl();
        if (StringUtil.isBlank(baseUrl)) {
            throw new IllegalStateException("Property '" + FHIR_IDENTIFIER_URL_PROPERTY
                    + "' (env HAPI_IDENTIFIER_URL) is not set; refusing to bootstrap SearchParameters"
                    + " with a blank identifier base");
        }

        String json = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        // Resolve placeholders on the raw document so every field (url, expression, xpath, ...) is
        // rewritten uniformly. Unknown placeholders resolve to null, which makes the helper throw -
        // a deliberate fail-fast against typos in the templates.
        json = PLACEHOLDER_HELPER.replacePlaceholders(json, placeholderName ->
                FHIR_IDENTIFIER_URL_PROPERTY.equals(placeholderName) ? baseUrl : null);

        IParser parser = fhirContext.newJsonParser();
        SearchParameter sp = parser.parseResource(SearchParameter.class, json);
        String code = sp.getCode();
        List<CodeType> base = sp.getBase();

        // Check existing
        if (searchParameterExists(code, base)) {
            Logger.logInfo("SearchParameter already exists:" + code);
            return null;
        }

        Logger.logInfo("Creating SearchParameter: " + code);

        // Create batch bundle
        Bundle bundle = new Bundle();

        bundle.setType(Bundle.BundleType.BATCH);
        bundle.addEntry()
                .setResource(sp)
                .getRequest()
                .setMethod(Bundle.HTTPVerb.POST)
                .setUrl("SearchParameter");

        ResponseEntity<FhirResponseDTO> response = fhirBundlePoster.post(bundle);
        if (Objects.nonNull(response)) {
            Logger.logInfo("Successfully created SearchParameter: " + code);
            return sp.getBase().stream().map(CodeType::getCode).toList().getFirst();
        } else {
            Logger.logInfo("Failed to create SearchParameter: " + code);
            return null;
        }
    }

    /**
     * Check whether SearchParameter exists
     */
    private boolean searchParameterExists(String code, List<CodeType> bases) {
        try {
            String url = "SearchParameter?code=" + code;
            // Intentionally cross-district (UHIS-2180 follow-up): SearchParameter (also runs at startup with no user context) is master data, and fhir-server pins reads of
            // it to the DEFAULT partition regardless of the tenant segment (SharedTypeDefaultPartitionInterceptor), so
            // scoping this read to a district would change nothing.
            Bundle response = restApiUtil.getBatchRequest(url);
            if (Objects.isNull(response) || response.getEntry().isEmpty()) {
                return false;
            }

            // Iterate existing SearchParameters
            for (Bundle.BundleEntryComponent entry : response.getEntry()) {
                if (!(entry.getResource() instanceof SearchParameter existingSp)) {
                    continue;
                }
                // Compare bases
                for (CodeType existingBase : existingSp.getBase()) {
                    for (CodeType incomingBase : bases) {
                        if (Objects.equals(existingBase.getCode(), incomingBase.getCode())) {
                            Logger.logInfo("SearchParameter already exists for code=" + code + " and base=" +
                                    incomingBase.getCode());
                            return true;
                        }
                    }
                }
            }
            return false;
        } catch (Exception e) {
            rethrowIfConnectivityFailure(e);
            Logger.logError("Error checking SearchParameter existence: " + code, e);
            return false;
        }
    }

    /**
     * Trigger HAPI reindexing
     */
    private void triggerReindexing() {
        try {
            String reindexUrl = StringUtil.concatString(fhirUtils.getFhirBaseUrl(),
                    "$mark-all-resources-for-reindexing");
            // HAPI 9 rejects an empty body sent with a FHIR content type (HAPI-1857); an empty Parameters is valid on every version
            HttpEntity<String> entity = new HttpEntity<>("{\"resourceType\":\"Parameters\"}",
                    restApiUtil.constructRequestEntityWithoutBundle().getHeaders());
            restApiUtil.postBatchRequest(reindexUrl, entity);
            Logger.logInfo("Reindexing triggered successfully");
        } catch (Exception e) {
            Logger.logError("Failed to trigger reindexing", e);
        }
    }

    /**
     * Constructing session api call from feignClient.
     *
     * @return - List of headers from header-Authorization
     */
    public void loginJobUser() {
        MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
        formData.add(com.mdtlabs.coreplatform.commonservice.common.Constants.USERNAME, username);
        formData.add(com.mdtlabs.coreplatform.commonservice.common.Constants.PASSWORD, encryptedPassword);
        List<String> headers = authServiceApiInterface.login(formData, Constants.JOB_CLIENT)
                .getHeaders()
                .get(HttpHeaders.AUTHORIZATION);
        if (Objects.nonNull(headers)) {
            UserContextHolder.setUserDto(authServiceApiInterface.validateToken(headers.getFirst(), Constants.JOB_CLIENT,
                    null).getUserDetail());
        }
    }

}