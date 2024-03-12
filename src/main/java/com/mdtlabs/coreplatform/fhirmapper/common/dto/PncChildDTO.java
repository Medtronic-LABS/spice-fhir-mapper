package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.List;

import lombok.Data;

/**
 * This DTO class for PNC child observation.
 * 
 * @author Karthick M created on Mar 11, 2024
 */
@Data
public class PncChildDTO {

    private Boolean exclusivelyBreastfeeding;

    private Boolean FatherPresent;

    private String MUAC;

    private Boolean takingMinimumMealsPerDay;

    private Boolean fedFrom4FoodGroups;

    private Boolean MotherOrPartnerUsingFamilyPlanning;

    private Boolean deathOfBaby;

    private List<String> dangerSigns;

    
}
