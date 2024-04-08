package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for Referral Details.
 * </p>
 *
 * @author Nandhakumar karthikeyan Created on Mar 20, 2024.
 */
@Data
public class ReferralDetailsDTO {

    private String id;

    private String referredSite;

    private String referredReason;

    private String referredClinician;

    private String referredSiteId;

    private String referredClinicianId;

    private String patient;

    private boolean referred;

    private ProvenanceDTO provenance;

}
