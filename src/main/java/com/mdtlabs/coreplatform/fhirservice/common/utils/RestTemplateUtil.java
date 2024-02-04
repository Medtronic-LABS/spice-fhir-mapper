package com.mdtlabs.coreplatform.fhirservice.common.utils;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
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
public class RestTemplateUtil {

    @Autowired
    private RestTemplate restTemplate;

    /**
     * Request External API
     *
     * @param url           API URL
     * @param requestEntity Request Details
     * @param resposneType  Response Type
     * @return ResponseEntity
     */
    public ResponseEntity<?> postRequest(String url, HttpEntity requestEntity, Class resposneType) {
        return restTemplate.postForEntity(url, requestEntity, resposneType);
    }

}
