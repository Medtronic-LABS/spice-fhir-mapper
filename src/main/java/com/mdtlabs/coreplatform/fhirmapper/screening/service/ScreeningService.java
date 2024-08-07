package com.mdtlabs.coreplatform.fhirmapper.screening.service;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.ScreeningLogRequestDTO;

import java.util.List;
import java.util.Map;

/**
 * <p>
 *   Service for handling screening related operations.
 * </p>
 *
 * @author Gokul
 * @version 1.0
 * @since 2024-08-12
 */
public interface ScreeningService {

    /**
     * <p>
     *     Endpoint for processing the screening log details and saved in FHIR Server
     * </p>
     *
     * @param request The screening log request DTO received in the request body.
     *
     * @return A String containing the created screening log fhir details.
     */
    Map<String, List<String>> processScreeningLog(ScreeningLogRequestDTO request) throws Exception;
}
