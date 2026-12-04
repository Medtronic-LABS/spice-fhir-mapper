package com.mdtlabs.coreplatform.fhirmapper.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Binds the {@code fhir.client.*} properties in {@code application.yml} (backed by
 * {@code FHIR_CLIENT_MAX_CONCURRENT_REQUESTS} / {@code FHIR_CLIENT_ACQUIRE_TIMEOUT_MS} /
 * {@code FHIR_CLIENT_IDLE_EVICT_SECONDS}).
 * <p>
 * {@code max-concurrent-requests} sizes both {@code RestApiUtil}'s in-flight semaphore and
 * HAPI's {@code RestfulClientFactory} pool (see {@code FhirContextConfig}). The matching
 * RestTemplate HttpClient 5 pool is sized via {@code app.http.pool.*}, which fhir-mapper's
 * {@code application.yml} wires to the same env vars so the three layers stay aligned.
 * </p>
 */
@Configuration
@ConfigurationProperties(prefix = "fhir.client")
public class FhirClientProperties {

    /** Max number of outbound FHIR HTTP calls allowed in flight at once. */
    private int maxConcurrentRequests = 80;

    /** How long a call waits to acquire a permit before giving up. */
    private long acquireTimeoutMs = 30000;

    /**
     * Idle HTTP connection eviction window (seconds). Bound for documentation / future use;
     * RestTemplate reads the same value via {@code app.http.pool.idle-evict-seconds}.
     */
    private int idleEvictSeconds = 30;

    /** FHIR GETs at least this slow are logged at INFO; faster ones only at DEBUG (UHIS-3149). */
    private long slowGetMs = 2000;

    public long getSlowGetMs() {
        return slowGetMs;
    }

    public void setSlowGetMs(long slowGetMs) {
        this.slowGetMs = slowGetMs;
    }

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

    public int getIdleEvictSeconds() {
        return idleEvictSeconds;
    }

    public void setIdleEvictSeconds(int idleEvictSeconds) {
        this.idleEvictSeconds = idleEvictSeconds;
    }
}
