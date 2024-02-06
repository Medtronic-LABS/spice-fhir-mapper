package com.mdtlabs.coreplatform.fhirmapper.apiinterface;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.ApiRolePermission;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import com.mdtlabs.coreplatform.commonservice.common.model.dto.ContextsDTO;

import java.util.List;

/**
 * <p>
 * This interface is used to access admin service APIs.
 * </p>
 *
 * @author Nandhakumar karthikeyan created on Feb 05, 2024
 */
@FeignClient(name = "admin-service", url = "${app.admin-service}")
public interface AdminServiceApiInterface {

    @GetMapping("/api-role-permissions/${serviceName}")
    public List<ApiRolePermission> getApiRolePermissions(@RequestHeader(Constants.AUTHORIZATION) String token, @RequestHeader(Constants.CLIENT) String client, @PathVariable(value = Constants.SERVICE_NAME) String serviceName);
}
