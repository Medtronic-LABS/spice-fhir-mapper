package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import lombok.Data;

import java.util.List;

/**
 * DTO for a single newborn in pregnancy outcome.
 */
@Data
public class PregnancyOutcomeNewbornDTO {

    private String isBabyAlive;
    private Double birthWeight;
    private String sex;
    private List<String> causeOfNeonatalDeath;
}
