package com.mdtlabs.coreplatform.fhirmapper.screening.controller;

import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.MessageConstants;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ScreeningLogRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.screening.service.ScreeningService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * <p>
 *     Controller class handling screening-related endpoints.
 * </p>
 *
 * @author Gokul
 * @version 1.0
 * @since 2024-08-12
 */
@RestController
@RequestMapping("/screening")
public class ScreeningController {
    private final ScreeningService screeningService;

    @Autowired
    public ScreeningController(ScreeningService screeningService) {
        this.screeningService = screeningService;
    }

    /**
     * <p>
     *     Endpoint for processing the screening log details and saved in FHIR Server
     * </p>
     *
     * @param request The screening log request DTO received in the request body.
     *
     * @return A String containing the created screening log fhir details.
     */
    @PostMapping("/create")
    public String processScreeningLog(@RequestBody ScreeningLogRequestDTO request) throws Exception {
        Map<String, List<String>> response = screeningService.processScreeningLog(request);
        Logger.logInfo(MessageConstants.CREATED_SCREENED_LOG + response.toString());
        return response.toString();
    }
}
