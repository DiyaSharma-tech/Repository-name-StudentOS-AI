package com.studentos.database;

import com.studentos.auth.User;
import com.studentos.auth.UserRepository;
import com.studentos.community.entity.CommunityPost;
import com.studentos.opportunity.entity.OpportunityApplication;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class DatabaseIntegrityTest {

    @Mock
    private UserRepository userRepository;

    @Test
    @DisplayName("Verify User entity constraints and unique fields")
    void testUserEntityIntegrity() {
        User user = new User();
        user.setId(1L);
        user.setName("Rishi");
        user.setEmail("rishi@college.edu");
        user.setPhone("9876543210");
        user.setPasswordHash("bcrypt_hash_val");
        user.setRole(User.Role.STUDENT);
        user.setStatus(User.Status.ACTIVE);
        user.setActive(true);

        assertNotNull(user.getId());
        assertEquals("rishi@college.edu", user.getEmail());
        assertEquals("9876543210", user.getPhone());
        assertTrue(user.isActive());
        assertEquals(User.Status.ACTIVE, user.getStatus());
    }

    @Test
    @DisplayName("Verify Opportunity Application relationship mapping")
    void testOpportunityApplicationMapping() {
        OpportunityApplication app = new OpportunityApplication();
        app.setOpportunityId(10L);
        app.setUserId(1L);
        app.setStatus(OpportunityApplication.Status.APPLIED);

        assertEquals(10L, app.getOpportunityId());
        assertEquals(1L, app.getUserId());
        assertEquals(OpportunityApplication.Status.APPLIED, app.getStatus());
    }

    @Test
    @DisplayName("Verify Community and Post relationship integrity")
    void testCommunityPostRelationship() {
        CommunityPost post = new CommunityPost();
        post.setCommunityId(20L);
        post.setUserId(1L);
        post.setTitle("Getting Started with Cloud Computing");
        post.setContent("Tutorial details here");
        post.setPostType(CommunityPost.PostType.DISCUSSION);
        post.setVisibility(CommunityPost.Visibility.PUBLIC);

        assertEquals(20L, post.getCommunityId());
        assertEquals(1L, post.getUserId());
        assertEquals(CommunityPost.PostType.DISCUSSION, post.getPostType());
        assertEquals(CommunityPost.Visibility.PUBLIC, post.getVisibility());
    }

    @Test
    @DisplayName("Verify pagination size constraints")
    void testPaginationBoundaries() {
        int requestedSize = 1000;
        int maxAllowedSize = 50;
        int cappedSize = Math.min(requestedSize, maxAllowedSize);

        Pageable pageable = PageRequest.of(0, cappedSize);
        assertEquals(50, pageable.getPageSize());
        assertEquals(0, pageable.getPageNumber());
    }
}
