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
    void blockedUsersCannotViewConnectionsOnlyPostsEvenWithAcceptedConnection() {
        CommunityPost post = new CommunityPost();
        post.setUserId(10L);
        post.setVisibility(CommunityPost.Visibility.CONNECTIONS);

        when(connections.activeBetween(20L, 10L, List.of(Connection.Status.ACCEPTED)))
                .thenReturn(List.of(new Connection()));
        when(connections.activeBetween(30L, 10L, List.of(Connection.Status.ACCEPTED)))
                .thenReturn(List.of(new Connection()));
        when(blocked.existsByBlockerIdAndBlockedId(20L, 10L)).thenReturn(true);
        when(blocked.existsByBlockerIdAndBlockedId(10L, 30L)).thenReturn(true);

        assertFalse(service.postVisible(20L, post));
        assertFalse(service.postVisible(30L, post));
        assertTrue(service.postVisible(40L, post) == false);
    }

    @Test
    void hiddenPostCannotBeLikedOrBookmarked() {
        CommunityPost post = new CommunityPost();
        post.setUserId(10L);
        post.setVisibility(CommunityPost.Visibility.PRIVATE);
        when(posts.findById(50L)).thenReturn(Optional.of(post));

        assertThrows(ApiException.class, () -> service.like(20L, 50L));
        assertThrows(ApiException.class, () -> service.savePost(20L, 50L));
        verify(likes, never()).save(any(PostLike.class));
        verify(savedPosts, never()).save(any(SavedPost.class));
    }

    @Test
    void hiddenPostCommentsCannotBeReadOrEdited() {
        CommunityPost post = new CommunityPost();
        post.setUserId(10L);
        post.setVisibility(CommunityPost.Visibility.PRIVATE);
        PostComment comment = new PostComment();
        comment.setPostId(50L);
        comment.setUserId(20L);
        when(posts.findById(50L)).thenReturn(Optional.of(post));
        when(comments.findById(70L)).thenReturn(Optional.of(comment));

        assertThrows(ApiException.class, () -> service.getComments(20L, 50L, 0, 20));
        assertThrows(ApiException.class, () -> service.editComment(20L, 70L, "Edited"));
        verify(comments, never()).findByPostIdAndParentCommentIdIsNullAndDeletedAtIsNullOrderByCreatedAtAsc(eq(50L), any());
        verify(comments, never()).save(any(PostComment.class));
    }


    @Test
    void hiddenQuestionAnswersCannotBeReadOrChangedByAnswerAuthor() {
        CommunityPost question = new CommunityPost();
        question.setUserId(10L);
        question.setVisibility(CommunityPost.Visibility.PRIVATE);
        PostAnswer answer = new PostAnswer();
        answer.setPostId(50L);
        answer.setUserId(20L);
        when(posts.findById(50L)).thenReturn(Optional.of(question));
        when(answers.findById(80L)).thenReturn(Optional.of(answer));

        assertThrows(ApiException.class, () -> service.getAnswers(20L, 50L));
        assertThrows(ApiException.class, () -> service.editAnswer(20L, 80L, "Edited answer"));
        assertThrows(ApiException.class, () -> service.deleteAnswer(20L, 80L));
        assertThrows(ApiException.class, () -> service.acceptAnswer(20L, 80L));
        verify(answers, never()).save(any(PostAnswer.class));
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
