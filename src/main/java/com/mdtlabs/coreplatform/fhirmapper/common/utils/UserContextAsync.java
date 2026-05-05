package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;

/**
 * Utility to run {@link CompletableFuture} tasks with the caller thread's
 * {@link UserContextHolder} state propagated to the worker thread.
 *
 * <p>The downstream {@code RestApiUtil} / Feign interceptors read the auth
 * token, client, tenant and cookie out of {@link UserContextHolder} (a plain
 * {@link ThreadLocal}). When we fan work out onto {@code ForkJoinPool.commonPool},
 * those worker threads see {@code null} and outbound requests either fail with
 * NPE or are sent without authentication. This helper snapshots the DTO on the
 * caller thread and sets / clears it around the supplied work unit.</p>
 */
public final class UserContextAsync {

    private UserContextAsync() {
    }

    /**
     * Submit the supplier on the common pool with the caller thread's
     * {@link UserContextHolder} value propagated for the duration of the task.
     */
    public static <T> CompletableFuture<T> supplyAsync(Supplier<T> work) {
        final UserContextDTO snapshot = UserContextHolder.getUserDto();
        return CompletableFuture.supplyAsync(() -> {
            UserContextDTO previous = UserContextHolder.getUserDto();
            try {
                if (snapshot != null) {
                    UserContextHolder.setUserDto(snapshot);
                }
                return work.get();
            } finally {
                if (previous == null) {
                    UserContextHolder.clear();
                } else {
                    UserContextHolder.setUserDto(previous);
                }
            }
        });
    }
}
