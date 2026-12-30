package com.studentos.community;

import com.studentos.common.ApiResponse;
import com.studentos.community.dto.*;
import com.studentos.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping
public class CommunityController {
    private final CommunityService service;
    private final CommunityRecommendationService recommendationService;
    private final CommunityTrendingService trendingService;
    private final CommunityAIService aiService;

    public CommunityController(CommunityService service,
                               CommunityRecommendationService recommendationService,
                               CommunityTrendingService trendingService,
                               CommunityAIService aiService) {
        this.service = service;
        this.recommendationService = recommendationService;
        this.trendingService = trendingService;
        this.aiService = aiService;
    }

    // ------------------------------------------------------------------
    // Dashboard & Feed
    // ------------------------------------------------------------------

    @GetMapping("/api/community")
    public ApiResponse<Map<String, Object>> dashboard(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(service.dashboard(principal.id()));
    }

    @GetMapping("/api/community/feed")
    public ApiResponse<Page<PostDTO>> feed(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "latest") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(service.getFeed(principal.id(), page, size, sort, category));
    }

    @GetMapping("/api/community/trending")
    public ApiResponse<List<TrendingPostDTO>> trending(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "10") int limit) {
        return ApiResponse.success(trendingService.getTrending(principal.id(), limit));
    }

    @GetMapping("/api/community/search")
    public ApiResponse<Map<String, Object>> search(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "POST") String type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(service.searchCommunity(principal.id(), q, type, page, size));
    }

    @GetMapping("/api/community/my-activity")
    public ApiResponse<UserActivityDTO> myActivity(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(service.getMyActivity(principal.id()));
    }

    @GetMapping("/api/users/{id}/community-profile")
    public ApiResponse<Map<String, Object>> communityProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return ApiResponse.success(service.publicProfile(principal.id(), id));
    }

    // ------------------------------------------------------------------
    // Communities (/api/communities & /api/community/communities)
    // ------------------------------------------------------------------

    @GetMapping({"/api/communities", "/api/community/communities"})
    public ApiResponse<Page<CommunityDTO>> listCommunities(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(service.getCommunities(principal.id(), search, category, page, size));
    }

    @PostMapping({"/api/communities", "/api/community/communities"})
    public ApiResponse<CommunityDTO> createCommunity(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody @Valid CreateCommunityRequest request) {
        return ApiResponse.success(service.createCommunityDto(principal.id(), request));
    }

    @GetMapping({"/api/communities/recommended", "/api/community/recommended-communities"})
    public ApiResponse<List<CommunityRecommendationDTO>> recommendedCommunities(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "6") int limit) {
        return ApiResponse.success(recommendationService.recommend(principal.id(), limit));
    }

    @GetMapping({"/api/communities/{id}", "/api/community/communities/{id}"})
    public ApiResponse<CommunityDTO> getCommunity(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return ApiResponse.success(service.getCommunityDto(principal.id(), id));
    }

    @PostMapping({"/api/communities/{id}/join", "/api/community/communities/{id}/join"})
    public ApiResponse<Map<String, Object>> join(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return ApiResponse.success(service.join(principal.id(), id));
    }

    @PostMapping({"/api/communities/{id}/leave", "/api/community/communities/{id}/leave"})
    public ApiResponse<Void> leave(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        service.leave(principal.id(), id);
        return ApiResponse.successMessage("Left community.");
    }

    @DeleteMapping("/api/community/communities/{id}/leave")
    public ApiResponse<Void> leaveDelete(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        service.leave(principal.id(), id);
        return ApiResponse.successMessage("Left community.");
    }

    @GetMapping({"/api/communities/{id}/members", "/api/community/communities/{id}/members"})
    public ApiResponse<Page<CommunityMemberDTO>> communityMembers(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestParam(required = false) String role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(service.getCommunityMembers(principal.id(), id, page, size, role));
    }

    @PostMapping({"/api/communities/{id}/posts", "/api/community/communities/{id}/posts"})
    public ApiResponse<PostDTO> createCommunityPost(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestBody @Valid CreatePostRequest request) {
        return ApiResponse.success(service.createPostDto(principal.id(), id, request));
    }

    @GetMapping({"/api/communities/{id}/posts", "/api/community/communities/{id}/posts"})
    public ApiResponse<Page<Map<String, Object>>> communityPostsLegacy(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(service.communityPosts(principal.id(), id, page, size));
    }

    @PostMapping("/api/communities/{id}/moderators/{userId}")
    public ApiResponse<Void> addModerator(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @PathVariable Long userId) {
        service.addModerator(principal.id(), id, userId);
        return ApiResponse.successMessage("Moderator assigned.");
    }

    @DeleteMapping("/api/communities/{id}/moderators/{userId}")
    public ApiResponse<Void> removeModerator(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @PathVariable Long userId) {
        service.removeModerator(principal.id(), id, userId);
        return ApiResponse.successMessage("Moderator removed.");
    }

    @PostMapping("/api/communities/{id}/members/{userId}/ban")
    public ApiResponse<Void> banMember(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @PathVariable Long userId) {
        service.banMember(principal.id(), id, userId);
        return ApiResponse.successMessage("Member banned.");
    }

    @PostMapping("/api/communities/{id}/members/{userId}/unban")
    public ApiResponse<Void> unbanMember(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @PathVariable Long userId) {
        service.unbanMember(principal.id(), id, userId);
        return ApiResponse.successMessage("Member unbanned.");
    }

    // ------------------------------------------------------------------
    // AI Assistant for Discussions
    // ------------------------------------------------------------------

    @PostMapping("/api/posts/{id}/ai-summary")
    public ApiResponse<Map<String, Object>> summarizePost(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        var post = service.requirePost(id);
        if (!service.postVisible(principal.id(), post)) {
            throw new com.studentos.common.ApiException(
                    org.springframework.http.HttpStatus.FORBIDDEN, "Forbidden.");
        }
        return ApiResponse.success(aiService.summarizeDiscussion(id));
    }

    // ------------------------------------------------------------------
    // People, Mentors, Connections (Part 12 legacy preserved)
    // ------------------------------------------------------------------

    @GetMapping("/api/community/people")
    public ApiResponse<?> people(@AuthenticationPrincipal UserPrincipal principal,
                                 @RequestParam(required = false) String category,
                                 @RequestParam(required = false) String search,
                                 @RequestParam(defaultValue = "0") int page,
                                 @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(service.people(principal.id(), category, search,
                PageRequest.of(page, Math.min(Math.max(size, 1), 50))));
    }

    @GetMapping("/api/community/alumni")
    public ApiResponse<?> alumni(@AuthenticationPrincipal UserPrincipal principal,
                                 @RequestParam Map<String, String> filters,
                                 @RequestParam(defaultValue = "0") int page,
                                 @RequestParam(defaultValue = "20") int size) {
        filters.remove("page");
        filters.remove("size");
        return ApiResponse.success(service.alumni(principal.id(), filters,
                PageRequest.of(page, Math.min(Math.max(size, 1), 50))));
    }

    @GetMapping("/api/community/recommended-people")
    public ApiResponse<?> recommendedPeople(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(service.people(principal.id(), null, null, PageRequest.of(0, 10)));
    }

    @GetMapping("/api/community/users/{id}")
    public ApiResponse<?> user(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ApiResponse.success(service.publicProfile(principal.id(), id));
    }

    @GetMapping("/api/community/connections")
    public ApiResponse<?> connections(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(service.connections(principal.id()));
    }

    @PostMapping("/api/community/connections/{id}")
    public ApiResponse<?> connect(@AuthenticationPrincipal UserPrincipal principal,
                                  @PathVariable Long id,
                                  @RequestBody(required = false) MessageRequest request) {
        return ApiResponse.success(service.connect(principal.id(), id, request == null ? null : request.message()));
    }

    @PostMapping("/api/community/connections/{id}/accept")
    public ApiResponse<?> acceptConnection(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ApiResponse.success(service.connectionStatus(principal.id(), id, true));
    }

    @PostMapping("/api/community/connections/{id}/reject")
    public ApiResponse<?> rejectConnection(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ApiResponse.success(service.connectionStatus(principal.id(), id, false));
    }

    @PostMapping("/api/community/users/{id}/follow")
    public ApiResponse<Void> follow(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        service.follow(principal.id(), id);
        return ApiResponse.successMessage("Followed.");
    }

    @DeleteMapping("/api/community/users/{id}/follow")
    public ApiResponse<Void> unfollow(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        service.unfollow(principal.id(), id);
        return ApiResponse.successMessage("Unfollowed.");
    }

    @GetMapping("/api/community/mentors")
    public ApiResponse<?> mentors(@AuthenticationPrincipal UserPrincipal principal,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(service.mentors(principal.id(), PageRequest.of(page, Math.min(size, 50))));
    }

    @GetMapping("/api/community/mentors/{id}")
    public ApiResponse<?> mentor(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ApiResponse.success(service.mentor(principal.id(), id));
    }

    @PostMapping("/api/community/mentors/profile")
    public ApiResponse<?> mentorshipProfile(@AuthenticationPrincipal UserPrincipal principal,
                                            @RequestBody MentorshipProfileRequest request) {
        return ApiResponse.success(service.updateMentorshipProfile(principal.id(), request.headline(),
                request.bio(), request.skills(), request.topics(), request.availability(),
                request.maxMentees(), request.active()));
    }

    @PostMapping("/api/community/mentors/{id}/request")
    public ApiResponse<?> requestMentor(@AuthenticationPrincipal UserPrincipal principal,
                                        @PathVariable Long id,
                                        @RequestBody(required = false) MessageRequest request) {
        return ApiResponse.success(service.requestMentor(principal.id(), id, request == null ? null : request.message()));
    }

    @GetMapping("/api/community/mentorship/requests")
    public ApiResponse<?> mentorshipRequests(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(service.mentorshipRequests(principal.id()));
    }

    @PostMapping("/api/community/mentorship/{id}/accept")
    public ApiResponse<?> acceptMentorship(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ApiResponse.success(service.mentorshipStatus(principal.id(), id, "accept"));
    }

    @PostMapping("/api/community/mentorship/{id}/reject")
    public ApiResponse<?> rejectMentorship(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ApiResponse.success(service.mentorshipStatus(principal.id(), id, "reject"));
    }

    @PostMapping("/api/community/mentorship/{id}/cancel")
    public ApiResponse<?> cancelMentorship(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ApiResponse.success(service.mentorshipStatus(principal.id(), id, "cancel"));
    }

    @GetMapping("/api/community/conversations")
    public ApiResponse<?> conversations(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(service.conversations(principal.id()));
    }

    @PostMapping("/api/community/conversations")
    public ApiResponse<?> startConversation(@AuthenticationPrincipal UserPrincipal principal,
                                            @RequestBody TargetRequest request) {
        return ApiResponse.success(service.startConversation(principal.id(), request.targetId()));
    }

    @GetMapping("/api/community/conversations/{id}/messages")
    public ApiResponse<?> messages(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                   @RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "50") int size) {
        return ApiResponse.success(service.conversationMessages(principal.id(), id, page, size));
    }

    @PostMapping("/api/community/conversations/{id}/messages")
    public ApiResponse<?> sendMessage(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                      @RequestBody MessageRequest request) {
        return ApiResponse.success(service.sendMessage(principal.id(), id, request.message()));
    }

    @PostMapping("/api/community/messages/{id}/read")
    public ApiResponse<Void> readMessage(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        service.readMessage(principal.id(), id);
        return ApiResponse.successMessage("Read.");
    }

    @GetMapping("/api/community/my-reports")
    public ApiResponse<?> myReports(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(service.myReports(principal.id()));
    }

    @GetMapping("/api/community/notifications")
    public ApiResponse<?> notifications(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(service.notifications(principal.id()));
    }

    @PutMapping("/api/community/notifications/read-all")
    public ApiResponse<Void> markNotificationsRead(@AuthenticationPrincipal UserPrincipal principal) {
        service.markNotificationsRead(principal.id());
        return ApiResponse.successMessage("All notifications marked as read.");
    }

    @PostMapping("/api/community/users/{id}/block")
    public ApiResponse<Void> block(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        service.block(principal.id(), id);
        return ApiResponse.successMessage("User blocked.");
    }

    public record MessageRequest(String message) {}
    public record ReplyRequest(Long postId, String message) {}
    public record TargetRequest(Long targetId) {}
    public record MentorshipProfileRequest(String headline, String bio, List<String> skills,
                                           List<String> topics, String availability,
                                           Integer maxMentees, Boolean active) {}
}
