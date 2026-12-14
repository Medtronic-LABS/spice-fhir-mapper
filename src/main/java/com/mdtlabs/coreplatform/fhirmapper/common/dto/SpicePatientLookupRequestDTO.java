package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p>
 * The SPICE patient ids ({@code base-entity-id} of a UHIS member) to look up in one district.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SpicePatientLookupRequestDTO {

    /** The district code, which is the FHIR partition the lookup is scoped to. */
    private String districtCode;

    private List<String> baseEntityIds;
}
