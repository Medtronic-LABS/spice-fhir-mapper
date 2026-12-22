package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.Date;
import java.util.List;

import lombok.Data;

import com.mdtlabs.coreplatform.commonservice.common.model.entity.HealthFacility;

/**
 * EnrollmentRequestDTO to handle request for Enrollment.
 * 
 * @author Karthick M created on Aug 05, 2024
 */
@Data
public class EnrollmentRequestDTO {

    private BioDataDTO bioData;

    private BioMetricsDTO bioMetrics;

    private Long healthFacilityId;

    private String healthFacilityFhirId;

    private Long tenantId;
    
    private String qrCode;

    private String memberId;

    private String virtualId;

    private ProvenanceDTO provenance;

    private Date dateOfEnrollment = new Date();

    private String patientReference;

    private String memberReference;

    private String id;

    private String patientId;

    private String patientUniqueId;

    /** Stable offline/mobile entity id; stored on RelatedPerson as base-entity-id. */
    private String baseEntityId;

    private NcdPatientStatus patientDiagnosisStatus;

    private PatientHealthHistoryDTO patientHealthHistory;

    private HealthFacility healthFacility;

    private Boolean isDuplicateNudge = false;

    /**
     * UHIS-3826 (WB1-B8, PRD UC-07): the enrollment form and version this record was captured on, checked by
     * spice-service; optional (null from older apps). Stored as a form-version meta tag on the enrollment Encounter and
     * the Patient.
     */
    private List<FormVersionRefDTO> formVersions;
}
