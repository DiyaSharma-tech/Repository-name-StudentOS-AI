package com.studentos.portfolio;

import com.studentos.common.ApiException;
import com.studentos.notification.EventNotificationService;
import com.studentos.profile.ProfileRepository;
import com.studentos.xp.XpService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PortfolioServiceTest {

    @Mock private PortfolioProjectRepository repository;
    @Mock private ProfileRepository profileRepository;
    @Mock private GitHubMetadataClient githubClient;
    @Mock private EventNotificationService notifications;
    @Mock private XpService xpService;

    private PortfolioService service;

    @BeforeEach
    void setup() {
        service = new PortfolioService(repository, profileRepository, githubClient, notifications, xpService, null);
        lenient().when(repository.save(any(PortfolioProject.class))).thenAnswer(inv -> {
            PortfolioProject p = inv.getArgument(0);
            if (p.getId() == null) p.setId(1L);
            return p;
        });
    }

    @Test
    void createsManualProjectWithNormalizedTechnologiesAndSummary() {
        PortfolioDtos.ProjectRequest request = request("Backend API", List.of("java", "JAVA", "spring-boot"), null);

        PortfolioDtos.ProjectView created = service.create(7L, request);

        assertEquals(1L, created.id());
        assertEquals(List.of("Java", "Spring Boot"), created.technologies());
        assertTrue(created.completeness().score() >= 40);
        verify(notifications).projectCreated(eq(7L), any(), eq("Backend API"));
    }

    @Test
    void rejectsDangerousLiveDemoUrl() {
        PortfolioDtos.ProjectRequest request = request("Bad URL", List.of("Java"), "javascript:alert(1)");

        assertThrows(ApiException.class, () -> service.create(7L, request));
    }

    @Test
    void crossUserLookupReturnsNotFound() {
        when(repository.findByUserIdAndId(7L, 99L)).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> service.get(7L, 99L));
    }

    @Test
    void duplicateGitHubImportRefreshesExistingProjectInsteadOfCreatingDuplicate() {
        PortfolioProject existing = project(3L, 7L);
        existing.setGithubOwner("octocat");
        existing.setGithubRepo("hello-world");
        when(repository.findByUserIdAndGithubOwnerIgnoreCaseAndGithubRepoIgnoreCase(7L, "octocat", "hello-world"))
                .thenReturn(Optional.of(existing));
        when(repository.findByUserIdAndId(7L, 3L)).thenReturn(Optional.of(existing));
        when(githubClient.fetchPublicRepository("octocat", "hello-world")).thenReturn(Optional.of(metadata()));

        PortfolioDtos.ProjectView imported = service.importRepository(7L, "https://github.com/octocat/hello-world");

        assertEquals(3L, imported.id());
        verify(repository, never()).save(argThat(p -> p.getId() == null));
    }

    @Test
    void projectTechnologiesBecomeSkillEvidenceWithoutExpertClaim() {
        PortfolioProject p = project(1L, 7L);
        p.setTechnologies(List.of("Java", "Spring Boot", "SQL"));
        when(repository.findByUserIdOrderByFeaturedDescUpdatedAtDesc(7L)).thenReturn(List.of(p));

        List<String> evidence = service.projectSkillEvidence(7L);

        assertTrue(evidence.contains("java"));
        assertTrue(evidence.contains("spring boot"));
        assertTrue(evidence.contains("sql"));
    }

    @Test
    void githubParserAllowsOnlyHttpsGithubRepositoryUrls() {
        assertTrue(GitHubMetadataClient.parseGitHubRepoUrl("https://github.com/octocat/hello-world").isPresent());
        assertTrue(GitHubMetadataClient.parseGitHubRepoUrl("http://github.com/octocat/hello-world").isEmpty());
        assertTrue(GitHubMetadataClient.parseGitHubRepoUrl("https://127.0.0.1/admin").isEmpty());
    }

    private PortfolioDtos.ProjectRequest request(String title, List<String> technologies, String liveUrl) {
        return new PortfolioDtos.ProjectRequest(title, "A real project description", "Problem", "Solution", null,
                technologies, PortfolioProject.Category.BACKEND, PortfolioProject.WorkspaceCategory.PERSONAL,
                PortfolioProject.Lifecycle.DEVELOPMENT, "Developer", "Students", "Backend Developer",
                "https://github.com/octocat/hello-world", liveUrl, null, null, null,
                PortfolioProject.Status.IN_PROGRESS, false, false, false, null, null, null, List.of(), List.of(), List.of());
    }

    private PortfolioProject project(Long id, Long userId) {
        PortfolioProject p = new PortfolioProject();
        p.setId(id);
        p.setUserId(userId);
        p.setTitle("Backend API");
        p.setDescription("A real project description");
        p.setTechnologies(List.of("Java"));
        p.setCategory(PortfolioProject.Category.BACKEND);
        return p;
    }

    private GitHubMetadataClient.RepositoryMetadata metadata() {
        return new GitHubMetadataClient.RepositoryMetadata("octocat", "hello-world", "octocat/hello-world",
                "Example repository", "https://github.com/octocat/hello-world", "Java",
                List.of("spring-boot"), 1, 0, null, null, true, java.util.Map.of("Java", 100L));
    }
}
