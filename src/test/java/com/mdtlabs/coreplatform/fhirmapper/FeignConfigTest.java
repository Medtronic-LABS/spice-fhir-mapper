package com.mdtlabs.coreplatform.fhirmapper;

import feign.Request;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.InternalAssertionContextHolder;
import com.mdtlabs.coreplatform.fhirmapper.common.TestConstants;

/**
 * <p>
 * FeignConfigTest class used to test all possible positive
 * and negative cases for all methods and conditions used in FeignConfig class.
 * </p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FeignConfigTest {

    @InjectMocks
    FeignConfig feignConfig;

    @AfterEach
    void clearInternalAssertionContext() {
        InternalAssertionContextHolder.clear();
    }

    @Test
    void requestOptions() {
        ReflectionTestUtils.setField(feignConfig, TestConstants.READ_TIME_OUT, TestConstants.INT_ONE);
        ReflectionTestUtils.setField(feignConfig, TestConstants.CONNECTION_TIME_OUT, TestConstants.INT_ONE);
        Request.Options options = feignConfig.requestOptions();
        assertEquals(TestConstants.INT_ONE, options.connectTimeoutMillis());
        assertEquals(TestConstants.INT_ONE, options.readTimeoutMillis());
    }

    @Test
    void internalAssertionHeaderInterceptor_contextSet_attachesHeaderToTheOutboundRequest() {
        InternalAssertionContextHolder.set(TestConstants.INTERNAL_ASSERTION);
        RequestInterceptor interceptor = feignConfig.internalAssertionHeaderInterceptor();
        RequestTemplate requestTemplate = new RequestTemplate();

        interceptor.apply(requestTemplate);

        assertTrue(requestTemplate.headers().containsKey(Constants.HEADER_INTERNAL_ASSERTION));
        assertEquals(TestConstants.INTERNAL_ASSERTION,
                requestTemplate.headers().get(Constants.HEADER_INTERNAL_ASSERTION).iterator().next());
    }

    @Test
    void internalAssertionHeaderInterceptor_contextNotSet_doesNotAddTheHeader() {
        RequestInterceptor interceptor = feignConfig.internalAssertionHeaderInterceptor();
        RequestTemplate requestTemplate = new RequestTemplate();

        interceptor.apply(requestTemplate);

        assertTrue(requestTemplate.headers().isEmpty());
    }
}
