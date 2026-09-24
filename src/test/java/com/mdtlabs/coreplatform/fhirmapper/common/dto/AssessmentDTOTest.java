package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * <p>
 * Contract test for {@link AssessmentDTO} field binding on the actual mobile sync payload shape,
 * not just via typed setters — see UHIS-2556.
 * </p>
 */
class AssessmentDTOTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void deserializesNumericShasthyaShebikaIdIntoStringField() throws Exception {
        // Per the UHIS-2556 sample payload, mobile sends shasthyaShebikaId as a JSON number
        // (e.g. 123), same level as villageId which mobile sends as a JSON string.
        String json = "{\"villageId\":\"2251\",\"shasthyaShebikaId\":123}";

        AssessmentDTO dto = objectMapper.readValue(json, AssessmentDTO.class);

        Assertions.assertEquals("2251", dto.getVillageId());
        Assertions.assertEquals("123", dto.getShasthyaShebikaId());
    }

    @Test
    void omittedShasthyaShebikaIdLeavesFieldNull() throws Exception {
        // Backward compatibility: older mobile payloads that don't send the field at all.
        String json = "{\"villageId\":\"2251\"}";

        AssessmentDTO dto = objectMapper.readValue(json, AssessmentDTO.class);

        Assertions.assertNull(dto.getShasthyaShebikaId());
    }
}
