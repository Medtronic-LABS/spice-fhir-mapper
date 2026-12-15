package com.mdtlabs.coreplatform.fhirmapper.simpleappsync.config;

import java.util.Objects;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.exception.ForbiddenException;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;
import com.mdtlabs.coreplatform.fhirmapper.common.Constants;

/**
 * <p>
 * Lets only the intended caller reach the SimpleApp APIs. common-service's {@code AuthenticationFilter} authenticates the
 * request, but lets super users, job users and every mobile and web-bypass role (field users, HO, managers, SUPER_ADMIN)
 * through whatever {@code api_role_permission} says, so a permission row cannot restrict these paths. Registered by
 * {@link SimpleAppSyncWebConfig}:
 * </p>
 * <ul>
 *   <li>{@code /simpleapp-sync/**}: simple-integration-service only, which signs in as the job user
 *       ({@code isJobUser});</li>
 *   <li>{@code /spice-link/**}: a SUPER_ADMIN only (admin-service forwards its operator's token after its own SUPER_ADMIN
 *       check).</li>
 * </ul>
 * <p>
 * Anyone else is refused with 403 before the controller runs.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 08, 2026
 */
public class SimpleAppCallerInterceptor implements HandlerInterceptor {

    /** The caller a path is meant for. */
    public enum Caller {
        /** simple-integration-service: the job user. */
        JOB_USER,
        /** admin-service on behalf of a SUPER_ADMIN operator. */
        SUPER_ADMIN
    }

    private final Caller caller;

    public SimpleAppCallerInterceptor(Caller caller) {
        this.caller = Objects.requireNonNull(caller);
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        UserContextDTO user = UserContextHolder.getUserDto();
        if (isAllowed(user)) {
            return true;
        }
        Logger.logWarn("SimpleApp API " + request.getRequestURI() + " refused for user id "
                + (Objects.isNull(user) ? null : user.getId()) + ": only the " + caller + " may call it");
        throw new ForbiddenException(caller == Caller.JOB_USER ? Constants.SIMPLEAPP_SYNC_JOB_USER_ONLY : Constants.SPICE_LINK_SUPER_ADMIN_ONLY);
    }

    private boolean isAllowed(UserContextDTO user) {
        if (Objects.isNull(user)) {
            return false;
        }
        if (caller == Caller.JOB_USER) {
            return Boolean.TRUE.equals(user.getIsJobUser());
        }
        return user.getRoles().stream().anyMatch(role -> Objects.nonNull(role)
                && com.mdtlabs.coreplatform.commonservice.common.Constants.ROLE_SUPER_ADMIN.equals(role.getName()));
    }
}
