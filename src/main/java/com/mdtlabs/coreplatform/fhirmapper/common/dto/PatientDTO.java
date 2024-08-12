package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.Date;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for Patient Entity.
 * </p>
 *
 * @author Nandhakumar karthikeyan Created on Feb 05, 2024.
 */
@Data
public class PatientDTO {

    private String id;

    private String name;

    private Date birthDate;

    private String patientId;

    private String gender;

    private String village;

    private String villageId;

    private String phoneNumber;

    private String phoneNumberCategory;

    private Long age;

    private String Performer;

    private String memberId;

    private String fhirUrl;

    private String motherPatientId;

    private String CHW;

    private String householdId;

    private Boolean isPregnant;

    private Boolean isActive;
}