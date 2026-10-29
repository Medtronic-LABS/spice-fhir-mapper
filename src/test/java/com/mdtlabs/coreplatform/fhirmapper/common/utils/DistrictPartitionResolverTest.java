package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.exception.ServicesException;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.respository.DistrictCodeRepository;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.respository.HealthFacilityDistrictRepository;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.respository.UserDistrictRepository;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DistrictPartitionResolverTest {

    private static final String ORGANIZATION_ID = "org-1";
    private static final String DISTRICT_CODE = "52";
    private static final String CACHE_KEY = "district-partition:" + ORGANIZATION_ID;
    private static final Long USER_ID = 394L;
    private static final String USER_CACHE_KEY = "user-district:" + USER_ID;

    @Mock
    private HealthFacilityDistrictRepository healthFacilityDistrictRepository;

    @Mock
    private UserDistrictRepository userDistrictRepository;

    @Mock
    private DistrictCodeRepository districtCodeRepository;

    @Mock
    private RedisTemplate<String, String> districtPartitionRedisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @InjectMocks
    private DistrictPartitionResolver districtPartitionResolver;

    @Test
    void cacheHit_returnsCachedValueWithoutHittingTheRepository() {
        when(districtPartitionRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(CACHE_KEY)).thenReturn(DISTRICT_CODE);

        String result = districtPartitionResolver.resolveDistrictCode(ORGANIZATION_ID);

        Assertions.assertEquals(DISTRICT_CODE, result);
        verify(healthFacilityDistrictRepository, never()).findDistrictCodeByFhirId(any());
    }

    @Test
    void cacheMiss_resolvesFromRepositoryAndCachesResult() {
        when(districtPartitionRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(CACHE_KEY)).thenReturn(null);
        when(healthFacilityDistrictRepository.findDistrictCodeByFhirId(ORGANIZATION_ID))
                .thenReturn(Optional.of(DISTRICT_CODE));

        String result = districtPartitionResolver.resolveDistrictCode(ORGANIZATION_ID);

        Assertions.assertEquals(DISTRICT_CODE, result);
        verify(valueOperations).set(CACHE_KEY, DISTRICT_CODE);
        verify(districtPartitionRedisTemplate).expire(CACHE_KEY, 1L, java.util.concurrent.TimeUnit.HOURS);
    }

    @Test
    void unresolvableOrganizationId_throwsRatherThanDefaultingToSharedPartition() {
        when(districtPartitionRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(CACHE_KEY)).thenReturn(null);
        when(healthFacilityDistrictRepository.findDistrictCodeByFhirId(ORGANIZATION_ID))
                .thenReturn(Optional.empty());

        Assertions.assertThrows(ServicesException.class,
                () -> districtPartitionResolver.resolveDistrictCode(ORGANIZATION_ID));
        verify(valueOperations, never()).set(any(), any());
    }

    @Test
    void resolveDistrictCodeForUser_cacheHit_returnsCachedValueWithoutHittingTheRepository() {
        when(districtPartitionRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(USER_CACHE_KEY)).thenReturn(DISTRICT_CODE);

        String result = districtPartitionResolver.resolveDistrictCodeForUser(USER_ID);

        Assertions.assertEquals(DISTRICT_CODE, result);
        verify(userDistrictRepository, never()).isTelecounselor(any(), any());
    }

    @Test
    void resolveDistrictCodeForUser_cacheHitUnresolved_returnsNullWithoutHittingTheRepository() {
        // A previously-unresolved user is cached as "" (not simply absent), so repeated lookups
        // within the TTL window don't re-hit the database.
        when(districtPartitionRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(USER_CACHE_KEY)).thenReturn("");

        String result = districtPartitionResolver.resolveDistrictCodeForUser(USER_ID);

        Assertions.assertNull(result);
        verify(userDistrictRepository, never()).isTelecounselor(any(), any());
    }

    @Test
    void resolveDistrictCodeForUser_telecounselor_resolvesToNullAndCachesUnresolved() {
        when(districtPartitionRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(USER_CACHE_KEY)).thenReturn(null);
        when(userDistrictRepository.isTelecounselor(USER_ID, Constants.TELECOUNSELOR_ROLES)).thenReturn(true);

        String result = districtPartitionResolver.resolveDistrictCodeForUser(USER_ID);

        Assertions.assertNull(result);
        verify(userDistrictRepository, never()).findDistrictCodesByUserVillages(any());
        verify(valueOperations).set(USER_CACHE_KEY, "");
    }

    @Test
    void resolveDistrictCodeForUser_singleVillageDistrict_resolvesAndCaches() {
        when(districtPartitionRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(USER_CACHE_KEY)).thenReturn(null);
        when(userDistrictRepository.isTelecounselor(USER_ID, Constants.TELECOUNSELOR_ROLES)).thenReturn(false);
        when(userDistrictRepository.findDistrictCodesByUserVillages(USER_ID)).thenReturn(Set.of(DISTRICT_CODE));

        String result = districtPartitionResolver.resolveDistrictCodeForUser(USER_ID);

        Assertions.assertEquals(DISTRICT_CODE, result);
        verify(userDistrictRepository, never()).findDistrictCodesByUserOrganizations(any());
        verify(valueOperations).set(USER_CACHE_KEY, DISTRICT_CODE);
        verify(districtPartitionRedisTemplate).expire(USER_CACHE_KEY, 1L, java.util.concurrent.TimeUnit.HOURS);
    }

    @Test
    void resolveDistrictCodeForUser_multipleVillageDistricts_resolvesToNull() {
        // Villages spanning more than one district must not guess a single partition.
        when(districtPartitionRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(USER_CACHE_KEY)).thenReturn(null);
        when(userDistrictRepository.isTelecounselor(USER_ID, Constants.TELECOUNSELOR_ROLES)).thenReturn(false);
        when(userDistrictRepository.findDistrictCodesByUserVillages(USER_ID)).thenReturn(Set.of("27", "52"));

        String result = districtPartitionResolver.resolveDistrictCodeForUser(USER_ID);

        Assertions.assertNull(result);
        verify(userDistrictRepository, never()).findDistrictCodesByUserOrganizations(any());
    }

    @Test
    void resolveDistrictCodeForUser_noVillages_fallsBackToOrganizationHealthFacility() {
        // Facility-scoped roles (Nurse, CHCP) have no user_village row.
        when(districtPartitionRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(USER_CACHE_KEY)).thenReturn(null);
        when(userDistrictRepository.isTelecounselor(USER_ID, Constants.TELECOUNSELOR_ROLES)).thenReturn(false);
        when(userDistrictRepository.findDistrictCodesByUserVillages(USER_ID)).thenReturn(Set.of());
        when(userDistrictRepository.findDistrictCodesByUserOrganizations(USER_ID)).thenReturn(Set.of(DISTRICT_CODE));

        String result = districtPartitionResolver.resolveDistrictCodeForUser(USER_ID);

        Assertions.assertEquals(DISTRICT_CODE, result);
    }

    @Test
    void resolveDistrictCodeForUser_nullUserId_returnsNullWithoutTouchingCacheOrRepository() {
        String result = districtPartitionResolver.resolveDistrictCodeForUser(null);

        Assertions.assertNull(result);
        verify(districtPartitionRedisTemplate, never()).opsForValue();
        verify(userDistrictRepository, never()).isTelecounselor(any(), any());
    }

    @Test
    void districtIdLookup_cachesRepositoryResult() {
        when(districtPartitionRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("district-id-code:7")).thenReturn(null);
        when(districtCodeRepository.findCodeById(7L)).thenReturn(Optional.of(DISTRICT_CODE));

        Assertions.assertEquals(DISTRICT_CODE, districtPartitionResolver.resolveDistrictCodeByDistrictId(7L));
        verify(valueOperations).set("district-id-code:7", DISTRICT_CODE);
        Assertions.assertNull(districtPartitionResolver.resolveDistrictCodeByDistrictId(null));
    }
}
