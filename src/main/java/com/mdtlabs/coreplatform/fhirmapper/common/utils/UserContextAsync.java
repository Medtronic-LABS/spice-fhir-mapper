package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

import com.mdtlabs.coreplatform.commonservice.common.contexts.InternalAssertionContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;

/**
 * Utility to run {@link CompletableFuture} tasks with the caller thread's
 * {@link UserContextHolder} and {@link InternalAssertionContextHolder} state
 * propagated to the worker thread.
 *
 * <p>The downstream {@code RestApiUtil} / Feign interceptors read the auth
 * token, client, tenant and cookie out of {@link UserContextHolder} (a plain
 * {@link ThreadLocal}). When we fan work out onto {@code ForkJoinPool.commonPool},
 * those worker threads see {@code null} and outbound requests either fail with
 * NPE or are sent without authentication. This helper snapshots the DTO on the
 * caller thread and sets / clears it around the supplied work unit.</p>
 *
 * <p><b>The assertion must be propagated alongside it.</b> Both the Feign
 * ({@code FeignConfig.internalAssertionHeaderInterceptor}) and RestTemplate
 * ({@code RestTemplateConfig.internalAssertionHeaderInterceptor}) interceptors
 * read the outbound {@code X-Internal-Assertion} header from
 * {@link InternalAssertionContextHolder} - a second, independent
 * {@link ThreadLocal}. Propagating only {@link UserContextHolder} left that one
 * empty on the worker thread, so async calls were sent with <em>no</em>
 * assertion header. The receiving service then fell back to full bearer
 * validation, and on a hop that was itself assertion-authenticated the only
 * "token" available is
 * {@code Constants.INTERNAL_ASSERTION_AUTH_PLACEHOLDER} - which auth-service
 * cannot parse, yielding a 400 that became a {@code CompletionException} and
 * surfaced to callers as a 500. Synchronous calls on the request thread were
 * unaffected, which is why this only ever broke the parallel paths.</p>
 */
public final class UserContextAsync {

    private UserContextAsync() {
    }

    /**
     * Submit the supplier on the common pool with the caller thread's
     * {@link UserContextHolder} and {@link InternalAssertionContextHolder}
     * values propagated for the duration of the task.
     */
    public static <T> CompletableFuture<T> supplyAsync(Supplier<T> work) {
        return CompletableFuture.supplyAsync(withCallerContext(work));
    }

    /**
     * Same as {@link #supplyAsync(Supplier)} but runs on the given executor. Use a bounded
     * executor for request fan-out: on small pods (≤2 CPUs) the common pool degrades to
     * one new thread per task, so the common-pool variant has no concurrency cap.
     */
    public static <T> CompletableFuture<T> supplyAsync(Supplier<T> work, Executor executor) {
        return CompletableFuture.supplyAsync(withCallerContext(work), executor);
    }

    private static <T> Supplier<T> withCallerContext(Supplier<T> work) {
        final UserContextDTO snapshot = UserContextHolder.getUserDto();
        final String assertionSnapshot = InternalAssertionContextHolder.get();
        return () -> {
            UserContextDTO previous = UserContextHolder.getUserDto();
            String previousAssertion = InternalAssertionContextHolder.get();
            try {
                if (snapshot != null) {
                    UserContextHolder.setUserDto(snapshot);
                }
                if (assertionSnapshot != null) {
                    InternalAssertionContextHolder.set(assertionSnapshot);
                }
                return work.get();
            } finally {
                if (previous == null) {
                    UserContextHolder.clear();
                } else {
                    UserContextHolder.setUserDto(previous);
                }
                // Restore rather than blindly clear: these are pooled threads, so whatever the
                // pool was carrying before this task must survive it.
                if (previousAssertion == null) {
                    InternalAssertionContextHolder.clear();
                } else {
                    InternalAssertionContextHolder.set(previousAssertion);
                }
            }
        };
    }
}
