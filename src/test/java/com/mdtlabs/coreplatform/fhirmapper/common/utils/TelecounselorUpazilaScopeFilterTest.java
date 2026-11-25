package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import java.util.List;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.servlet.HandlerExceptionResolver;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class TelecounselorUpazilaScopeFilterTest {

    @Mock
    private DistrictPartitionResolver districtPartitionResolver;

    @Mock
    private HandlerExceptionResolver handlerExceptionResolver;

    @Mock
    private FilterChain filterChain;

    private TelecounselorUpazilaScopeFilter filter() {
        return new TelecounselorUpazilaScopeFilter(districtPartitionResolver, handlerExceptionResolver);
    }

    private MockHttpServletRequest requestWithUpazila(String upazilaId) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (upazilaId != null) {
            request.addHeader(Constants.HEADER_UPAZILA_ID, upazilaId);
        }
        return request;
    }

    @Test
    void upazilaHeader_scopesRequestThenContinues() throws Exception {
        MockHttpServletRequest request = requestWithUpazila("4");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter().doFilter(request, response, filterChain);

        verify(districtPartitionResolver).scopeTelecounselorToUpazila(List.of(4L));
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void noUpazilaHeader_leavesRequestUntouched() throws Exception {
        MockHttpServletRequest request = requestWithUpazila(null);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter().doFilter(request, response, filterChain);

        verify(districtPartitionResolver, never()).scopeTelecounselorToUpazila(any());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void malformedUpazilaHeader_isBadRequestAndChainStops() throws Exception {
        MockHttpServletRequest request = requestWithUpazila("abc");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter().doFilter(request, response, filterChain);

        ArgumentCaptor<Exception> captor = ArgumentCaptor.forClass(Exception.class);
        verify(handlerExceptionResolver).resolveException(any(), any(), isNull(), captor.capture());
        Assertions.assertInstanceOf(BadRequestException.class, captor.getValue());
        verify(districtPartitionResolver, never()).scopeTelecounselorToUpazila(any());
        verify(filterChain, never()).doFilter(any(), any());
    }

    @Test
    void unassignedDistrict_isForbiddenAndChainStops() throws Exception {
        doThrow(new ForbiddenException(DistrictPartitionResolver.UPAZILA_NOT_ASSIGNED_CODE, "4"))
                .when(districtPartitionResolver).scopeTelecounselorToUpazila(List.of(4L));
        MockHttpServletRequest request = requestWithUpazila("4");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter().doFilter(request, response, filterChain);

        ArgumentCaptor<Exception> captor = ArgumentCaptor.forClass(Exception.class);
        verify(handlerExceptionResolver).resolveException(any(), any(), isNull(), captor.capture());
        Assertions.assertInstanceOf(ForbiddenException.class, captor.getValue());
        verify(filterChain, never()).doFilter(any(), any());
    }
}
