package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserDTO;
import lombok.Data;

import java.util.Date;

/**
 * <p>
 * This is a DTO class for Note Assessment Details.
 * </p>
 *
 * @author Shrikanth Created on October 29, 2024.
 */

@Data
public class NoteAssessment {

    private Long id;

    private String counsellorAssessment;

}
