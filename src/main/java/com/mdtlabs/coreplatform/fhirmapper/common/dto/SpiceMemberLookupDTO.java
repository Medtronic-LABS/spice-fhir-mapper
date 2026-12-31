package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.Map;
import java.util.Set;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p>
 * The requested members that exist in the district, and the national ids of their Patients. A member that is deleted or is
 * in another district is absent.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 17, 2026
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SpiceMemberLookupDTO {

    /** RelatedPerson logical id to the member. */
    private Map<String, SpiceMemberDTO> members;

    /** Patient logical id to its national id values. */
    private Map<String, Set<String>> nationalIdsByPatientId;
}
