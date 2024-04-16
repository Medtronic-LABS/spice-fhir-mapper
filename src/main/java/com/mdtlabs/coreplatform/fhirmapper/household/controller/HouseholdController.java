package com.mdtlabs.coreplatform.fhirmapper.household.controller;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdMemberSequenceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdSequenceDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.dto.RequestDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.HouseholdDTO;
import com.mdtlabs.coreplatform.fhirmapper.household.service.HouseholdService;

import java.util.List;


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
     * @param householdDTO - householdDto dto
     * @return householdDto Entity
     */
    @PostMapping("/create")
    public HouseholdDTO createHousehold(@RequestBody HouseholdDTO householdDTO) {
        return householdService.createHousehold(householdDTO);
    }

    /**
     * Get a household form FHIR DB.
     *
     * @param householdId - householdDto dto
     * @return householdDto Entity
     */
    @GetMapping("/{householdId}")
    public HouseholdDTO getHouseHold(@PathVariable(value = "householdId") String householdId) {
        return householdService.getHousehold(householdId);
    }

    /**
     * Creates new household Member.
     *
     * @param householdMember - HouseholdMember Entity
     * @return HouseholdMember Entity
     */
    @PostMapping("/create-member")
    public HouseholdMemberDTO createHouseholdMember(@RequestBody HouseholdMemberDTO householdMember) {
        return householdService.createHouseholdMember(householdMember);
    }

    /**
     * Update Household Details
     *
     * @param householdDTO - Household Entity
     * @return HouseholdDTO Entity
     */
    @PostMapping("/update")
    public HouseholdDTO updateHousehold(@RequestBody HouseholdDTO householdDTO) {
        return householdService.updateHousehold(householdDTO);
    }

    /**
     * Update household Member.
     *
     * @param HouseholdMemberDTO - HouseholdMember Entity
     * @return HouseholdMember Entity
     */
    @PostMapping("/update-member")
    public HouseholdMemberDTO updateHouseholdMember(@RequestBody HouseholdMemberDTO householdMember) {
        return householdService.updateHouseholdMember(householdMember);
    }

    /**
     * Retrieve household list.
     *
     * @param request - RequestDTO Entity
     * @return HouseholdDTO List
     */
    @PostMapping("/list")
    public List<HouseholdDTO> getHouseholdList(@RequestBody RequestDTO request) {
        return householdService.getHouseholdList(request);
    }

    /**
     * Retrieve household member list.
     *
     * @param request - RequestDTO Entity
     * @return HouseholdMemberDTO List
     */
    @PostMapping("/member/list")
    public List<HouseholdMemberDTO> getHouseholdMemberList(@RequestBody RequestDTO request) {
        return householdService.getHouseholdMemberList(request);
    }

    /**
     * Get Household sequence by village
     *
     * @param request - RequestDTO Entity
     * @return HouseholdSequenceDTO
     */
    @PostMapping("/sequence")
    public HouseholdSequenceDTO getHouseholdSequenceByVillage(@RequestBody RequestDTO request) {
        return householdService.getHouseholdSequenceByVillage(request);
    }

    /**
     * Get Household member sequence by village
     *
     * @param request - RequestDTO Entity
     * @return HouseholdMemberSequenceDTO list
     */
    @PostMapping("/member/sequence")
    public List<HouseholdMemberSequenceDTO> getHouseholdMemberSequenceByVillage(@RequestBody RequestDTO request) {
        return householdService.getHouseholdMemberSequenceByVillage(request);
    }

}
