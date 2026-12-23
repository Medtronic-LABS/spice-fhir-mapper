package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.time.Instant;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The JSON simple-app-service exchanges with {@code /simpleapp-sync}: camel case, instants as ISO-8601 strings. */
class SimpleAppResourceDTOTest {

    @Test
    void itRoundTripsAsTheContractsJson() throws Exception {
        ObjectMapper objectMapper = JsonMapper.builder().disable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS).build();
        SimpleAppResourceDTO value = new SimpleAppResourceDTO("FOUND", 3L, Instant.parse("2026-12-03T08:00:00Z"), null, "{}");

        String json = objectMapper.writeValueAsString(value);

        assertTrue(json.contains("\"status\":\"FOUND\""), json);
        assertEquals(value, objectMapper.readValue(json, SimpleAppResourceDTO.class));
    }
}
