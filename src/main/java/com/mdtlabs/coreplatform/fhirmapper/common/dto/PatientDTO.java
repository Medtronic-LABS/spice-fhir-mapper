package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.Date;
import java.util.List;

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

    private String requestFrom;

    private String id;

    private String name;

    private String nationalId;

    private Date birthDate;

    private String patientId;

    private String gender;

    private String subVillage;

    private String villageId;

    private String subVillageId;

    private String phoneNumber;

    private String phoneNumberCategory;

    private Long age;

    private String Performer;

    private String memberReference;

    private String memberId;

    private String patientReference;

    private String fhirUrl;

    private String motherPatientId;

    private String CHW;

    private String householdId;

    private Boolean isPregnant;

    private Boolean isActive;

    private List<String> diagnosisType;

    private String identityType;

    private String identityValue;

    private String patientStatus;

    private Date dateOfBirth;

    private String chw;

    private String HHId;

    private boolean isTbIMRCompleted;

    private String type;

    private String tbConfirmationStatus;

    private Boolean isConfirmDiagnosis;

    private String healthFacilityId;

    private String chiefdomId;

    private String qrCode;

    private Double height;

    private Double weight;

    private Double bmi;

    private String enrollmentAt;

    private String programId;
}