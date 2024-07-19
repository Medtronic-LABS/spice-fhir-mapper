package com.mdtlabs.coreplatform.fhirmapper.apiinterface;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.HealthFacilityRequestDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;

/**
 * <p>
 *    This interface is used to communicate with the admin-service.
 * </p>
 *
 * @author Ragul Venkatesan
 * @since Jul 18, 2024
 */

@FeignClient(name = "admin-service", url = "${app.admin-service}")
public interface AdminServiceApiInterface {

    @PostMapping("/healthfacility/details-by-fhir-id")
    HealthFacilityRequestDTO getHealthFacilityByFhirId(@RequestHeader(Constants.AUTHORIZATION) String authorization,
                                                       @RequestHeader(Constants.CLIENT) String client,
                                                       @RequestBody RequestDTO requestDTO);

}
