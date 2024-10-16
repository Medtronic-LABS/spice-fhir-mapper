package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.List;

import lombok.Data;

/**
 * This DTO class for Mental health details.
 *
 * @author Niramathi S created on Sept 06, 2024
 */
@Data
public class MentalHealthDTO {

    private double score;
    
    private List<MentalHealthDetailsDTO> mentalHealthDetails;
    
    private String riskLevel;

    private double firstScore;

    private double secondScore;
}
