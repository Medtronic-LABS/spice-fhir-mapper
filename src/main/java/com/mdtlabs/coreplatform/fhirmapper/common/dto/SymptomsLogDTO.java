package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.List;

import lombok.Data;

/**
 * This DTO class for NCD Symptoms Log observation.
 *
 * @author Vigneshkumar created on March 04, 2026
 */
@Data
public class SymptomsLogDTO {

    private List<String> ncdSymptoms;

    private String newWorseningSymptoms;

    private String hasSymptoms;

    private String compliance;

    /** Whether the patient is on medication for NCD symptoms (mobile string, e.g. Yes/No). */
    private String ncdSymptomsMedication;
}