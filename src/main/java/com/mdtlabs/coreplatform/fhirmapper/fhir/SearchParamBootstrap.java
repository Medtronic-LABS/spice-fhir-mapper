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

        final String MDT_LABS_IDENTIFIER = "http://mdtlabs.com/";

        String json = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        IParser parser = fhirContext.newJsonParser();
        SearchParameter sp = parser.parseResource(SearchParameter.class, json);
        String code = sp.getCode();
        List<CodeType> base = sp.getBase();

        // Check existing
        if (searchParameterExists(code, base)) {
            Logger.logInfo("SearchParameter already exists:" + code);
            return null;
        }

        // Dynamic URL
        String baseUrl = FhirUtils.getFhirIdentifierUrl();
        sp.setUrl(sp.getUrl().replace(MDT_LABS_IDENTIFIER, baseUrl));
        if (sp.getExpression().contains(MDT_LABS_IDENTIFIER)) {
            sp.setExpression(sp.getExpression().replace(MDT_LABS_IDENTIFIER, baseUrl));
        }
        if (Objects.nonNull(sp.getXpath()) && sp.getXpath().contains(MDT_LABS_IDENTIFIER)) {
            sp.setXpath(sp.getXpath().replace(MDT_LABS_IDENTIFIER, baseUrl));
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