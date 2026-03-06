package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.List;

import lombok.Data;

/**
 * This DTO class for PNC child observation.
 * Shape aligned to assessment create API JSON (assessmentDetails.pncChild).
 *
 * @author Karthick M created on Mar 11, 2024
 */
@Data
public class PncChildDTO {

    private String childReferralFacilityType;

    private List<String> childFeedLast24Hrs;

    private Boolean anyIllness;

    private Integer weight;

    private Boolean childReferral;

    private Boolean congenitalDefect;

    private Integer hrsBreastFed;

    private Integer visitNo;

    private List<String> childIllnessType;
}
