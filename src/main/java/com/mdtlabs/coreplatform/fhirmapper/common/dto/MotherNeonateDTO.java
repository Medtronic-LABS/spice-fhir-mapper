package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * <p>
 * This is a DTO class for MotherNeonate Details.
 * </p>
 *
 * @author Nanthinee sugumar Created on April 24, 2024.
 */
@Data
public class MotherNeonateDTO {

    private String id;

    private MotherDTO motherDTO;

    private LabourDTO labourDTO;

    private NeonateDTO neonateDTO;

    private String patientReference;

    private String patientId;

    private EncounterDetailsDTO encounter;
}
