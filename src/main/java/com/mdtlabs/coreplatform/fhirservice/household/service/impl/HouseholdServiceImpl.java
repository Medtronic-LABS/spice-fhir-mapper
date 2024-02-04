package com.mdtlabs.coreplatform.fhirservice.household.service.impl;

import java.util.List;
import java.util.Objects;

import com.mdtlabs.coreplatform.fhirservice.common.dto.FhirResponseDTO;
import org.hl7.fhir.r4.model.Bundle;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.mdtlabs.coreplatform.commonservice.common.CommonUtil;
import com.mdtlabs.coreplatform.fhirservice.common.Constants;
import com.mdtlabs.coreplatform.fhirservice.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.fhirservice.common.utils.RestTemplateUtil;
import com.mdtlabs.coreplatform.fhirservice.fhirMapper.FhirMapper;
import com.mdtlabs.coreplatform.fhirservice.household.service.HouseholdService;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.parser.IParser;

/**
 * <p>
 * This class is a service class to perform operation on Household
 * operations.
 * </p>
 *
 * @author Nandhakumar karthikeyan created on Feb 05, 2024
 */
@Service
public class HouseholdServiceImpl implements HouseholdService {

    @Value("${app.fhir-server-url}")
    private String fhirServerUrl;

    @Autowired
    private FhirMapper fhirMapper;

    @Autowired
    private RestTemplateUtil restTemplate;

    @Override
    public ResponseEntity createHousehold(List<HouseholdDTO> householdDTO) {
        FhirContext fhirContext = new FhirContext();
        Bundle bundle = fhirMapper.setGroupAndRelatedPerson(householdDTO);
        IParser parser = fhirContext.newJsonParser();
        String bundleDto = parser.encodeResourceToString(bundle);

        HttpHeaders headers = new HttpHeaders();
        headers.set(Constants.CLIENT, CommonUtil.getClient());
        headers.set(Constants.AUTHORIZATION, CommonUtil.getAuthToken());
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> requestEntity = new HttpEntity<>(bundleDto, headers);
        return restTemplate.postRequest(fhirServerUrl, requestEntity, FhirResponseDTO.class);
    }

}
