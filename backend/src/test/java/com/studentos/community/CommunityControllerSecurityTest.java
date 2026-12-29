package com.studentos.community;

import com.studentos.common.ApiException;
import com.studentos.community.entity.CommunityPost;
import com.studentos.security.UserPrincipal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class CommunityControllerSecurityTest {

    @Test
    void aiSummaryRejectsPrivatePostForNonMember() {
        CommunityService service = mock(CommunityService.class);
        CommunityRecommendationService recommendations = mock(CommunityRecommendationService.class);
        CommunityTrendingService trending = mock(CommunityTrendingService.class);
        CommunityAIService ai = mock(CommunityAIService.class);
        CommunityController controller = new CommunityController(service, recommendations, trending, ai);

        CommunityPost privatePost = new CommunityPost();
        when(service.requirePost(42L)).thenReturn(privatePost);
        when(service.postVisible(7L, privatePost)).thenReturn(false);

        assertThrows(ApiException.class,
                () -> controller.summarizePost(new UserPrincipal(7L, "Student", "student@example.test", "STUDENT"), 42L));

        verifyNoInteractions(ai);
    }
}
