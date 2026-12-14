package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.List;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The JSON simple-app-service exchanges with {@code /simpleapp-sync}: camel case, instants as ISO-8601 strings. */
class SimpleAppSubscriptionRequestDTOTest {

    @Test
    void itRoundTripsAsTheContractsJson() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        SimpleAppSubscriptionRequestDTO value = new SimpleAppSubscriptionRequestDTO(0, "simpleapp-0-condition", "Condition?", "http://h/0", "application/fhir+json", List.of("X: y"), "r");

        String json = objectMapper.writeValueAsString(value);

        assertTrue(json.contains("\"endpoint\":\"http://h/0\""), json);
        assertEquals(value, objectMapper.readValue(json, SimpleAppSubscriptionRequestDTO.class));
    }
}
