package com.mdtlabs.coreplatform.fhirmapper.screening.controller;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DashboardDetails;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DashboardDetailsRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RmnchServiceCountDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PractitionerDashboardCountDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ScreeningLog;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ScreeningLogRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SkDashboardServiceCountDTO;
import com.mdtlabs.coreplatform.fhirmapper.screening.service.ScreeningService;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.fhirmapper.common.constants.MessageConstants;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
    public BioDataDTO processScreeningLog(@RequestBody ScreeningLogRequestDTO request) throws Exception {
        BioDataDTO response = screeningService.processScreeningLog(request);
        Logger.logInfo(MessageConstants.CREATED_SCREENED_LOG + "memberReference=" + response.getMemberReference()
                + " patientReference=" + response.getPatientReference());
        return response;
    }

    /**
     * <p>
     * Method used to get the screening log details for given fhir id.
     * <p/>
     *
     * @param request Patient request DTO
     * @return {@link ScreeningLog} Patient screening log information.
     */
    @PostMapping("/get-by-person-id")
    public ScreeningLog getScreeningLog(@RequestBody ScreeningLogRequestDTO request) throws Exception {
        return screeningService.getScreeningLog(request);
    }

    /**
     * <p>
     * Method used to get the user's patient count details for given fhir id, including the
     * Hypertension Only, Diabetes Only and Both counts of patients registered in the date range.
     * <p/>
     *
     * @param request Patient request DTO
     * @return {@link DashboardDetails} Patient screening log information.
     */
    @PostMapping("/dashboard-count")
    public DashboardDetails getPatientCountDetails(@RequestBody DashboardDetailsRequestDTO request) {
        return screeningService.getPatientCountOfUsers(request);
    }

    /**
     * <p>
     * Method used to get the RMNCH services count for a given user and date range, to validate
     * the RMNCH services count shown on the SK App Dashboard.
     * <p/>
     *
     * @param request Patient request DTO containing the user id and date range.
     * @return {@link RmnchServiceCountDTO} RMNCH services count, overall and by assessment type.
     */
    @PostMapping("/rmnch-service-count")
    public RmnchServiceCountDTO getRmnchServiceCount(@RequestBody DashboardDetailsRequestDTO request) {
        return screeningService.getRmnchServiceCount(request);
    }

    /**
     * <p>
     * Method used to get every metric shown on the SK App Dashboard for a given user and date
     * range, optionally scoped to a single SS (Shasthya Shebika), to validate the SK App
     * Dashboard's counts.
     * <p/>
     *
     * @param request Patient request DTO containing the user id, date range, and optional SS id.
     * @return {@link SkDashboardServiceCountDTO} SK dashboard services count.
     */
    @PostMapping("/sk-dashboard-service-count")
    public SkDashboardServiceCountDTO getSkDashboardServiceCount(@RequestBody DashboardDetailsRequestDTO request) {
        return screeningService.getSkDashboardServiceCount(request);
    }

    /** Returns the requested PO NCD, eye-care, and cataract dashboard cards for one SK and SS. */
    @PostMapping("/po-dashboard-count")
    public PractitionerDashboardCountDTO getPoDashboardCount(@RequestBody DashboardDetailsRequestDTO request) {
        return screeningService.getPoDashboardCount(request);
    }

    /** Returns the requested FO NCD, eye-care, and cataract dashboard cards for one SK and SS. */
    @PostMapping("/fo-dashboard-count")
    public PractitionerDashboardCountDTO getFoDashboardCount(@RequestBody DashboardDetailsRequestDTO request) {
        return screeningService.getFoDashboardCount(request);
    }
}
