package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import lombok.Data;

import java.util.Date;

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
    private String householdId;
    private String assessmentType;
    private ICCMDTO iccm;
    private PatientDTO patient;
    private String patientId;
    private String Performer;
    private String memberId;
    private Date startTime;
    private Date endTime;
    private String tenantId;
    private boolean referred;
    private TbDTO tb;
    private ProvenanceDTO provenanceDTO;

}