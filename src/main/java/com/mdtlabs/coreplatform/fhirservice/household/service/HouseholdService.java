package com.mdtlabs.coreplatform.fhirservice.household.service;

import java.util.List;

import com.mdtlabs.coreplatform.fhirservice.common.dto.HouseholdDTO;
import org.springframework.http.ResponseEntity;

/**
 * <p>
 * This class is a service class to perform operation on Household
 * operations.
 * </p>
 *
 * @author Nandhakumar karthikeyan created on Feb 05, 2024
 */
public interface HouseholdService {


    /**
     * The function creates a household using a list of household DTOs and returns a ResponseEntity with a
     * string.
     *
     * @param householdDTO A list of HouseholdDTO objects.
     * @return The method is returning a ResponseEntity object with a generic type of String.
     */
    public ResponseEntity createHousehold(List<HouseholdDTO> householdDTO);

}
