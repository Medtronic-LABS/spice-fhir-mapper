package com.mdtlabs.coreplatform.fhirmapper.simpleappsync.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.mdtlabs.coreplatform.fhirmapper.common.Constants;
import com.mdtlabs.coreplatform.fhirmapper.simpleappsync.config.SimpleAppCallerInterceptor.Caller;

/**
 * <p>
 * Puts {@link SimpleAppCallerInterceptor} in front of every SimpleApp path, so an endpoint added under them later is covered
 * too: {@code /simpleapp-sync/**} for the job user, {@code /spice-link/**} for a SUPER_ADMIN.
 * </p>
 *
 * @author UHIS Team
 * @since Dec 08, 2026
 */
@Configuration
public class SimpleAppSyncWebConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new SimpleAppCallerInterceptor(Caller.JOB_USER)).addPathPatterns(Constants.SIMPLEAPP_SYNC_PATHS);
        registry.addInterceptor(new SimpleAppCallerInterceptor(Caller.SUPER_ADMIN)).addPathPatterns(Constants.SPICE_LINK_PATHS);
    }
}
