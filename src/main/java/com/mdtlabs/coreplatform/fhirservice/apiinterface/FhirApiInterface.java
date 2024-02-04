package com.mdtlabs.coreplatform.fhirservice.apiinterface;

import java.util.Map;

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
@FeignClient(name = "fhir-service", url = "${app.fhir-server-url}")
public interface FhirApiInterface {

    @PostMapping("/fhir")
    public ResponseEntity<Object> createBundle(@RequestBody Map<String, Object> request);

    @PostMapping("/fhir/Patient")
    public ResponseEntity<Object> getPatient(@RequestParam String request, @RequestParam String count, @RequestParam String offset);

}
