package com.studentos.portfolio;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

interface ProjectTaskRepository extends JpaRepository<ProjectTask, Long> {
    List<ProjectTask> findByProjectIdOrderByStatusAscPriorityDescUpdatedAtDesc(Long projectId);
    Optional<ProjectTask> findByProjectIdAndId(Long projectId, Long id);
    long countByProjectId(Long projectId);
    long countByProjectIdAndStatus(Long projectId, ProjectTask.Status status);
}

interface ProjectMilestoneRepository extends JpaRepository<ProjectMilestone, Long> {
    List<ProjectMilestone> findByProjectIdOrderByTargetDateAscIdAsc(Long projectId);
    Optional<ProjectMilestone> findByProjectIdAndId(Long projectId, Long id);
    long countByProjectId(Long projectId);
    long countByProjectIdAndStatus(Long projectId, ProjectMilestone.Status status);
}

interface ProjectRequirementRepository extends JpaRepository<ProjectRequirement, Long> {
    List<ProjectRequirement> findByProjectIdOrderByPriorityDescUpdatedAtDesc(Long projectId);
    Optional<ProjectRequirement> findByProjectIdAndId(Long projectId, Long id);
}

interface ProjectFeatureRepository extends JpaRepository<ProjectFeature, Long> {
    List<ProjectFeature> findByProjectIdOrderByPriorityDescUpdatedAtDesc(Long projectId);
    Optional<ProjectFeature> findByProjectIdAndId(Long projectId, Long id);
}

interface ProjectDocumentationRepository extends JpaRepository<ProjectDocumentation, Long> {
    List<ProjectDocumentation> findByProjectIdOrderBySectionAsc(Long projectId);
    Optional<ProjectDocumentation> findByProjectIdAndSection(Long projectId, ProjectDocumentation.Section section);
}

interface ProjectTestItemRepository extends JpaRepository<ProjectTestItem, Long> {
    List<ProjectTestItem> findByProjectIdOrderByCategoryAscUpdatedAtDesc(Long projectId);
    Optional<ProjectTestItem> findByProjectIdAndId(Long projectId, Long id);
    long countByProjectId(Long projectId);
    long countByProjectIdAndStatus(Long projectId, ProjectTestItem.Status status);
}

interface ProjectDeploymentRepository extends JpaRepository<ProjectDeployment, Long> {
    List<ProjectDeployment> findByProjectIdOrderByEnvironmentAsc(Long projectId);
    Optional<ProjectDeployment> findByProjectIdAndId(Long projectId, Long id);
}

interface ProjectTeamMemberRepository extends JpaRepository<ProjectTeamMember, Long> {
    List<ProjectTeamMember> findByProjectIdOrderByRoleAscJoinedAtAsc(Long projectId);
    Optional<ProjectTeamMember> findByProjectIdAndMemberUserId(Long projectId, Long memberUserId);
    Optional<ProjectTeamMember> findByProjectIdAndId(Long projectId, Long id);
}
