package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import lombok.Data;

/**
 * This DTO class for mental health details.
 *
 * @author Gokul A created on Aug 12, 2024
 */
@Data
public class Phq4MentalHealthDTO {
    private double answerId;
    private double score;
    private double questionId;
    private String answer;
    private String questions;
    private double displayOrder;
}
