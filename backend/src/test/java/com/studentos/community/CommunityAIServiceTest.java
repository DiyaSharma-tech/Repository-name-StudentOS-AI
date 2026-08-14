package com.studentos.community;

import com.studentos.ai.provider.AIProvider;
import com.studentos.community.entity.CommunityPost;
import com.studentos.community.repository.CommunityPostRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommunityAIServiceTest {

    @Mock private AIProvider aiProvider;
    @Mock private CommunityPostRepository postRepository;

    private CommunityAIService aiService;

    @BeforeEach
    void setup() {
        aiService = new CommunityAIService(aiProvider, postRepository);
    }

    @Test
    void generatesAiSummarySuccessfully() {
        Long postId = 5L;
        CommunityPost post = new CommunityPost();
        post.setTitle("How does Spring Security filter chain work?");
        post.setContent("Explaining OncePerRequestFilter vs generic filters.");

        when(postRepository.findById(postId)).thenReturn(Optional.of(post));
        when(aiProvider.generate(anyString(), anyString())).thenReturn("Spring Security uses a chain of servlet filters.");

        Map<String, Object> res = aiService.summarizeDiscussion(postId);
        assertNotNull(res);
        assertEquals("AI_GENERATED", res.get("mode"));
        assertEquals("Spring Security uses a chain of servlet filters.", res.get("summary"));
    }

    @Test
    void fallsBackGracefullyWhenAiProviderThrowsException() {
        Long postId = 5L;
        CommunityPost post = new CommunityPost();
        post.setTitle("System Design Query");
        post.setContent("Scaling websocket connections.");

        when(postRepository.findById(postId)).thenReturn(Optional.of(post));
        when(aiProvider.generate(anyString(), anyString())).thenThrow(new RuntimeException("LLM Timeout"));

        Map<String, Object> res = aiService.summarizeDiscussion(postId);
        assertNotNull(res);
        assertEquals("FALLBACK", res.get("mode"));
        assertTrue(((String) res.get("summary")).contains("System Design Query"));
    }
}
