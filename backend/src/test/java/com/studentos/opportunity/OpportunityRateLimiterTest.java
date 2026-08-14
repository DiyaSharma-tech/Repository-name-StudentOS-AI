package com.studentos.opportunity;

import com.studentos.common.ApiException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

class OpportunityRateLimiterTest {

    @Test
    void enforcesPerStudentDailyLimit() {
        OpportunityRateLimiter limiter = new OpportunityRateLimiter(1, 1, 1);

        limiter.check(42L, "analyze");

        assertThrows(ApiException.class, () -> limiter.check(42L, "analyze"));
    }

    @Test
    void tracksStudentsIndependently() {
        OpportunityRateLimiter limiter = new OpportunityRateLimiter(1, 1, 1);

        limiter.check(42L, "apply");
        limiter.check(43L, "apply");

        assertThrows(ApiException.class, () -> limiter.check(42L, "apply"));
    }
}
