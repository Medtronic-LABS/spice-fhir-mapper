package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The JSON simple-app-service exchanges with {@code /simpleapp-sync}: camel case, instants as ISO-8601 strings. */
class SimpleAppChangesDTOTest {

    @Test
    void itRoundTripsAsTheContractsJson() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        SimpleAppChangesDTO value = new SimpleAppChangesDTO(List.of(new SimpleAppChangeDTO("Condition", "900", 3L, Instant.parse("2026-12-03T08:00:00Z"), true)), true);

        String json = objectMapper.writeValueAsString(value);

        assertTrue(json.contains("\"more\":true"), json);
        assertEquals(value, objectMapper.readValue(json, SimpleAppChangesDTO.class));
    }
}
