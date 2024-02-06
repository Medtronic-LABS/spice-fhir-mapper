package com.mdtlabs.coreplatform.fhirmapper.apiinterface;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import feign.FeignException;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.ContextsDTO;
import org.springframework.web.bind.annotation.RequestHeader;

/**
 * <p>
 * This interface is used to access auth service APIs.
 * </p>
 *
 * @author Nandhakumar karthikeyan created on Feb 05, 2024
 */
@FeignClient(name = "auth-service", url = "${app.auth-service}")
public interface AuthServiceApiInterface {

    @PostMapping("/authenticate")
    public ContextsDTO validateToken(@RequestHeader(Constants.AUTHORIZATION) String token, @RequestHeader(Constants.CLIENT) String client) throws FeignException;
}
