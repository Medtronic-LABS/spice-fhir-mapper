package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import org.apache.commons.lang3.StringUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.exception.ServicesException;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.respository.DistrictCodeRepository;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.respository.HealthFacilityDistrictRepository;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.respository.UserDistrictRepository;

import lombok.RequiredArgsConstructor;

/**
 * Resolves a facility (FHIR Organization id) to its HAPI FHIR district partition code
 * (UHIS-1882/UHIS-1883), caching the result for an hour per facility - mirroring
 * {@code OrganizationUtil}'s caching window, since the org/district hierarchy is UI-uploaded
 * and low-churn.
 */
@Component
@RequiredArgsConstructor
public class DistrictPartitionResolver {

    private static final String CACHE_KEY_PREFIX = "district-partition:";
    private static final String USER_DISTRICT_CACHE_KEY_PREFIX = "user-district:";
    private static final String DISTRICT_ID_CACHE_KEY_PREFIX = "district-id-code:";
    private static final long CACHE_TTL_HOURS = 1L;

    private final HealthFacilityDistrictRepository healthFacilityDistrictRepository;

    private final UserDistrictRepository userDistrictRepository;

    private final DistrictCodeRepository districtCodeRepository;

    private final RedisTemplate<String, String> districtPartitionRedisTemplate;

    /**
     * @param organizationFhirId the facility's FHIR Organization id (e.g. from
     *                           {@code ProvenanceDTO.organizationId})
     * @return the facility's district code (HAPI partition name)
     * @throws ServicesException if the facility has no resolvable district - a bad/unknown
     *                            organization id on a write is a data problem worth surfacing,
     *                            not silently defaulting to the shared partition.
     */
    public String resolveDistrictCode(String organizationFhirId) {
        String cacheKey = CACHE_KEY_PREFIX + organizationFhirId;
        String cached = districtPartitionRedisTemplate.opsForValue().get(cacheKey);
        if (Objects.nonNull(cached)) {
            return cached;
        }
        Optional<String> districtCode = healthFacilityDistrictRepository.findDistrictCodeByFhirId(organizationFhirId);
        if (districtCode.isEmpty()) {
            throw new ServicesException(1006,
                    "Cannot resolve a FHIR partition: no district found for facility organizationId=" + organizationFhirId);
        }
        districtPartitionRedisTemplate.opsForValue().set(cacheKey, districtCode.get());
        districtPartitionRedisTemplate.expire(cacheKey, CACHE_TTL_HOURS, TimeUnit.HOURS);
        return districtCode.get();
    }

    /**
     * Resolves a user's own single FHIR read-partition district from their DB user id - the same
     * resolution auth-service's {@code AuthenticationSuccess.resolveDistrictCode(User)} applies at
     * login, re-expressed to start from a bare id (see {@link UserDistrictRepository}). Used only
     * to let the JOB_USER-driven async offline-sync consumer borrow the *real target user's* own
     * district for that one request's ambient reads, instead of falling back to an unscoped
     * cross-partition search under JOB_USER's own (irrelevant) ambient district - see
     * {@code JobUserDistrictOverrideFilter}.
     * <p>
     * Cached for an hour per user, same convention as {@link #resolveDistrictCode(String)} - this
     * matters more here, since one user can appear across many household-member/assessment
     * records within a single offline-sync batch. A user with no single resolvable district (none,
     * or more than one, or a Telecounselor role) caches as "unresolved" too, so repeated lookups
     * within the TTL window don't re-hit the database.
     * </p>
     *
     * @param userId the target user's DB user id
     * @return the resolved district code, or {@code null} if unresolved (caller should leave the
     * existing ambient/fallback behavior untouched in that case)
     */
    public String resolveDistrictCodeForUser(Long userId) {
        if (Objects.isNull(userId)) {
            return null;
        }
        String cacheKey = USER_DISTRICT_CACHE_KEY_PREFIX + userId;
        String cached = districtPartitionRedisTemplate.opsForValue().get(cacheKey);
        if (Objects.nonNull(cached)) {
            return StringUtils.isBlank(cached) ? null : cached;
        }
        String resolved = resolveDistrictCodeForUserUncached(userId);
        districtPartitionRedisTemplate.opsForValue().set(cacheKey, Objects.nonNull(resolved) ? resolved : "");
        districtPartitionRedisTemplate.expire(cacheKey, CACHE_TTL_HOURS, TimeUnit.HOURS);
        return resolved;
    }

    /**
     * Resolves a district's FHIR partition code from its DB id, cached for an hour like the other lookups here.
     *
     * @param districtId district table id
     * @return the district code, or {@code null} if unknown (callers fall back to a cross-partition read)
     */
    public String resolveDistrictCodeByDistrictId(Long districtId) {
        if (Objects.isNull(districtId)) {
            return null;
        }
        String cacheKey = DISTRICT_ID_CACHE_KEY_PREFIX + districtId;
        String cached = districtPartitionRedisTemplate.opsForValue().get(cacheKey);
        if (Objects.nonNull(cached)) {
            return StringUtils.isBlank(cached) ? null : cached;
        }
        String resolved = districtCodeRepository.findCodeById(districtId).orElse(null);
        districtPartitionRedisTemplate.opsForValue().set(cacheKey, Objects.nonNull(resolved) ? resolved : "");
        districtPartitionRedisTemplate.expire(cacheKey, CACHE_TTL_HOURS, TimeUnit.HOURS);
        return resolved;
    }

    private String resolveDistrictCodeForUserUncached(Long userId) {
        if (userDistrictRepository.isTelecounselor(userId, Constants.TELECOUNSELOR_ROLES)) {
            return null;
        }
        Set<String> villageDistrictCodes = userDistrictRepository.findDistrictCodesByUserVillages(userId);
        if (!villageDistrictCodes.isEmpty()) {
            return villageDistrictCodes.size() == 1 ? villageDistrictCodes.iterator().next() : null;
        }
        Set<String> organizationDistrictCodes = userDistrictRepository.findDistrictCodesByUserOrganizations(userId);
        return organizationDistrictCodes.size() == 1 ? organizationDistrictCodes.iterator().next() : null;
    }
}
