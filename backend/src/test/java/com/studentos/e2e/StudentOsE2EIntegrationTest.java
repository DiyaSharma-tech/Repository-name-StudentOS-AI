package com.studentos.e2e;

import com.studentos.activity.*;
import com.studentos.admin.*;
import com.studentos.ai.dto.AIAssistantChatRequest;
import com.studentos.ai.dto.AIAssistantChatResponse;
import com.studentos.ai.service.AIAssistantService;
import com.studentos.auth.*;
import com.studentos.auth.dto.*;
import com.studentos.common.ApiException;
import com.studentos.community.*;
import com.studentos.community.dto.CreatePostRequest;
import com.studentos.community.dto.PostDTO;
import com.studentos.community.entity.Community;
import com.studentos.community.entity.CommunityPost;
import com.studentos.community.repository.CommunityRepository;
import com.studentos.news.*;
import com.studentos.news.entity.NewsArticle;
import com.studentos.news.entity.NewsCategory;
import com.studentos.news.repository.NewsArticleRepository;
import com.studentos.news.repository.SavedNewsRepository;
import com.studentos.notification.*;
import com.studentos.opportunity.*;
import com.studentos.opportunity.entity.Opportunity;
import com.studentos.opportunity.repository.OpportunityRepository;
import com.studentos.profile.*;
import com.studentos.recommendation.*;
import com.studentos.resume.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class StudentOsE2EIntegrationTest {

    @Autowired private UserRepository userRepository;
    @Autowired private AuthService authService;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private ProfileRepository profileRepository;
    @Autowired private ResumeRepository resumeRepository;
    @Autowired private ResumeAnalysisRepository resumeAnalysisRepository;
    @Autowired private OpportunityRepository opportunityRepository;
    @Autowired private OpportunityApplicationService opportunityApplicationService;
    @Autowired private NewsArticleRepository newsArticleRepository;
    @Autowired private NewsService newsService;
    @Autowired private SavedNewsRepository savedNewsRepository;
    @Autowired private CommunityRepository communityRepository;
    @Autowired private CommunityService communityService;
    @Autowired private RecommendationService recommendationService;
    @Autowired private ActivityEventService activityEventService;
    @Autowired private NotificationService notificationService;
    @Autowired private AIAssistantService aiAssistantService;
    @Autowired private AuditLogRepository auditLogRepository;

    @Test
    @DisplayName("Complete E2E Student Lifecycle & Cross-Module Intelligence Flow")
    void testCompleteStudentLifecycle() {
        // 1. REGISTRATION & AUTHENTICATION
        User student = new User();
        student.setEmail("rishi.e2e@studentos.com");
        student.setName("Rishi Sharma");
        student.setPasswordHash(passwordEncoder.encode("SecurePass123!"));
        student.setPhone("9876543210");
        student.setRole(User.Role.STUDENT);
        student = userRepository.save(student);
        assertNotNull(student.getId());

        // Test login with Email
        AuthService.LoginResult emailLogin = authService.login(new LoginRequest("rishi.e2e@studentos.com", null, "SecurePass123!"));
        assertNotNull(emailLogin.response().accessToken());
        assertEquals("Rishi Sharma", emailLogin.response().user().name());

        // Test login with Phone
        AuthService.LoginResult phoneLogin = authService.login(new LoginRequest(null, "9876543210", "SecurePass123!"));
        assertNotNull(phoneLogin.response().accessToken());

        // 2. PROFILE & CAREER GOALS
        StudentProfile profile = profileRepository.findByUserId(student.getId()).orElse(new StudentProfile());
        profile.setUser(student);
        profile.setCareerGoal("Backend Engineer");
        profile.setDreamCompany("Google");
        profile.setSkills(List.of("Java", "Spring Boot", "SQL"));
        profile.setInterests(List.of("Cloud", "Distributed Systems"));
        profile.setCgpa(new BigDecimal("8.85"));
        profile.setGraduationYear(2027);
        profileRepository.save(profile);

        // 3. RESUME & ATS ANALYSIS
        Resume resume = new Resume();
        resume.setUserId(student.getId());
        resume.setTitle("Rishi Backend Software Engineer Resume");
        resume.setStatus(Resume.Status.ANALYZED);
        resume = resumeRepository.save(resume);

        ResumeAnalysis analysis = new ResumeAnalysis();
        analysis.setResumeId(resume.getId());
        analysis.setOverallScore(88);
        analysis.setAtsScore(85);
        analysis.setContentScore(90);
        analysis.setFormattingScore(89);
        analysis.setSkillsScore(88);
        analysis.setExperienceScore(86);
        analysis.setEducationScore(92);
        analysis.setProjectScore(90);
        resumeAnalysisRepository.save(analysis);

        // 4. CROSS-MODULE RECOMMENDATIONS & SKILL GAP ENGINE
        RecommendationDtos.UnifiedRecommendationResponse recs = recommendationService.getUnifiedRecommendations(student.getId());
        assertNotNull(recs);
        assertEquals("Rishi Sharma", recs.studentContext().name());
        assertEquals("Backend Developer", recs.studentContext().targetRole());
        assertFalse(recs.skillGaps().isEmpty());
        // Verify deterministic skill gap engine flagged Docker / Redis
        assertTrue(recs.skillGaps().stream().anyMatch(g -> g.skillName().contains("Docker") || g.skillName().contains("Redis")));

        // 5. OPPORTUNITIES & APPLICATION PIPELINE
        Opportunity opp = new Opportunity();
        opp.setTitle("Backend Engineer Intern");
        opp.setType(Opportunity.Type.INTERNSHIP);
        opp.setLocation("Bengaluru");
        opp.setRemote(false);
        opp.setStatus(Opportunity.Status.ACTIVE);
        opp.setApplicationDeadline(LocalDateTime.now().plusDays(14));
        opp = opportunityRepository.save(opp);

        // Student applies to opportunity
        var applyResult = opportunityApplicationService.apply(student.getId(), opp.getId(), null);
        assertNotNull(applyResult);
        assertEquals("APPLIED", applyResult.status());

        // 6. ACTIVITY TRACKING VALIDATION
        var activities = activityEventService.getUserActivityTimeline(student.getId(), null, null, null, PageRequest.of(0, 10));
        assertNotNull(activities);
        assertTrue(activities.getContent().stream().anyMatch(a -> a.eventType() == ActivityEventType.OPPORTUNITY_APPLIED));

        // 7. NOTIFICATION PIPELINE VALIDATION
        var eventNotifications = notificationService.getMyNotifications(student.getId(), false, PageRequest.of(0, 10));
        assertTrue(eventNotifications.getContent().stream()
                .anyMatch(n -> n.type() == NotificationType.APPLICATION
                        && n.title().equals("Application submitted")));

        notificationService.send(
                student.getId(),
                NotificationType.APPLICATION,
                "Application Submitted Successfully",
                "Your application for Backend Engineer Intern has been recorded.",
                NotificationPriority.HIGH,
                "OPPORTUNITY",
                opp.getId(),
                "/applications.html",
                null
        );

        long unreadCount = notificationService.getUnreadCount(student.getId());
        assertEquals(2L, unreadCount);

        var notifications = notificationService.getMyNotifications(student.getId(), false, PageRequest.of(0, 10));
        assertEquals(2, notifications.getContent().size());
        NotificationDtos.NotificationView firstNotif = notifications.getContent().stream()
                .filter(n -> n.title().equals("Application Submitted Successfully"))
                .findFirst()
                .orElseThrow();

        // Mark as read / read-all
        notificationService.markAsRead(student.getId(), firstNotif.id());
        notificationService.markAllAsRead(student.getId());
        assertEquals(0L, notificationService.getUnreadCount(student.getId()));

        // 8. COMMUNITY INTERACTION
        Community comm = new Community();
        comm.setName("Java & Backend Systems");
        comm.setDescription("Discussion for Java and Spring Boot engineers");
        comm.setCategory(Community.Category.TECHNOLOGY);
        comm.setStatus(Community.Status.ACTIVE);
        comm.setCreatedBy(student.getId());
        comm = communityRepository.save(comm);

        communityService.join(student.getId(), comm.getId());
        PostDTO post = communityService.createPostDto(student.getId(), comm.getId(), new CreatePostRequest(
                "Best practices for Spring Boot 3 concurrency?",
                "Looking for tips on virtual threads with Project Loom.",
                CommunityPost.PostType.QUESTION,
                CommunityPost.Visibility.PUBLIC,
                comm.getId(),
                null
        ));
        assertNotNull(post);
        assertEquals("Java & Backend Systems", post.communityName());

        // 9. NEWS INGESTION & PERSONALIZATION
        NewsArticle article = new NewsArticle();
        article.setTitle("Spring Boot 3.4 Released with New Cloud-Native Capabilities");
        article.setDescription("Spring Boot 3.4 brings enhanced GraalVM native image and Docker support.");
        article.setContent("Full article content on Spring Boot 3.4 features...");
        article.setUrl("https://spring.io/blog/spring-boot-34");
        article.setCategory(NewsCategory.SOFTWARE_DEVELOPMENT);
        article.setSourceName("Spring Blog");
        article.setSourceUrl("https://spring.io/blog");
        article.setStatus(NewsArticle.Status.ACTIVE);
        article.setPublishedAt(LocalDateTime.now());
        article.setFetchedAt(LocalDateTime.now());
        article = newsArticleRepository.save(article);

        newsService.saveArticle(student.getId(), article.getId());
        assertTrue(savedNewsRepository.existsByUserIdAndNewsArticleId(student.getId(), article.getId()));

        // 10. AI COPILOT CONVERSATION (Grounding on real data)
        AIAssistantChatResponse aiResp = aiAssistantService.chat(
                student.getId(),
                new AIAssistantChatRequest("What are my current career goals and skill recommendations?", null, null)
        );
        assertNotNull(aiResp);
        assertNotNull(aiResp.message());
        assertFalse(aiResp.message().isBlank());
    }

    @Test
    @DisplayName("Admin Lifecycle, RBAC Security, Analytics & Broadcast Audit Flow")
    void testAdminLifecycleAndSecurity() {
        User admin = new User();
        admin.setEmail("admin.e2e@studentos.com");
        admin.setName("Master Administrator");
        admin.setPasswordHash(passwordEncoder.encode("AdminPass123!"));
        admin.setPhone("9998887770");
        admin.setRole(User.Role.ADMIN);
        admin = userRepository.save(admin);

        // 1. ADMIN ANALYTICS
        ActivityDtos.ActivityAnalyticsView analytics = activityEventService.getAdminAnalytics();
        assertNotNull(analytics);
        assertNotNull(analytics.opportunityFunnel());
        assertNotNull(analytics.recommendationFunnel());

        // 2. ADMIN BROADCAST
        NotificationDtos.AdminBroadcastRequest broadcastReq = new NotificationDtos.AdminBroadcastRequest(
                "ALL_USERS",
                "Placement Drive Announcement",
                "Google India campus interviews commence on Monday.",
                NotificationPriority.HIGH,
                "/placement.html"
        );
        int sent = notificationService.broadcast(admin.getId(), broadcastReq);
        assertTrue(sent >= 1);

        // 3. AUDIT LOG RECORDING
        List<AuditLog> auditLogs = auditLogRepository.findAll();
        assertFalse(auditLogs.isEmpty());
        assertTrue(auditLogs.stream().anyMatch(a -> "NOTIFICATION_BROADCAST_SENT".equals(a.getAction())));
    }

    @Test
    @DisplayName("Security IDOR & Client-Spoofing Defense Tests")
    void testSecurityDefenses() {
        User userA = new User();
        userA.setEmail("usera@studentos.com");
        userA.setName("User A");
        userA.setPasswordHash(passwordEncoder.encode("Pass123!"));
        userA.setPhone("9998887771");
        userA.setRole(User.Role.STUDENT);
        userA = userRepository.save(userA);

        User userB = new User();
        userB.setEmail("userb@studentos.com");
        userB.setName("User B");
        userB.setPasswordHash(passwordEncoder.encode("Pass123!"));
        userB.setPhone("9998887772");
        userB.setRole(User.Role.STUDENT);
        userB = userRepository.save(userB);

        final Long userAId = userA.getId();
        final Long userBId = userB.getId();

        // User A creates a notification
        Notification notifA = notificationService.send(
                userAId, NotificationType.SECURITY, "Password Changed", "Your password was updated.",
                NotificationPriority.HIGH, "USER", userAId, null, null
        );
        assertNotNull(notifA);

        // User B attempts IDOR to mark User A's notification as read
        ApiException ex = assertThrows(ApiException.class, () -> notificationService.markAsRead(userBId, notifA.getId()));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());

        // Client attempts to spoof a server-only event
        ActivityDtos.ClientActivityRequest forgedRequest = new ActivityDtos.ClientActivityRequest(
                ActivityEventType.APPLICATION_CREATED,
                ActivityEntityType.APPLICATION,
                999L,
                "Forged application",
                Map.of("fake", true)
        );
        ApiException exSpoof = assertThrows(ApiException.class, () -> activityEventService.recordClientEvent(userAId, forgedRequest, "127.0.0.1"));
        assertEquals(HttpStatus.FORBIDDEN, exSpoof.getStatus());
    }
}
