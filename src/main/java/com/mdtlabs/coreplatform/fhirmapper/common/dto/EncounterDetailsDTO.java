package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.Date;
import java.util.Objects;

import lombok.Data;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;

/**
 * <p>
 * This is a DTO class for Encounter Details entity.
 * </p>
 *
 * @author Nandhakumar karthikeyan Created on Feb 05, 2024.
 */
@Data
public class EncounterDetailsDTO {

    private String id;

    private String patientReference;

    private boolean referred;

    private String patientId;

    private String patientStatus;

    private String memberId;

    private Date startTime;

    private Date endTime;

    private String householdId;

    private ProvenanceDTO provenance;

    private Double latitude;

    private Double longitude;

    private Long visitNumber;

}
