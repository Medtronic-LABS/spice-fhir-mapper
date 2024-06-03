package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.parser.IParser;
import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.commonservice.common.util.StringUtil;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.FhirResponseDTO;
import org.hl7.fhir.r4.model.Bundle;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * <p>
 * Common utils for common operations.
 * </p>
 *
 * @author Nandhakumar Karthikeyan created on Feb 05, 2024
 */
@Component
public class RestApiUtil {

    @Autowired
    private RestTemplate restTemplate;

    @Value("${app.fhir-server-url}")
    private String fhirServerUrl;

    /**
     * Request External API
     *
     * @param url           API URL
     * @param requestEntity Request Details
     * @return ResponseEntity
     */
    public ResponseEntity<FhirResponseDTO> postBatchRequest(String url, HttpEntity requestEntity) {
        return restTemplate.postForEntity(url, requestEntity, FhirResponseDTO.class);
    }

    /**
     * Request External API
     *
     * @param url  API URL
     * @return ResponseEntity
     */
    public Bundle getBatchRequest(String url) {
        HttpEntity<String> res = restTemplate.exchange(StringUtil.concatString(fhirServerUrl, url), HttpMethod.GET, constructRequestEntityWithoutBundle(),
                String.class);
        FhirContext ctx = FhirContext.forR4();
        // Parse the JSON string
        return ctx.newJsonParser().parseResource(Bundle.class, res.getBody());
    }

    /**
     * Construct HttpEntity for request
     *
     * @return HttpEntity Objects
     */
    public HttpEntity constructRequestEntityWithoutBundle() {
        HttpHeaders headers = new HttpHeaders();
        headers.set(Constants.CLIENT, CommonUtil.getClient());
        headers.set(Constants.AUTHORIZATION, CommonUtil.getAuthToken());
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>(headers);
    }

    /**
     * Construct HttpEntity for request
     *
     * @param bundle Bundle Object
     * @return HttpEntity Objects
     */
    public HttpEntity constructRequestEntity(Bundle bundle) {
        FhirContext fhirContext = FhirContext.forR4();
        IParser parser = fhirContext.newJsonParser();
        String bundleDto = parser.encodeResourceToString(bundle);
        HttpHeaders headers = new HttpHeaders();
        headers.set(Constants.CLIENT, CommonUtil.getClient());
        headers.set(Constants.AUTHORIZATION, CommonUtil.getAuthToken());
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>(bundleDto, headers);
    }

}
