package com.studentos.community;

import com.studentos.community.dto.PostDTO;
import com.studentos.community.dto.TrendingPostDTO;
import com.studentos.community.entity.CommunityPost;
import com.studentos.community.repository.CommunityPostRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class CommunityTrendingServiceTest {

    @Mock private CommunityPostRepository postRepository;
    @Mock private CommunityService communityService;

    private CommunityTrendingService trendingService;

    @BeforeEach
    void setup() {
        trendingService = new CommunityTrendingService(postRepository, communityService);
    }

    @Test
    void computesTrendingDecayAndRanksEngagedPostsHigher() {
        Long userId = 1L;

        CommunityPost postHigh = new CommunityPost();
        postHigh.setCreatedAt(LocalDateTime.now());
        CommunityPost postLow = new CommunityPost();
        postLow.setCreatedAt(LocalDateTime.now().minusDays(10));

        when(postRepository.findByDeletedAtIsNullOrderByCreatedAtDesc(any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of(postHigh, postLow)));
        when(communityService.postVisible(any(), any())).thenReturn(true);

        PostDTO dtoHigh = new PostDTO(
                1L, null, null, 10L, "Alice", "Dev", "High Engagement", "Content",
                CommunityPost.PostType.DISCUSSION, CommunityPost.Visibility.PUBLIC,
                50, 20, 0, false, 500, false, false, false, false,
                LocalDateTime.now(), LocalDateTime.now(), null
        );

        PostDTO dtoLow = new PostDTO(
                2L, null, null, 11L, "Bob", "Dev", "Low Engagement", "Content",
                CommunityPost.PostType.DISCUSSION, CommunityPost.Visibility.PUBLIC,
                1, 0, 0, false, 5, false, false, false, false,
                LocalDateTime.now().minusDays(10), LocalDateTime.now().minusDays(10), null
        );

        when(communityService.buildPostDto(userId, postHigh)).thenReturn(dtoHigh);
        when(communityService.buildPostDto(userId, postLow)).thenReturn(dtoLow);

        List<TrendingPostDTO> trending = trendingService.getTrending(userId, 5);

        assertNotNull(trending);
        assertEquals(2, trending.size());
        assertEquals("High Engagement", trending.get(0).post().title());
        assertTrue(trending.get(0).trendingScore() > trending.get(1).trendingScore());
        verify(postRepository).findByDeletedAtIsNullOrderByCreatedAtDesc(PageRequest.of(0, 100));
    }
}
