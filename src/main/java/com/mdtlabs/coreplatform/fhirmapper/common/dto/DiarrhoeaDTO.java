package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 * This is a DTO class for Diarrhoea.
 * </p>
 *
 * @author Nandhakumar karthikeyan Created on Feb 05, 2024.
 */
@Data
public class DiarrhoeaDTO {

    private Integer id;
    private Boolean isDiarrhoea;
    private Boolean isBloodyDiarrhoea;
    private List<String> sings = new ArrayList<>();
    private String zincDispensedStatus;
    private String orsDispensedStatus;
    private Long numberOfDaysDiarrhoea;
}