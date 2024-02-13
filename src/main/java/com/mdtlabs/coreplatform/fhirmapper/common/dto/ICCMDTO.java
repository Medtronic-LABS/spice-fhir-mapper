package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import lombok.Data;

import java.util.Date;

/**
 * <p>
 * This is a DTO class for ICCM Details.
 * </p>
 *
 * @author Nandhakumar karthikeyan Created on Feb 05, 2024.
 */
@Data
public class ICCMDTO {

    private Boolean isUnusualSleepy;
    private Boolean isConvulsionPastFewDays;
    private Boolean isVomiting;
    private Boolean isBreastfeed;
    private String muacCode;
    private Boolean hasOedemaOfBothFeet;
    private Boolean hasCough;
    private Boolean hasFever;
    private Boolean hasDiarrhoea;
    private DiarrhoeaDTO diarrhoea;
    private FeverDTO fever;
    private CoughDTO cough;
}
