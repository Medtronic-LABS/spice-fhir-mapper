package com.mdtlabs.coreplatform.fhirmapper.common.dto.pregnancy;

import lombok.Data;

import java.util.List;

/**
 * This DTO class for Pregnancy Anc details.
 *
 * @author Gokul A created on Aug 14, 2024
 */
@Data
public class PregnancyAncDTO {
    private List<PregnancySymptomDTO> pregnancySymptoms;
    private String gestationalPeriod;
    private Boolean attendedAncClinic = false;
    private String pregnancyOtherSymptoms;
    private Boolean isIronFolateProvided = false;
    private Boolean isInterestedToEnroll = false;
    private Boolean isMosquitoNetProvided = false;
    private String lastMenstrualPeriodDate;
    private Boolean isIptDrugProvided = false;
    private Boolean isPregnant = false;
}
