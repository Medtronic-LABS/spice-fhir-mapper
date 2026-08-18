package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import java.util.Optional;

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

import com.mdtlabs.coreplatform.commonservice.common.exception.ServicesException;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.respository.HealthFacilityDistrictRepository;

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

    @Mock
    private HealthFacilityDistrictRepository healthFacilityDistrictRepository;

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
}
