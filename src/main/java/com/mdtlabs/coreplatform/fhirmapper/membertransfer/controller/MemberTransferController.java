package com.mdtlabs.coreplatform.fhirmapper.membertransfer.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.MemberTransferPageDTO;
import com.mdtlabs.coreplatform.fhirmapper.membertransfer.service.MemberTransferQuery;
import com.mdtlabs.coreplatform.fhirmapper.membertransfer.service.MemberTransferService;

/**
 * Internal endpoint called by spice-service for the Member Transfer search.
 */
@RestController
@RequestMapping("/member-transfer")
public class MemberTransferController {

    private final MemberTransferService memberTransferService;

    public MemberTransferController(MemberTransferService memberTransferService) {
        this.memberTransferService = memberTransferService;
    }

    /**
     * One page of SK-registered members (including external members) in a union and village, across the whole
     * country.
     *
     * @param districtId district id; its FHIR partition is searched instead of all partitions
     * @param unionId   union id
     * @param villageId village (sub-village) id
     * @param skip      members to skip
     * @param limit     page size
     * @param gender    optional gender code
     * @param minAge    optional minimum age in years
     * @param maxAge    optional maximum age in years
     * @param search    optional text: letters -> name contains; digits -> exact NID or phone
     * @return matching members and the total match count
     */
    @GetMapping("/member-list")
    public MemberTransferPageDTO getMemberList(@RequestParam Long districtId, @RequestParam Long unionId, @RequestParam Long villageId,
                                               @RequestParam(defaultValue = "0") int skip,
                                               @RequestParam(defaultValue = "20") int limit,
                                               @RequestParam(required = false) String gender,
                                               @RequestParam(required = false) Integer minAge,
                                               @RequestParam(required = false) Integer maxAge,
                                               @RequestParam(required = false) String search) {
        return memberTransferService.getSkRegisteredMembers(new MemberTransferQuery(districtId, unionId, villageId,
                skip, limit, new MemberTransferQuery.Filters(gender, minAge, maxAge, search)));
    }
}
