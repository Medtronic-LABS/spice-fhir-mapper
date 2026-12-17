package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.time.Instant;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p>
 * One current resource version found by a change search.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SimpleAppChangeDTO {

    private String resourceType;

    private String id;

    private Long version;

    private Instant lastUpdated;

    /**
     * False for a Condition that is not a current, coded diagnosis (no diagnosis code, or inactive / refuted) when the caller
     * asked for coded Conditions only; it is never queued.
     */
    private boolean coded = true;
}
