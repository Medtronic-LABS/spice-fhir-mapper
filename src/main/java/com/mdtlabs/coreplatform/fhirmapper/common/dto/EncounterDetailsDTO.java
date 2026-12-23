package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.Date;
import java.util.List;

import lombok.Data;

/**
 * <p>
 * This is a DTO class for Encounter Details entity.
 * </p>
 *
 * @author Nandhakumar karthikeyan Created on Feb 05, 2024.
 */
@Data
public class EncounterDetailsDTO {

    private String id;

    private String patientVisitId;

    private String patientReference;

    private String type;

    private boolean referred;

    private String patientId;

    private String patientStatus;

    private String memberId;

    private Date startTime;

    private Date endTime;

    private String householdId;

    private String diagnosisType;

    private Long followUpId;

    private ProvenanceDTO provenance;

    private Double latitude;

    private Double longitude;

    private int visitNumber;

    private boolean isPrescribed;

    private boolean isDispensed;

    private String villageId;

    private String shasthyaShebikaId;

    private String signature;

    private boolean isLabTest;

    private String visitId;

    /** Real, persisted id of the single shared {@code ncdmedicalreview} Encounter for this visit. */
    private String ncdMedicalReviewEncounterId;

    /** Pregnancy episode ID from mobile; groups ANC, PNC, PW Profile, Pregnancy Outcome for same pregnancy. */
    private String pregnancyEpisodeId;

    /** Clinical labels from mobile (e.g. normal delivery, high risk); stored on Encounter as extensions. */
    private List<String> customStatus;

    private Boolean isPatientCreationNeeded = true;

    /**
     * UHIS-3826 (WB1-B8): the forms and versions this record was captured on; optional (null from older apps).
     */
    private List<FormVersionRefDTO> formVersions;
}
