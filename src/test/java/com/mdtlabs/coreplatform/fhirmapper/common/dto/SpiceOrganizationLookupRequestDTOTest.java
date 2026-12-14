package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SpiceOrganizationLookupRequestDTOTest {

    @Test
    void itSurvivesAJsonRoundTrip() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        SpiceOrganizationLookupRequestDTO value = new SpiceOrganizationLookupRequestDTO();

        assertEquals(value, objectMapper.readValue(objectMapper.writeValueAsString(value), SpiceOrganizationLookupRequestDTO.class));
    }
}
