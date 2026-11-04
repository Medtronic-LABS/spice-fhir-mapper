package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import lombok.Data;

/**
 * Unique-patient diagnosis counts for the nurse dashboard. Each patient is in at most one field.
 */
@Data
public class DiagnosisDashboardCount {

    /** Patients with active Hypertension and no active Diabetes. */
    private long hypertensionOnly;

    /** Patients with active Diabetes and no active Hypertension. */
    private long diabetesOnly;

    /** Patients with both active Hypertension and active Diabetes. */
    private long hypertensionAndDiabetes;
}
