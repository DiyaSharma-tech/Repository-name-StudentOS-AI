package com.studentos.community;

import com.studentos.common.ApiResponse;
import com.studentos.community.dto.CommentDTO;
import com.studentos.community.dto.CreateCommentRequest;
import com.studentos.community.dto.CreatePostRequest;
import com.studentos.community.dto.PostDTO;
import com.studentos.community.dto.PostDetailDTO;
import com.studentos.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping
public class PostController {

    private final CommunityService communityService;

    public PostController(CommunityService communityService) {
        this.communityService = communityService;
    }

    @GetMapping({"/api/posts/{id}", "/api/community/posts/{id}"})
    public ApiResponse<PostDetailDTO> getPost(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        Long userId = (principal != null) ? principal.id() : null;
        return ApiResponse.success(communityService.getPostDetail(userId, id));
    }

    @PutMapping("/api/posts/{id}")
    public ApiResponse<PostDTO> editPost(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestBody @Valid CreatePostRequest request) {
        return ApiResponse.success(communityService.editPost(principal.id(), id, request));
    }

    @DeleteMapping({"/api/posts/{id}", "/api/community/posts/{id}"})
    public ApiResponse<Void> deletePost(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        communityService.deletePost(principal.id(), id);
        return ApiResponse.successMessage("Post deleted.");
    }

    @PostMapping({"/api/posts/{id}/like", "/api/community/posts/{id}/like"})
    public ApiResponse<Void> like(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        communityService.like(principal.id(), id);
        return ApiResponse.successMessage("Liked.");
    }

    @DeleteMapping({"/api/posts/{id}/like", "/api/community/posts/{id}/like"})
    public ApiResponse<Void> unlike(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        communityService.unlike(principal.id(), id);
        return ApiResponse.successMessage("Unliked.");
    }

    @PostMapping({"/api/posts/{id}/bookmark", "/api/posts/{id}/save", "/api/community/posts/{id}/save"})
    public ApiResponse<Void> bookmark(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        communityService.savePost(principal.id(), id);
        return ApiResponse.successMessage("Post bookmarked.");
    }

    @DeleteMapping({"/api/posts/{id}/bookmark", "/api/posts/{id}/save", "/api/community/posts/{id}/save"})
    public ApiResponse<Void> unbookmark(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        communityService.unsavePost(principal.id(), id);
        return ApiResponse.successMessage("Post removed from bookmarks.");
    }

    @GetMapping({"/api/posts/bookmarked", "/api/community/posts/saved"})
    public ApiResponse<Page<PostDTO>> getBookmarked(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(communityService.getBookmarkedPosts(principal.id(), page, size));
    }

    // ------------------------------------------------------------------
    // Comments
    // ------------------------------------------------------------------

    @GetMapping({"/api/posts/{id}/comments", "/api/community/posts/{id}/comments"})
    public ApiResponse<Page<CommentDTO>> getComments(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Long userId = (principal != null) ? principal.id() : null;
        return ApiResponse.success(communityService.getComments(userId, id, page, size));
    }

    @PostMapping({"/api/posts/{id}/comments", "/api/community/posts/{id}/comments"})
    public ApiResponse<CommentDTO> createComment(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestBody @Valid CreateCommentRequest request) {
        return ApiResponse.success(communityService.createCommentDto(principal.id(), id, request));
    }

    @PutMapping("/api/comments/{id}")
    public ApiResponse<CommentDTO> editComment(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestBody @Valid CreateCommentRequest request) {
        return ApiResponse.success(communityService.editComment(principal.id(), id, request.content()));
    }

    @DeleteMapping("/api/comments/{id}")
    public ApiResponse<Void> deleteComment(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        communityService.deleteComment(principal.id(), id);
        return ApiResponse.successMessage("Comment deleted.");
    }
}
