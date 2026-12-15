package com.mdtlabs.coreplatform.fhirmapper.spicelink.service;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.SpiceOrganizationLookupDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SpiceOrganizationLookupRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SpicePatientLookupDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SpicePatientLookupRequestDTO;

/**
 * <p>
 * Read-only FHIR lookups for admin-service's SPICE 1.0 uploads (UHIS-3461): which UHIS Patient a SPICE patient became, and
 * which UHIS facilities still have a live Organization. Nothing is written.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
public interface SpiceLinkLookupService {

    /**
     * Every UHIS Patient of the district whose member carries one of the given {@code base-entity-id}s, and their national
     * ids.
     *
     * @param request the district code and the SPICE patient ids
     * @return the matches; an id no member carries is absent
     */
    SpicePatientLookupDTO patientsByBaseEntityId(SpicePatientLookupRequestDTO request);

    /**
     * The given Organization ids that the FHIR server still serves.
     *
     * @param request the Organization logical ids
     * @return the live ones
     */
    SpiceOrganizationLookupDTO liveOrganizations(SpiceOrganizationLookupRequestDTO request);
}
