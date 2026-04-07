package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.Date;
import java.util.List;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for Observation Details.
 * </p>
 *
 * @author Nanthinee sugumar Created on Mar 27, 2024.
 */
@Data
public class ObservationDTO {

    private String patientReference;

    private Double weight;

    private Double height;

    private BirthHistoryDTO birthHistoryDTO;

    private String type;

    private Double systolic;

    private int numberValue;

    private Date dateValue;

    private String stringValue;

    /** List of strings stored as valueCodeableConcept (one Coding per item, code+display) for pregnancy info vitals. */
    private List<String> stringListValue;

    private Double pulse;

    private Double diastolic;

    private Double bmi;

    private Boolean booleanValue;

    private String patientType;

    private Double cd4;

    private Double cd4Percentage;

    private Double doubleValue;

    private Date startDate;

    private Date endDate;

    private String entryPoint;

    private String otherEntryPoint;

    EncounterDetailsDTO encounter;

    private List<BpLogDetailsDTO> bpLogDetailsDTO;

    private BpLogDTO bpLog;

    private GlucoseLogDTO glucoseLog;

    private EyeCareDTO eyeCare;

    private CataractDTO cataract;

}


