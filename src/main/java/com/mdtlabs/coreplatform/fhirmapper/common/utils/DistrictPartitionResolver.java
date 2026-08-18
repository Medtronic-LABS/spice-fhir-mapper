package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.commonservice.common.exception.ServicesException;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.respository.HealthFacilityDistrictRepository;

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
    private static final long CACHE_TTL_HOURS = 1L;

    private final HealthFacilityDistrictRepository healthFacilityDistrictRepository;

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
}
