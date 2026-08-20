package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.Date;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for Provenance Details.
 * </p>
 *
 * @author Nandhakumar karthikeyan Created on Feb 29, 2024.
 */
@Data
public class ProvenanceDTO {

    private String userId;

    private Long spiceUserId;

    /** Role name of the Spice user at capture time (e.g. SHASTIYA_KORMI). */
    private String spiceRole;

    private String organizationId;

    /**
     * Optional FHIR partition (district code) hint for the write, resolved by the client from
     * the target record's own village - not the acting user/facility's district. When present,
     * takes priority over the organizationId-derived facility district (see UHIS-2075); when
     * absent, resolution falls back to today's facility-based behavior unchanged.
     */
    private String districtCode;

    private Date modifiedDate;
}
