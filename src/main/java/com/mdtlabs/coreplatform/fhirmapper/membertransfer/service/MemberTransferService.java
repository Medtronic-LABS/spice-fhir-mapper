package com.mdtlabs.coreplatform.fhirmapper.membertransfer.service;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.MemberTransferPageDTO;

/**
 * Country-wide source-member lookup for Member Transfer.
 */
public interface MemberTransferService {

    /**
     * One page of active members registered by a Shasthya Kormi (including external members) in the given union
     * and village, read from the district's FHIR partition, newest first.
     *
     * @param query district, union, village, page, and optional gender, age, and text filters
     * @return the page and the total number of matching members
     */
    MemberTransferPageDTO getSkRegisteredMembers(MemberTransferQuery query);
}
