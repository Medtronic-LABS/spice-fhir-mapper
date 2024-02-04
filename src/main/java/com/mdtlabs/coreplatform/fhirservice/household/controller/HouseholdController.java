package com.mdtlabs.coreplatform.fhirservice.household.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.fhirservice.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.fhirservice.household.service.HouseholdService;

/**
 * <p>
 * This class is a controller class to perform operation on Household
 * operations.
 * </p>
 *
 * @author Nandhakumar karthikeyan created on Feb 05, 2024
 */
@RestController
@RequestMapping(value = "/household")
@Validated
public class HouseholdController {

    @Autowired
    private HouseholdService householdService;

    /**
     * Creates new household.
     *
     * @param householdDto - householdDto dto
     * @return householdDto Entity
     */
    @PostMapping("/create")
    public ResponseEntity createHousehold(@RequestBody List<HouseholdDTO> householdDTO) {
        return householdService.createHousehold(householdDTO);
    }

}
