package com.mdtlabs.coreplatform.fhirmapper.common.dto;


import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The JSON simple-app-service exchanges with {@code /simpleapp-sync}: camel case, instants as ISO-8601 strings. */
class SimpleAppPatientRequestDTOTest {

    @Test
    void itRoundTripsAsTheContractsJson() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        SimpleAppPatientRequestDTO value = new SimpleAppPatientRequestDTO(49, "600");

        String json = objectMapper.writeValueAsString(value);

        assertTrue(json.contains("\"patientId\":\"600\""), json);
        assertEquals(value, objectMapper.readValue(json, SimpleAppPatientRequestDTO.class));
    }
}
