package com.mdtlabs.coreplatform.fhirmapper;

import java.util.Properties;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.rest.client.api.IRestfulClientFactory;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;

import com.mdtlabs.coreplatform.fhirmapper.common.config.FhirClientProperties;

/**
 * Verifies {@code fhir.client.*} YAML keys bind into {@link FhirClientProperties}
 * and that {@link FhirContextConfig} applies {@code max-concurrent-requests} to
 * HAPI's client connection pool at context startup.
 */
class FhirContextConfigTest {

    private static final int BOUND_POOL_SIZE = 42;
    private static final long BOUND_ACQUIRE_TIMEOUT_MS = 15000L;
    private static final int BOUND_IDLE_EVICT_SECONDS = 10;

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(PooledClientTestConfig.class)
            .withPropertyValues(
                    "fhir.client.max-concurrent-requests=" + BOUND_POOL_SIZE,
                    "fhir.client.acquire-timeout-ms=" + BOUND_ACQUIRE_TIMEOUT_MS,
                    "fhir.client.idle-evict-seconds=" + BOUND_IDLE_EVICT_SECONDS);

    @Test
    void applicationYmlDeclaresPooledClientKeysWithEnvDefaults() {
        YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new ClassPathResource("application.yml"));
        Properties properties = yaml.getObject();

        Assertions.assertNotNull(properties);
        Assertions.assertEquals("${FHIR_CLIENT_MAX_CONCURRENT_REQUESTS:80}",
                properties.getProperty("fhir.client.max-concurrent-requests"));
        Assertions.assertEquals("${FHIR_CLIENT_ACQUIRE_TIMEOUT_MS:30000}",
                properties.getProperty("fhir.client.acquire-timeout-ms"));
        Assertions.assertEquals("${FHIR_CLIENT_IDLE_EVICT_SECONDS:30}",
                properties.getProperty("fhir.client.idle-evict-seconds"));
        Assertions.assertEquals("${FHIR_CLIENT_MAX_CONCURRENT_REQUESTS:80}",
                properties.getProperty("app.http.pool.max-total"));
        Assertions.assertEquals("${FHIR_CLIENT_MAX_CONCURRENT_REQUESTS:80}",
                properties.getProperty("app.http.pool.max-per-route"));
        Assertions.assertEquals("${FHIR_CLIENT_IDLE_EVICT_SECONDS:30}",
                properties.getProperty("app.http.pool.idle-evict-seconds"));
    }

    @Test
    void bindsKebabCasePropertiesAndSizesHapiClientPool() {
        contextRunner.run(context -> {
            Throwable failure = context.getStartupFailure();
            Assertions.assertNull(failure, failure == null ? null : failure.toString());

            FhirClientProperties properties = context.getBean(FhirClientProperties.class);
            Assertions.assertEquals(BOUND_POOL_SIZE, properties.getMaxConcurrentRequests());
            Assertions.assertEquals(BOUND_ACQUIRE_TIMEOUT_MS, properties.getAcquireTimeoutMs());
            Assertions.assertEquals(BOUND_IDLE_EVICT_SECONDS, properties.getIdleEvictSeconds());

            FhirContext fhirContext = context.getBean(FhirContext.class);
            IRestfulClientFactory clientFactory = fhirContext.getRestfulClientFactory();
            Assertions.assertEquals(BOUND_POOL_SIZE, clientFactory.getPoolMaxTotal());
            Assertions.assertEquals(BOUND_POOL_SIZE, clientFactory.getPoolMaxPerRoute());
        });
    }

    @Configuration
    @EnableConfigurationProperties(FhirClientProperties.class)
    @Import(FhirContextConfig.class)
    static class PooledClientTestConfig {
    }
}
