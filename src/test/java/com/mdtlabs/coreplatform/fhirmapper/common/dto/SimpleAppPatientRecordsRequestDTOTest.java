package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.List;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The JSON simple-app-service exchanges with {@code /simpleapp-sync}: camel case, instants as ISO-8601 strings. */
class SimpleAppPatientRecordsRequestDTOTest {

    @Test
    void itRoundTripsAsTheContractsJson() throws Exception {
        ObjectMapper objectMapper = JsonMapper.builder().disable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS).build();
        SimpleAppPatientRecordsRequestDTO value = new SimpleAppPatientRecordsRequestDTO(49, "600", List.of("Condition"), true);

        String json = objectMapper.writeValueAsString(value);

        assertTrue(json.contains("\"requireCodedConditions\":true"), json);
        assertEquals(value, objectMapper.readValue(json, SimpleAppPatientRecordsRequestDTO.class));
    }
}
