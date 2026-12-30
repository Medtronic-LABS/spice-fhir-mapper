package com.mdtlabs.coreplatform.fhirmapper.spicelink.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SpiceMemberLookupDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SpiceMemberLookupRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SpiceOrganizationLookupDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SpiceOrganizationLookupRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SpicePatientLookupDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SpicePatientLookupRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.spicelink.service.SpiceLinkLookupService;

/**
 * <p>
 * Read-only FHIR lookups for admin-service's SPICE 1.0 patient and facility uploads (UHIS-3461). admin-service checks
 * the operator (SUPER_ADMIN) and owns the matching and the identity maps; this only reads FHIR.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
@RestController
@RequestMapping(Constants.SPICE_LINK_BASE_PATH)
public class SpiceLinkLookupController {

    private final SpiceLinkLookupService spiceLinkLookupService;

    public SpiceLinkLookupController(SpiceLinkLookupService spiceLinkLookupService) {
        this.spiceLinkLookupService = spiceLinkLookupService;
    }

    /**
     * The UHIS Patients of a district whose member carries each SPICE patient id as {@code base-entity-id}.
     *
     * @param request the district code and the SPICE patient ids (at most {@link Constants#SPICE_LINK_LOOKUP_MAX_REQUEST_SIZE})
     * @return every match per id, and the matched Patients' national ids
     */
    @PostMapping(Constants.SPICE_LINK_PATIENTS_PATH)
    public SpicePatientLookupDTO patientsByBaseEntityId(@RequestBody SpicePatientLookupRequestDTO request) {
        return spiceLinkLookupService.patientsByBaseEntityId(request);
    }

    /**
     * The given UHIS members of a district, with the Patients that link to them.
     *
     * @param request the district code and the RelatedPerson ids (at most {@link Constants#SPICE_LINK_LOOKUP_MAX_REQUEST_SIZE})
     * @return the members that exist in the district
     */
    @PostMapping(Constants.SPICE_LINK_MEMBERS_PATH)
    public SpiceMemberLookupDTO membersById(@RequestBody SpiceMemberLookupRequestDTO request) {
        return spiceLinkLookupService.membersById(request);
    }

    /**
     * The given Organization ids the FHIR server still serves.
     *
     * @param request the Organization logical ids (at most {@link Constants#SPICE_LINK_LOOKUP_MAX_REQUEST_SIZE})
     * @return the live ones
     */
    @PostMapping(Constants.SPICE_LINK_ORGANIZATIONS_PATH)
    public SpiceOrganizationLookupDTO liveOrganizations(@RequestBody SpiceOrganizationLookupRequestDTO request) {
        return spiceLinkLookupService.liveOrganizations(request);
    }
}
