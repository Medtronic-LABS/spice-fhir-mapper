package com.mdtlabs.coreplatform.fhirmapper.membertransfer.service;

import com.mdtlabs.coreplatform.fhirmapper.common.dto.MemberTransferPageDTO;

/**
 * Country-wide source-member lookup for Member Transfer.
 */
public interface MemberTransferService {

    /**
     * One page of active members registered by a Shasthya Kormi (including external members) in the given union
     * and village, read across all FHIR partitions, newest first.
     *
     * @param unionId   union ({@code village} table) id
     * @param villageId village ({@code sub_village} table) id
     * @param skip      number of matching members to skip (>= 0)
     * @param limit     page size (> 0)
     * @param gender    optional FHIR gender code ({@code male}, {@code female}, {@code other}); null for any
     * @param minAge    optional minimum age in completed years (inclusive); null for no lower bound
     * @param maxAge    optional maximum age in completed years (inclusive); null for no upper bound
     * @return the page and the total number of matching members
     */
    MemberTransferPageDTO getSkRegisteredMembers(Long unionId, Long villageId, int skip, int limit, String gender,
                                                 Integer minAge, Integer maxAge);
}
