package com.studentos.community;

import com.studentos.auth.User;
import com.studentos.auth.UserRepository;
import com.studentos.common.ApiException;
import com.studentos.common.ResourceNotFoundException;
import com.studentos.community.dto.CreateAnswerRequest;
import com.studentos.community.dto.CreateCommentRequest;
import com.studentos.community.dto.CreateCommunityRequest;
import com.studentos.community.dto.CreatePostRequest;
import com.studentos.community.entity.*;
import com.studentos.community.repository.*;
import com.studentos.placement.PlacementNotificationService;
import com.studentos.profile.ProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CommunityServiceTest {

    @Mock private UserRepository users;
    @Mock private ProfileRepository profiles;
    @Mock private ConnectionRepository connections;
    @Mock private UserFollowRepository follows;
    @Mock private CommunityPostRepository posts;
    @Mock private PostLikeRepository likes;
    @Mock private PostCommentRepository comments;
    @Mock private PostAnswerRepository answers;
    @Mock private SavedPostRepository savedPosts;
    @Mock private CommunityRepository communities;
    @Mock private CommunityMemberRepository members;
    @Mock private MentorshipProfileRepository mentorProfiles;
    @Mock private MentorshipRequestRepository mentorRequests;
    @Mock private ConversationRepository conversations;
    @Mock private ConversationMemberRepository conversationMembers;
    @Mock private MessageRepository messages;
    @Mock private ReportRepository reports;
    @Mock private BlockedUserRepository blocked;
    @Mock private PlacementNotificationService notifications;
    @Mock private CommunityRateLimiter rateLimiter;

    private CommunityService service;

    @BeforeEach
    void setup() {
        service = new CommunityService(
                users, profiles, connections, follows, posts, likes, comments, answers,
                savedPosts, communities, members, mentorProfiles, mentorRequests,
                conversations, conversationMembers, messages, reports, blocked,
                notifications, rateLimiter
        );
    }

    @Test
    void createCommunityAssignsCreatorAsOwner() {
        Long userId = 10L;
        CreateCommunityRequest req = new CreateCommunityRequest(
                "Java Developers", "Community for Java & Spring", Community.Category.CODING,
                Community.Visibility.PUBLIC, "Be respectful"
        );

        Community savedCommunity = new Community();
        savedCommunity.setName("Java Developers");
        savedCommunity.setCategory(Community.Category.CODING);
        savedCommunity.setCreatedBy(userId);

        when(communities.save(any(Community.class))).thenReturn(savedCommunity);
        when(members.save(any(CommunityMember.class))).thenAnswer(i -> i.getArgument(0));

        var dto = service.createCommunityDto(userId, req);

        assertNotNull(dto);
        assertEquals("Java Developers", dto.name());
        verify(members).save(argThat(m -> m.getRole() == CommunityMember.Role.OWNER && m.getUserId().equals(userId)));
    }

    @Test
    void privateCommunityBlocksNonMemberAccess() {
        Long userId = 10L;
        Long communityId = 1L;

        Community c = new Community();
        c.setVisibility(Community.Visibility.PRIVATE);
        c.setStatus(Community.Status.ACTIVE);

        when(communities.findById(communityId)).thenReturn(Optional.of(c));
        when(members.existsByCommunityIdAndUserIdAndStatus(communityId, userId, CommunityMember.Status.ACTIVE)).thenReturn(false);

        assertThrows(ApiException.class, () -> service.getCommunityDto(userId, communityId));
    }

    @Test
    void createQuestionAndAnswerFlowWithAcceptedSolution() {
        Long authorId = 10L;
        Long answererId = 20L;
        Long questionId = 100L;
        Long answerId = 200L;

        CommunityPost question = new CommunityPost();
        question.setUserId(authorId);
        question.setTitle("How to configure JWT in Spring Boot?");
        question.setContent("Looking for security filter chain configuration.");
        question.setPostType(CommunityPost.PostType.QUESTION);
        question.setVisibility(CommunityPost.Visibility.PUBLIC);

        when(posts.findById(questionId)).thenReturn(Optional.of(question));

        PostAnswer answer = new PostAnswer();
        answer.setPostId(questionId);
        answer.setUserId(answererId);
        answer.setContent("Add JwtAuthenticationFilter before UsernamePasswordAuthenticationFilter.");

        when(answers.save(any(PostAnswer.class))).thenReturn(answer);

        var answerDto = service.createAnswer(answererId, questionId, new CreateAnswerRequest("Add JwtAuthenticationFilter before UsernamePasswordAuthenticationFilter."));
        assertNotNull(answerDto);
        assertEquals(answererId, answerDto.userId());

        // Question author accepts answer
        when(answers.findById(answerId)).thenReturn(Optional.of(answer));
        when(answers.findByPostIdAndIsAcceptedTrue(questionId)).thenReturn(Optional.empty());

        var accepted = service.acceptAnswer(authorId, answerId);
        assertTrue(accepted.isAccepted());
        verify(notifications).notify(eq(answererId), eq("COMMUNITY_ANSWER_ACCEPTED"), anyString(), anyString(), eq(questionId));
    }

    @Test
    void privatePostIsVisibleOnlyToItsAuthor() {
        CommunityPost post = new CommunityPost();
        post.setUserId(10L);
        post.setVisibility(CommunityPost.Visibility.PRIVATE);

        assertTrue(service.postVisible(10L, post));
        assertFalse(service.postVisible(20L, post));
        assertFalse(service.postVisible(null, post));
    }

    @Test
    void connectionsPostRequiresAcceptedConnection() {
        CommunityPost post = new CommunityPost();
        post.setUserId(10L);
        post.setVisibility(CommunityPost.Visibility.CONNECTIONS);

        when(connections.activeBetween(20L, 10L, List.of(Connection.Status.ACCEPTED)))
                .thenReturn(List.of(new Connection()));
        when(connections.activeBetween(30L, 10L, List.of(Connection.Status.ACCEPTED)))
                .thenReturn(List.of());

        assertTrue(service.postVisible(20L, post));
        assertFalse(service.postVisible(30L, post));
        assertTrue(service.postVisible(10L, post));
    }

    @Test
    void blockedUsersCannotViewConnectionsPostDespiteAcceptedConnection() {
        CommunityPost post = new CommunityPost();
        post.setUserId(10L);
        post.setVisibility(CommunityPost.Visibility.CONNECTIONS);

        when(blocked.existsByBlockerIdAndBlockedId(20L, 10L)).thenReturn(true);
        assertFalse(service.postVisible(20L, post));
    }

    @Test
    void communityFeedDoesNotExposePrivatePostsToOtherMembers() {
        Community community = new Community();
        ReflectionTestUtils.setField(community, "id", 5L);
        community.setName("Test Community");
        community.setCategory(Community.Category.GENERAL);
        community.setCreatedBy(10L);
        community.setVisibility(Community.Visibility.PUBLIC);
        when(communities.findById(5L)).thenReturn(Optional.of(community));

        CommunityPost privatePost = new CommunityPost();
        privatePost.setUserId(10L);
        privatePost.setCommunityId(5L);
        privatePost.setVisibility(CommunityPost.Visibility.PRIVATE);
        when(posts.findByCommunityIdAndDeletedAtIsNullOrderByCreatedAtDesc(eq(5L), any()))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(privatePost)));

        var result = service.communityPosts(20L, 5L, 0, 20);

        assertTrue(result.getContent().isEmpty());
    }

    @Test
    void blockedParticipantCannotReadOrSendMessagesInExistingConversation() {
        Long conversationId = 77L;
        when(conversationMembers.findByConversationId(conversationId))
                .thenReturn(List.of(new ConversationMember(conversationId, 20L),
                        new ConversationMember(conversationId, 10L)));
        when(blocked.existsByBlockerIdAndBlockedId(20L, 10L)).thenReturn(false);
        when(blocked.existsByBlockerIdAndBlockedId(10L, 20L)).thenReturn(true);

        assertThrows(ApiException.class,
                () -> service.conversationMessages(20L, conversationId, 0, 20));
        assertThrows(ApiException.class,
                () -> service.sendMessage(20L, conversationId, "Still trying to message"));

        verify(messages, never()).findByConversationIdOrderBySentAtDesc(anyLong(), any());
        verify(messages, never()).save(any(Message.class));
    }

    @Test
    void preventUnauthorizedUserFromDeletingOthersPost() {
        Long authorId = 10L;
        Long maliciousUserId = 99L;
        Long postId = 50L;

        CommunityPost post = new CommunityPost();
        post.setUserId(authorId);
        post.setContent("Hello community");

        when(posts.findById(postId)).thenReturn(Optional.of(post));

        assertThrows(ApiException.class, () -> service.deletePost(maliciousUserId, postId));
        assertNull(post.getDeletedAt());
    }

    @Test
    void preventDuplicateReportSubmission() {
        Long userId = 10L;
        Long targetId = 50L;

        when(reports.findByReporterIdAndTargetTypeAndTargetId(userId, Report.TargetType.POST, targetId))
                .thenReturn(Optional.of(new Report()));

        assertThrows(ApiException.class, () -> service.reportContent(userId, Report.TargetType.POST, targetId, "Spam"));
    }
}
