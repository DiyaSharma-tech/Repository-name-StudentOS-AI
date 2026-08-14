package com.studentos.community;

import com.studentos.community.dto.CommentDTO;
import com.studentos.community.dto.CreateCommentRequest;
import com.studentos.community.dto.PostDTO;
import com.studentos.community.dto.PostDetailDTO;
import com.studentos.community.entity.CommunityPost;
import com.studentos.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PostControllerTest {

    @Mock private CommunityService communityService;

    private PostController controller;
    private UserPrincipal principal;

    @BeforeEach
    void setup() {
        controller = new PostController(communityService);
        principal = new UserPrincipal(1L, "Student User", "student@test.com", "ROLE_STUDENT");
    }

    @Test
    void getPostReturnsPostDetailWithComments() {
        Long postId = 10L;
        PostDTO post = new PostDTO(
                postId, null, null, 1L, "Alice", "Dev", "Post Title", "Content",
                CommunityPost.PostType.DISCUSSION, CommunityPost.Visibility.PUBLIC,
                10, 1, 0, false, 50, false, false, false, true,
                LocalDateTime.now(), LocalDateTime.now(), null
        );

        PostDetailDTO detail = new PostDetailDTO(post, List.of(), List.of());
        when(communityService.getPostDetail(1L, postId)).thenReturn(detail);

        var res = controller.getPost(principal, postId);
        assertNotNull(res);
        assertTrue(res.success());
        assertEquals("Post Title", res.data().post().title());
    }

    @Test
    void toggleLikeAndBookmarkCallsService() {
        Long postId = 10L;

        var likeRes = controller.like(principal, postId);
        assertTrue(likeRes.success());
        verify(communityService).like(1L, postId);

        var bookmarkRes = controller.bookmark(principal, postId);
        assertTrue(bookmarkRes.success());
        verify(communityService).savePost(1L, postId);
    }

    @Test
    void createCommentCallsService() {
        Long postId = 10L;
        CreateCommentRequest req = new CreateCommentRequest("Great explanation!", null);
        CommentDTO comment = new CommentDTO(100L, postId, 1L, "Alice", "Dev", "Great explanation!", null, 0, List.of(), true, LocalDateTime.now(), LocalDateTime.now());

        when(communityService.createCommentDto(1L, postId, req)).thenReturn(comment);

        var res = controller.createComment(principal, postId, req);
        assertNotNull(res);
        assertTrue(res.success());
        assertEquals("Great explanation!", res.data().content());
    }
}
