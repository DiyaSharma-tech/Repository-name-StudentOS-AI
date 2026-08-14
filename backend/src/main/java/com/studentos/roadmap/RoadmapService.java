package com.studentos.roadmap;

import com.studentos.achievement.AchievementService;
import com.studentos.aithics.AiUnavailableException;
import com.studentos.aithics.DeterministicRoadmapGenerator;
import com.studentos.aithics.GeminiClient;
import com.studentos.aithics.RoadmapPromptBuilder;
import com.studentos.aithics.RoadmapSpec;
import com.studentos.aithics.RoadmapSpecInvalidException;
import com.studentos.aithics.RoadmapSpecValidator;
import com.studentos.aithics.StudentAIContext;
import com.studentos.aithics.StudentContextService;
import com.studentos.classroom.Topic;
import com.studentos.classroom.TopicRepository;
import com.studentos.common.ApiException;
import com.studentos.common.ResourceNotFoundException;
import com.studentos.notification.EventNotificationService;
import com.studentos.roadmap.dto.MilestoneCompletionResultDTO;
import com.studentos.roadmap.dto.MilestoneDetailDTO;
import com.studentos.roadmap.dto.MilestoneSummaryDTO;
import com.studentos.roadmap.dto.RecommendedMilestoneDTO;
import com.studentos.roadmap.dto.ResourceDTO;
import com.studentos.roadmap.dto.RoadmapDTO;
import com.studentos.roadmap.dto.RoadmapProgressDTO;
import com.studentos.xp.XpService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Personalized roadmap engine. Generation flow:
 *
 * 1. ONE ACTIVE ROADMAP rule - a second roadmap requires regeneration.
 * 2. Gather StudentAIContext, ask Gemini for a strict-JSON roadmap.
 * 3. Validate structure; if Gemini is unavailable/disabled or returns an
 *    invalid spec, fall back to the deterministic generator (when enabled).
 * 4. Persist the roadmap, milestones and topic-linked resources in ONE
 *    transaction. If any step fails, nothing is saved - the previous
 *    roadmap (if any) stays ACTIVE.
 */
@Service
public class RoadmapService {

    private static final Logger log = LoggerFactory.getLogger(RoadmapService.class);

    private final RoadmapRepository roadmapRepository;
    private final RoadmapMilestoneRepository milestoneRepository;
    private final RoadmapResourceRepository resourceRepository;
    private final StudentContextService contextService;
    private final GeminiClient geminiClient;
    private final RoadmapPromptBuilder promptBuilder;
    private final DeterministicRoadmapGenerator fallbackGenerator;
    private final TopicRepository topicRepository;
    private final XpService xpService;
    private final AchievementService achievementService;
    private final EventNotificationService eventNotificationService;
    private final boolean fallbackEnabled;

    public RoadmapService(RoadmapRepository roadmapRepository,
                          RoadmapMilestoneRepository milestoneRepository,
                          RoadmapResourceRepository resourceRepository,
                          StudentContextService contextService,
                          GeminiClient geminiClient,
                          RoadmapPromptBuilder promptBuilder,
                          DeterministicRoadmapGenerator fallbackGenerator,
                          TopicRepository topicRepository,
                          XpService xpService,
                          AchievementService achievementService,
                          EventNotificationService eventNotificationService,
                          @Value("${studentos.ai.roadmap.fallback-enabled:true}") boolean fallbackEnabled) {
        this.roadmapRepository = roadmapRepository;
        this.milestoneRepository = milestoneRepository;
        this.resourceRepository = resourceRepository;
        this.contextService = contextService;
        this.geminiClient = geminiClient;
        this.promptBuilder = promptBuilder;
        this.fallbackGenerator = fallbackGenerator;
        this.topicRepository = topicRepository;
        this.xpService = xpService;
        this.achievementService = achievementService;
        this.eventNotificationService = eventNotificationService;
        this.fallbackEnabled = fallbackEnabled;
    }

