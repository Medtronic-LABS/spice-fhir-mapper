package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import org.apache.commons.lang3.StringUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.RoleDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.exception.ServicesException;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.respository.ChiefdomDistrictRepository;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.respository.DistrictCodeRepository;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.respository.HealthFacilityDistrictRepository;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.respository.UserDistrictRepository;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.respository.VillageDistrictRepository;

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
    private static final String UPAZILA_DISTRICT_CACHE_KEY_PREFIX = "upazila-district:";
    private static final String VILLAGE_DISTRICT_CACHE_KEY_PREFIX = "village-district:";
    private static final String PATIENT_PARTITION_CACHE_KEY_PREFIX = "patient-partition:";

    /** Message codes (error_messages.properties) for an Upazila that cannot be routed to a partition. */
    public static final int UPAZILA_NOT_FOUND_CODE = 20502;
    public static final int UPAZILA_PARTITION_UNRESOLVED_CODE = 20503;
    public static final int UPAZILA_NOT_ASSIGNED_CODE = 20504;
    private static final long CACHE_TTL_HOURS = 1L;

    private final HealthFacilityDistrictRepository healthFacilityDistrictRepository;

    private final UserDistrictRepository userDistrictRepository;

    private final DistrictCodeRepository districtCodeRepository;

    private final ChiefdomDistrictRepository chiefdomDistrictRepository;

    private final VillageDistrictRepository villageDistrictRepository;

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

    /**
     * Resolves an Upazila (chiefdom) id to its district and that district's FHIR partition code, for
     * TeleCounsellor requests scoped to a single Upazila. The Upazila -&gt; district id step is cached for an
     * hour like the other lookups here; the district id -&gt; code step reuses
     * {@link #resolveDistrictCodeByDistrictId(Long)} and its cache.
     * <p>
     * Unlike the other lookups this never returns a "fall back to {@code _ALL}" result: an Upazila that
     * cannot be routed to exactly one partition is rejected, since a cross-partition search is precisely
     * what this scoping exists to avoid.
     * </p>
     *
     * @param upazilaId chiefdom table id
     * @return the Upazila's district id and partition code
     * @throws BadRequestException if the Upazila is unknown, has no district, or the district has no code
     */
    public UpazilaDistrict resolveDistrictByUpazilaId(Long upazilaId) {
        if (Objects.isNull(upazilaId)) {
            throw new BadRequestException(UPAZILA_NOT_FOUND_CODE, String.valueOf(upazilaId));
        }
        Long districtId = resolveDistrictIdByUpazilaId(upazilaId);
        if (Objects.isNull(districtId)) {
            throw new BadRequestException(UPAZILA_PARTITION_UNRESOLVED_CODE, String.valueOf(upazilaId));
        }
        String districtCode = resolveDistrictCodeByDistrictId(districtId);
        if (StringUtils.isBlank(districtCode)) {
            throw new BadRequestException(UPAZILA_PARTITION_UNRESOLVED_CODE, String.valueOf(upazilaId));
        }
        return new UpazilaDistrict(districtId, districtCode);
    }

    /**
     * @return the Upazila's district id, or {@code null} if the Upazila is unknown or has no district
     * (negative results are cached too, as the empty string).
     */
    private Long resolveDistrictIdByUpazilaId(Long upazilaId) {
        String cacheKey = UPAZILA_DISTRICT_CACHE_KEY_PREFIX + upazilaId;
        String cached = districtPartitionRedisTemplate.opsForValue().get(cacheKey);
        if (Objects.nonNull(cached)) {
            return StringUtils.isBlank(cached) ? null : Long.valueOf(cached);
        }
        Long resolved = chiefdomDistrictRepository.findDistrictIdByUpazilaId(upazilaId).orElse(null);
        districtPartitionRedisTemplate.opsForValue().set(cacheKey, Objects.nonNull(resolved) ? String.valueOf(resolved) : "");
        districtPartitionRedisTemplate.expire(cacheKey, CACHE_TTL_HOURS, TimeUnit.HOURS);
        return resolved;
    }

    /**
     * <p>
     * Scopes the current TeleCounsellor request to the district partition of the Upazilas the client
     * sent, instead of the cross-partition {@code _ALL} search TeleCounsellors otherwise get (they log in
     * with no ambient district, UHIS-1969). Sets {@link UserContextDTO#getDistrictCode()} for this request
     * only, so every {@code RestApiUtil.*ForCurrentUser} read that follows targets {@code /{districtCode}/}.
     * {@link UserContextDTO} is deserialized fresh per request, so this cannot leak into other requests.
     * </p>
     * <ul>
     *   <li>Non-TeleCounsellor roles: no-op.</li>
     *   <li>No Upazila (older clients): no-op, the request keeps the legacy cross-partition {@code _ALL}
     *       search.</li>
     *   <li>One or more Upazilas: every Upazila must resolve to a district assigned to the user. If they
     *       all fall in one district the request is scoped to that partition; if they span several
     *       districts it keeps {@code _ALL} (HAPI's URL tenant accepts a single partition name only, and
     *       {@code districtCode} doubles as the write partition, so it must never hold a list).</li>
     * </ul>
     *
     * @param upazilaIds Upazila (chiefdom) ids from the request payload; may be null or empty
     * @throws BadRequestException if a TeleCounsellor sent an Upazila that cannot be resolved to a
     *                             district partition
     * @throws ForbiddenException  if an Upazila's district is not assigned to the TeleCounsellor
     */
    public void scopeTelecounselorToUpazila(List<Long> upazilaIds) {
        UserContextDTO userDto = UserContextHolder.getUserDto();
        if (!isTelecounselor(userDto)) {
            return;
        }
        List<Long> ids = Objects.isNull(upazilaIds) ? List.of()
                : upazilaIds.stream().filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            // Backward compatibility: no Upazila (older clients) keeps the legacy cross-partition (_ALL) search.
            return;
        }
        Map<Long, String> districtCodeById = new LinkedHashMap<>();
        for (Long upazilaId : ids) {
            UpazilaDistrict district = resolveDistrictByUpazilaId(upazilaId);
            if (!districtCodeById.containsKey(district.districtId())) {
                if (Objects.isNull(userDto.getId())
                        || !userDistrictRepository.isDistrictAssignedToUser(userDto.getId(), district.districtId())) {
                    throw new ForbiddenException(UPAZILA_NOT_ASSIGNED_CODE, String.valueOf(upazilaId));
                }
                districtCodeById.put(district.districtId(), district.districtCode());
            }
        }
        Set<String> districtCodes = new HashSet<>(districtCodeById.values());
        if (districtCodes.size() == 1) {
            userDto.setDistrictCode(districtCodes.iterator().next());
        }
        // Several districts: leave districtCode null -> cross-partition (_ALL) search, as before UHIS-3533.
    }

    /**
     * Resolves a village id (union-id / village-id identifier value of a Patient or RelatedPerson) to its
     * district's FHIR partition code. Cached for an hour; an unknown village is cached as the empty string
     * (same negative-cache convention as the other lookups here). The district id -&gt; code step reuses
     * {@link #resolveDistrictCodeByDistrictId(Long)} and its cache.
     *
     * @param villageId village table id
     * @return the district code, or {@code null} if the village is unknown or has no district
     */
    public String resolveDistrictCodeByVillageId(Long villageId) {
        if (Objects.isNull(villageId)) {
            return null;
        }
        String cacheKey = VILLAGE_DISTRICT_CACHE_KEY_PREFIX + villageId;
        String cached = districtPartitionRedisTemplate.opsForValue().get(cacheKey);
        if (Objects.nonNull(cached)) {
            return StringUtils.isBlank(cached) ? null : cached;
        }
        Long districtId = villageDistrictRepository.findDistrictIdByVillageId(villageId).orElse(null);
        String resolved = resolveDistrictCodeByDistrictId(districtId);
        districtPartitionRedisTemplate.opsForValue().set(cacheKey, Objects.nonNull(resolved) ? resolved : "");
        districtPartitionRedisTemplate.expire(cacheKey, CACHE_TTL_HOURS, TimeUnit.HOURS);
        return resolved;
    }

    /**
     * @return the previously verified partition of this patient/member, or {@code null} on a cache miss
     */
    public String getCachedPatientPartition(String patientKey) {
        if (StringUtils.isBlank(patientKey)) {
            return null;
        }
        String cached = districtPartitionRedisTemplate.opsForValue().get(PATIENT_PARTITION_CACHE_KEY_PREFIX + patientKey);
        return StringUtils.isBlank(cached) ? null : cached;
    }

    /**
     * Caches a partition that was just verified by a FHIR read. Only positive results are cached.
     */
    public void cachePatientPartition(String patientKey, String districtCode) {
        if (StringUtils.isBlank(patientKey) || StringUtils.isBlank(districtCode)) {
            return;
        }
        String cacheKey = PATIENT_PARTITION_CACHE_KEY_PREFIX + patientKey;
        districtPartitionRedisTemplate.opsForValue().set(cacheKey, districtCode);
        districtPartitionRedisTemplate.expire(cacheKey, CACHE_TTL_HOURS, TimeUnit.HOURS);
    }

    public void evictPatientPartition(String patientKey) {
        if (StringUtils.isNotBlank(patientKey)) {
            districtPartitionRedisTemplate.delete(PATIENT_PARTITION_CACHE_KEY_PREFIX + patientKey);
        }
    }

    /**
     * @return true when the current request's user holds a TeleCounsellor role
     */
    public boolean isTelecounselor() {
        return isTelecounselor(UserContextHolder.getUserDto());
    }

    /**
     * Partition codes of the districts assigned to the current user (empty if no user).
     */
    public Set<String> findAssignedDistrictCodes() {
        UserContextDTO userDto = UserContextHolder.getUserDto();
        if (Objects.isNull(userDto) || Objects.isNull(userDto.getId())) {
            return Set.of();
        }
        return userDistrictRepository.findAssignedDistrictCodes(userDto.getId());
    }

    private boolean isTelecounselor(UserContextDTO userDto) {
        return Objects.nonNull(userDto) && userDto.getRoles().stream()
                .filter(Objects::nonNull)
                .map(RoleDTO::getName)
                .filter(Objects::nonNull)
                .anyMatch(Constants.TELECOUNSELOR_ROLES::contains);
    }

    /**
     * An Upazila's district: its id (for assignment checks) and its code (the HAPI FHIR partition name).
     */
    public record UpazilaDistrict(Long districtId, String districtCode) {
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
