package com.studentos.community;

import com.studentos.community.dto.CommunityDTO;
import com.studentos.community.dto.CreateCommunityRequest;
import com.studentos.community.dto.PostDTO;
import com.studentos.community.dto.UserActivityDTO;
import com.studentos.community.entity.Community;
import com.studentos.community.entity.CommunityMember;
import com.studentos.community.entity.CommunityPost;
import com.studentos.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommunityControllerTest {

    @Mock private CommunityService service;
    @Mock private CommunityRecommendationService recommendationService;
    @Mock private CommunityTrendingService trendingService;
    @Mock private CommunityAIService aiService;

    private CommunityController controller;
    private UserPrincipal principal;

    @BeforeEach
    void setup() {
        controller = new CommunityController(service, recommendationService, trendingService, aiService);
        principal = new UserPrincipal(1L, "Student User", "student@test.com", "ROLE_STUDENT");
    }

    @Test
    void feedReturnsPaginatedPosts() {
        PostDTO p = new PostDTO(
                1L, null, null, 1L, "Alice", "Engineer", "Title", "Content",
                CommunityPost.PostType.DISCUSSION, CommunityPost.Visibility.PUBLIC,
                5, 2, 0, false, 20, false, false, false, true,
                LocalDateTime.now(), LocalDateTime.now(), null
        );

        when(service.getFeed(eq(1L), eq(0), eq(20), anyString(), isNull()))
                .thenReturn(new PageImpl<>(List.of(p)));

        var res = controller.feed(principal, null, "latest", 0, 20);

        assertNotNull(res);
        assertTrue(res.success());
        assertEquals(1, res.data().getContent().size());
    }

    @Test
    void createCommunityCallsService() {
        CreateCommunityRequest req = new CreateCommunityRequest("New Group", "Desc", Community.Category.CODING, Community.Visibility.PUBLIC, null);
        CommunityDTO dto = new CommunityDTO(1L, "New Group", "Desc", Community.Category.CODING, Community.Visibility.PUBLIC, Community.Status.ACTIVE, 1, 0, null, true, CommunityMember.Role.OWNER, LocalDateTime.now());

        when(service.createCommunityDto(1L, req)).thenReturn(dto);

        var res = controller.createCommunity(principal, req);
        assertNotNull(res);
        assertTrue(res.success());
        assertEquals("New Group", res.data().name());
    }

    @Test
    void myActivityReturnsUserStats() {
        UserActivityDTO act = new UserActivityDTO(3, 5, 2, 4, 2, List.of(), List.of(), List.of());
        when(service.getMyActivity(1L)).thenReturn(act);

        var res = controller.myActivity(principal);
        assertNotNull(res);
        assertTrue(res.success());
        assertEquals(3, res.data().myPostsCount());
    }
}
