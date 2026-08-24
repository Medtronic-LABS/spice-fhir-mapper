package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import com.mdtlabs.coreplatform.commonservice.common.Constants;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class JobUserDistrictOverrideFilterTest {

    private static final String AMBIENT_DISTRICT_CODE = "52";
    private static final String RESOLVED_DISTRICT_CODE = "27";
    private static final Long SPICE_USER_ID = 394L;

    @Mock
    private DistrictPartitionResolver districtPartitionResolver;

    @InjectMocks
    private JobUserDistrictOverrideFilter filter;

    @AfterEach
    void clearUserContext() {
        UserContextHolder.clear();
    }

    private UserContextDTO setUserContext(boolean isJobUser, String districtCode) {
        UserContextDTO userContextDTO = new UserContextDTO();
        userContextDTO.setIsJobUser(isJobUser);
        userContextDTO.setDistrictCode(districtCode);
        UserContextHolder.setUserDto(userContextDTO);
        return userContextDTO;
    }

    @Test
    void jobUserWithHeaderPresent_overridesDistrictToResolvedUser() throws Exception {
        UserContextDTO userContextDTO = setUserContext(true, AMBIENT_DISTRICT_CODE);
        when(districtPartitionResolver.resolveDistrictCodeForUser(SPICE_USER_ID)).thenReturn(RESOLVED_DISTRICT_CODE);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(Constants.HEADER_SPICE_USER_ID, String.valueOf(SPICE_USER_ID));
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        Assertions.assertEquals(RESOLVED_DISTRICT_CODE, userContextDTO.getDistrictCode());
    }

    @Test
    void jobUserWithHeaderAbsent_clearsDistrictToNull() throws Exception {
        // cc-service's independent Beckn-adapter JOB_USER usage never sets this header - JOB_USER's
        // own baked-in district (whatever facility its login record is assigned to) must never
        // leak through to ambient-read consumers as a stand-in for a real user's district.
        UserContextDTO userContextDTO = setUserContext(true, AMBIENT_DISTRICT_CODE);
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        Assertions.assertNull(userContextDTO.getDistrictCode());
        verify(districtPartitionResolver, never()).resolveDistrictCodeForUser(any());
    }

    @Test
    void nonJobUserWithHeaderPresent_leavesDistrictUnchanged() throws Exception {
        // A real user's own ambient district must never be overridden by a stray header.
        UserContextDTO userContextDTO = setUserContext(false, AMBIENT_DISTRICT_CODE);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(Constants.HEADER_SPICE_USER_ID, String.valueOf(SPICE_USER_ID));
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        Assertions.assertEquals(AMBIENT_DISTRICT_CODE, userContextDTO.getDistrictCode());
        verify(districtPartitionResolver, never()).resolveDistrictCodeForUser(any());
    }

    @Test
    void jobUserWithUnresolvableTargetUser_clearsDistrictToNull() throws Exception {
        UserContextDTO userContextDTO = setUserContext(true, AMBIENT_DISTRICT_CODE);
        when(districtPartitionResolver.resolveDistrictCodeForUser(SPICE_USER_ID)).thenReturn(null);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(Constants.HEADER_SPICE_USER_ID, String.valueOf(SPICE_USER_ID));
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        Assertions.assertNull(userContextDTO.getDistrictCode());
    }

    @Test
    void jobUserWithMalformedHeader_clearsDistrictToNull() throws Exception {
        UserContextDTO userContextDTO = setUserContext(true, AMBIENT_DISTRICT_CODE);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(Constants.HEADER_SPICE_USER_ID, "not-a-number");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        Assertions.assertNull(userContextDTO.getDistrictCode());
        verify(districtPartitionResolver, never()).resolveDistrictCodeForUser(any());
    }

    @Test
    void noUserContext_doesNotThrow() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(Constants.HEADER_SPICE_USER_ID, String.valueOf(SPICE_USER_ID));
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        Assertions.assertDoesNotThrow(() -> filter.doFilter(request, response, chain));
        verify(districtPartitionResolver, never()).resolveDistrictCodeForUser(any());
    }
}
