package com.mdtlabs.coreplatform.fhirmapper.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Binds the {@code fhir.client.*} properties in {@code application.yml} (backed by
 * {@code FHIR_CLIENT_MAX_CONCURRENT_REQUESTS} / {@code FHIR_CLIENT_ACQUIRE_TIMEOUT_MS}).
 * <p>
 * These properties existed in configuration with comments describing an in-flight concurrency
 * limiter ("See RestApiUtil.inFlightLimiter") that was never actually implemented — this class
 * and the semaphore in {@code RestApiUtil} are that implementation. Only the two properties the
 * limiter uses are bound here; {@code idle-evict-seconds} and {@code retry.*} remain unbound
 * until something consumes them.
 * </p>
 */
@Configuration
@ConfigurationProperties(prefix = "fhir.client")
public class FhirClientProperties {

    /** Max number of outbound FHIR HTTP calls allowed in flight at once. */
    private int maxConcurrentRequests = 80;

    /** How long a call waits to acquire a permit before giving up. */
    private long acquireTimeoutMs = 30000;

    public int getMaxConcurrentRequests() {
        return maxConcurrentRequests;
    }

    public void setMaxConcurrentRequests(int maxConcurrentRequests) {
        this.maxConcurrentRequests = maxConcurrentRequests;
    }

    public long getAcquireTimeoutMs() {
        return acquireTimeoutMs;
    }

    public void setAcquireTimeoutMs(long acquireTimeoutMs) {
        this.acquireTimeoutMs = acquireTimeoutMs;
    }
}
