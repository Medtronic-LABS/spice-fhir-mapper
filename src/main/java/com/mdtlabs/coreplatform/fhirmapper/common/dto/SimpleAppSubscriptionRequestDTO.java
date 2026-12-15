package com.mdtlabs.coreplatform.fhirmapper.common.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p>
 * A REST-hook Subscription simple-app-service needs in one partition.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 03, 2026
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SimpleAppSubscriptionRequestDTO {

    private Integer partitionId;

    private String id;

    private String criteria;

    private String endpoint;

    private String payload;

    /** Channel headers, e.g. {@code X-SimpleApp-Hook-Token: <secret>}. */
    private List<String> headers;

    private String reason;
}
