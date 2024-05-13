package com.mdtlabs.coreplatform.fhirmapper.apiinterface;

import java.util.Map;

import com.mdtlabs.coreplatform.fhirmapper.FeignConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;


/**
 * <p>
 * This interface is used to access fhir service APIs.
 * </p>
 *
 * @author Nandhakumar karthikeyan created on Feb 05, 2024
 */
@FeignClient(name = "fhir-server", url = "${app.fhir-server-url}", configuration = FeignConfig.class)
public interface FhirApiInterface {

    @PostMapping("/fhir")
    public ResponseEntity<Object> createBundle(@RequestBody Map<String, Object> request);

    @PostMapping("/fhir/Patient")
    public ResponseEntity<Object> getPatient(@RequestParam String request, @RequestParam String count, @RequestParam String offset);

}
