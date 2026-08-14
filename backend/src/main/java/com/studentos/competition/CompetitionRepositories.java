package com.studentos.competition;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

interface CompetitionEventRepository extends JpaRepository<CompetitionEvent, Long> {
    List<CompetitionEvent> findByStatusOrderBySubmissionDeadlineAscRegistrationDeadlineAsc(CompetitionEvent.Status status);
    long countByDataSource(CompetitionEvent.DataSource source);
}

interface CompetitionParticipationRepository extends JpaRepository<CompetitionParticipation, Long> {
    Optional<CompetitionParticipation> findByUserIdAndCompetitionId(Long userId, Long competitionId);
    List<CompetitionParticipation> findByUserIdOrderByUpdatedAtDesc(Long userId);
    List<CompetitionParticipation> findByCompetitionIdAndTeamId(Long competitionId, Long teamId);
}

interface CompetitionProblemStatementRepository extends JpaRepository<CompetitionProblemStatement, Long> {
    List<CompetitionProblemStatement> findByCompetitionIdOrderByIdAsc(Long competitionId);
    Optional<CompetitionProblemStatement> findByCompetitionIdAndId(Long competitionId, Long id);
}

interface CompetitionTeamRepository extends JpaRepository<CompetitionTeam, Long> {
    List<CompetitionTeam> findByCompetitionIdOrderByCreatedAtDesc(Long competitionId);
    Optional<CompetitionTeam> findByCompetitionIdAndId(Long competitionId, Long id);
}

interface CompetitionTeamMemberRepository extends JpaRepository<CompetitionTeamMember, Long> {
    List<CompetitionTeamMember> findByTeamIdOrderByRoleAscJoinedAtAsc(Long teamId);
    Optional<CompetitionTeamMember> findByTeamIdAndUserId(Long teamId, Long userId);
    long countByTeamIdAndStatus(Long teamId, CompetitionTeamMember.Status status);
}

interface CompetitionTeamInvitationRepository extends JpaRepository<CompetitionTeamInvitation, Long> {
    List<CompetitionTeamInvitation> findByInviteeUserIdAndStatusOrderByCreatedAtDesc(Long inviteeUserId, CompetitionTeamInvitation.Status status);
    Optional<CompetitionTeamInvitation> findByIdAndInviteeUserId(Long id, Long inviteeUserId);
    Optional<CompetitionTeamInvitation> findByTeamIdAndInviteeUserIdAndStatus(Long teamId, Long inviteeUserId, CompetitionTeamInvitation.Status status);
}
