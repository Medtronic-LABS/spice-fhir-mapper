package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.List;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SpiceMemberLookupRequestDTOTest {

    @Test
    void itSurvivesAJsonRoundTrip() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        SpiceMemberLookupRequestDTO value = new SpiceMemberLookupRequestDTO("49", List.of("501"));

        assertEquals(value, objectMapper.readValue(objectMapper.writeValueAsString(value), SpiceMemberLookupRequestDTO.class));
    }
}
