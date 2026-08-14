package com.studentos.admin;

import com.studentos.common.ApiException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AdminRateLimiterTest {
    @Test
    void limitsAdministrativeMutationsPerActor() {
        AdminRateLimiter limiter = new AdminRateLimiter();
        for (int i = 0; i < 60; i++) limiter.check(42L);
        assertThrows(ApiException.class, () -> limiter.check(42L));
    }

    @Test
    void keepsActorLimitsIndependent() {
        AdminRateLimiter limiter = new AdminRateLimiter();
        for (int i = 0; i < 60; i++) limiter.check(1L);
        assertDoesNotThrow(() -> limiter.check(2L));
    }
}
