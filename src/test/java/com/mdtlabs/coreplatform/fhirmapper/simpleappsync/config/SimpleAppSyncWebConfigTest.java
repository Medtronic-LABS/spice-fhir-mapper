package com.mdtlabs.coreplatform.fhirmapper.simpleappsync.config;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.handler.MappedInterceptor;
import org.springframework.web.util.ServletRequestPathUtils;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The caller check covers every /simpleapp-sync and /spice-link path, and nothing else. */
class SimpleAppSyncWebConfigTest {

    /** Exposes the registered interceptors. */
    private static final class Registry extends InterceptorRegistry {
        List<MappedInterceptor> mapped() {
            return getInterceptors().stream().map(MappedInterceptor.class::cast).toList();
        }
    }

    private final Registry registry = new Registry();

    @AfterEach
    void clear() {
        UserContextHolder.clear();
    }

    private List<MappedInterceptor> registered() {
        new SimpleAppSyncWebConfig().addInterceptors(registry);
        return registry.mapped();
    }

    private static MockHttpServletRequest post(String path) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", path);
        ServletRequestPathUtils.parseAndCache(request);
        return request;
    }

    @Test
    void bothSimpleAppPathTrees_areChecked_andOtherPathsAreNot() {
        List<MappedInterceptor> interceptors = registered();

        assertEquals(2, interceptors.size());
        for (String path : List.of("/simpleapp-sync/resource", "/simpleapp-sync/subscription", "/simpleapp-sync/a-later-endpoint",
                "/spice-link/patients-by-base-entity-id", "/spice-link/live-organizations")) {
            assertTrue(interceptors.stream().anyMatch(interceptor -> interceptor.matches(post(path))), path);
        }
        for (String path : List.of("/patient/list", "/screening/create", "/simpleapp-syncx/resource")) {
            assertFalse(interceptors.stream().anyMatch(interceptor -> interceptor.matches(post(path))), path);
        }
    }

    @Test
    void aFieldUser_isRefusedThroughTheRegisteredInterceptor() {
        UserContextDTO nurse = new UserContextDTO();
        nurse.setIsJobUser(false);
        UserContextHolder.setUserDto(nurse);
        MockHttpServletRequest request = post("/simpleapp-sync/subscription");
        MappedInterceptor sync = registered().stream().filter(interceptor -> interceptor.matches(request)).findFirst().orElseThrow();
        MockHttpServletResponse response = new MockHttpServletResponse();
        Object handler = new Object();

        assertThrows(ForbiddenException.class, () -> sync.preHandle(request, response, handler));
    }
}
