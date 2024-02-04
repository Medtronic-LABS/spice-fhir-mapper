package com.mdtlabs.coreplatform.fhirservice.common.dto;

import java.util.Date;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for Householdmember entity.
 * </p>
 *
 * @author Nandhakumar karthikeyan Created on Feb 05, 2024.
 */
@Data
public class HouseholdMemberDTO {

    private Long id;
    private String name;
    private Long householdId;
    private String phoneNumber;
    private String phoneNumberCategory;
    private String nationalId;
    private String gender;
    private String householdRelationship;
    private Date dateOfBirth;

}
