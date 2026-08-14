package com.studentos.interview.service;

import com.studentos.ai.context.StudentAIContext;
import com.studentos.ai.context.StudentContextService;
import com.studentos.interview.context.InterviewContext;
import com.studentos.interview.entity.MockInterview;
import com.studentos.resume.Resume;
import com.studentos.resume.ResumeProject;
import com.studentos.resume.ResumeProjectRepository;
import com.studentos.resume.ResumeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Assembles the personal interview context from the existing modules only -
 * the AI never invents student data, so project-based questions can only be
 * asked about projects that really exist on the resume.
 */
@Service
public class InterviewContextService {

    private static final int MAX_ENTRIES = 8;

    private final StudentContextService studentContextService;
    private final ResumeRepository resumeRepository;
    private final ResumeProjectRepository resumeProjectRepository;
    private final InterviewAnalyticsService analyticsService;

    public InterviewContextService(StudentContextService studentContextService,
                                   ResumeRepository resumeRepository,
                                   ResumeProjectRepository resumeProjectRepository,
                                   InterviewAnalyticsService analyticsService) {
        this.studentContextService = studentContextService;
        this.resumeRepository = resumeRepository;
        this.resumeProjectRepository = resumeProjectRepository;
        this.analyticsService = analyticsService;
    }

    @Transactional(readOnly = true)
    public InterviewContext build(Long userId, MockInterview interview) {
        StudentAIContext c = studentContextService.build(userId);

        List<String> projects = new ArrayList<>();
        resumeRepository.findFirstByUserIdOrderByCreatedAtDesc(userId).ifPresent(resume -> {
            List<ResumeProject> resumeProjects = resumeProjectRepository.findByResumeIdOrderByDisplayOrderAsc(resume.getId());
            for (ResumeProject p : resumeProjects) {
                String entry = p.getName();
                if (p.getTechnologies() != null && !p.getTechnologies().isEmpty()) {
                    entry += " [" + String.join(", ", p.getTechnologies()) + "]";
                }
                projects.add(entry);
            }
        });

        String previousSummary = analyticsService.describeRecentPerformance(userId);

        return new InterviewContext(
                interview.getRole(),
                interview.getCompany(),
                interview.getInterviewType().name(),
                interview.getDifficulty().name(),
                firstN(c.profile().skills(), MAX_ENTRIES),
                c.profile().weakSubjects(),
                c.profile().careerGoal(),
                firstN(projects, MAX_ENTRIES),
                firstN(c.resume().matchedKeywords(), MAX_ENTRIES),
                firstN(c.resume().missingSkills(), MAX_ENTRIES),
                c.coding().solved(),
                c.coding().level(),
                c.coding().topicProgress().stream()
                        .limit(MAX_ENTRIES)
                        .map(StudentAIContext.TopicInfo::topic)
                        .toList(),
                c.coding().topicProgress().isEmpty()
                        ? null
                        : c.coding().topicProgress().get(0).topic(),
                c.roadmap().hasRoadmap(),
                c.roadmap().nextMilestoneTitle(),
                previousSummary);
    }

    private static List<String> firstN(List<String> values, int n) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }
        List<String> copy = new ArrayList<>(values);
        return copy.size() > n ? copy.subList(0, n) : copy;
    }
}
