package com.mdtlabs.coreplatform.fhirmapper;

import feign.Request;
import feign.RequestInterceptor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.InternalAssertionContextHolder;

/**
 * Configuration class for Feign client settings.
 * <p>
 * This class provides configuration for Feign clients used in the application, specifically setting
 * custom timeout values for connections and read operations. These timeout values are configurable
 * via application properties, allowing for flexibility across different environments.
 * </p>
 *
 * @author Praveen Created on 13th May 2024
 */
@Configuration
public class FeignConfig {

    @Value("${app.connectionTimeOut:30000}")
    private Integer connectionTimeOut;

    @Value("${app.readTimeOut:30000}")
    private Integer readTimeOut;

    /**
     * Provides custom configuration for Feign client request options.
     * <p>
     * This bean method configures the Feign client request options, setting the connection and read timeouts
     * to the values specified in the application properties or their default values.
     * </p>
     *
     * @return Request.Options object configured with custom timeout settings.
     */
    @Bean
    public Request.Options requestOptions() {
        return new Request.Options(connectionTimeOut, readTimeOut); // Connect and read timeout in milliseconds
    }

    /**
     * Attaches {@link Constants#HEADER_INTERNAL_ASSERTION} - when {@link InternalAssertionContextHolder}
     * has been set for the current thread - onto this outbound Feign call, so fhirserver and
     * cql-service can authenticate the request via {@code AuthenticationFilter}'s internal-assertion
     * fast path instead of round-tripping to auth-service for a full token validation on every
     * parallel call.
     */
    @Bean
    public RequestInterceptor internalAssertionHeaderInterceptor() {
        return requestTemplate -> {
            String internalAssertion = InternalAssertionContextHolder.get();
            if (StringUtils.isNotBlank(internalAssertion)) {
                requestTemplate.header(Constants.HEADER_INTERNAL_ASSERTION, internalAssertion);
            }
        };
    }
}