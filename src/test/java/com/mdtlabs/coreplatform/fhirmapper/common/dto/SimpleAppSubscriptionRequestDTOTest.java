package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.List;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The JSON simple-app-service exchanges with {@code /simpleapp-sync}: camel case, instants as ISO-8601 strings. */
class SimpleAppSubscriptionRequestDTOTest {

    @Test
    void itRoundTripsAsTheContractsJson() throws Exception {
        ObjectMapper objectMapper = JsonMapper.builder().disable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS).build();
        SimpleAppSubscriptionRequestDTO value = new SimpleAppSubscriptionRequestDTO(0, "simpleapp-0-condition", "Condition?", "http://h/0", "application/fhir+json", List.of("X: y"), "r");

        String json = objectMapper.writeValueAsString(value);

        assertTrue(json.contains("\"endpoint\":\"http://h/0\""), json);
        assertEquals(value, objectMapper.readValue(json, SimpleAppSubscriptionRequestDTO.class));
    }
}
