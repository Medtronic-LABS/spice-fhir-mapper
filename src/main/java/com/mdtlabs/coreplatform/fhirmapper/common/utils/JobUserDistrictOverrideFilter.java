package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import java.io.IOException;
import java.util.Objects;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

/**
 * <p>
 * Runs immediately after {@code AuthenticationFilter} (see {@code SecurityConfiguration}), which
 * populates {@link UserContextHolder} for the duration of this one request. Normalizes
 * {@link UserContextDTO#getDistrictCode()} for the shared JOB_USER account (the identity behind
 * offline-service's async offline-sync RabbitMQ consumer, which has no security context of its own
 * to forward across the queue boundary) so it never reflects JOB_USER's own (irrelevant) ambient
 * district - which every ambient-read consumer (e.g. {@code RestApiUtil
 * .getBatchRequestForCurrentUser}, {@code FhirBundlePoster}) trusts at face value without knowing
 * anything about JOB_USER:
 * </p>
 * <ul>
 * <li>If the request carries {@link Constants#HEADER_SPICE_USER_ID} - the real target user this
 * async call is actually acting on behalf of - and that user resolves to exactly one district,
 * overrides {@code districtCode} to that district, so ambient reads/writes resolve to the real
 * user's own district instead of falling back to an unscoped cross-partition search.</li>
 * <li>Otherwise (no header, an unresolvable target user, or a malformed header) explicitly clears
 * {@code districtCode} to {@code null} - JOB_USER's own baked-in district (resolved once at login
 * from whichever facility JOB_USER's own account happens to be assigned to) must never leak
 * through as a stand-in for a real user's district. This is a pure no-op for {@code cc-service}'s
 * independent Beckn-adapter JOB_USER usage (which never sets this header): it lands on the same
 * "no usable district" outcome ambient-read consumers already treated JOB_USER as having.</li>
 * </ul>
 * <p>
 * A non-JOB_USER caller's own ambient district is left completely untouched, regardless of any
 * header. {@link UserContextDTO} is freshly deserialized per request (never cached/shared - see
 * {@code AuthenticationFilter#authenticateAndProceed}), so mutating it here cannot leak into any
 * other concurrent request.
 * </p>
 */
@Component
@RequiredArgsConstructor
public class JobUserDistrictOverrideFilter extends OncePerRequestFilter {

    private final DistrictPartitionResolver districtPartitionResolver;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        UserContextDTO userDto = UserContextHolder.getUserDto();
        if (Objects.nonNull(userDto) && Boolean.TRUE.equals(userDto.getIsJobUser())) {
            userDto.setDistrictCode(resolveOverrideDistrictCode(request));
        }
        filterChain.doFilter(request, response);
    }

    private String resolveOverrideDistrictCode(HttpServletRequest request) {
        String spiceUserIdHeader = request.getHeader(Constants.HEADER_SPICE_USER_ID);
        if (StringUtils.isBlank(spiceUserIdHeader)) {
            return null;
        }
        try {
            return districtPartitionResolver.resolveDistrictCodeForUser(Long.valueOf(spiceUserIdHeader));
        } catch (NumberFormatException malformedHeader) {
            return null;
        }
    }
}
