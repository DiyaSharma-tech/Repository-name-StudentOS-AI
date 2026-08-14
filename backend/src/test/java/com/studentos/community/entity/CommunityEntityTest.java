package com.studentos.community.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommunityEntityTest {

    @Test
    void connectionDefaultsToPending() {
        Connection connection = new Connection();

        assertEquals(Connection.Status.PENDING, connection.getStatus());
    }

    @Test
    void mentorshipProfileDefaultsToActiveWithCapacity() {
        MentorshipProfile profile = new MentorshipProfile();

        assertTrue(profile.isActive());
        assertEquals(3, profile.getMaxMentees());
    }
}
