package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p>
 * The Organization on whose behalf the patient's earliest Provenance was recorded; null when none.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SimpleAppRegisteringFacilityDTO {

    private String organizationId;
}
