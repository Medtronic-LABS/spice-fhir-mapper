package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SpiceOrganizationLookupDTOTest {

    @Test
    void itSurvivesAJsonRoundTrip() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        SpiceOrganizationLookupDTO value = new SpiceOrganizationLookupDTO();

        assertEquals(value, objectMapper.readValue(objectMapper.writeValueAsString(value), SpiceOrganizationLookupDTO.class));
    }
}
