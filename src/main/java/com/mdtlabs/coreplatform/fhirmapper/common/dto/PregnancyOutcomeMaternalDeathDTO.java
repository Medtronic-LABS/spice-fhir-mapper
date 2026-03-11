package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import lombok.Data;

import java.util.List;

/**
 * DTO for pregnancy outcome maternal death section.
 */
@Data
public class PregnancyOutcomeMaternalDeathDTO {

    private String timeOfDeath;
    private Integer gestationMonthAtDeath;
    private List<String> causeOfDeath;
}
