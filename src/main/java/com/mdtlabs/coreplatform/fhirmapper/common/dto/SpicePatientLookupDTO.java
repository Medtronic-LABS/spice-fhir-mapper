package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.Map;
import java.util.Set;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p>
 * The UHIS Patients whose member carries each requested {@code base-entity-id} (every match, so more than one can be
 * told apart from one), the national ids of those Patients, and the members that carry each id. An id no member carries is
 * absent.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SpicePatientLookupDTO {

    /** base-entity-id to the Patient logical ids (no {@code Patient/} prefix). */
    private Map<String, Set<String>> patientIdsByBaseEntityId;

    /** Patient logical id to its national id values. */
    private Map<String, Set<String>> nationalIdsByPatientId;

    /** base-entity-id to the RelatedPerson logical ids that carry it, also when no Patient links to the member. */
    private Map<String, Set<String>> memberIdsByBaseEntityId;
}
