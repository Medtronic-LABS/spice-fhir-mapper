package com.mdtlabs.coreplatform.fhirmapper.apiinterface;

import java.util.Map;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

import com.mdtlabs.coreplatform.commonservice.common.Constants;


/**
 * <p>
 * This interface is used to access cql service APIs.
 * </p>
 *
 * @author Vishwaeaswaran M created on May 20, 2024
 */
@FeignClient(name = "cql-service", url = "${app.cql-service}")
public interface CqlApiInterface {

    @PostMapping("/cql/evaluate-encounter")
    ResponseEntity<Map<String, Object>> evaluateByEncounterId(
            @RequestParam(name = Constants.ID) String encounterId,
            @RequestHeader(Constants.AUTHORIZATION_HEADER) String token,
            @RequestHeader(Constants.HEADER_CLIENT) String client);

    @GetMapping("/cql/anc-result")
    ResponseEntity<Map<String, Object>> getAncResultByPatientId(
            @RequestParam(name = Constants.ID) String patientId,
            @RequestHeader(Constants.AUTHORIZATION_HEADER) String token,
            @RequestHeader(Constants.HEADER_CLIENT) String client);

}
