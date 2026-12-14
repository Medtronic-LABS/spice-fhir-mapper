package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.time.Instant;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The JSON simple-app-service exchanges with {@code /simpleapp-sync}: camel case, instants as ISO-8601 strings. */
class SimpleAppChangeDTOTest {

    @Test
    void itRoundTripsAsTheContractsJson() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        SimpleAppChangeDTO value = new SimpleAppChangeDTO("Condition", "900", 3L, Instant.parse("2026-12-03T08:00:00Z"), false);

        String json = objectMapper.writeValueAsString(value);

        assertTrue(json.contains("\"lastUpdated\":\"2026-12-03T08:00:00Z\""), json);
        assertTrue(json.contains("\"coded\":false"), json);
        assertEquals(value, objectMapper.readValue(json, SimpleAppChangeDTO.class));
    }

    @Test
    void aChangeIsCodedUnlessSaidOtherwise() {
        assertTrue(new SimpleAppChangeDTO().isCoded());
    }
}
