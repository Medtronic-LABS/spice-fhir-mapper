package com.mdtlabs.coreplatform.fhirmapper.apiinterface;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserFhirSummaryDTO;
import com.mdtlabs.coreplatform.fhirmapper.FeignConfig;

/**
 * Interface for user-service communication.
 * <p>
 * Used to resolve a FHIR Practitioner id back to user-service's internal (admin-service-shared)
 * numeric user id — the id space several relational lookups (e.g. Shasthya Shebika assignment)
 * are keyed by, and which cannot be derived from FHIR data alone.
 * </p>
 */
@FeignClient(name = "user-service", url = "${app.user-service}", configuration = FeignConfig.class)
public interface UserServiceApiInterface {

    /**
     * <p>
     * Resolves active users by FHIR Practitioner id.
     * </p>
     *
     * @param authorization The authorization token
     * @param client The client identifier
     * @param fhirIds Practitioner FHIR ids to resolve.
     * @return Matching {@link UserFhirSummaryDTO} summaries, empty when no matches.
     */
    @PostMapping("/user/by-fhir-ids")
    ResponseEntity<List<UserFhirSummaryDTO>> getUsersByFhirIds(
            @RequestHeader(Constants.AUTHORIZATION) String authorization,
            @RequestHeader(Constants.CLIENT) String client,
            @RequestBody List<String> fhirIds);

}
