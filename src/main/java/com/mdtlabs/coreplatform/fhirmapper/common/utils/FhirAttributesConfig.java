package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Pushes the per-phase rollout flags of UHIS-2960 into the static {@link FhirAttributes} helper.
 * Reads always handle both shapes; these flags only switch where new writes go.
 */
@Component
public class FhirAttributesConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger(FhirAttributesConfig.class);

    public FhirAttributesConfig(@Value("${app.fhir-attributes.phase1-enabled:false}") boolean phase1Enabled) {
        FhirAttributes.setPhase1Enabled(phase1Enabled);
        LOGGER.info("FHIR attributes: phase1 extension writes enabled = {}", phase1Enabled);
    }
}
