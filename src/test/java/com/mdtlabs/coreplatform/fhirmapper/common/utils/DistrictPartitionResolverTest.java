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
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.respository.ChiefdomDistrictRepository;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.respository.DistrictCodeRepository;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.respository.HealthFacilityDistrictRepository;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.respository.UserDistrictRepository;
import com.mdtlabs.coreplatform.fhirmapper.common.utils.respository.VillageDistrictRepository;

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
    private ChiefdomDistrictRepository chiefdomDistrictRepository;

    @Mock
    private VillageDistrictRepository villageDistrictRepository;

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
        verify(userDistrictRepository, never()).isTelecounselor(any());
    }

    @Test
    void resolveDistrictCodeForUser_cacheHitUnresolved_returnsNullWithoutHittingTheRepository() {
        // A previously-unresolved user is cached as "" (not simply absent), so repeated lookups
        // within the TTL window don't re-hit the database.
        when(districtPartitionRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(USER_CACHE_KEY)).thenReturn("");

        String result = districtPartitionResolver.resolveDistrictCodeForUser(USER_ID);

        Assertions.assertNull(result);
        verify(userDistrictRepository, never()).isTelecounselor(any());
    }

    @Test
    void resolveDistrictCodeForUser_telecounselor_resolvesToNullAndCachesUnresolved() {
        when(districtPartitionRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(USER_CACHE_KEY)).thenReturn(null);
        when(userDistrictRepository.isTelecounselor(USER_ID)).thenReturn(true);

        String result = districtPartitionResolver.resolveDistrictCodeForUser(USER_ID);

        Assertions.assertNull(result);
        verify(userDistrictRepository, never()).findDistrictCodesByUserVillages(any());
        verify(valueOperations).set(USER_CACHE_KEY, "");
    }

    @Test
    void resolveDistrictCodeForUser_singleVillageDistrict_resolvesAndCaches() {
        when(districtPartitionRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(USER_CACHE_KEY)).thenReturn(null);
        when(userDistrictRepository.isTelecounselor(USER_ID)).thenReturn(false);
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
        when(userDistrictRepository.isTelecounselor(USER_ID)).thenReturn(false);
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
        when(userDistrictRepository.isTelecounselor(USER_ID)).thenReturn(false);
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
        verify(userDistrictRepository, never()).isTelecounselor(any());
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

    // ---- Upazila -> district partition (TeleCounsellor scoping) ----

    /** Backs the mocked Redis value ops with a map, so cache writes are visible to later reads. */
    private java.util.Map<String, String> useInMemoryCache() {
        java.util.Map<String, String> cache = new java.util.HashMap<>();
        when(districtPartitionRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(any())).thenAnswer(invocation -> cache.get(invocation.<String>getArgument(0)));
        org.mockito.Mockito.doAnswer(invocation -> {
            cache.put(invocation.getArgument(0), invocation.getArgument(1));
            return null;
        }).when(valueOperations).set(any(), any());
        return cache;
    }

    @Test
    void upazila_resolvesToItsDistrictIdAndPartitionCode() {
        useInMemoryCache();
        when(chiefdomDistrictRepository.findDistrictIdByUpazilaId(123L)).thenReturn(Optional.of(45L));
        when(districtCodeRepository.findCodeById(45L)).thenReturn(Optional.of(DISTRICT_CODE));

        DistrictPartitionResolver.UpazilaDistrict result = districtPartitionResolver.resolveDistrictByUpazilaId(123L);

        Assertions.assertEquals(45L, result.districtId());
        Assertions.assertEquals(DISTRICT_CODE, result.districtCode());
    }

    @Test
    void upazilasInDifferentDistricts_resolveToTheirOwnPartitions() {
        useInMemoryCache();
        when(chiefdomDistrictRepository.findDistrictIdByUpazilaId(123L)).thenReturn(Optional.of(45L));
        when(chiefdomDistrictRepository.findDistrictIdByUpazilaId(456L)).thenReturn(Optional.of(46L));
        when(districtCodeRepository.findCodeById(45L)).thenReturn(Optional.of("52"));
        when(districtCodeRepository.findCodeById(46L)).thenReturn(Optional.of("27"));

        Assertions.assertEquals("52", districtPartitionResolver.resolveDistrictByUpazilaId(123L).districtCode());
        Assertions.assertEquals("27", districtPartitionResolver.resolveDistrictByUpazilaId(456L).districtCode());
    }

    @Test
    void upazila_secondLookupIsServedFromCache() {
        java.util.Map<String, String> cache = useInMemoryCache();
        when(chiefdomDistrictRepository.findDistrictIdByUpazilaId(123L)).thenReturn(Optional.of(45L));
        when(districtCodeRepository.findCodeById(45L)).thenReturn(Optional.of(DISTRICT_CODE));

        districtPartitionResolver.resolveDistrictByUpazilaId(123L);
        districtPartitionResolver.resolveDistrictByUpazilaId(123L);

        Assertions.assertEquals("45", cache.get("upazila-district:123"));
        verify(chiefdomDistrictRepository, org.mockito.Mockito.times(1)).findDistrictIdByUpazilaId(123L);
        verify(districtCodeRepository, org.mockito.Mockito.times(1)).findCodeById(45L);
    }

    @Test
    void unknownUpazila_isRejectedAndNegativeResultCached() {
        java.util.Map<String, String> cache = useInMemoryCache();
        when(chiefdomDistrictRepository.findDistrictIdByUpazilaId(999L)).thenReturn(Optional.empty());

        Assertions.assertThrows(BadRequestException.class,
                () -> districtPartitionResolver.resolveDistrictByUpazilaId(999L));
        Assertions.assertThrows(BadRequestException.class,
                () -> districtPartitionResolver.resolveDistrictByUpazilaId(999L));
        Assertions.assertEquals("", cache.get("upazila-district:999"));
        verify(chiefdomDistrictRepository, org.mockito.Mockito.times(1)).findDistrictIdByUpazilaId(999L);
        verify(districtCodeRepository, never()).findCodeById(any());
    }

    @Test
    void upazilaWhoseDistrictHasNoCode_isRejected() {
        useInMemoryCache();
        when(chiefdomDistrictRepository.findDistrictIdByUpazilaId(123L)).thenReturn(Optional.of(45L));
        when(districtCodeRepository.findCodeById(45L)).thenReturn(Optional.empty());

        Assertions.assertThrows(BadRequestException.class,
                () -> districtPartitionResolver.resolveDistrictByUpazilaId(123L));
    }

    @Test
    void nullUpazila_isRejected() {
        Assertions.assertThrows(BadRequestException.class,
                () -> districtPartitionResolver.resolveDistrictByUpazilaId(null));
        verify(chiefdomDistrictRepository, never()).findDistrictIdByUpazilaId(any());
    }

    // ---- scopeTelecounselorToUpazila (follow-up list) ----

    private UserContextDTO loginAs(String roleName, String districtCode) {
        UserContextDTO user = new UserContextDTO();
        user.setId(USER_ID);
        com.mdtlabs.coreplatform.commonservice.common.model.entity.Role role =
                new com.mdtlabs.coreplatform.commonservice.common.model.entity.Role();
        role.setName(roleName);
        role.setTelecounselor(Constants.ROLE_TECHNICAL_TELECOUNSELOR.equals(roleName)
                || Constants.ROLE_NON_TECHNICAL_TELECOUNSELOR.equals(roleName));
        user.setRoles(new java.util.ArrayList<>(java.util.List.of(role)));
        user.setDistrictCode(districtCode);
        com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder.setUserDto(user);
        return user;
    }

    @org.junit.jupiter.api.AfterEach
    void clearUserContext() {
        com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder.clear();
    }

    private void upazilaInDistrict(Long upazilaId, Long districtId, String code, boolean assigned) {
        when(chiefdomDistrictRepository.findDistrictIdByUpazilaId(upazilaId)).thenReturn(Optional.of(districtId));
        when(districtCodeRepository.findCodeById(districtId)).thenReturn(Optional.of(code));
        when(userDistrictRepository.isDistrictAssignedToUser(USER_ID, districtId)).thenReturn(assigned);
    }

    @Test
    void scope_telecounselorWithAssignedUpazila_setsDistrictPartition() {
        useInMemoryCache();
        UserContextDTO login = loginAs(Constants.ROLE_TECHNICAL_TELECOUNSELOR, null);
        upazilaInDistrict(4L, 45L, "52", true);

        districtPartitionResolver.scopeTelecounselorToUpazila(java.util.List.of(4L));

        Assertions.assertEquals("52", login.getDistrictCode());
    }

    @Test
    void scope_differentUpazilas_resolveToTheirOwnPartitions() {
        useInMemoryCache();
        upazilaInDistrict(4L, 45L, "52", true);
        upazilaInDistrict(9L, 46L, "27", true);

        UserContextDTO first = loginAs(Constants.ROLE_NON_TECHNICAL_TELECOUNSELOR, null);
        districtPartitionResolver.scopeTelecounselorToUpazila(java.util.List.of(4L));
        UserContextDTO second = loginAs(Constants.ROLE_NON_TECHNICAL_TELECOUNSELOR, null);
        districtPartitionResolver.scopeTelecounselorToUpazila(java.util.List.of(9L));

        Assertions.assertEquals("52", first.getDistrictCode());
        Assertions.assertEquals("27", second.getDistrictCode());
    }

    @Test
    void scope_telecounselorWithoutUpazila_fallsBackToCrossPartitionSearch() {
        UserContextDTO login = loginAs(Constants.ROLE_TECHNICAL_TELECOUNSELOR, null);

        Assertions.assertDoesNotThrow(() -> districtPartitionResolver.scopeTelecounselorToUpazila(null));
        Assertions.assertDoesNotThrow(() -> districtPartitionResolver.scopeTelecounselorToUpazila(java.util.List.of()));
        java.util.List<Long> onlyNulls = new java.util.ArrayList<>();
        onlyNulls.add(null);
        Assertions.assertDoesNotThrow(() -> districtPartitionResolver.scopeTelecounselorToUpazila(onlyNulls));

        Assertions.assertNull(login.getDistrictCode());
        verify(chiefdomDistrictRepository, never()).findDistrictIdByUpazilaId(any());
    }

    @Test
    void scope_severalUpazilasSameDistrict_scopesToThatDistrict() {
        useInMemoryCache();
        UserContextDTO login = loginAs(Constants.ROLE_TECHNICAL_TELECOUNSELOR, null);
        upazilaInDistrict(4L, 45L, "52", true);
        upazilaInDistrict(5L, 45L, "52", true);

        districtPartitionResolver.scopeTelecounselorToUpazila(java.util.List.of(4L, 5L));

        Assertions.assertEquals("52", login.getDistrictCode());
        // assignment is checked once per distinct district, not once per Upazila
        verify(userDistrictRepository, org.mockito.Mockito.times(1)).isDistrictAssignedToUser(USER_ID, 45L);
    }

    @Test
    void scope_severalUpazilasDifferentDistricts_fallsBackToAllPartitions() {
        useInMemoryCache();
        UserContextDTO login = loginAs(Constants.ROLE_TECHNICAL_TELECOUNSELOR, null);
        upazilaInDistrict(4L, 45L, "52", true);
        upazilaInDistrict(9L, 46L, "27", true);

        Assertions.assertDoesNotThrow(
                () -> districtPartitionResolver.scopeTelecounselorToUpazila(java.util.List.of(4L, 9L)));

        Assertions.assertNull(login.getDistrictCode());
        verify(userDistrictRepository).isDistrictAssignedToUser(USER_ID, 45L);
        verify(userDistrictRepository).isDistrictAssignedToUser(USER_ID, 46L);
    }

    @Test
    void scope_severalUpazilas_oneNotAssigned_isForbidden() {
        useInMemoryCache();
        UserContextDTO login = loginAs(Constants.ROLE_TECHNICAL_TELECOUNSELOR, null);
        upazilaInDistrict(4L, 45L, "52", true);
        upazilaInDistrict(9L, 46L, "27", false);

        java.util.List<Long> upazilas = java.util.List.of(4L, 9L);
        Assertions.assertThrows(com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException.class,
                () -> districtPartitionResolver.scopeTelecounselorToUpazila(upazilas));
        Assertions.assertNull(login.getDistrictCode());
    }

    @Test
    void scope_severalUpazilas_oneUnknown_isRejected() {
        useInMemoryCache();
        UserContextDTO login = loginAs(Constants.ROLE_TECHNICAL_TELECOUNSELOR, null);
        upazilaInDistrict(4L, 45L, "52", true);
        when(chiefdomDistrictRepository.findDistrictIdByUpazilaId(999L)).thenReturn(Optional.empty());

        java.util.List<Long> upazilas = java.util.List.of(4L, 999L);
        Assertions.assertThrows(BadRequestException.class,
                () -> districtPartitionResolver.scopeTelecounselorToUpazila(upazilas));
        Assertions.assertNull(login.getDistrictCode());
    }

    @Test
    void scope_unmappedUpazila_isRejected() {
        useInMemoryCache();
        UserContextDTO login = loginAs(Constants.ROLE_TECHNICAL_TELECOUNSELOR, null);
        when(chiefdomDistrictRepository.findDistrictIdByUpazilaId(999L)).thenReturn(Optional.empty());

        java.util.List<Long> unmappedUpazila = java.util.List.of(999L);
        Assertions.assertThrows(BadRequestException.class,
                () -> districtPartitionResolver.scopeTelecounselorToUpazila(unmappedUpazila));
        Assertions.assertNull(login.getDistrictCode());
    }

    @Test
    void scope_districtNotAssignedToTelecounselor_isForbidden() {
        useInMemoryCache();
        UserContextDTO login = loginAs(Constants.ROLE_TECHNICAL_TELECOUNSELOR, null);
        upazilaInDistrict(4L, 45L, "52", false);

        java.util.List<Long> unassignedUpazila = java.util.List.of(4L);
        Assertions.assertThrows(com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException.class,
                () -> districtPartitionResolver.scopeTelecounselorToUpazila(unassignedUpazila));
        Assertions.assertNull(login.getDistrictCode());
    }

    @Test
    void scope_otherRoles_keepTheirExistingPartitionBehaviour() {
        UserContextDTO login = loginAs("NURSE", "27");

        districtPartitionResolver.scopeTelecounselorToUpazila(java.util.List.of(4L, 9L));
        districtPartitionResolver.scopeTelecounselorToUpazila(null);

        Assertions.assertEquals("27", login.getDistrictCode());
        verify(chiefdomDistrictRepository, never()).findDistrictIdByUpazilaId(any());
    }

    @Test
    void scope_noUserContext_isNoOp() {
        Assertions.assertDoesNotThrow(() -> districtPartitionResolver.scopeTelecounselorToUpazila(null));
    }

    @Test
    void village_resolvesToDistrictCodeAndSecondLookupIsServedFromCache() {
        java.util.Map<String, String> cache = useInMemoryCache();
        when(villageDistrictRepository.findDistrictIdByVillageId(7L)).thenReturn(Optional.of(45L));
        when(districtCodeRepository.findCodeById(45L)).thenReturn(Optional.of("73"));

        Assertions.assertEquals("73", districtPartitionResolver.resolveDistrictCodeByVillageId(7L));
        Assertions.assertEquals("73", districtPartitionResolver.resolveDistrictCodeByVillageId(7L));

        Assertions.assertEquals("73", cache.get("village-district:7"));
        verify(villageDistrictRepository, org.mockito.Mockito.times(1)).findDistrictIdByVillageId(7L);
    }

    @Test
    void unknownVillage_returnsNullAndCachesNegativeResult() {
        java.util.Map<String, String> cache = useInMemoryCache();
        when(villageDistrictRepository.findDistrictIdByVillageId(8L)).thenReturn(Optional.empty());

        Assertions.assertNull(districtPartitionResolver.resolveDistrictCodeByVillageId(8L));
        Assertions.assertNull(districtPartitionResolver.resolveDistrictCodeByVillageId(8L));

        Assertions.assertEquals("", cache.get("village-district:8"));
        verify(villageDistrictRepository, org.mockito.Mockito.times(1)).findDistrictIdByVillageId(8L);
    }

    @Test
    void patientPartition_cacheRoundTripAndEvict() {
        java.util.Map<String, String> cache = useInMemoryCache();
        org.mockito.Mockito.doAnswer(invocation -> {
            cache.remove(invocation.<String>getArgument(0));
            return true;
        }).when(districtPartitionRedisTemplate).delete(any(String.class));

        Assertions.assertNull(districtPartitionResolver.getCachedPatientPartition("m1"));
        districtPartitionResolver.cachePatientPartition("m1", "73");
        Assertions.assertEquals("73", districtPartitionResolver.getCachedPatientPartition("m1"));
        Assertions.assertEquals("73", cache.get("patient-partition:m1"));
        verify(districtPartitionRedisTemplate).expire("patient-partition:m1", 1L, java.util.concurrent.TimeUnit.HOURS);

        districtPartitionResolver.evictPatientPartition("m1");
        Assertions.assertNull(districtPartitionResolver.getCachedPatientPartition("m1"));
    }
}
