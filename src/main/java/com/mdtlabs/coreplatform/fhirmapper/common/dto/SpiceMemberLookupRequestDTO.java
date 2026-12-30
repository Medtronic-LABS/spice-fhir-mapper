package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p>
 * The UHIS members (RelatedPerson logical ids) to look up in one district.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 17, 2026
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SpiceMemberLookupRequestDTO {

    /** The district code, which is the FHIR partition the lookup is scoped to. */
    private String districtCode;

    private List<String> memberIds;
}
