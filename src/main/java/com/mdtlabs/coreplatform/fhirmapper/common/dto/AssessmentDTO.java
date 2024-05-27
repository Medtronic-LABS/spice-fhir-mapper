package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.Map;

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

    private String patientReference;

    private String referralTicketType;

    private String referredReasons;

    private SummaryDTO summary;

    private EncounterDetailsDTO encounter;

    private Map<String, Object> ancContactDetails;

}