package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p>
 * One record of a patient: type, logical id and current version.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SimpleAppRecordDTO {

    private String resourceType;

    private String id;

    private Long version;
}
