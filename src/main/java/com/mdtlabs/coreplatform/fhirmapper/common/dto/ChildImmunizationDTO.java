package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.List;

import lombok.Data;

/**
 * <p>
 *    Child immunization assessment details: a list of historical vaccination records.
 * </p>
 */
@Data
public class ChildImmunizationDTO {

    private List<ChildVaccinationDTO> vaccinations;
}
