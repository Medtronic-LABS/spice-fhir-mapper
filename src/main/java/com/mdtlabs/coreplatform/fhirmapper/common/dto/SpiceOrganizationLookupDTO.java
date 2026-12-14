package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.Set;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p>
 * The requested Organization ids that the FHIR server still serves.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SpiceOrganizationLookupDTO {

    private Set<String> liveOrganizationIds;
}
