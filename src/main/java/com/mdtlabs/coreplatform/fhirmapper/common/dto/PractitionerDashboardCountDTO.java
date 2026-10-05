package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import lombok.Data;

/**
 * The NCD and eye-care cards displayed on the Program Organizer (PO) and Field Officer (FO)
 * dashboards. PO and FO share this one response contract (and the algorithm behind it), so their
 * field names cannot drift apart.
 *
 * <p>The values deliberately use the same definitions as the mobile dashboard's
 * {@code MemberAssessmentHistoryDao}.</p>
 */
@Data
public class PractitionerDashboardCountDTO {

    private long ncdScreening;
    private long ncdReferred;
    private long ncdFollowUpAssessment;
    private long totalNcdServices;
    private long linkedToCare;
    private long totalEyeScreening;
    private long glassesSold;
    private long cataractScreening;
    private long ncdServicesInCataractCamp;
    private long patientsReferredForOperation;
}
