package com.mdtlabs.coreplatform.fhirmapper.apiinterface;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.ShasthyaKormiUserSummaryDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserFhirSummaryDTO;
import com.mdtlabs.coreplatform.fhirmapper.FeignConfig;

/**
 * Interface for user-service communication.
 * <p>
 * Used by the SK/PO dashboard count APIs to resolve a FHIR Practitioner id back to
 * user-service's internal user id (e.g. the Shasthya Kormi id space that sub-village
 * assignments are keyed on).
 * </p>
 */
@FeignClient(name = "user-service", url = "${app.user-service}", configuration = FeignConfig.class)
public interface UserServiceApiInterface {

    /**
     * <p>
     *  Sends a POST request to user-service to resolve FHIR Practitioner ids to their internal
     *  user summaries (id, name, role).
     * </p>
     * <p>
     *  <b>Access dependency:</b> no {@code api_role_permission} entry grants this endpoint to PO/FO. The
     *  PO/FO dashboards can call it only because PROGRAM_ORGANIZER and FIELD_ORGANIZER are in {@code
     *  Constants.MOBILE_APP_ROLES}, which bypass that check; if that list shrinks, they will get a 403.
     * </p>
     *
     * @param authorization The authorization token
     * @param client The client identifier
     * @param fhirIds The FHIR Practitioner ids to resolve.
     * @return The {@link UserFhirSummaryDTO} list matching the given FHIR ids.
     */
    @PostMapping("/user/by-fhir-ids")
    ResponseEntity<List<UserFhirSummaryDTO>> getUsersByFhirIds(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                                                @RequestHeader(Constants.CLIENT) String client,
                                                                @RequestBody List<String> fhirIds);

    /**
     * <p>
     *  Sends a POST request to user-service to resolve the village ids assigned to a user
     *  (user-village mapping). Used by the PO dashboard count API: a PO's own assigned villages are
     *  the geographic scope of their whole team, when no SK/SS scope is selected.
     * </p>
     * <p>
     *  <b>Access:</b> granted to PO/FO by user-service migration {@code
     *  V2026_09_22_004__ADD_PO_FO_VILLAGE_LOOKUP_API_PERMISSIONS}, so it does not rely on the {@code
     *  Constants.MOBILE_APP_ROLES} bypass of the API role check.
     * </p>
     *
     * @param authorization The authorization token
     * @param client The client identifier
     * @param userId The internal user id.
     * @return The village ids assigned to the given user.
     */
    @PostMapping("/user/village-ids/{userId}")
    ResponseEntity<List<Long>> getUserVillageIds(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                                  @RequestHeader(Constants.CLIENT) String client,
                                                  @PathVariable("userId") Long userId);

    /**
     * <p>
     *  Sends a POST request to user-service to resolve the Shasthya Kormis whose own assigned
     *  villages intersect the given village ids. Used by the PO dashboard count API, mirroring
     *  {@code StaticDataServiceImpl.populateShasthyaKormisIfProgramOrFieldOrganizer}: this is how a
     *  PO's "team" of SKs is resolved (village-membership intersection, not a reporting-line table).
     * </p>
     * <p>
     *  <b>Access:</b> granted to PO/FO by user-service migration {@code
     *  V2026_09_22_004__ADD_PO_FO_VILLAGE_LOOKUP_API_PERMISSIONS}, so it does not rely on the {@code
     *  Constants.MOBILE_APP_ROLES} bypass of the API role check.
     * </p>
     *
     * @param authorization The authorization token
     * @param client The client identifier
     * @param villageIds The village ids to match against each Shasthya Kormi's own villages.
     * @return The {@link ShasthyaKormiUserSummaryDTO} list whose villages intersect the given ids.
     */
    @PostMapping("/user/shasthya-kormi-by-village-ids")
    ResponseEntity<List<ShasthyaKormiUserSummaryDTO>> getShasthyaKormiUsersByVillageIds(
            @RequestHeader(Constants.AUTHORIZATION) String authorization,
            @RequestHeader(Constants.CLIENT) String client,
            @RequestBody List<Long> villageIds);
}
