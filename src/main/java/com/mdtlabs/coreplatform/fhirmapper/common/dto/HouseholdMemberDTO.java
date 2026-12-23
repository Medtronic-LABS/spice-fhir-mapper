package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.Date;
import java.util.List;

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

    private String id;

    private String referenceId;

    private String baseEntityId;

    private String name;

    private String firstName;

    private String middleName;

    private String lastName;

    private String householdId;

    private String phoneNumber;

    /** Category of the phone number (e.g. PERSONAL, FAMILY_MEMBER, FRIEND). Stored as ContactPoint.use in FHIR telecom. */
    private String phoneNumberCategory;

    private String patientId;

    private String patientReference;

    private String gender;

    private String village;

    private Long villageId;

    private String otherVillage;

    /** Relationship to household head (e.g. head, son, daughter). Used for FHIR RelatedPerson.relationship. */
    private String relationship;

    private Date dateOfBirth;

    private String version;

    private Date lastUpdated;

    private ProvenanceDTO provenance;

    private Boolean isChild;

    private String motherPatientId;

    private Boolean isActive;

    private String memberId;

    private List<HouseholdMemberDTO> children;

    private String deceasedReason;

    private Double latitude;

    private Double longitude;

    private String motherMemberId;

    /** Identity document type (e.g. national-id). Stored in FHIR RelatedPerson identifier. */
    private String idType;

    /** National/identity document number. Stored in FHIR RelatedPerson identifier. */
    private String nationalId;

    /** Whether this member is the household head. Stored in FHIR RelatedPerson identifier. */
    private Boolean isHouseholdHead;

    private Long subVillageId;
    /** Disability status: "present" or "absent". Stored in FHIR RelatedPerson extension. */
    private String disability;

    /** Marital status: "married", "single", or "unmarried". Stored in FHIR RelatedPerson extension. */
    private String maritalStatus;

    /** Guardian RelatedPerson FHIR id when synced, or full reference (e.g. urn:uuid:...) when resolved from guardianId in same bundle. */
    private String guardianFhirId;
    /** Local/offline guardian id when household not yet synced; resolved to guardianFhirId in batch sync. */
    private Long guardianId;

    /**
     * Guardian referenceId — the guardian member's baseEntityId/referenceId (a UUID). Used by
     * data migration to link a child to its mother by UUID when {@code guardianId} (the numeric
     * in-app local id) is absent; resolved to guardianFhirId in batch sync.
     */
    private String guardianReferenceId;


    private String subVillage;


    /** Shasthya Shebika worker ID linked to this member. Stored in FHIR RelatedPerson identifier. */
    private Long shasthyaShebikaId;

    /** Shasthya Kormi worker ID linked to this member. Optional. Stored in FHIR RelatedPerson identifier. */
    private Long shasthyaKormiId;

    /** Spice user id who created this member. Stored in FHIR RelatedPerson identifier. */
    private Long createdBySpiceUserId;

    /** Role name when this member was created (e.g. SHASTIYA_KORMI, PO, FO). Stored in FHIR RelatedPerson identifier. */
    private String createdByRoleName;

    /** Original creation timestamp (epoch ms) from the mobile client. Stored in FHIR RelatedPerson identifier. */
    private Long createdAt;

    /** Last update timestamp (epoch ms) from the mobile client. Stored in FHIR RelatedPerson identifier. */
    private Long updatedAt;

    /**
     * External household reference ID (from the originating system).
     * Null for external members who are not yet linked to any household.
     */
    private String householdReferenceId;

    /**
     * Assessments linked to this member for offline sync (e.g. PNC mother with pncIllness / highRiskMother / gapsInPnc).
     */
    private List<AssessmentDTO> assessments;

    private String qrCode;

    private Boolean isPregnant;

    private String houseNumber;

    /**
     * UHIS-3826 (WB1-B8, PRD UC-07): the registration form and version this record was captured on, checked by
     * spice-service; optional (null from older apps). Stored as a form-version meta tag on the resource.
     */
    private List<FormVersionRefDTO> formVersions;
}

