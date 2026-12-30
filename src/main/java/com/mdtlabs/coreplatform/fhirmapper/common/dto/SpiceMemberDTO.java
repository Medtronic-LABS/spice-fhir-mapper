package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.Set;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p>
 * What a SPICE patient upload needs to know of one UHIS member before it may accept it: nothing is decided here.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 17, 2026
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SpiceMemberDTO {

    /** True only when the RelatedPerson says {@code active: true}. */
    private boolean active;

    /** Every {@code base-entity-id} the member carries; empty when none. */
    private Set<String> baseEntityIds;

    /** The Patients that link to the member (no {@code Patient/} prefix), without those marked inactive. */
    private Set<String> patientIds;
}
