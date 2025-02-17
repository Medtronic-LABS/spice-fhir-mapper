package com.mdtlabs.coreplatform.fhirmapper.immunisation.controller;

import java.util.List;
import java.util.Map;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.ImmunisationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ImmunisationRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.ImmunisationSummaryDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.immunisation.service.ImmunisationService;

/**
 * Controller for handling immunisation-related requests.
 * <p>
 * This controller provides endpoints for managing immunisation, including listing, creating,
 * and retrieving immunisation details and creating summary.
 * It leverages the {@link ImmunisationService} for the business logic associated with each operation.
 * </p>
 *
 * @author Premkalyan Sekar
 * @since Created on Feb 14, 2025.
 */
@RestController
@RequestMapping(value = "/immunisation")
@Validated
public class ImmunisationController {

    private final ImmunisationService immunisationService;

    public ImmunisationController(ImmunisationService immunisationService) {
        this.immunisationService = immunisationService;
    }

    /**
     * <p>
     *     Create or Update the patient Immunisation resource and its details.
     * </p>
     *
     * @param requestDTO - RequestDTO holds param data to create immunisation.
     * @return SuccessResponse containing the retrieved {@link Map<String, String>}.
     */
    @PostMapping("/create")
    public Map<String, String> createImmunisation(@RequestBody ImmunisationRequestDTO requestDTO) {
        return immunisationService.createOrUpdateImmunisation(requestDTO);
    }

    /**
     * <p>
     *     Retrieves the list of Immunisation details with respect to patient details.
     * </p>
     *
     * @param requestDTO - RequestDTO holds param data to fetch immunisation details.
     * @return SuccessResponse containing the retrieved {@link ImmunisationDTO}.
     */
    @PostMapping("/list")
    public List<ImmunisationDTO> getImmunisation(@RequestBody RequestDTO requestDTO) {
        return immunisationService.getImmunisation(requestDTO);
    }

    /**
     * <p>
     *     Get the immunisation summary details.
     * </p>
     *
     * @param requestDTO - RequestDTO holds param data to get immunisation summary details.
     * @return SuccessResponse containing the retrieved {@link ImmunisationSummaryDTO}.
     */
    @PostMapping("/detail")
    public ImmunisationSummaryDTO getImmunisationSummary(@RequestBody RequestDTO requestDTO) {
        return immunisationService.getImmunisationSummary(requestDTO);
    }

    /**
     * <p>
     *     Method used to Create the immunisation summary details.
     * </p>
     *
     * @param request  - RequestDTO holds param data to create immunisation summary details.
     * @return SuccessResponse containing the retrieved {@link ImmunisationSummaryDTO}.
     */
    @PostMapping("/create-summary")
    public Map<String, String> createImmunisationSummary(@RequestBody ImmunisationSummaryDTO request) {
        return immunisationService.createImmunisationSummary(request);
    }
}
