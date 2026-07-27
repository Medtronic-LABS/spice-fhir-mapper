package com.mdtlabs.coreplatform.fhirmapper;

import ca.uhn.fhir.context.FhirContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration class providing a single shared {@link FhirContext}.
 * <p>
 * {@code FhirContext.forR4()} reflectively builds the entire R4 model and is documented by HAPI
 * as expensive to construct — it is meant to be created once and reused for the life of the JVM,
 * not rebuilt per request. This bean is thread-safe for parsing/encoding and is injected wherever
 * a {@link FhirContext} is needed instead of each call site constructing its own.
 * </p>
 */
@Configuration
public class FhirContextConfig {

    @Bean
    public FhirContext fhirContext() {
        return FhirContext.forR4();
    }
}