    /**
     * Generates the student's first ACTIVE roadmap (or a new version).
     * Returns the freshly generated roadmap.
     */
    @Transactional
    public RoadmapDTO generate(Long userId) {
        if (roadmapRepository.existsByUserIdAndStatus(userId, Roadmap.Status.ACTIVE)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "An active roadmap already exists. Use /api/roadmap/regenerate to replace it, "
                            + "or complete/archive the current one first.");
        }
        GeneratedSpec generated = generateSpec(userId);
        return saveRoadmap(userId, generated, null);
    }

    /**
     * Regenerates the student's roadmap: the current ACTIVE roadmap is
     * ARCHIVED and a new version is created. If generation fails, the old
     * roadmap stays ACTIVE (transaction rolls back).
     */
    @Transactional
    public RoadmapDTO regenerate(Long userId) {
        Roadmap current = roadmapRepository.findFirstByUserIdAndStatusOrderByVersionDesc(userId, Roadmap.Status.ACTIVE)
                .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT,
                        "No active roadmap to regenerate. Generate one first."));
        GeneratedSpec generated = generateSpec(userId);
        return saveRoadmap(userId, generated, current);
    }

    private record GeneratedSpec(RoadmapSpec spec, Roadmap.GeneratedBy generatedBy) {
    }

    private GeneratedSpec generateSpec(Long userId) {
        StudentAIContext context = contextService.build(userId);
        RoadmapSpec spec = null;
        Roadmap.GeneratedBy generatedBy = Roadmap.GeneratedBy.SYSTEM;
        if (geminiClient.isEnabled()) {
            try {
                String prompt = promptBuilder.build(context);
                spec = geminiClient.generateRoadmap(prompt);
                String error = RoadmapSpecValidator.validate(spec);
                if (error != null) {
                    log.warn("AI roadmap failed validation: {}", error);
                    throw new RoadmapSpecInvalidException(error);
                }
                generatedBy = Roadmap.GeneratedBy.AI;
            } catch (RoadmapSpecInvalidException e) {
                log.warn("AI returned an invalid roadmap: {}", e.getMessage());
                if (!fallbackEnabled) {
                    throw e;
                }
                spec = null;
            } catch (AiUnavailableException e) {
                log.warn("AI unavailable: {}", e.getMessage());
                if (!fallbackEnabled) {
                    throw e;
                }
                spec = null;
            }
        }
        if (spec == null) {
            if (!fallbackEnabled) {
                throw new AiUnavailableException(
                        "Roadmap generation is temporarily unavailable (AI service disabled and no fallback).");
            }
            spec = fallbackGenerator.generate(context);
            generatedBy = Roadmap.GeneratedBy.SYSTEM;
        }
        String error = RoadmapSpecValidator.validate(spec);
        if (error != null) {
            throw new RoadmapSpecInvalidException(error);
        }
        return new GeneratedSpec(spec, generatedBy);
    }

    private RoadmapDTO saveRoadmap(Long userId, GeneratedSpec generated, Roadmap previous) {
        RoadmapSpec spec = generated.spec();
        Roadmap roadmap = new Roadmap();
        roadmap.setUserId(userId);
        roadmap.setName(spec.title());
        roadmap.setDescription(spec.description());
        roadmap.setCareerGoal(spec.careerGoal());
        roadmap.setDreamCompany(spec.dreamCompany());
        roadmap.setStatus(Roadmap.Status.ACTIVE);
        roadmap.setVersion(previous == null ? 1 : previous.getVersion() + 1);
        roadmap.setGeneratedBy(generated.generatedBy());
        roadmap.setOverallProgress(0);
        roadmap = roadmapRepository.save(roadmap);
        final Long savedRoadmapId = roadmap.getId();

        List<RoadmapMilestone> milestones = spec.milestones().stream()
                .map(m -> toMilestone(savedRoadmapId, userId, m))
                .toList();
        milestoneRepository.saveAll(milestones);

        List<RoadmapSpec.MilestoneSpec> specs = spec.milestones();
        for (RoadmapMilestone milestone : milestones) {
            String topicTitle = specs.get(milestone.getSequence() - 1).topicTitle();
            if (topicTitle == null) {
                continue;
            }
            topicRepository.findFirstByTitleIgnoreCaseAndActiveTrue(topicTitle)
                    .ifPresent(topic -> {
                        milestone.setTopicId(topic.getId());
                        milestoneRepository.save(milestone);
                        addClassroomResource(milestone.getId(), topic);
                    });
        }

        if (previous != null) {
            previous.setStatus(Roadmap.Status.ARCHIVED);
            roadmapRepository.save(previous);
        }
        return toRoadmapDTO(roadmap);
    }

    private RoadmapMilestone toMilestone(Long roadmapId, Long userId, RoadmapSpec.MilestoneSpec m) {
        RoadmapMilestone milestone = new RoadmapMilestone();
        milestone.setRoadmapId(roadmapId);
        milestone.setUserId(userId);
        milestone.setTitle(m.title());
        milestone.setDescription(m.description());
        milestone.setCategory(m.category());
        milestone.setSequence(m.sequence());
        milestone.setEstimatedHours(m.estimatedHours());
        milestone.setDifficulty(m.difficulty());
        milestone.setProgressPercentage(0);
        milestone.setStatus(m.sequence() == 1 ? RoadmapMilestone.Status.AVAILABLE : RoadmapMilestone.Status.LOCKED);
        return milestone;
    }

    private void addClassroomResource(Long milestoneId, Topic topic) {
        RoadmapResource resource = new RoadmapResource();
        resource.setMilestoneId(milestoneId);
        resource.setTitle("Classroom topic: " + topic.getTitle());
        resource.setType(RoadmapResource.Type.CLASSROOM_TOPIC);
        resource.setDescription("Open \"" + topic.getTitle() + "\" in Classroom to complete this milestone.");
        resource.setTopicId(topic.getId());
        resourceRepository.save(resource);
    }

    @Transactional(readOnly = true)
    public RoadmapDTO getActiveRoadmap(Long userId) {
        Roadmap roadmap = roadmapRepository
                .findFirstByUserIdAndStatusOrderByVersionDesc(userId, Roadmap.Status.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("No roadmap found"));
        return toRoadmapDTO(roadmap);
    }

    @Transactional(readOnly = true)
    public RoadmapProgressDTO getProgress(Long userId) {
        Roadmap roadmap = roadmapRepository
                .findFirstByUserIdAndStatusOrderByVersionDesc(userId, Roadmap.Status.ACTIVE)
                .orElse(null);
        if (roadmap == null) {
            return RoadmapProgressDTO.empty();
        }
        List<RoadmapMilestone> milestones = milestoneRepository.findByRoadmapIdOrderBySequenceAsc(roadmap.getId());
        long completed = milestones.stream()
                .filter(m -> m.getStatus() == RoadmapMilestone.Status.COMPLETED)
                .count();
        int overall = milestones.isEmpty() ? 0 : (int) Math.round(completed * 100.0 / milestones.size());
        RoadmapMilestone current = milestones.stream()
                .filter(m -> m.getStatus() == RoadmapMilestone.Status.IN_PROGRESS
                        || m.getStatus() == RoadmapMilestone.Status.AVAILABLE)
                .findFirst()
                .orElse(null);
        return new RoadmapProgressDTO(true, overall, completed, milestones.size(),
                current == null ? null : MilestoneSummaryDTO.from(current));
    }

    @Transactional(readOnly = true)
    public RecommendedMilestoneDTO getRecommendation(Long userId) {
        Roadmap roadmap = roadmapRepository
                .findFirstByUserIdAndStatusOrderByVersionDesc(userId, Roadmap.Status.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("No roadmap found"));
        List<RoadmapMilestone> milestones = milestoneRepository.findByRoadmapIdOrderBySequenceAsc(roadmap.getId());
        RoadmapMilestone target = milestones.stream()
                .filter(m -> m.getStatus() == RoadmapMilestone.Status.IN_PROGRESS)
                .findFirst()
                .orElseGet(() -> milestones.stream()
                        .filter(m -> m.getStatus() == RoadmapMilestone.Status.AVAILABLE)
                        .findFirst()
                        .orElse(null));
        if (target == null) {
            return new RecommendedMilestoneDTO(null, null, "All milestones are completed. Regenerate your roadmap to keep growing.");
        }
        String reason = switch (target.getStatus()) {
            case IN_PROGRESS -> "You are already working on this milestone - keep going.";
            case AVAILABLE -> "This is the next unlocked milestone in your roadmap.";
            default -> "Recommended next step on your roadmap.";
        };
        return new RecommendedMilestoneDTO(target.getId(), target.getTitle(), reason);
    }

    @Transactional(readOnly = true)
    public MilestoneDetailDTO getMilestone(Long userId, Long milestoneId) {
        RoadmapMilestone milestone = milestoneRepository.findById(milestoneId)
                .filter(m -> m.getUserId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Milestone not found"));
        List<ResourceDTO> resources = resourceRepository.findByMilestoneIdOrderByIdAsc(milestoneId).stream()
                .map(ResourceDTO::from)
                .toList();
        return new MilestoneDetailDTO(
                milestone.getId(),
                milestone.getTitle(),
                milestone.getDescription(),
                milestone.getStatus().name(),
                milestone.getSequence(),
                milestone.getCategory() == null ? null : milestone.getCategory().name(),
                milestone.getDifficulty() == null ? null : milestone.getDifficulty().name(),
                milestone.getEstimatedHours(),
                milestone.getProgressPercentage(),
                milestone.getStatus() == RoadmapMilestone.Status.COMPLETED,
                milestone.getTopicId(),
                milestone.getDueDate() == null ? null : milestone.getDueDate().toString(),
                milestone.getStartedAt() == null ? null : milestone.getStartedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                milestone.getCompletedAt() == null ? null : milestone.getCompletedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                resources);
    }

    /**
     * Marks a milestone COMPLETED (prerequisites enforced via LOCKED),
     * awards XP + activity + achievements, and unlocks the next milestone.
     * Idempotent: completing an already-completed milestone returns a
     * no-op result with 0 XP.
     */
    @Transactional
    public MilestoneCompletionResultDTO completeMilestone(Long userId, Long milestoneId) {
        RoadmapMilestone milestone = milestoneRepository.findById(milestoneId)
                .filter(m -> m.getUserId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Milestone not found"));

        if (milestone.getStatus() == RoadmapMilestone.Status.COMPLETED) {
            return new MilestoneCompletionResultDTO(milestoneId, milestone.getTitle(), true, true, 0, null, false);
        }
        if (milestone.getStatus() == RoadmapMilestone.Status.LOCKED) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "This milestone is locked. Complete the previous milestone first.");
        }
        return doComplete(milestone);
    }

    /**
     * Resume/ATS roadmap integration: when a resume analysis reaches the
     * explicit threshold of a milestone whose title is a resume/ATS goal
     * (e.g. "Improve Resume ATS Score to 80"), the milestone is completed
     * automatically. Only milestones that carry an explicit numeric
     * threshold are eligible - arbitrary milestones are never auto-completed.
     */
    @Transactional
    public MilestoneCompletionResultDTO autoCompleteResumeMilestone(Long userId, int atsScore) {
        Roadmap roadmap = roadmapRepository
                .findFirstByUserIdAndStatusOrderByVersionDesc(userId, Roadmap.Status.ACTIVE)
                .orElse(null);
        if (roadmap == null) {
            return null;
        }
        RoadmapMilestone milestone = milestoneRepository
                .findFirstByRoadmapIdAndStatusInOrderBySequenceAsc(roadmap.getId(),
                        List.of(RoadmapMilestone.Status.AVAILABLE, RoadmapMilestone.Status.IN_PROGRESS))
                .orElse(null);
        if (milestone == null || milestone.getStatus() == RoadmapMilestone.Status.COMPLETED) {
            return null;
        }
        if (!isResumeMilestone(milestone.getTitle())) {
            return null;
        }
        Integer threshold = com.studentos.resume.ResumeATSService.thresholdFromTitle(milestone.getTitle());
        if (threshold == null || atsScore < threshold) {
            return null;
        }
        log.info("Auto-completing resume milestone {} (ATS {} >= threshold {})",
                milestone.getId(), atsScore, threshold);
        return doComplete(milestone);
    }

    private static boolean isResumeMilestone(String title) {
        return title != null && title.toLowerCase().matches(".*\\b(resume|ats)\\b.*");
    }

    private MilestoneCompletionResultDTO doComplete(RoadmapMilestone milestone) {
        Long userId = milestone.getUserId();
        LocalDateTime now = LocalDateTime.now();
        milestone.setStatus(RoadmapMilestone.Status.COMPLETED);
        milestone.setProgressPercentage(100);
        milestone.setCompletedAt(now);
        if (milestone.getStartedAt() == null) {
            milestone.setStartedAt(now);
        }
        milestoneRepository.save(milestone);

        int xpEarned = xpService.awardMilestoneCompletion(userId, milestone.getId(), milestone.getDifficulty());
        eventNotificationService.roadmapMilestoneCompleted(userId, milestone.getId(), milestone.getTitle(), xpEarned);
        achievementService.evaluateRoadmap(userId);

        Long nextMilestoneId = null;
        boolean unlocked = false;
        RoadmapMilestone next = milestoneRepository
                .findFirstByRoadmapIdAndStatusOrderBySequenceAsc(milestone.getRoadmapId(), RoadmapMilestone.Status.LOCKED)
                .orElse(null);
        if (next != null && next.getSequence() == milestone.getSequence() + 1) {
            next.setStatus(RoadmapMilestone.Status.AVAILABLE);
            next.setStartedAt(now);
            milestoneRepository.save(next);
            nextMilestoneId = next.getId();
            unlocked = true;
        }

        updateRoadmapProgress(milestone.getRoadmapId());

        return new MilestoneCompletionResultDTO(milestone.getId(), milestone.getTitle(), true, false,
                xpEarned, nextMilestoneId, unlocked);
    }

    private void updateRoadmapProgress(Long roadmapId) {
        List<RoadmapMilestone> milestones = milestoneRepository.findByRoadmapIdOrderBySequenceAsc(roadmapId);
        long completed = milestones.stream()
                .filter(m -> m.getStatus() == RoadmapMilestone.Status.COMPLETED)
                .count();
        int overall = milestones.isEmpty() ? 0 : (int) Math.round(completed * 100.0 / milestones.size());
        Roadmap roadmap = roadmapRepository.findById(roadmapId).orElse(null);
        if (roadmap == null) {
            return;
        }
        roadmap.setOverallProgress(overall);
        if (overall >= 100) {
            roadmap.setStatus(Roadmap.Status.COMPLETED);
            roadmap.setCompletedAt(LocalDateTime.now());
        }
        roadmapRepository.save(roadmap);
    }

    private RoadmapDTO toRoadmapDTO(Roadmap roadmap) {
        List<RoadmapMilestone> milestones = milestoneRepository.findByRoadmapIdOrderBySequenceAsc(roadmap.getId());
        List<MilestoneSummaryDTO> milestoneDTOs = milestones.stream()
                .map(MilestoneSummaryDTO::from)
                .toList();
        return new RoadmapDTO(
                roadmap.getId(),
                roadmap.getName(),
                roadmap.getDescription(),
                roadmap.getCareerGoal(),
                roadmap.getDreamCompany(),
                roadmap.getStatus().name(),
                roadmap.getOverallProgress(),
                roadmap.getVersion(),
                roadmap.getGeneratedBy().name(),
                roadmap.getCreatedAt() == null ? null : roadmap.getCreatedAt().toString(),
                roadmap.getCompletedAt() == null ? null : roadmap.getCompletedAt().toString(),
                milestoneDTOs);
    }
}
