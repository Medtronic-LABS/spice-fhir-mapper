package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import java.io.IOException;
import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

import com.mdtlabs.coreplatform.commonservice.common.exception.BadRequestException;
import com.mdtlabs.coreplatform.commonservice.common.exception.ServicesException;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * <p>
 * Scopes a TeleCounsellor request that carries {@link Constants#HEADER_UPAZILA_ID} (set by
 * spice-service from the request payload, e.g. {@code /tele-support/patient-record}) to that Upazila's
 * district FHIR partition, via {@link DistrictPartitionResolver#scopeTelecounselorToUpazila(List)}.
 * That method is a no-op for non-TeleCounsellor users, and rejects an unresolvable Upazila (400) or one
 * whose district is not assigned to the user (403). Requests without the header are left untouched.
 * </p>
 * <p>
 * Runs after {@code AuthenticationFilter} and {@link JobUserDistrictOverrideFilter} (see
 * {@code SecurityConfiguration}). Exceptions thrown from a filter never reach the
 * {@code @ControllerAdvice}, so rejections are handed to Spring's {@code handlerExceptionResolver},
 * which renders them through {@code ServicesExceptionHandler} like any controller error.
 * </p>
 */
@Component
public class TelecounselorUpazilaScopeFilter extends OncePerRequestFilter {

    private final DistrictPartitionResolver districtPartitionResolver;

    private final HandlerExceptionResolver handlerExceptionResolver;

    public TelecounselorUpazilaScopeFilter(DistrictPartitionResolver districtPartitionResolver,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver handlerExceptionResolver) {
        this.districtPartitionResolver = districtPartitionResolver;
        this.handlerExceptionResolver = handlerExceptionResolver;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String upazilaHeader = request.getHeader(Constants.HEADER_UPAZILA_ID);
        if (StringUtils.isNotBlank(upazilaHeader)) {
            try {
                districtPartitionResolver.scopeTelecounselorToUpazila(List.of(parseUpazilaId(upazilaHeader.trim())));
            } catch (ServicesException exception) {
                handlerExceptionResolver.resolveException(request, response, null, exception);
                return;
            }
        }
        filterChain.doFilter(request, response);
    }

    private Long parseUpazilaId(String upazilaHeader) {
        try {
            return Long.valueOf(upazilaHeader);
        } catch (NumberFormatException _) {
            throw new BadRequestException(DistrictPartitionResolver.UPAZILA_NOT_FOUND_CODE, upazilaHeader);
        }
    }
}
