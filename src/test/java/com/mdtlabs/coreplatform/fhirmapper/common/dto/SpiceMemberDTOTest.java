package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.Set;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SpiceMemberDTOTest {

    @Test
    void itSurvivesAJsonRoundTrip() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        SpiceMemberDTO value = new SpiceMemberDTO(true, Set.of("43846"), Set.of("600"));

        assertEquals(value, objectMapper.readValue(objectMapper.writeValueAsString(value), SpiceMemberDTO.class));
    }
}
