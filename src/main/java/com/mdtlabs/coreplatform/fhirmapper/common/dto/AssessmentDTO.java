package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for AssessmentDTO entity.
 * </p>
 *
 * @author Nandhakumar karthikeyan Created on Feb 05, 2024.
 */
@Data
public class AssessmentDTO {

    private String id;

    private String assessmentType;

    private String patientStatus;

    private AssessmentDetailsDTO assessmentDetails;

    private String referralTicketType;

    private String referralTicketVisitType;

    private String referredReasons;

    private FollowUpDTO followUp;

    private SummaryDTO summary;

    private EncounterDetailsDTO encounter;

    private String ancContactDetails;

    private String villageId;

}