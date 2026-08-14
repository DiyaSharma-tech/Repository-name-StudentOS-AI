package com.studentos.community;

import com.studentos.common.ApiException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

class CommunityRateLimiterTest {

    @Test
    void enforcesConfiguredDailyLimitPerFeature() {
        CommunityRateLimiter limiter = new CommunityRateLimiter(1, 1, 1, 1, 1, 1);

        limiter.check(7L, "post");

        assertThrows(ApiException.class, () -> limiter.check(7L, "post"));
    }

    @Test
    void separatesDifferentUsersAndFeatures() {
        CommunityRateLimiter limiter = new CommunityRateLimiter(1, 1, 1, 1, 1, 1);

        limiter.check(7L, "connection");
        limiter.check(8L, "connection");
        limiter.check(7L, "comment");

        assertThrows(ApiException.class, () -> limiter.check(7L, "connection"));
    }
}
