package com.mdtlabs.coreplatform.fhirmapper.screening.service;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.BioDataDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DashboardDetails;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.DashboardDetailsRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RmnchServiceCountDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.PractitionerDashboardCountDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ScreeningLog;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ScreeningLogRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.SkDashboardServiceCountDTO;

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
     * Endpoint for processing the screening log details and saved in FHIR Server
     * </p>
     *
     * @param request The screening log request DTO received in the request body.
     * @return A String containing the created screening log fhir details.
     */
    BioDataDTO processScreeningLog(ScreeningLogRequestDTO request) throws Exception;

    /**
     * <p>
     * Method used to get the screening log details for given fhir id.
     * <p/>
     *
     * @param requestDTO Patient request DTO
     * @return {@link ScreeningLog} Patient screening log information.
     */
    ScreeningLog getScreeningLog(ScreeningLogRequestDTO requestDTO);

    /**
     * <p>
     * Method used to get the patient count for user using fhir id.
     * <p>
     * Besides the encounter metrics, the result carries Hypertension Only, Diabetes Only and Both
     * counts for patients whose registration completed inside the request's date range, within the
     * chiefdom villages in {@code requestDTO.villageIds}. A null or empty village list leaves those
     * three counts at zero and sends no Patient search.
     * <p/>
     *
     * @param requestDTO Patient request DTO
     * @return {@link DashboardDetails} Patient count like screened, enrolled and assessed information.
     */
    DashboardDetails getPatientCountOfUsers(DashboardDetailsRequestDTO requestDTO);

    /**
     * <p>
     * Method used to get the RMNCH (Reproductive, Maternal, Newborn and Child Health) services
     * count for a user within a date range, computed live from the FHIR store. Intended to
     * validate the RMNCH services count shown on the SK App Dashboard without depending on the
     * Report DB ETL pipeline.
     * <p/>
     *
     * @param requestDTO Patient request DTO containing the user id and date range.
     * @return {@link RmnchServiceCountDTO} RMNCH services count, overall and by assessment type.
     */
    RmnchServiceCountDTO getRmnchServiceCount(DashboardDetailsRequestDTO requestDTO);

    /**
     * <p>
     * Method used to get every metric shown on the SK App Dashboard for a user within a date
     * range, optionally scoped to a single SS (Shasthya Shebika), computed live from the FHIR
     * store. Intended to validate the SK App Dashboard's counts without depending on the Report
     * DB ETL pipeline.
     * <p/>
     *
     * @param requestDTO Patient request DTO containing the user id, date range, and optional SS id.
     * @return {@link SkDashboardServiceCountDTO} SK dashboard services count.
     */
    SkDashboardServiceCountDTO getSkDashboardServiceCount(DashboardDetailsRequestDTO requestDTO);

    /**
     * Gets the PO dashboard's NCD, eye-care, and cataract card counts, scoped to the PO's whole team
     * when no SK/SS is selected, to a single SK when only {@code skId} is given, or to a single SS
     * when both {@code skId} and {@code ssId} are given.
     */
    PractitionerDashboardCountDTO getPoDashboardCount(DashboardDetailsRequestDTO requestDTO);

    /**
     * Gets the FO dashboard's NCD, eye-care, and cataract card counts. Works exactly like the PO
     * dashboard ({@link #getPoDashboardCount}), keyed by {@code foId} instead of {@code poId}.
     */
    PractitionerDashboardCountDTO getFoDashboardCount(DashboardDetailsRequestDTO requestDTO);
}
