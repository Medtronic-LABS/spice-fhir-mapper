package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.ListOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.MetaCodeDetails;

/** UHIS-3196: {@code FhirUtils.initiateCodesMap} re-reads when {@code config:version} moves, only behind the flag. */
class FhirUtilsConfigVersionTest {

    private final Map<String, MetaCodeDetails> v1 = Map.of("a", new MetaCodeDetails());
    private final Map<String, MetaCodeDetails> v2 = Map.of("b", new MetaCodeDetails());
    private final FhirUtils fhirUtils = new FhirUtils(mock(ca.uhn.fhir.context.FhirContext.class));
    private final StringRedisTemplate versionRedis = mock(StringRedisTemplate.class);
    private final ValueOperations<String, String> versionOps = mockVersionOps();
    private final ListOperations<String, Map<String, MetaCodeDetails>> list = mockList();

    @SuppressWarnings("unchecked")
    private ValueOperations<String, String> mockVersionOps() {
        ValueOperations<String, String> ops = mock(ValueOperations.class);
        when(versionRedis.opsForValue()).thenReturn(ops);
        return ops;
    }

    @SuppressWarnings("unchecked")
    private ListOperations<String, Map<String, MetaCodeDetails>> mockList() {
        RedisTemplate<String, Map<String, MetaCodeDetails>> template = mock(RedisTemplate.class);
        ListOperations<String, Map<String, MetaCodeDetails>> ops = mock(ListOperations.class);
        when(template.opsForList()).thenReturn(ops);
        ReflectionTestUtils.setField(fhirUtils, "redisTemplate", template);
        return ops;
    }

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(fhirUtils, "stringRedisTemplate", versionRedis);
        ReflectionTestUtils.setField(fhirUtils, "configVersionMemoMs", 0L);
        when(list.range(Constants.META_CODE_DETAILS_REDIS_KEY, Constants.ZERO, Constants.ONE))
                .thenReturn(List.of(v1)).thenReturn(List.of(v2));
    }

    @Test
    void flagOffNeverInvalidatesAndNeverReadsVersion() {
        ReflectionTestUtils.setField(fhirUtils, "configVersionEnabled", false);
        assertSame(v1, fhirUtils.initiateCodesMap());
        assertSame(v1, fhirUtils.initiateCodesMap());
        verifyNoInteractions(versionRedis);
        verify(list, times(1)).range(Constants.META_CODE_DETAILS_REDIS_KEY, Constants.ZERO, Constants.ONE);
    }

    @Test
    void flagOnUnchangedVersionKeepsMap() {
        ReflectionTestUtils.setField(fhirUtils, "configVersionEnabled", true);
        when(versionOps.get("config:version")).thenReturn("1");
        assertSame(v1, fhirUtils.initiateCodesMap());
        assertSame(v1, fhirUtils.initiateCodesMap());
        verify(list, times(1)).range(Constants.META_CODE_DETAILS_REDIS_KEY, Constants.ZERO, Constants.ONE);
    }

    @Test
    void flagOnMovedVersionReloads() {
        ReflectionTestUtils.setField(fhirUtils, "configVersionEnabled", true);
        when(versionOps.get("config:version")).thenReturn("1").thenReturn("2");
        assertSame(v1, fhirUtils.initiateCodesMap());
        assertSame(v2, fhirUtils.initiateCodesMap());
        assertSame(v2, fhirUtils.initiateCodesMap());
    }

    @Test
    void flagOnRedisVersionReadFailureKeepsLastGoodMap() {
        ReflectionTestUtils.setField(fhirUtils, "configVersionEnabled", true);
        when(versionOps.get("config:version")).thenReturn("1").thenThrow(new RuntimeException("down"));
        assertSame(v1, fhirUtils.initiateCodesMap());
        assertSame(v1, fhirUtils.initiateCodesMap());
        verify(list, times(1)).range(Constants.META_CODE_DETAILS_REDIS_KEY, Constants.ZERO, Constants.ONE);
    }

    @Test
    void getCodeDetailsReloadsOnMovedVersionWhenFlagOn() {
        ReflectionTestUtils.setField(fhirUtils, "configVersionEnabled", true);
        when(versionOps.get("config:version")).thenReturn("1").thenReturn("2");
        assertSame(v1, fhirUtils.getCodeDetails());
        assertSame(v2, fhirUtils.getCodeDetails());
    }

    @Test
    void getCodeDetailsDoesNotTouchRedisWhenFlagOff() {
        ReflectionTestUtils.setField(fhirUtils, "configVersionEnabled", false);
        assertTrue(fhirUtils.getCodeDetails().isEmpty());
        verifyNoInteractions(versionRedis);
        verifyNoInteractions(list);
    }
}
