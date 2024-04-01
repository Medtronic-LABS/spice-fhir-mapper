package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.Date;

import lombok.Data;

import java.util.Date;

/**
 * <p>
 * This is a DTO class for Pregnancy Details.
 * </p>
 *
 * @author Nanthinee sugumar Created on Mar 27, 2024.
 */
@Data
public class PregnancyDetailsDTO {

    private boolean isPregnant;

    private Date lastMenstrualPeriod;

    private int ancVisitAssessment;

    private int pncVisitAssessment;

    private int childHoodVisitAssessment;

    private int ancVisitMedicalReview;

    private int pncVisitMedicalReview;

    private int childHoodVisitMedicalReview;

    private String patientStatus;

    private Double height;

    private Double weight;

    private Double bloodPressure;

    private Integer pulse;

    private Date estimatedDeliveryDate;

    private String gestationalAge;

    private Integer noOfFetus;

    private Integer gravida;

    private Integer parity;

    private String patientBloodGroup;

    private Double bmi;
}
