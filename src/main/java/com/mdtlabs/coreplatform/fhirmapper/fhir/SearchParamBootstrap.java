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
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.PropertyPlaceholderHelper;

import com.mdtlabs.coreplatform.commonservice.apiinterface.AuthServiceApiInterface;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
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

    private final RestApiUtil restApiUtil;

    private final FhirUtils fhirUtils;

    private final FhirContext fhirContext = FhirContext.forR4();

    private final AuthServiceApiInterface authServiceApiInterface;

    @Value("${app.jobUserPassword}")
    private String encryptedPassword;

    @Value("${app.jobUserName}")
    private String username;

    @EventListener(ApplicationReadyEvent.class)
    public void init() {
        // Fail fast if the identifier base is missing/blank - otherwise every identifier system is
        // silently corrupted as "null<name>" (e.g. nullvillage-id) and all lookups by identifier
        // return nothing. Better to refuse startup than to write/query broken systems.
        String identifierBase = FhirUtils.getFhirIdentifierUrl();
        if (StringUtil.isBlank(identifierBase) || "null".equalsIgnoreCase(identifierBase)) {
            throw new IllegalStateException("FHIR identifier base URL is not configured ("
                    + FHIR_IDENTIFIER_URL_PROPERTY + " / env HAPI_IDENTIFIER_URL); refusing to start - "
                    + "identifier systems would resolve to 'null<name>'.");
        }
        boolean reindexRequired = false;
        try {
            Resource[] resources =
                    new PathMatchingResourcePatternResolver().getResources("classpath:fhir/searchparams/*.json");
            Logger.logInfo("Found " + resources.length + " SearchParameter files");
            loginJobUser();

            reindexRequired = isReindexRequired(resources, reindexRequired);

            // Trigger reindex only once
            if (reindexRequired) {
                triggerReindexing();
            } else {
                Logger.logInfo("No new SearchParameters created. Reindex not required.");
            }
        } catch (Exception e) {
            Logger.logError("SearchParameter bootstrap failed", e);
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

        String url = fhirUtils.getFhirBaseUrl();


        HttpEntity<Object> requestEntity = restApiUtil.constructRequestEntity(bundle);
        ResponseEntity<FhirResponseDTO> response = restApiUtil.postBatchRequest(url, requestEntity);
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
            HttpEntity<String> entity = restApiUtil.constructRequestEntityWithoutBundle();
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