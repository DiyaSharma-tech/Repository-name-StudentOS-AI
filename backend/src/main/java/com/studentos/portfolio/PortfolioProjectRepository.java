package com.studentos.portfolio;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PortfolioProjectRepository extends JpaRepository<PortfolioProject, Long> {
    List<PortfolioProject> findByUserIdOrderByFeaturedDescUpdatedAtDesc(Long userId);
    Optional<PortfolioProject> findByUserIdAndId(Long userId, Long id);
    Optional<PortfolioProject> findByUserIdAndGithubOwnerIgnoreCaseAndGithubRepoIgnoreCase(Long userId, String owner, String repo);
    long countByUserId(Long userId);
    long countByUserIdAndStatus(Long userId, PortfolioProject.Status status);
    long countByUserIdAndFeaturedTrue(Long userId);
    long countByUserIdAndGithubUrlIsNotNull(Long userId);
}
