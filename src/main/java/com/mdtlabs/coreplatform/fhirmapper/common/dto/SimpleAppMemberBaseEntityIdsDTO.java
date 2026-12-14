package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p>
 * The {@code base-entity-id} values of the members (RelatedPerson) a Patient links to.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SimpleAppMemberBaseEntityIdsDTO {

    private List<String> values;
}
