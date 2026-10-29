package com.mdtlabs.coreplatform.fhirmapper.membertransfer.service;

/**
 * Inputs for one page of the member-transfer source search.
 *
 * @param districtId district whose FHIR partition is searched
 * @param unionId    union id
 * @param villageId  village id
 * @param skip       members to skip
 * @param limit      page size
 * @param filters    optional gender, age, and text filters
 */
public record MemberTransferQuery(Long districtId, Long unionId, Long villageId, int skip, int limit,
                                  Filters filters) {

    /**
     * Optional filters. A null field means any value is allowed.
     *
     * @param gender text gender code
     * @param minAge minimum age in completed years
     * @param maxAge maximum age in completed years
     * @param search letters match a name; digits match NID or phone
     */
    public record Filters(String gender, Integer minAge, Integer maxAge, String search) {
    }
}
