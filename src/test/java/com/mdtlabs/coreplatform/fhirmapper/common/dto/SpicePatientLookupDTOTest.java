package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SpicePatientLookupDTOTest {

    @Test
    void itSurvivesAJsonRoundTrip() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        SpicePatientLookupDTO value = new SpicePatientLookupDTO();

        assertEquals(value, objectMapper.readValue(objectMapper.writeValueAsString(value), SpicePatientLookupDTO.class));
    }
}
