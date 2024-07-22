package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * <p>
 * This is a DTO class for follow up information.
 * </p>
 *
 * @author Maria Antony Created on July 18, 2024.
 */
@Data
public class FollowUpDTO implements Serializable {

    private Long id;

    private String householdId;

    private String memberId;

    private String patientId;

    private String encounterId;

    private String encounterName;

    private String encounterType;

    private String patientStatus;

    private String reason;

    private Date nextVisitDate;

    private Date encounterDate;

    private String referredSiteId;

    private String villageId;

}
