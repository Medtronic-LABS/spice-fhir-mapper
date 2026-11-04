package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import lombok.Data;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * This is a DTO class for request patient count details.
 * </p>
 *
 * @author shrikanth Created on September 17, 2024.
 */
@Data
public class DashboardDetailsRequestDTO {
    private String userId;

    /** Required for the PO dashboard API; the PO's FHIR Practitioner id. */
    private String poId;

    /** Required for the FO dashboard API; the FO's FHIR Practitioner id. */
    private String foId;

    /** Optional internal SK user id selected by the PO/FO dashboard filter. */
    private Long skId;

    private String sortField;

    private Map<String, Date> customDate;

    /**
     * Optional SS (Shasthya Shebika) id to scope the dashboard counts to a single SS. When null,
     * counts are aggregated across every SS assigned to {@link #userId} (SK dashboard) or, for the
     * PO dashboard, across every SS under the selected {@link #skId} (or the PO's whole team when
     * {@link #skId} is also null). An SS may only be selected together with its parent {@link
     * #skId}; the PO dashboard rejects a non-null {@code ssId} with a null {@code skId}.
     */
    private Long ssId;

    /**
     * Chiefdom village ids that define the community scope of the diagnosis counts on
     * {@code /screening/dashboard-count}. spice-service resolves this from the authenticated tenant
     * and overwrites any client value. A null or empty list means no community scope, so the
     * diagnosis counts stay zero and no Patient search is sent.
     */
    private List<Long> villageIds;
}
