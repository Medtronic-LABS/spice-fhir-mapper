package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.Date;

import lombok.Data;

/**
 * Source-member card data for the Member Transfer search. Gender and date of birth are returned so the
 * mobile app can apply its own gender / age-range filters.
 */
@Data
public class MemberTransferMemberDTO {

    /** FHIR RelatedPerson id. */
    private String memberId;

    private String patientId;

    private String memberName;

    private String gender;

    private Date dateOfBirth;

    private String householdId;

    /** Null for external members (not linked to a household). */
    private String householdHeadName;

    private boolean externalMember;

    private String phoneNumber;

    /** National ID (NID) number. */
    private String nationalId;

    private Long unionId;

    private Long villageId;

    private Long shasthyaShebikaId;

    /** Shasthya Kormi user id: explicit member SK, else the creating SK user. */
    private Long shasthyaKormiId;
}
