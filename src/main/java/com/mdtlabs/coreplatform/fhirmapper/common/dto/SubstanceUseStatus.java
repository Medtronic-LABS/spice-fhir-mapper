package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import lombok.Data;

/**
 * <p>
 *      This class used to get substance use health status.
 * </p>
 *
 * @author - Gopinath
 */
@Data
public class SubstanceUseStatus {

    private String id;

    private String status;

    private String substanceUseDisorder;

    private String comments;

    private String yearOfDiagnosis;
}
