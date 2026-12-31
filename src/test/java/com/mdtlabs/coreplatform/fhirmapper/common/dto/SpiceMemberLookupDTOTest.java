package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SpiceMemberLookupDTOTest {

    @Test
    void itSurvivesAJsonRoundTrip() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        SpiceMemberLookupDTO value = new SpiceMemberLookupDTO(Map.of("501", new SpiceMemberDTO(true, Set.of(), Set.of("600"))),
                Map.of("600", Set.of("4191964792")));

        assertEquals(value, objectMapper.readValue(objectMapper.writeValueAsString(value), SpiceMemberLookupDTO.class));
    }
}
