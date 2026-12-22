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

    FhirAttributesConfig(@Value("${app.fhir-attributes.phase1-enabled:false}") boolean phase1Enabled,
            @Value("${app.fhir-attributes.phase2-enabled:false}") boolean phase2Enabled) {
        FhirAttributes.setPhase1Enabled(phase1Enabled);
        FhirAttributes.setPhase2Enabled(phase2Enabled);
        LOGGER.info("FHIR attributes: extension writes enabled phase1 = {}, phase2 = {}", phase1Enabled,
                phase2Enabled);
    }
}
