package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.List;

import lombok.Data;

/**
 * This DTO class for PNC mother observation.
 * 
 * @author Karthick M created on Mar 11, 2024
 */
@Data
public class PncMotherDTO {
    
    private List<String> dangerSigns;

    private Boolean fatherPresent;

    private Boolean exclusivelyBreastfeeding;

    private Boolean sleepsUnderBednet;

    private Boolean chlorhexidine;

    private long visitNo;
}
