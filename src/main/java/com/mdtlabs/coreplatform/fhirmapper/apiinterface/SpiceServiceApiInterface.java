package com.mdtlabs.coreplatform.fhirmapper.apiinterface;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import feign.FeignException;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;


/**
 * This API interface used to interact with FHIR mapper
 *
 * @author Denisha J
 */
@FeignClient(name = "spice-service", url = "${app.spice-service}")
public interface SpiceServiceApiInterface {

    /**
     * Creates a Member Link notification to map with household
     *
     * @param token              auth token
     * @param client             auth client
     * @param householdMemberDTO HouseholdMemberDTO DTO
     * @throws FeignException
     */
    @PostMapping("/household-member-link/create")
    public void createHouseholdMemberLink(@RequestHeader("Authorization") String token, @RequestHeader("client") String client, @RequestBody HouseholdMemberDTO householdMemberDTO) throws FeignException;

}
