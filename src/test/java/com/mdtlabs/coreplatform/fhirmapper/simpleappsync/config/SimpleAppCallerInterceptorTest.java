package com.mdtlabs.coreplatform.fhirmapper.simpleappsync.config;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.commonservice.common.model.entity.Role;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.simpleappsync.config.SimpleAppCallerInterceptor.Caller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every role common-service's AuthenticationFilter lets through without a permission row (the mobile and web-bypass roles,
 * a super user) is refused here; only the job user reaches /simpleapp-sync and only a SUPER_ADMIN reaches /spice-link.
 */
class SimpleAppCallerInterceptorTest {

    private final SimpleAppCallerInterceptor jobUserOnly = new SimpleAppCallerInterceptor(Caller.JOB_USER);
    private final SimpleAppCallerInterceptor superAdminOnly = new SimpleAppCallerInterceptor(Caller.SUPER_ADMIN);

    @AfterEach
    void clear() {
        UserContextHolder.clear();
    }

    private static UserContextDTO user(boolean jobUser, boolean superUser, String... roleNames) {
        UserContextDTO user = new UserContextDTO();
        user.setId(7L);
        user.setUsername("someone@test.com");
        user.setIsJobUser(jobUser);
        user.setIsSuperUser(superUser);
        List<Role> roles = new ArrayList<>();
        for (String name : roleNames) {
            Role role = new Role();
            role.setName(name);
            roles.add(role);
        }
        user.setRoles(roles);
        return user;
    }

    /** The roles AuthenticationFilter's hasBypassAccess lets through regardless of api_role_permission. */
    static Stream<String> bypassRoles() {
        return Stream.concat(com.mdtlabs.coreplatform.commonservice.common.Constants.MOBILE_APP_ROLES.stream(),
                com.mdtlabs.coreplatform.commonservice.common.Constants.WEB_BYPASS_ROLES.stream());
    }

    private static boolean call(SimpleAppCallerInterceptor interceptor, String path) {
        return interceptor.preHandle(new MockHttpServletRequest("POST", path), new MockHttpServletResponse(), new Object());
    }

    private static int refusal(SimpleAppCallerInterceptor interceptor, String path) {
        return assertThrows(ForbiddenException.class, () -> call(interceptor, path)).getCode();
    }

    @ParameterizedTest
    @MethodSource("bypassRoles")
    void everyBypassRole_isRefusedTheSyncApi(String role) {
        UserContextHolder.setUserDto(user(false, false, role));

        assertEquals(Constants.SIMPLEAPP_SYNC_JOB_USER_ONLY, refusal(jobUserOnly, "/simpleapp-sync/resource"));
        assertEquals(Constants.SIMPLEAPP_SYNC_JOB_USER_ONLY, refusal(jobUserOnly, "/simpleapp-sync/subscription"));
    }

    @ParameterizedTest
    @MethodSource("bypassRoles")
    void everyBypassRoleButSuperAdmin_isRefusedTheSpiceLinkLookup(String role) {
        UserContextHolder.setUserDto(user(false, false, role));

        if (com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_SUPER_ADMIN.equals(role)) {
            assertTrue(call(superAdminOnly, "/spice-link/patients-by-base-entity-id"));
        } else {
            assertEquals(Constants.SPICE_LINK_SUPER_ADMIN_ONLY, refusal(superAdminOnly, "/spice-link/patients-by-base-entity-id"));
        }
    }

    @Test
    void theJobUser_reachesTheSyncApi_butNotTheSpiceLinkLookup() {
        UserContextHolder.setUserDto(user(true, false, com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_JOB_USER));

        assertTrue(call(jobUserOnly, "/simpleapp-sync/resource"));
        assertEquals(Constants.SPICE_LINK_SUPER_ADMIN_ONLY, refusal(superAdminOnly, "/spice-link/live-organizations"));
    }

    @Test
    void aSuperUserFlagAlone_reachesNeither() {
        UserContextHolder.setUserDto(user(false, true));

        assertEquals(Constants.SIMPLEAPP_SYNC_JOB_USER_ONLY, refusal(jobUserOnly, "/simpleapp-sync/changes"));
        assertEquals(Constants.SPICE_LINK_SUPER_ADMIN_ONLY, refusal(superAdminOnly, "/spice-link/live-organizations"));
    }

    @Test
    void noUser_isRefused() {
        UserContextHolder.clear();

        assertEquals(Constants.SIMPLEAPP_SYNC_JOB_USER_ONLY, refusal(jobUserOnly, "/simpleapp-sync/changes"));
        assertEquals(Constants.SPICE_LINK_SUPER_ADMIN_ONLY, refusal(superAdminOnly, "/spice-link/live-organizations"));
    }
}
