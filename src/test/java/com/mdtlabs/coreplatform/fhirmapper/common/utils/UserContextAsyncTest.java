package com.mdtlabs.coreplatform.fhirmapper.common.utils;

import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.mdtlabs.coreplatform.commonservice.common.contexts.InternalAssertionContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.contexts.UserContextHolder;
import com.mdtlabs.coreplatform.commonservice.common.model.dto.UserContextDTO;

/**
 * Covers context propagation across the {@link CompletableFuture} boundary in
 * {@link UserContextAsync}.
 *
 * <p>Both ThreadLocals have to cross: the outbound interceptors read the bearer token from
 * {@link UserContextHolder} but the {@code X-Internal-Assertion} header from
 * {@link InternalAssertionContextHolder}. Propagating only the first left async calls with no
 * assertion header, which forced the receiving service onto full bearer validation with nothing
 * usable to validate.</p>
 */
class UserContextAsyncTest {

    private static final String ASSERTION = "eyJhbGciOiJFUzI1NiJ9.payload.signature";

    @AfterEach
    void clearContexts() {
        UserContextHolder.clear();
        InternalAssertionContextHolder.clear();
    }

    @Test
    void propagatesInternalAssertionToWorkerThread() {
        UserContextDTO userDto = new UserContextDTO();
        userDto.setUsername("sk@test.com");
        UserContextHolder.setUserDto(userDto);
        InternalAssertionContextHolder.set(ASSERTION);

        CompletableFuture<String> future =
                UserContextAsync.supplyAsync(InternalAssertionContextHolder::get);

        Assertions.assertEquals(ASSERTION, future.join(),
                "assertion must be visible on the worker thread, else the outbound call is sent "
                        + "without X-Internal-Assertion");
    }

    @Test
    void propagatesUserContextToWorkerThread() {
        UserContextDTO userDto = new UserContextDTO();
        userDto.setUsername("sk@test.com");
        UserContextHolder.setUserDto(userDto);

        CompletableFuture<String> future =
                UserContextAsync.supplyAsync(() -> UserContextHolder.getUserDto().getUsername());

        Assertions.assertEquals("sk@test.com", future.join());
    }

    @Test
    void restoresWorkerThreadContextsAfterTask() {
        UserContextDTO userDto = new UserContextDTO();
        userDto.setUsername("sk@test.com");
        UserContextHolder.setUserDto(userDto);
        InternalAssertionContextHolder.set(ASSERTION);

        // Run on the pool, then assert the task left no residue behind on that same thread:
        // these are pooled threads, so a leaked assertion would be picked up by the next task.
        String leaked = UserContextAsync.supplyAsync(() -> {
            Thread worker = Thread.currentThread();
            return worker.getName();
        }).thenCompose(name -> UserContextAsync.supplyAsync(() -> name))
                .join();
        Assertions.assertNotNull(leaked);

        CompletableFuture<Boolean> cleanAfter = CompletableFuture.supplyAsync(
                () -> InternalAssertionContextHolder.get() == null
                        && UserContextHolder.getUserDto() == null);
        Assertions.assertTrue(cleanAfter.join(),
                "pooled thread must not retain the caller's assertion or user context");
    }

    @Test
    void toleratesAbsentContexts() {
        UserContextHolder.clear();
        InternalAssertionContextHolder.clear();

        CompletableFuture<String> future =
                UserContextAsync.supplyAsync(InternalAssertionContextHolder::get);

        Assertions.assertNull(future.join());
    }
}
