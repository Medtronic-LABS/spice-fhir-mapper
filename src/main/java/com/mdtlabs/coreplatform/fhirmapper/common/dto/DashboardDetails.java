package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import lombok.Data;

/**
 * <p>
 * This is a DTO class to show the patient count details.
 * </p>
 *
 * @author shrikanth Created on September 17, 2024.
 */
@Data
public class DashboardDetails {

    private long screened;

    private long assessed;

    private long registered;

    private long referred;

    private long dispensed;

    private long investigated;

    private long nutritionistLifestyleCount;

    private long psychologicalNotesCount;

    private long medicalReview;

    /**
     * Patients registered in the dashboard date range with an active Hypertension and no active
     * Diabetes diagnosis. Zero when no community scope was supplied.
     */
    private long hypertensionOnly;

    /**
     * Patients registered in the dashboard date range with an active Diabetes and no active
     * Hypertension diagnosis. Zero when no community scope was supplied.
     */
    private long diabetesOnly;

    /**
     * Patients registered in the dashboard date range with both an active Hypertension and an active
     * Diabetes diagnosis. Zero when no community scope was supplied.
     */
    private long hypertensionAndDiabetes;
}
