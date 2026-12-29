package com.studentos.community;

import com.studentos.auth.User;
import com.studentos.auth.UserRepository;
import com.studentos.common.ApiException;
import com.studentos.common.ResourceNotFoundException;
import com.studentos.community.dto.*;
import com.studentos.community.entity.*;
import com.studentos.community.repository.*;
import com.studentos.placement.PlacementNotificationService;
import com.studentos.placement.dto.NotificationDTO;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class CommunityService {
    private final UserRepository users;
    private final ProfileRepository profiles;
    private final ConnectionRepository connections;
    private final UserFollowRepository follows;
    private final CommunityPostRepository posts;
    private final PostLikeRepository likes;
    private final PostCommentRepository comments;
    private final PostAnswerRepository answers;
    private final SavedPostRepository savedPosts;
    private final CommunityRepository communities;
    private final CommunityMemberRepository members;
    private final MentorshipProfileRepository mentorProfiles;
    private final MentorshipRequestRepository mentorRequests;
    private final ConversationRepository conversations;
    private final ConversationMemberRepository conversationMembers;
    private final MessageRepository messages;
    private final ReportRepository reports;
    private final BlockedUserRepository blocked;
    private final PlacementNotificationService notifications;
    private final CommunityRateLimiter rateLimiter;

    public CommunityService(UserRepository users, ProfileRepository profiles,
                            ConnectionRepository connections, UserFollowRepository follows,
                            CommunityPostRepository posts, PostLikeRepository likes,
                            PostCommentRepository comments, PostAnswerRepository answers,
                            SavedPostRepository savedPosts,
                            CommunityRepository communities, CommunityMemberRepository members,
                            MentorshipProfileRepository mentorProfiles,
                            MentorshipRequestRepository mentorRequests,
                            ConversationRepository conversations,
                            ConversationMemberRepository conversationMembers,
                            MessageRepository messages, ReportRepository reports,
                            BlockedUserRepository blocked, PlacementNotificationService notifications,
                            CommunityRateLimiter rateLimiter) {
        this.users = users; this.profiles = profiles; this.connections = connections; this.follows = follows;
        this.posts = posts; this.likes = likes; this.comments = comments; this.answers = answers;
        this.savedPosts = savedPosts; this.communities = communities; this.members = members;
        this.mentorProfiles = mentorProfiles; this.mentorRequests = mentorRequests;
        this.conversations = conversations; this.conversationMembers = conversationMembers;
        this.messages = messages; this.reports = reports; this.blocked = blocked;
        this.notifications = notifications; this.rateLimiter = rateLimiter;
    }

    // ------------------------------------------------------------------
    // Dashboard & Feed
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Map<String, Object> dashboard(Long userId) {
        return Map.of(
                "feed", feed(userId, 0, 10).getContent(),
                "recommendedAlumni", people(userId, "ALUMNI", null, PageRequest.of(0, 5)).getContent(),
                "recommendedMentors", mentors(userId, PageRequest.of(0, 5)).getContent(),
                "recommendedCommunities", communities(userId, PageRequest.of(0, 5)).getContent(),
                "connections", connections(userId),
                "savedPosts", saved(userId),
                "unreadMessages", unreadMessages(userId),
                "unreadNotifications", notifications.unreadCount(userId)
        );
    }

    @Transactional(readOnly = true)
    public Page<PostDTO> getFeed(Long userId, int page, int size, String sort, String category) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50));
        
        List<Long> joinedCommunityIds = (userId != null)
                ? members.findByUserIdAndStatus(userId, CommunityMember.Status.ACTIVE).stream()
                    .map(CommunityMember::getCommunityId).toList()
                : Collections.emptyList();

        Specification<CommunityPost> spec = (root, query, cb) -> {
            var p = cb.isNull(root.get("deletedAt"));
            if (category != null && !category.isBlank() && !category.equalsIgnoreCase("ALL")) {
                try {
                    CommunityPost.PostType pt = CommunityPost.PostType.valueOf(category.toUpperCase(Locale.ROOT));
                    p = cb.and(p, cb.equal(root.get("postType"), pt));
                } catch (IllegalArgumentException ignored) {}
            }
            return p;
        };

        Page<CommunityPost> postPage = posts.findAll(spec, pageable);
        List<PostDTO> list = postPage.getContent().stream()
                .filter(p -> postVisible(userId, p))
                .map(p -> buildPostDto(userId, p))
                .toList();

        return new PageImpl<>(list, pageable, postPage.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> feed(Long userId, int page, int size) {
        return posts.findByDeletedAtIsNullOrderByCreatedAtDesc(PageRequest.of(page, Math.min(Math.max(size, 1), 50)))
                .map(p -> postVisible(userId, p) ? postDto(userId, p) : null)
                .map(x -> x == null ? Map.<String, Object>of("hidden", true) : x);
    }

    // ------------------------------------------------------------------
    // Community Management
    // ------------------------------------------------------------------

    @Transactional
    public CommunityDTO createCommunityDto(Long userId, CreateCommunityRequest request) {
        rateLimiter.check(userId, "community");
        Community c = new Community();
        c.setCreatedBy(userId);
        c.setName(validateContent(request.name(), 120));
        c.setDescription(clean(request.description()));
        c.setCategory(request.category() != null ? request.category() : Community.Category.GENERAL);
        c.setVisibility(request.visibility() != null ? request.visibility() : Community.Visibility.PUBLIC);
        c.setRules(clean(request.rules()));
        Community saved = communities.save(c);

        CommunityMember owner = new CommunityMember();
        owner.setCommunityId(saved.getId());
        owner.setUserId(userId);
        owner.setRole(CommunityMember.Role.OWNER);
        owner.setStatus(CommunityMember.Status.ACTIVE);
        members.save(owner);

        return toCommunityDto(userId, saved);
    }

    @Transactional(readOnly = true)
    public Page<CommunityDTO> getCommunities(Long userId, String search, String category, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50));

        Specification<Community> spec = (root, query, cb) -> {
            var p = cb.equal(root.get("status"), Community.Status.ACTIVE);
            if (category != null && !category.isBlank() && !category.equalsIgnoreCase("ALL")) {
                try {
                    Community.Category cat = Community.Category.valueOf(category.toUpperCase(Locale.ROOT));
                    p = cb.and(p, cb.equal(root.get("category"), cat));
                } catch (IllegalArgumentException ignored) {}
            }
            if (search != null && !search.isBlank()) {
                String term = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                var nameLike = cb.like(cb.lower(root.get("name")), term);
                var descLike = cb.like(cb.lower(root.get("description")), term);
                p = cb.and(p, cb.or(nameLike, descLike));
            }
            return p;
        };

        return communities.findAll(spec, pageable).map(c -> toCommunityDto(userId, c));
    }

    @Transactional(readOnly = true)
    public CommunityDTO getCommunityDto(Long userId, Long id) {
        Community c = requireCommunity(id);
        if (c.getVisibility() == Community.Visibility.PRIVATE && !isMember(userId, id)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This is a private community. Join or request access to view details.");
        }
        return toCommunityDto(userId, c);
    }

    @Transactional
    public Map<String, Object> join(Long userId, Long id) {
        Community c = requireCommunity(id);
        if (c.getStatus() != Community.Status.ACTIVE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This community is not accepting new members.");
        }
        CommunityMember m = members.findByCommunityIdAndUserId(id, userId).orElseGet(CommunityMember::new);
        if (m.getStatus() == CommunityMember.Status.BANNED) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You have been banned from this community.");
        }
        m.setCommunityId(id);
        m.setUserId(userId);
        m.setStatus(c.getVisibility() == Community.Visibility.PRIVATE ? CommunityMember.Status.PENDING_APPROVAL : CommunityMember.Status.ACTIVE);
        CommunityMember saved = members.save(m);
        return Map.of("membership", saved.getStatus().name(), "role", saved.getRole().name());
    }

    @Transactional
    public void leave(Long userId, Long id) {
        CommunityMember m = members.findByCommunityIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Membership not found"));
        if (m.getRole() == CommunityMember.Role.OWNER) {
            long otherMembers = members.countByCommunityIdAndStatus(id, CommunityMember.Status.ACTIVE);
            if (otherMembers > 1) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Community owner cannot leave while active members exist. Transfer ownership first.");
            }
        }
        m.setStatus(CommunityMember.Status.LEFT);
        members.save(m);
    }

    @Transactional(readOnly = true)
    public Page<CommunityMemberDTO> getCommunityMembers(Long userId, Long communityId, int page, int size, String roleFilter) {
        requireCommunityAccess(userId, communityId);
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50));
        Page<CommunityMember> memberPage = members.findByCommunityIdAndStatus(communityId, CommunityMember.Status.ACTIVE, pageable);

        return memberPage.map(m -> {
            User u = users.findById(m.getUserId()).orElse(null);
            StudentProfile p = profiles.findByUserId(m.getUserId()).orElse(null);
            return new CommunityMemberDTO(
                    m.getId(), m.getCommunityId(), m.getUserId(),
                    u != null ? u.getName() : "Student",
                    p != null ? p.getCareerGoal() : null,
                    m.getRole(), m.getStatus(), m.getJoinedAt()
            );
        });
    }

    @Transactional
    public void addModerator(Long actorId, Long communityId, Long targetUserId) {
        CommunityMember actor = requireModeratorOrOwner(actorId, communityId);
        if (actor.getRole() != CommunityMember.Role.OWNER) throw forbidden();
        CommunityMember target = members.findByCommunityIdAndUserId(communityId, targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Target user is not a member"));
        target.setRole(CommunityMember.Role.MODERATOR);
        members.save(target);
        notifications.notify(targetUserId, "COMMUNITY_MODERATOR_ROLE", "Community Role Updated", "You are now a moderator of the community.", communityId);
    }

    @Transactional
    public void removeModerator(Long actorId, Long communityId, Long targetUserId) {
        CommunityMember actor = requireModeratorOrOwner(actorId, communityId);
        if (actor.getRole() != CommunityMember.Role.OWNER) throw forbidden();
        CommunityMember target = members.findByCommunityIdAndUserId(communityId, targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Target user is not a member"));
        target.setRole(CommunityMember.Role.MEMBER);
        members.save(target);
    }

    @Transactional
    public void banMember(Long actorId, Long communityId, Long targetUserId) {
        requireModeratorOrOwner(actorId, communityId);
        if (actorId.equals(targetUserId)) throw bad("Cannot ban yourself");
        CommunityMember target = members.findByCommunityIdAndUserId(communityId, targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Target member not found"));
        if (target.getRole() == CommunityMember.Role.OWNER) throw forbidden();
        target.setStatus(CommunityMember.Status.BANNED);
        members.save(target);
    }

    @Transactional
    public void unbanMember(Long actorId, Long communityId, Long targetUserId) {
        requireModeratorOrOwner(actorId, communityId);
        CommunityMember target = members.findByCommunityIdAndUserId(communityId, targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Target member not found"));
        target.setStatus(CommunityMember.Status.ACTIVE);
        members.save(target);
    }

    // ------------------------------------------------------------------
    // Post & Discussion Lifecycle
    // ------------------------------------------------------------------

    @Transactional
    public PostDTO createPostDto(Long userId, Long communityId, CreatePostRequest req) {
        rateLimiter.check(userId, "post");
        if (communityId != null) {
            requireCommunityAccess(userId, communityId);
        }

        CommunityPost p = new CommunityPost();
        p.setUserId(userId);
        p.setTitle(req.title() != null && !req.title().isBlank() ? req.title().trim() : null);
        p.setContent(validateContent(req.content(), 10000));
        p.setPostType(req.postType() != null ? req.postType() : CommunityPost.PostType.DISCUSSION);
        p.setVisibility(communityId != null ? CommunityPost.Visibility.COMMUNITY : (req.visibility() != null ? req.visibility() : CommunityPost.Visibility.PUBLIC));
        p.setCommunityId(communityId);
        p.setSharedPostId(req.sharedPostId());

        CommunityPost saved = posts.save(p);
        return buildPostDto(userId, saved);
    }

    @Transactional
    public PostDetailDTO getPostDetail(Long userId, Long postId) {
        CommunityPost p = requirePost(postId);
        if (!postVisible(userId, p)) throw forbidden();

        // Increment view count
        p.setViewCount(p.getViewCount() + 1);
        posts.save(p);

        PostDTO postDto = buildPostDto(userId, p);

        List<AnswerDTO> answerDtos = (p.getPostType() == CommunityPost.PostType.QUESTION)
                ? answers.findByPostIdAndDeletedAtIsNullOrderByIsAcceptedDescCreatedAtAsc(postId).stream()
                    .map(a -> toAnswerDto(userId, a)).toList()
                : Collections.emptyList();

        List<CommentDTO> commentDtos = comments.findByPostIdAndParentCommentIdIsNullAndDeletedAtIsNullOrderByCreatedAtAsc(postId, PageRequest.of(0, 50))
                .getContent().stream()
                .map(c -> toCommentDtoWithReplies(userId, c))
                .toList();

        return new PostDetailDTO(postDto, answerDtos, commentDtos);
    }

    @Transactional
    public PostDTO editPost(Long userId, Long postId, CreatePostRequest req) {
        CommunityPost p = requirePost(postId);
        if (!p.getUserId().equals(userId)) {
            requireModeratorOrOwner(userId, p.getCommunityId());
        }

        if (req.title() != null) p.setTitle(req.title().trim());
        if (req.content() != null && !req.content().isBlank()) p.setContent(validateContent(req.content(), 10000));
        p.setEditedAt(LocalDateTime.now());

        CommunityPost saved = posts.save(p);
        return buildPostDto(userId, saved);
    }

    @Transactional
    public void deletePost(Long userId, Long id) {
        CommunityPost p = requirePost(id);
        if (!p.getUserId().equals(userId)) {
            if (p.getCommunityId() != null) {
                requireModeratorOrOwner(userId, p.getCommunityId());
            } else {
                throw forbidden();
            }
        }
        p.setDeletedAt(LocalDateTime.now());
        posts.save(p);
    }

    @Transactional
    public void like(Long userId, Long id) {
        requirePost(id);
        if (!likes.existsByPostIdAndUserId(id, userId)) {
            PostLike l = new PostLike();
            l.setPostId(id);
            l.setUserId(userId);
            likes.save(l);
        }
    }

    @Transactional
    public void unlike(Long userId, Long id) {
        likes.deleteByPostIdAndUserId(id, userId);
    }

    @Transactional
    public void savePost(Long userId, Long id) {
        requirePost(id);
        if (!savedPosts.existsByUserIdAndPostId(userId, id)) {
            SavedPost s = new SavedPost();
            s.setUserId(userId);
            s.setPostId(id);
            savedPosts.save(s);
        }
    }

    @Transactional
    public void unsavePost(Long userId, Long id) {
        savedPosts.deleteByUserIdAndPostId(userId, id);
    }

    @Transactional(readOnly = true)
    public Page<PostDTO> getBookmarkedPosts(Long userId, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50));
        Page<SavedPost> savedPage = savedPosts.findByUserIdOrderBySavedAtDesc(userId, pageable);

        List<PostDTO> list = savedPage.getContent().stream()
                .map(s -> posts.findById(s.getPostId()).orElse(null))
                .filter(p -> p != null && p.getDeletedAt() == null && postVisible(userId, p))
                .map(p -> buildPostDto(userId, p))
                .toList();

        return new PageImpl<>(list, pageable, savedPage.getTotalElements());
    }

    // ------------------------------------------------------------------
    // Comment & Reply System
    // ------------------------------------------------------------------

    @Transactional
    public CommentDTO createCommentDto(Long userId, Long postId, CreateCommentRequest req) {
        rateLimiter.check(userId, "comment");
        CommunityPost post = requirePost(postId);
        if (!postVisible(userId, post)) throw forbidden();

        if (req.parentCommentId() != null) {
            PostComment parent = comments.findById(req.parentCommentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Parent comment not found"));
            if (parent.getParentCommentId() != null) {
                throw bad("Replies are limited to one level.");
            }
        }

        PostComment c = new PostComment();
        c.setUserId(userId);
        c.setPostId(postId);
        c.setParentCommentId(req.parentCommentId());
        c.setContent(validateContent(req.content(), 2000));

        PostComment saved = comments.save(c);

        if (!post.getUserId().equals(userId)) {
            notifications.notify(post.getUserId(), "COMMUNITY_POST_COMMENT", "New comment on your post",
                    "Someone commented on your discussion.", postId);
        }

        return toCommentDto(userId, saved);
    }

    @Transactional(readOnly = true)
    public Page<CommentDTO> getComments(Long userId, Long postId, int page, int size) {
        requirePost(postId);
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50));
        return comments.findByPostIdAndParentCommentIdIsNullAndDeletedAtIsNullOrderByCreatedAtAsc(postId, pageable)
                .map(c -> toCommentDtoWithReplies(userId, c));
    }

    @Transactional
    public CommentDTO editComment(Long userId, Long commentId, String content) {
        PostComment c = comments.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Comment not found"));
        if (!c.getUserId().equals(userId)) throw forbidden();
        c.setContent(validateContent(content, 2000));
        return toCommentDto(userId, comments.save(c));
    }

    @Transactional
    public void deleteComment(Long userId, Long commentId) {
        PostComment c = comments.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Comment not found"));
        if (!c.getUserId().equals(userId)) {
            CommunityPost post = requirePost(c.getPostId());
            if (post.getCommunityId() != null) {
                requireModeratorOrOwner(userId, post.getCommunityId());
            } else {
                throw forbidden();
            }
        }
        c.setDeletedAt(LocalDateTime.now());
        comments.save(c);
    }

    // ------------------------------------------------------------------
    // Question & Answer System
    // ------------------------------------------------------------------

    @Transactional
    public AnswerDTO createAnswer(Long userId, Long questionId, CreateAnswerRequest req) {
        rateLimiter.check(userId, "answer");
        CommunityPost question = requirePost(questionId);
        if (question.getPostType() != CommunityPost.PostType.QUESTION) {
            throw bad("Post is not a question");
        }
        if (!postVisible(userId, question)) throw forbidden();

        PostAnswer a = new PostAnswer();
        a.setPostId(questionId);
        a.setUserId(userId);
        a.setContent(validateContent(req.content(), 10000));
        a.setStatus(PostAnswer.Status.ACTIVE);

        PostAnswer saved = answers.save(a);

        if (!question.getUserId().equals(userId)) {
            notifications.notify(question.getUserId(), "COMMUNITY_QUESTION_ANSWERED", "New answer to your question",
                    "A student answered your question.", questionId);
        }

        return toAnswerDto(userId, saved);
    }

    @Transactional(readOnly = true)
    public List<AnswerDTO> getAnswers(Long userId, Long questionId) {
        requirePost(questionId);
        return answers.findByPostIdAndDeletedAtIsNullOrderByIsAcceptedDescCreatedAtAsc(questionId).stream()
                .map(a -> toAnswerDto(userId, a)).toList();
    }

    @Transactional
    public AnswerDTO editAnswer(Long userId, Long answerId, String content) {
        PostAnswer a = answers.findById(answerId)
                .orElseThrow(() -> new ResourceNotFoundException("Answer not found"));
        if (!a.getUserId().equals(userId)) throw forbidden();
        a.setContent(validateContent(content, 10000));
        return toAnswerDto(userId, answers.save(a));
    }

    @Transactional
    public void deleteAnswer(Long userId, Long answerId) {
        PostAnswer a = answers.findById(answerId)
                .orElseThrow(() -> new ResourceNotFoundException("Answer not found"));
        if (!a.getUserId().equals(userId)) throw forbidden();
        a.setDeletedAt(LocalDateTime.now());
        answers.save(a);
    }

    @Transactional
    public AnswerDTO acceptAnswer(Long userId, Long answerId) {
        PostAnswer a = answers.findById(answerId)
                .orElseThrow(() -> new ResourceNotFoundException("Answer not found"));
        CommunityPost question = requirePost(a.getPostId());
        if (!question.getUserId().equals(userId)) {
            if (question.getCommunityId() != null) {
                requireModeratorOrOwner(userId, question.getCommunityId());
            } else {
                throw forbidden();
            }
        }

        // Unaccept previous if any
        answers.findByPostIdAndIsAcceptedTrue(a.getPostId()).ifPresent(prev -> {
            prev.setAccepted(false);
            answers.save(prev);
        });

        a.setAccepted(true);
        PostAnswer saved = answers.save(a);

        notifications.notify(a.getUserId(), "COMMUNITY_ANSWER_ACCEPTED", "Answer Accepted!",
                "Your answer was marked as the accepted solution.", a.getPostId());

        return toAnswerDto(userId, saved);
    }

    // ------------------------------------------------------------------
    // Search, Profile, Activity & Reports
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Map<String, Object> searchCommunity(Long userId, String query, String type, int page, int size) {
        String cleanQuery = (query != null) ? query.trim() : "";
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50));

        if ("COMMUNITY".equalsIgnoreCase(type)) {
            Page<CommunityDTO> comms = getCommunities(userId, cleanQuery, null, page, size);
            return Map.of("communities", comms.getContent(), "total", comms.getTotalElements(), "pages", comms.getTotalPages());
        }

        Specification<CommunityPost> spec = (root, q, cb) -> {
            var p = cb.isNull(root.get("deletedAt"));
            if (!cleanQuery.isBlank()) {
                String term = "%" + cleanQuery.toLowerCase(Locale.ROOT) + "%";
                var titleLike = cb.like(cb.lower(root.get("title")), term);
                var contentLike = cb.like(cb.lower(root.get("content")), term);
                p = cb.and(p, cb.or(titleLike, contentLike));
            }
            if ("QUESTION".equalsIgnoreCase(type)) {
                p = cb.and(p, cb.equal(root.get("postType"), CommunityPost.PostType.QUESTION));
            }
            return p;
        };

        Page<CommunityPost> postPage = posts.findAll(spec, pageable);
        List<PostDTO> postDtos = postPage.getContent().stream()
                .filter(p -> postVisible(userId, p))
                .map(p -> buildPostDto(userId, p))
                .toList();

        return Map.of("posts", postDtos, "total", postPage.getTotalElements(), "pages", postPage.getTotalPages());
    }

    @Transactional(readOnly = true)
    public UserActivityDTO getMyActivity(Long userId) {
        long myPosts = posts.countByUserIdAndDeletedAtIsNull(userId);
        long myComments = comments.findByUserIdAndDeletedAtIsNull(userId).size();
        long myAnswers = answers.findByUserIdAndDeletedAtIsNull(userId).size();
        long savedCount = savedPosts.countByUserId(userId);
        long joinedCount = members.findByUserIdAndStatus(userId, CommunityMember.Status.ACTIVE).size();

        List<PostDTO> recentPosts = posts.findByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(userId, PageRequest.of(0, 5))
                .getContent().stream().map(p -> buildPostDto(userId, p)).toList();

        List<AnswerDTO> recentAnswers = answers.findByUserIdAndDeletedAtIsNull(userId).stream()
                .sorted((a1, a2) -> a2.getCreatedAt().compareTo(a1.getCreatedAt()))
                .limit(5).map(a -> toAnswerDto(userId, a)).toList();

        List<PostDTO> recentSaved = savedPosts.findByUserIdOrderBySavedAtDesc(userId, PageRequest.of(0, 5))
                .getContent().stream()
                .map(s -> posts.findById(s.getPostId()).orElse(null))
                .filter(p -> p != null && p.getDeletedAt() == null)
                .map(p -> buildPostDto(userId, p)).toList();

        return new UserActivityDTO(myPosts, myComments, myAnswers, savedCount, joinedCount, recentPosts, recentAnswers, recentSaved);
    }

    @Transactional
    public Report reportContent(Long userId, Report.TargetType targetType, Long targetId, String reason) {
        rateLimiter.check(userId, "report");
        if (targetType == null || targetId == null || reason == null || reason.isBlank()) {
            throw bad("Missing required report fields");
        }
        validateReportTarget(userId, targetType, targetId);
        if (reports.findByReporterIdAndTargetTypeAndTargetId(userId, targetType, targetId).isPresent()) {
            throw conflict("You have already reported this content.");
        }
        Report r = new Report();
        r.setReporterId(userId);
        r.setTargetType(targetType);
        r.setTargetId(targetId);
        r.setReason(clean(reason));
        r.setStatus(Report.Status.OPEN);
        return reports.save(r);
    }

    private void validateReportTarget(Long reporterId, Report.TargetType targetType, Long targetId) {
        switch (targetType) {
            case USER -> {
                requireUser(targetId);
                if (Objects.equals(reporterId, targetId)) throw bad("You cannot report your own account.");
            }
            case POST -> {
                CommunityPost post = requirePost(targetId);
                if (!postVisible(reporterId, post)) throw forbidden();
            }
            case COMMENT -> {
                PostComment comment = comments.findById(targetId)
                        .filter(c -> c.getDeletedAt() == null)
                        .orElseThrow(() -> new ResourceNotFoundException("Comment not found"));
                CommunityPost post = requirePost(comment.getPostId());
                if (!postVisible(reporterId, post)) throw forbidden();
            }
            case ANSWER -> {
                PostAnswer answer = answers.findById(targetId)
                        .filter(a -> a.getDeletedAt() == null)
                        .orElseThrow(() -> new ResourceNotFoundException("Answer not found"));
                CommunityPost question = requirePost(answer.getPostId());
                if (question.getPostType() != CommunityPost.PostType.QUESTION) throw bad("Answer target is not a question.");
                if (!postVisible(reporterId, question)) throw forbidden();
            }
        }
    }

    // ------------------------------------------------------------------
    // Helpers & Compatibility Methods
    // ------------------------------------------------------------------

    public boolean postVisible(Long viewerId, CommunityPost p) {
        if (p.getDeletedAt() != null) return false;
        if (p.getCommunityId() != null) {
            Community c = communities.findById(p.getCommunityId()).orElse(null);
            if (c != null && c.getVisibility() == Community.Visibility.PRIVATE) {
                return viewerId != null && isMember(viewerId, c.getId());
            }
        }
        return true;
    }

    public PostDTO buildPostDto(Long viewerId, CommunityPost p) {
        User u = users.findById(p.getUserId()).orElse(null);
        StudentProfile profile = profiles.findByUserId(p.getUserId()).orElse(null);
        Community c = (p.getCommunityId() != null) ? communities.findById(p.getCommunityId()).orElse(null) : null;

        long likeCount = likes.countByPostId(p.getId());
        long commentCount = comments.countByPostIdAndDeletedAtIsNull(p.getId());
        long answerCount = (p.getPostType() == CommunityPost.PostType.QUESTION) ? answers.countByPostIdAndDeletedAtIsNull(p.getId()) : 0;
        boolean hasAccepted = (p.getPostType() == CommunityPost.PostType.QUESTION) && answers.findByPostIdAndIsAcceptedTrue(p.getId()).isPresent();

        boolean isLiked = viewerId != null && likes.existsByPostIdAndUserId(p.getId(), viewerId);
        boolean isSaved = viewerId != null && savedPosts.existsByUserIdAndPostId(viewerId, p.getId());
        boolean isAuthor = viewerId != null && p.getUserId().equals(viewerId);

        return new PostDTO(
                p.getId(), p.getCommunityId(), c != null ? c.getName() : null,
                p.getUserId(), u != null ? u.getName() : "Student",
                profile != null ? profile.getCareerGoal() : null,
                p.getTitle(), p.getContent(), p.getPostType(), p.getVisibility(),
                likeCount, commentCount, answerCount, hasAccepted, p.getViewCount(),
                isLiked, isSaved, p.isPinned(), isAuthor,
                p.getCreatedAt(), p.getUpdatedAt(), p.getEditedAt()
        );
    }

    private CommunityDTO toCommunityDto(Long userId, Community c) {
        long memberCount = members.countByCommunityIdAndStatus(c.getId(), CommunityMember.Status.ACTIVE);
        long postCount = posts.countByCommunityIdAndDeletedAtIsNull(c.getId());
        CommunityMember m = (userId != null) ? members.findByCommunityIdAndUserId(c.getId(), userId).orElse(null) : null;
        boolean isMember = m != null && m.getStatus() == CommunityMember.Status.ACTIVE;

        return new CommunityDTO(
                c.getId(), c.getName(), c.getDescription(), c.getCategory(), c.getVisibility(),
                c.getStatus(), memberCount, postCount, c.getRules(), isMember,
                m != null ? m.getRole() : null, c.getCreatedAt()
        );
    }

    private CommentDTO toCommentDto(Long viewerId, PostComment c) {
        User u = users.findById(c.getUserId()).orElse(null);
        StudentProfile p = profiles.findByUserId(c.getUserId()).orElse(null);
        boolean isAuthor = viewerId != null && c.getUserId().equals(viewerId);
        return new CommentDTO(
                c.getId(), c.getPostId(), c.getUserId(),
                u != null ? u.getName() : "Student",
                p != null ? p.getCareerGoal() : null,
                c.getContent(), c.getParentCommentId(), 0, List.of(),
                isAuthor, c.getCreatedAt(), c.getUpdatedAt()
        );
    }

    private CommentDTO toCommentDtoWithReplies(Long viewerId, PostComment parent) {
        User u = users.findById(parent.getUserId()).orElse(null);
        StudentProfile p = profiles.findByUserId(parent.getUserId()).orElse(null);
        boolean isAuthor = viewerId != null && parent.getUserId().equals(viewerId);

        List<CommentDTO> replies = comments.findByParentCommentIdAndDeletedAtIsNullOrderByCreatedAtAsc(parent.getId())
                .stream().map(r -> toCommentDto(viewerId, r)).toList();

        return new CommentDTO(
                parent.getId(), parent.getPostId(), parent.getUserId(),
                u != null ? u.getName() : "Student",
                p != null ? p.getCareerGoal() : null,
                parent.getContent(), null, replies.size(), replies,
                isAuthor, parent.getCreatedAt(), parent.getUpdatedAt()
        );
    }

    private AnswerDTO toAnswerDto(Long viewerId, PostAnswer a) {
        User u = users.findById(a.getUserId()).orElse(null);
        StudentProfile p = profiles.findByUserId(a.getUserId()).orElse(null);
        boolean isAuthor = viewerId != null && a.getUserId().equals(viewerId);
        return new AnswerDTO(
                a.getId(), a.getPostId(), a.getUserId(),
                u != null ? u.getName() : "Student",
                p != null ? p.getCareerGoal() : null,
                a.getContent(), a.isAccepted(), isAuthor, a.getStatus(),
                a.getCreatedAt(), a.getUpdatedAt()
        );
    }

    private boolean isMember(Long userId, Long communityId) {
        return members.existsByCommunityIdAndUserIdAndStatus(communityId, userId, CommunityMember.Status.ACTIVE);
    }

    private void requireCommunityAccess(Long userId, Long communityId) {
        Community c = requireCommunity(communityId);
        if (c.getVisibility() == Community.Visibility.PRIVATE && !isMember(userId, communityId)) {
            throw forbidden();
        }
    }

    private CommunityMember requireModeratorOrOwner(Long userId, Long communityId) {
        CommunityMember m = members.findByCommunityIdAndUserId(communityId, userId)
                .orElseThrow(() -> forbidden());
        if (m.getStatus() != CommunityMember.Status.ACTIVE || (m.getRole() != CommunityMember.Role.OWNER && m.getRole() != CommunityMember.Role.MODERATOR)) {
            throw forbidden();
        }
        return m;
    }

    public Community requireCommunity(Long id) {
        return communities.findById(id).orElseThrow(() -> new ResourceNotFoundException("Community not found"));
    }

    public CommunityPost requirePost(Long id) {
        return posts.findById(id).filter(p -> p.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException("Post not found"));
    }

    // ------------------------------------------------------------------
    // Legacy Part 12 Methods (Preserved for compatibility)
    // ------------------------------------------------------------------
    @Transactional(readOnly = true)
    public Page<Map<String, Object>> people(Long userId, String category, String search, Pageable pageable) {
        List<Map<String, Object>> all = users.findAll().stream()
                .filter(User::isActive)
                .filter(u -> !u.getId().equals(userId))
                .filter(u -> !isBlockedEither(userId, u.getId()))
                .map(u -> publicProfile(userId, u.getId()))
                .filter(p -> category == null || category.isBlank() || category.equalsIgnoreCase(String.valueOf(p.get("category"))))
                .filter(p -> matches(p, search))
                .toList();
        return page(all, pageable);
    }

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> alumni(Long userId, Map<String, String> filters, Pageable pageable) {
        List<Map<String, Object>> all = users.findAll().stream()
                .filter(User::isActive).filter(u -> !u.getId().equals(userId))
                .map(u -> publicProfile(userId, u.getId()))
                .filter(p -> "ALUMNI".equals(p.get("category")) || Boolean.TRUE.equals(p.get("availableForMentorship")))
                .filter(p -> filterPerson(p, filters))
                .toList();
        return page(all, pageable);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> publicProfile(Long viewerId, Long targetId) {
        User user = users.findById(targetId).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (isBlockedEither(viewerId, targetId)) throw new ApiException(HttpStatus.FORBIDDEN, "Profile unavailable.");
        StudentProfile p = profiles.findByUserId(targetId).orElse(null);
        boolean connected = connected(viewerId, targetId);
        boolean mentor = mentorProfiles.findByUserId(targetId).map(MentorshipProfile::isActive).orElse(false);
        String category = mentor ? "MENTOR" : (p != null && p.getGraduationYear() != null && p.getGraduationYear() < java.time.Year.now().getValue() ? "ALUMNI" : "STUDENT");
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", user.getId()); m.put("name", user.getName()); m.put("category", category);
        m.put("headline", p == null ? null : p.getCareerGoal());
        m.put("currentRole", p == null ? null : p.getCareerGoal());
        m.put("company", p == null ? null : p.getDreamCompany());
        m.put("education", p == null ? null : p.getCollege());
        m.put("graduationYear", p == null ? null : p.getGraduationYear());
        m.put("branch", p == null ? null : p.getBranch());
        m.put("skills", p == null ? List.of() : safeList(p.getSkills()));
        m.put("careerGoal", p == null ? null : p.getCareerGoal());
        m.put("connected", connected); m.put("following", follows.existsByFollowerIdAndFollowingId(viewerId, targetId));
        m.put("availableForMentorship", mentor);
        return m;
    }

    @Transactional
    public Connection connect(Long userId, Long targetId, String message) {
        rateLimiter.check(userId, "connection");
        requireUser(targetId); notSelf(userId, targetId); ensureNotBlocked(userId, targetId);
        if (message != null && message.length() > 500) throw bad("Message is too long.");
        if (!connections.activeBetween(userId, targetId, List.of(Connection.Status.PENDING, Connection.Status.ACCEPTED, Connection.Status.BLOCKED)).isEmpty()) {
            throw conflict("Connection request already exists.");
        }
        Connection c = new Connection(); c.setRequesterId(userId); c.setReceiverId(targetId); c.setMessage(clean(message));
        Connection saved = connections.save(c);
        notifications.notify(targetId, "COMMUNITY_CONNECTION_REQUEST", "Connection request", "You received a connection request.", saved.getId());
        return saved;
    }

    @Transactional
    public Connection connectionStatus(Long userId, Long id, boolean accept) {
        Connection c = connections.findById(id).orElseThrow(() -> new ResourceNotFoundException("Connection not found"));
        if (!c.getReceiverId().equals(userId)) throw forbidden();
        if (c.getStatus() != Connection.Status.PENDING) throw bad("Connection is not pending.");
        c.setStatus(accept ? Connection.Status.ACCEPTED : Connection.Status.REJECTED);
        notifications.notify(c.getRequesterId(), accept ? "COMMUNITY_CONNECTION_ACCEPTED" : "COMMUNITY_CONNECTION_REJECTED",
                accept ? "Connection accepted" : "Connection rejected", "Your connection request was updated.", c.getId());
        return c;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> connections(Long userId) {
        List<Connection> list = connections.findByRequesterIdOrReceiverIdOrderByUpdatedAtDesc(userId, userId);
        return Map.of(
                "accepted", list.stream().filter(c -> c.getStatus() == Connection.Status.ACCEPTED).map(c -> connectionDto(userId, c)).toList(),
                "pendingReceived", list.stream().filter(c -> c.getReceiverId().equals(userId) && c.getStatus() == Connection.Status.PENDING).map(c -> connectionDto(userId, c)).toList(),
                "pendingSent", list.stream().filter(c -> c.getRequesterId().equals(userId) && c.getStatus() == Connection.Status.PENDING).map(c -> connectionDto(userId, c)).toList()
        );
    }

    @Transactional
    public void follow(Long userId, Long targetId) {
        requireUser(targetId); notSelf(userId, targetId); ensureNotBlocked(userId, targetId);
        if (follows.existsByFollowerIdAndFollowingId(userId, targetId)) return;
        UserFollow f = new UserFollow(); f.setFollowerId(userId); f.setFollowingId(targetId); follows.save(f);
    }

    @Transactional public void unfollow(Long userId, Long targetId) { follows.deleteByFollowerIdAndFollowingId(userId, targetId); }
    @Transactional(readOnly = true) public List<Map<String, Object>> saved(Long userId) { return savedPosts.findByUserIdOrderBySavedAtDesc(userId).stream().map(s -> post(userId, s.getPostId())).toList(); }
    @Transactional(readOnly = true) public Map<String, Object> post(Long userId, Long id) { CommunityPost p = requirePost(id); if (!postVisible(userId, p)) throw forbidden(); return postDto(userId, p); }
    @Transactional(readOnly = true) public Page<Map<String, Object>> communities(Long userId, Pageable pageable) { return communities.findByStatus(Community.Status.ACTIVE, pageable).map(c -> communityDto(userId, c)); }
    @Transactional(readOnly = true) public Map<String, Object> community(Long userId, Long id) { Community c = requireCommunity(id); if (c.getVisibility() == Community.Visibility.PRIVATE && !isMember(userId, id)) throw forbidden(); return communityDto(userId, c); }
    @Transactional(readOnly = true) public Page<Map<String, Object>> communityPosts(Long userId, Long id, int page, int size) { community(userId, id); return posts.findByCommunityIdAndDeletedAtIsNullOrderByCreatedAtDesc(id, PageRequest.of(page, Math.min(size, 50))).map(p -> postDto(userId, p)); }
    @Transactional(readOnly = true) public Page<Map<String, Object>> mentors(Long userId, Pageable pageable) { return mentorProfiles.findByActiveTrue(pageable).map(mp -> publicProfile(userId, mp.getUserId())); }
    @Transactional(readOnly = true) public Map<String, Object> mentor(Long userId, Long id) { return publicProfile(userId, id); }
    @Transactional public Map<String, Object> updateMentorshipProfile(Long userId, String headline, String bio, List<String> skills, List<String> topics, String availability, Integer maxMentees, Boolean active) {
        MentorshipProfile mp = mentorProfiles.findByUserId(userId).orElseGet(MentorshipProfile::new);
        mp.setUserId(userId); mp.setHeadline(clean(headline)); mp.setBio(clean(bio));
        if (skills != null) mp.setSkills(skills); if (topics != null) mp.setTopics(topics);
        if (availability != null) mp.setAvailability(availability);
        if (maxMentees != null) mp.setMaxMentees(Math.max(1, maxMentees));
        if (active != null) mp.setActive(active);
        return Map.of("profile", mentorProfiles.save(mp));
    }
    @Transactional public Map<String, Object> requestMentor(Long menteeId, Long mentorId, String message) {
        requireUser(mentorId); notSelf(menteeId, mentorId); ensureNotBlocked(menteeId, mentorId);
        MentorshipRequest r = new MentorshipRequest(); r.setMentorId(mentorId); r.setMenteeId(menteeId); r.setMessage(clean(message));
        return Map.of("request", mentorRequests.save(r));
    }
    @Transactional(readOnly = true) public Map<String, Object> mentorshipRequests(Long userId) {
        return Map.of("received", mentorRequests.findByMentorIdOrderByUpdatedAtDesc(userId), "sent", mentorRequests.findByMenteeIdOrderByUpdatedAtDesc(userId));
    }
    @Transactional public Map<String, Object> mentorshipStatus(Long userId, Long id, String action) {
        MentorshipRequest r = mentorRequests.findById(id).orElseThrow(() -> new ResourceNotFoundException("Request not found"));
        if ("accept".equalsIgnoreCase(action)) { if (!r.getMentorId().equals(userId)) throw forbidden(); r.setStatus(MentorshipRequest.Status.ACCEPTED); }
        else if ("reject".equalsIgnoreCase(action)) { if (!r.getMentorId().equals(userId)) throw forbidden(); r.setStatus(MentorshipRequest.Status.REJECTED); }
        else if ("cancel".equalsIgnoreCase(action)) { if (!r.getMenteeId().equals(userId)) throw forbidden(); r.setStatus(MentorshipRequest.Status.CANCELLED); }
        return Map.of("request", mentorRequests.save(r));
    }
    @Transactional(readOnly = true) public List<Map<String, Object>> conversations(Long userId) {
        return conversationMembers.findByUserId(userId).stream().map(cm -> {
            Conversation c = conversations.findById(cm.getConversationId()).orElse(null);
            if (c == null) return null;
            Long otherUserId = conversationMembers.findByConversationId(c.getId()).stream().map(ConversationMember::getUserId).filter(u -> !u.equals(userId)).findFirst().orElse(null);
            User other = otherUserId == null ? null : users.findById(otherUserId).orElse(null);
            Message last = messages.findTopByConversationIdOrderBySentAtDesc(c.getId()).orElse(null);
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", c.getId());
            map.put("otherUser", other == null ? null : Map.of("id", other.getId(), "name", other.getName()));
            map.put("lastMessage", last == null ? null : last.getContent());
            map.put("lastMessageAt", last == null ? null : last.getSentAt());
            return map;
        }).filter(Objects::nonNull).toList();
    }
    @Transactional public Map<String, Object> startConversation(Long userId, Long targetId) {
        requireUser(targetId); notSelf(userId, targetId); ensureNotBlocked(userId, targetId);
        Conversation c = conversations.save(new Conversation());
        conversationMembers.save(new ConversationMember(c.getId(), userId));
        conversationMembers.save(new ConversationMember(c.getId(), targetId));
        return Map.of("conversationId", c.getId());
    }
    @Transactional(readOnly = true) public Page<Message> conversationMessages(Long userId, Long conversationId, int page, int size) {
        requireConversationMember(userId, conversationId);
        return messages.findByConversationIdOrderBySentAtDesc(conversationId, PageRequest.of(page, Math.min(size, 100)));
    }
    @Transactional public Message sendMessage(Long senderId, Long conversationId, String content) {
        rateLimiter.check(senderId, "message");
        requireConversationMember(senderId, conversationId);
        Message m = new Message(); m.setConversationId(conversationId); m.setSenderId(senderId); m.setContent(validateContent(content, 2000));
        return messages.save(m);
    }
    @Transactional public void readMessage(Long userId, Long messageId) {
        Message m = messages.findById(messageId).orElseThrow(() -> new ResourceNotFoundException("Message not found"));
        requireConversationMember(userId, m.getConversationId());
        if (m.getReadAt() == null && !m.getSenderId().equals(userId)) { m.setReadAt(LocalDateTime.now()); messages.save(m); }
    }
    @Transactional(readOnly = true) public List<Report> myReports(Long userId) { return reports.findByReporterIdOrderByCreatedAtDesc(userId); }
    @Transactional(readOnly = true) public List<NotificationDTO> notifications(Long userId) { return notifications.recentFor(userId); }
    @Transactional public void markNotificationsRead(Long userId) { notifications.markAllRead(userId); }
    @Transactional public void block(Long userId, Long targetId) {
        requireUser(targetId); notSelf(userId, targetId);
        if (!blocked.existsByBlockerIdAndBlockedId(userId, targetId)) {
            BlockedUser b = new BlockedUser(); b.setBlockerId(userId); b.setBlockedId(targetId); blocked.save(b);
        }
    }

    private void requireConversationMember(Long userId, Long conversationId) {
        if (!conversationMembers.existsByConversationIdAndUserId(conversationId, userId)) throw forbidden();
    }
    private long unreadMessages(Long userId) {
        return conversationMembers.findByUserId(userId).stream().mapToLong(cm -> messages.countByConversationIdAndSenderIdNotAndReadAtIsNull(cm.getConversationId(), userId)).sum();
    }
    private Map<String, Object> connectionDto(Long userId, Connection c) {
        Long target = c.getRequesterId().equals(userId) ? c.getReceiverId() : c.getRequesterId();
        User u = users.findById(target).orElse(null);
        StudentProfile p = profiles.findByUserId(target).orElse(null);
        return Map.of("id", c.getId(), "targetUserId", target, "name", u == null ? "Student" : u.getName(),
                "headline", p == null ? null : p.getCareerGoal(), "status", c.getStatus().name(),
                "incoming", c.getReceiverId().equals(userId), "createdAt", c.getCreatedAt());
    }
    private Map<String, Object> postDto(Long userId, CommunityPost p) {
        User u = users.findById(p.getUserId()).orElse(null);
        StudentProfile profile = profiles.findByUserId(p.getUserId()).orElse(null);
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", p.getId());
        map.put("userId", p.getUserId());
        map.put("authorName", u == null ? "Student" : u.getName());
        map.put("authorHeadline", profile == null ? null : profile.getCareerGoal());
        map.put("title", p.getTitle());
        map.put("content", p.getContent());
        map.put("postType", p.getPostType().name());
        map.put("communityId", p.getCommunityId());
        map.put("likesCount", likes.countByPostId(p.getId()));
        map.put("commentsCount", comments.countByPostIdAndDeletedAtIsNull(p.getId()));
        map.put("liked", userId != null && likes.existsByPostIdAndUserId(p.getId(), userId));
        map.put("saved", userId != null && savedPosts.existsByUserIdAndPostId(userId, p.getId()));
        map.put("createdAt", p.getCreatedAt());
        return map;
    }
    private Map<String, Object> commentDto(PostComment c) {
        User u = users.findById(c.getUserId()).orElse(null);
        return Map.of("id", c.getId(), "postId", c.getPostId(), "userId", c.getUserId(),
                "authorName", u == null ? "Student" : u.getName(), "content", c.getContent(),
                "parentCommentId", c.getParentCommentId() == null ? "" : c.getParentCommentId(), "createdAt", c.getCreatedAt());
    }
    private Map<String, Object> communityDto(Long userId, Community c) {
        boolean joined = userId != null && isMember(userId, c.getId());
        return Map.of("id", c.getId(), "name", c.getName(), "description", c.getDescription() == null ? "" : c.getDescription(),
                "category", c.getCategory().name(), "visibility", c.getVisibility().name(),
                "memberCount", members.countByCommunityIdAndStatus(c.getId(), CommunityMember.Status.ACTIVE),
                "isMember", joined);
    }
    private boolean connected(Long a, Long b) {
        return !connections.activeBetween(a, b, List.of(Connection.Status.ACCEPTED)).isEmpty();
    }
    private boolean isBlockedEither(Long a, Long b) { return blocked.existsByBlockerIdAndBlockedId(a, b) || blocked.existsByBlockerIdAndBlockedId(b, a); }
    private void ensureNotBlocked(Long a, Long b) { if (isBlockedEither(a, b)) throw new ApiException(HttpStatus.FORBIDDEN, "Action not allowed."); }
    private void requireUser(Long id) { if (!users.existsById(id)) throw new ResourceNotFoundException("User not found"); }
    private void notSelf(Long a, Long b) { if (Objects.equals(a, b)) throw bad("Cannot perform action on yourself."); }
    private String validateContent(String text, int max) {
        if (text == null || text.isBlank()) throw bad("Content cannot be empty.");
        String trimmed = text.trim();
        if (trimmed.length() > max) throw bad("Content exceeds maximum length of " + max);
        return trimmed;
    }
    private String clean(String text) { return text == null ? null : text.trim(); }
    private List<String> safeList(List<String> in) { return in == null ? List.of() : in; }
    private boolean matches(Map<String, Object> p, String search) {
        if (search == null || search.isBlank()) return true;
        String s = search.toLowerCase(Locale.ROOT);
        return String.valueOf(p.get("name")).toLowerCase(Locale.ROOT).contains(s) ||
                String.valueOf(p.get("headline")).toLowerCase(Locale.ROOT).contains(s) ||
                String.valueOf(p.get("skills")).toLowerCase(Locale.ROOT).contains(s);
    }
    private boolean filterPerson(Map<String, Object> p, Map<String, String> f) {
        if (f == null || f.isEmpty()) return true;
        for (Map.Entry<String, String> e : f.entrySet()) {
            if (e.getValue() == null || e.getValue().isBlank()) continue;
            String val = String.valueOf(p.get(e.getKey())).toLowerCase(Locale.ROOT);
            if (!val.contains(e.getValue().toLowerCase(Locale.ROOT))) return false;
        }
        return true;
    }
    private <T> Page<T> page(List<T> list, Pageable p) {
        int start = (int) Math.min((long) p.getPageNumber() * p.getPageSize(), list.size());
        int end = Math.min(start + p.getPageSize(), list.size());
        return new PageImpl<>(list.subList(start, end), p, list.size());
    }
    private ApiException forbidden() { return new ApiException(HttpStatus.FORBIDDEN, "Forbidden."); }
    private ApiException bad(String m) { return new ApiException(HttpStatus.BAD_REQUEST, m); }
    private ApiException conflict(String m) { return new ApiException(HttpStatus.CONFLICT, m); }
}
