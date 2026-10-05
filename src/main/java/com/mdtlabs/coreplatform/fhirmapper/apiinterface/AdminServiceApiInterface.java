package com.mdtlabs.coreplatform.fhirmapper.apiinterface;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.MedicationDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.AdminServiceApiResponse;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.SearchRequestDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaShebikaDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.VillageDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.LabTestCustomizationDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.FeignConfig;

import java.util.List;
import java.util.Map;

/**
 * Interface for admin-service communication.
 * <p>
 * This interface facilitates the interaction with the admin-service, specifically for operations
 * related to health facilities. It defines methods for fetching health facility details based on
 * FHIR ID. The {@link FeignClient} annotation is used to specify the service name and URL, which
 * are dynamically resolved from the application's configuration.
 * </p>
 *
 * @author Ragul Venkatesan
 * @since Jul 18, 2024
 */
@FeignClient(name = "admin-service", url = "${app.admin-service}", configuration = FeignConfig.class)
public interface AdminServiceApiInterface {

    /**
     * Fetches health facility details by FHIR ID.
     * <p>
     * Sends a POST request to the admin-service to retrieve details of a health facility identified
     * by its FHIR ID. Requires authorization and client headers for authentication and context.
     * </p>
     *
     * @param authorization The authorization token.
     * @param client        The client identifier.
     * @param requestDTO    The request containing the FHIR ID.
     * @return The {@link HealthFacilityRequestDTO} containing health facility details.
     */
    @PostMapping("/healthfacility/details-by-fhir-id")
    HealthFacilityRequestDTO getHealthFacilityByFhirId(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                                       @RequestHeader(Constants.CLIENT) String client,
                                                       @RequestBody RequestDTO requestDTO);

    /**
     * <p>
     *  Sends a POST request to the admin-service to retrieve details of a labTest Customization details
     *  by its name. Requires authorization and client headers for authentication and context.
     * </p>
     *
     * @param authorization The authorization token
     * @param client The client identifier
     * @param requestDTO The request containing the name.
     * @return The {@link LabTestCustomizationDTO} containing labTestCustomization details.
     */
    @PostMapping("lab-test-customization/search")
    LabTestCustomizationDTO getLabTestCustomizationByName(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                                          @RequestHeader(Constants.CLIENT) String client,
                                                          @RequestBody SearchRequestDTO requestDTO);

    /**
     * <p>
     *     This method used to get village sequence details based on the villageId.
     * </p>
     *
     * @param authorization The authorization token
     * @param client The client identifier
     * @param requestDTO The request containing villageId.
     * @return Long village member sequence details.
     */
    @PostMapping("/village/member-sequence")
    Long getMemberSequenceByVillageId(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                            @RequestHeader(Constants.CLIENT) String client,
                                            @RequestBody SearchRequestDTO requestDTO);

    /**
     * <p>
     *     This method used to get village household sequence details based on the villageId.
     * </p>
     *
     * @param authorization The authorization token
     * @param client The client identifier
     * @param requestDTO The request containing village id.
     * @return Long village household sequence details.
     */
    @PostMapping("/village/household-sequence")
    Long getHouseholdSequenceByVillageId(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                               @RequestHeader(Constants.CLIENT) String client,
                               @RequestBody SearchRequestDTO requestDTO);

    /**
     * <p>
     *     This method used to get village details based on the villageId.
     * </p>
     *
     * @param authorization The authorization token
     * @param client The client identifier
     * @param requestDTO The request containing village id.
     * @return Long village household sequence details.
     */
    @PostMapping("/village")
    VillageDTO getVillageDetailsByVillageId(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                         @RequestHeader(Constants.CLIENT) String client,
                                         @RequestBody SearchRequestDTO requestDTO);

    /**
     * <p>
     *  Sends a POST request to the admin-service to retrieve details of a medication Customization details
     *  by its id. Requires authorization and client headers for authentication and context.
     * </p>
     *
     * @param authorization The authorization token
     * @param client The client identifier
     * @param ids The request containing the medication ids.
     * @return The {@link LabTestCustomizationDTO} containing labTestCustomization details.
     */
    @PostMapping("medication/search-by-ids")
    List<MedicationDTO> getAllMedicationByIds(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                              @RequestHeader(Constants.CLIENT) String client,
                                              @RequestBody List<Long> ids);

    /**
     * <p>
     *  Sends a GET request to the admin-service to retrieve every SS (Shasthya Shebika) assigned to
     *  a given SK (Shasthya Kormi), each including its assigned sub-villages. Used by the SK/PO/FO
     *  dashboard count APIs to resolve the sub-villages in scope for a selected SK.
     * </p>
     * <p>
     *  <b>Access dependency:</b> admin-service documents this endpoint as SUPER_ADMIN and
     *  SHASTIYA_KORMI only. The PO and FO dashboards (SK selected) are able to call it solely because
     *  PROGRAM_ORGANIZER and FIELD_ORGANIZER are in {@code Constants.MOBILE_APP_ROLES}, which bypass the
     *  {@code api_role_permission} check. If that bypass list shrinks, those calls will fail with 403
     *  unless this endpoint is granted to PO/FO.
     * </p>
     *
     * @param authorization The authorization token
     * @param client The client identifier
     * @param shasthyaKormiId The internal Shasthya Kormi user id.
     * @return The {@link ShasthyaShebikaDTO} list assigned to the given SK.
     */
    @GetMapping("/shasthya-shebika/by-shasthya-kormi-id/{shasthyaKormiId}")
    List<ShasthyaShebikaDTO> getShasthyaShebikasByShasthyaKormiId(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                                                  @RequestHeader(Constants.CLIENT) String client,
                                                                  @PathVariable("shasthyaKormiId") Long shasthyaKormiId);

    /**
     * <p>
     *  Sends a POST request to the admin-service to retrieve every SS (Shasthya Shebika) assigned to
     *  each of the given SK (Shasthya Kormi) ids, batched, grouped by SK id. Mirrors {@code
     *  StaticDataServiceImpl.fetchShebikasForLinkedKormis}: used by the PO dashboard count API to
     *  resolve the sub-village scope for a PO's whole team when no SK/SS is selected. The admin-service
     *  controller wraps this response in its {@code ApiResponse} envelope, unlike the single-id
     *  variant above.
     * </p>
     * <p>
     *  <b>Access dependency:</b> {@code api_role_permission} grants {@code POST
     *  /shasthya-shebika/by-shasthya-kormi-id} to SUPER_ADMIN and SHASTIYA_KORMI only. The PO/FO
     *  dashboard with no SK selected works solely because PROGRAM_ORGANIZER and FIELD_ORGANIZER are in
     *  {@code Constants.MOBILE_APP_ROLES}, which bypass that check. If that bypass list ever shrinks, the
     *  no-SK PO/FO dashboard breaks with a 403 unless this endpoint is granted to PO/FO.
     * </p>
     *
     * @param authorization The authorization token
     * @param client The client identifier
     * @param shasthyaKormiIds The internal Shasthya Kormi user ids.
     * @return Envelope whose {@code data} maps each SK id to its {@link ShasthyaShebikaDTO} list.
     */
    @PostMapping("/shasthya-shebika/by-shasthya-kormi-id")
    AdminServiceApiResponse<Map<Long, List<ShasthyaShebikaDTO>>> getShasthyaShebikasByShasthyaKormiIds(
            @RequestHeader(Constants.AUTHORIZATION) String authorization,
            @RequestHeader(Constants.CLIENT) String client,
            @RequestBody List<Long> shasthyaKormiIds);

}
