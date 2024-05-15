package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.Date;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for Prescription Details.
 * </p>
 *
 * @author Yogeshwaran Mohan Created on Mar 27, 2024.
 */
@Data
public class PrescriptionDTO {

    String type;
    Long prescribedDays;
    String medicationName;
    String medicationId;
    Long dosage;
    String unit;
    String form;
    int frequency;
    String instructionToTake;
    private Date prescribedSince;
    boolean isHistory;
    String prescriptionId;
}
