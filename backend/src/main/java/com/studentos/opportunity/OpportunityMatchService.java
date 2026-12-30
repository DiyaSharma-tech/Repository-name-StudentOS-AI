package com.studentos.opportunity;

import com.studentos.opportunity.dto.OpportunityMatchDTO;
import com.studentos.opportunity.entity.Opportunity;
import com.studentos.opportunity.entity.OpportunityRequirement;
import com.studentos.opportunity.repository.OpportunityRequirementRepository;
import com.studentos.placement.repository.CompanyRepository;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import com.studentos.resume.Resume;
import com.studentos.resume.ResumeAnalysis;
import com.studentos.resume.ResumeAnalysisRepository;
import com.studentos.resume.ResumeProjectRepository;
import com.studentos.resume.ResumeProject;
import com.studentos.resume.ResumeRepository;
import com.studentos.resume.ResumeSkill;
import com.studentos.resume.ResumeSkillRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Deterministic match score (US-OPP-08/09/10). Combines:
 *
 *   eligibility (EligibilityService) + skill match + resume match
 *   + career relevance + experience match
 *
 * into one weighted score. No AI is involved - the number is reproducible
 * from persisted data and the weights are configurable.
 */
@Service
public class OpportunityMatchService {

    private final OpportunityEligibilityService eligibilityService;
    private final OpportunityRequirementRepository requirementRepository;
    private final ProfileRepository profileRepository;
    private final ResumeRepository resumeRepository;
    private final ResumeSkillRepository resumeSkillRepository;
    private final ResumeAnalysisRepository resumeAnalysisRepository;
    private final ResumeProjectRepository resumeProjectRepository;
    private final CompanyRepository companyRepository;

    private final int weightEligibility;
    private final int weightSkill;
    private final int weightResume;
    private final int weightCareer;
    private final int weightExperience;

    public OpportunityMatchService(OpportunityEligibilityService eligibilityService,
                                   OpportunityRequirementRepository requirementRepository,
                                   ProfileRepository profileRepository,
                                   ResumeRepository resumeRepository,
                                   ResumeSkillRepository resumeSkillRepository,
                                   ResumeAnalysisRepository resumeAnalysisRepository,
                                   ResumeProjectRepository resumeProjectRepository,
                                   CompanyRepository companyRepository,
                                   @Value("${studentos.opportunity.match.weights.eligibility:25}") int weightEligibility,
                                   @Value("${studentos.opportunity.match.weights.skill:25}") int weightSkill,
                                   @Value("${studentos.opportunity.match.weights.resume:20}") int weightResume,
                                   @Value("${studentos.opportunity.match.weights.career:15}") int weightCareer,
                                   @Value("${studentos.opportunity.match.weights.experience:15}") int weightExperience) {
        this.eligibilityService = eligibilityService;
        this.requirementRepository = requirementRepository;
        this.profileRepository = profileRepository;
        this.resumeRepository = resumeRepository;
        this.resumeSkillRepository = resumeSkillRepository;
        this.resumeAnalysisRepository = resumeAnalysisRepository;
        this.resumeProjectRepository = resumeProjectRepository;
        this.companyRepository = companyRepository;
        this.weightEligibility = weightEligibility;
        this.weightSkill = weightSkill;
        this.weightResume = weightResume;
        this.weightCareer = weightCareer;
        this.weightExperience = weightExperience;
    }

    @Transactional(readOnly = true)
    public OpportunityMatchDTO match(Long userId, Opportunity opportunity) {
        return matchAll(userId, List.of(opportunity)).get(opportunity.getId());
    }

    /**
     * Scores a bounded opportunity batch while loading the student's shared
     * profile/resume context and opportunity requirements in bulk.
     */
    @Transactional(readOnly = true)
    public Map<Long, OpportunityMatchDTO> matchAll(Long userId, List<Opportunity> opportunities) {
        return matchAll(userId, opportunities, null);
    }

    @Transactional(readOnly = true)
    public Map<Long, OpportunityMatchDTO> matchAll(Long userId, List<Opportunity> opportunities,
                                                     Map<Long, OpportunityRequirement> preloadedRequirements) {
        if (opportunities.isEmpty()) return Map.of();

        StudentProfile profile = profileRepository.findByUserId(userId).orElse(null);
        Resume latestResume = resumeRepository.findFirstByUserIdAndIsActiveTrueOrderByUpdatedAtDesc(userId)
                .orElse(null);
        List<ResumeSkill> resumeSkills = latestResume == null ? List.of()
                : resumeSkillRepository.findByResumeIdOrderByDisplayOrderAsc(latestResume.getId());
        Set<String> skills = studentSkills(profile, resumeSkills);
        ResumeAnalysis analysis = latestResume == null ? null
                : resumeAnalysisRepository.findFirstByResumeIdOrderByAnalyzedAtDesc(latestResume.getId())
                        .orElse(null);
        List<ResumeProject> projects = latestResume == null ? List.of()
                : resumeProjectRepository.findByResumeIdOrderByDisplayOrderAsc(latestResume.getId());
        Map<Long, OpportunityRequirement> requirements = preloadedRequirements != null
                ? preloadedRequirements
                : requirementRepository.findByOpportunityIdIn(
                                opportunities.stream().map(Opportunity::getId).toList()).stream()
                        .collect(java.util.stream.Collectors.toMap(
                                OpportunityRequirement::getOpportunityId, requirement -> requirement));
        List<Long> companyIds = opportunities.stream().map(Opportunity::getCompanyId)
                .filter(java.util.Objects::nonNull).distinct().toList();
        Map<Long, String> companyNames = companyRepository.findAllById(companyIds).stream()
                .collect(java.util.stream.Collectors.toMap(
                        com.studentos.placement.entity.Company::getId,
                        com.studentos.placement.entity.Company::getName));
        MatchingContext context = new MatchingContext(profile, latestResume, resumeSkills,
                skills, analysis, projects, companyNames);

        Map<Long, OpportunityMatchDTO> results = new LinkedHashMap<>();
        for (Opportunity opportunity : opportunities) {
            OpportunityRequirement requirement = requirements.get(opportunity.getId());
            results.put(opportunity.getId(), matchWithContext(userId, opportunity, requirement, context));
        }
        return results;
    }

    private OpportunityMatchDTO matchWithContext(Long userId, Opportunity opportunity,
                                                  OpportunityRequirement requirement,
                                                  MatchingContext context) {
        List<String> required = normalizeList(requirement == null ? null : requirement.getRequiredSkills());
        List<String> preferred = normalizeList(requirement == null ? null : requirement.getPreferredSkills());

        StudentProfile profile = context.profile();
        Resume latestResume = context.resume();
        List<ResumeSkill> latestResumeSkills = context.resumeSkills();
        Set<String> studentSkills = context.studentSkills();

        // --- Skill match (US-OPP-08) ---
        List<String> matched = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (String skill : required) {
            (studentSkills.contains(skill) ? matched : missing).add(skill);
        }
        int requiredCoverage = required.isEmpty() ? 100 : Math.round(100f * matched.size() / required.size());
        int preferredMatchedCount = (int) preferred.stream().filter(studentSkills::contains).count();
        int preferredCoverage = preferred.isEmpty() ? 100
                : Math.round(100f * preferredMatchedCount / preferred.size());
        int skillMatch;
        if (required.isEmpty()) {
            skillMatch = preferred.isEmpty() ? 100 : preferredCoverage;
        } else {
            skillMatch = Math.round(0.8f * requiredCoverage + 0.2f * preferredCoverage);
        }
        List<String> matchingPreferred = new ArrayList<>();
        for (String skill : preferred) {
            if (studentSkills.contains(skill)) matchingPreferred.add(skill);
        }

        // --- Resume match (US-OPP-09) ---
        Resume resume = latestResume != null && latestResume.getStatus() == Resume.Status.ANALYZED
                ? latestResume : null;
        Set<String> resumeSkills = new LinkedHashSet<>();
        if (resume != null) {
            for (ResumeSkill s : latestResumeSkills) {
                resumeSkills.add(normalize(s.getSkillName()));
            }
        }
        int resumeSkillCoverage = required.isEmpty() ? 100
                : Math.round(100f * required.stream().filter(resumeSkills::contains).count() / required.size());
        Integer ats = resume == null ? null
                : (resume.getAtsScore() != null ? resume.getAtsScore() : resume.getScore());
        int resumeMatch = ats == null ? resumeSkillCoverage
                : Math.round(0.6f * ats + 0.4f * resumeSkillCoverage);

        List<String> resumeMissingKeywords = new ArrayList<>();
        if (resume != null && context.analysis() != null) {
            String raw = context.analysis().getMissingKeywords();
            if (raw != null && !raw.isBlank()) {
                for (String part : raw.split("[,;\\n]")) {
                    String trimmed = part.trim();
                    if (!trimmed.isEmpty() && resumeMissingKeywords.size() < 10) {
                        resumeMissingKeywords.add(trimmed);
                    }
                }
            }
        }

        List<String> relevantProjects = relevantProjects(resume, required, context.projects());

        // --- Career relevance ---
        String careerGoal = profile == null ? null : profile.getCareerGoal();
        String companyName = opportunity.getCompanyId() == null ? null
                : context.companyNames().get(opportunity.getCompanyId());
        int careerRelevance = careerRelevance(careerGoal, opportunity, companyName, required, profile);

        // --- Experience match ---
        int experienceMatch = experienceMatch(opportunity.getExperienceLevel(),
                profile == null ? null : profile.getYearsOfExperience());

        // --- Eligibility score ---
        String eligibilityStatus = eligibilityService.check(userId, opportunity, profile, studentSkills, requirement).status();
        int eligibilityScore = switch (eligibilityStatus) {
            case "ELIGIBLE" -> 100;
            case "UNKNOWN" -> 50;
            default -> 0;
        };

        // --- Weighted overall (only available components count) ---
        int weightSum = weightEligibility + weightSkill + weightCareer + weightExperience;
        int scoreSum = weightEligibility * eligibilityScore + weightSkill * skillMatch
                + weightCareer * careerRelevance + weightExperience * experienceMatch;
        if (resume != null) {
            weightSum += weightResume;
            scoreSum += weightResume * resumeMatch;
        }
        int overall = Math.round(scoreSum / (float) weightSum);

        List<String> explanation = new ArrayList<>();
        if (required.isEmpty() && preferred.isEmpty()) {
            explanation.add("No required or preferred skills are configured for this opportunity.");
        } else {
            explanation.add(matched.size() + " of " + required.size()
                    + " required skills match your profile/resume.");
        }
        if (!missing.isEmpty()) {
            explanation.add("Potential skill gaps: " + String.join(", ", missing) + ".");
        }
        if (!matchingPreferred.isEmpty()) {
            explanation.add("Preferred skills matched: " + String.join(", ", matchingPreferred) + ".");
        }
        if ("ELIGIBLE".equals(eligibilityStatus)) {
            explanation.add("Eligibility checks pass with current profile data.");
        } else if ("UNKNOWN".equals(eligibilityStatus)) {
            explanation.add("Eligibility has missing profile data and should be reviewed.");
        } else {
            explanation.add("One or more verified eligibility checks do not match.");
        }

        return new OpportunityMatchDTO(overall, eligibilityStatus, eligibilityScore, skillMatch,
                resumeMatch, careerRelevance, experienceMatch, matched, missing, matchingPreferred,
                resumeMissingKeywords, relevantProjects, required.size(), matchLevel(overall, required, profile),
                formula(resume != null), explanation);
    }

    private int careerRelevance(String careerGoal, Opportunity opportunity, String companyName,
                                List<String> required, StudentProfile profile) {
        if (careerGoal == null || careerGoal.isBlank()) {
            return 50; // neutral - no goal recorded
        }
        StringBuilder hay = new StringBuilder();
        hay.append(opportunity.getTitle()).append(' ').append(opportunity.getRole() == null ? "" : opportunity.getRole());
        for (String skill : required) hay.append(' ').append(skill);
        if (companyName != null) hay.append(' ').append(companyName);
        Set<String> goalTokens = tokens(careerGoal);
        Set<String> hayTokens = tokens(hay.toString());
        long overlap = goalTokens.stream().filter(hayTokens::contains).count();
        int relevance = goalTokens.isEmpty() ? 50 : Math.round(40 + 60f * overlap / goalTokens.size());
        String dream = profile == null ? null : profile.getDreamCompany();
        if (companyName != null && dream != null && !dream.isBlank()) {
            String dn = normalize(dream);
            String cn = normalize(companyName);
            if (dn.contains(cn) || cn.contains(dn)) {
                relevance = Math.min(100, relevance + 20);
            }
        }
        return relevance;
    }

    private int experienceMatch(Opportunity.ExperienceLevel level, BigDecimal years) {
        if (level == null) return 100; // no requirement stated
        double exp = years == null ? -1 : years.doubleValue();
        return switch (level) {
            case FRESHER -> exp < 0 ? 70 : (exp < 0.5 ? 100 : (exp <= 1 ? 80 : 40));
            case ENTRY -> exp < 0 ? 70 : (exp <= 1 ? 100 : (exp <= 3 ? 70 : 40));
            case JUNIOR -> exp < 0 ? 70 : (exp >= 1 && exp <= 3 ? 100 : (exp < 1 ? 80 : (exp <= 5 ? 70 : 50)));
            case MID -> exp < 0 ? 70 : (exp >= 3 && exp <= 5 ? 100 : (exp >= 1 ? 70 : 50));
            case SENIOR -> exp < 0 ? 70 : (exp >= 5 ? 100 : (exp >= 3 ? 80 : 50));
        };
    }

    private static String matchLevel(int score, List<String> required, StudentProfile profile) {
        if (required.isEmpty() && profile == null) return "INSUFFICIENT_DATA";
        if (score >= 80) return "EXCELLENT_MATCH";
        if (score >= 65) return "GOOD_MATCH";
        if (score >= 45) return "PARTIAL_MATCH";
        return "LOW_MATCH";
    }

    private String formula(boolean hasResume) {
        String resumePart = hasResume ? ", resume " + weightResume + "%" : "";
        return "Weighted deterministic score: eligibility " + weightEligibility + "%"
                + ", required/preferred skills " + weightSkill + "%"
                + resumePart
                + ", career alignment " + weightCareer + "%"
                + ", experience " + weightExperience
                + "%. Resume weight is omitted when no analyzed resume is available.";
    }

    private List<String> relevantProjects(Resume resume, List<String> required,
                                          List<ResumeProject> resumeProjects) {
        List<String> projects = new ArrayList<>();
        if (resume == null || required.isEmpty()) return projects;
        for (var project : resumeProjects) {
            StringBuilder hay = new StringBuilder();
            hay.append(project.getName()).append(' ')
                    .append(project.getDescription() == null ? "" : project.getDescription());
            for (String tech : project.getTechnologies()) hay.append(' ').append(tech);
            String hayText = hay.toString().toLowerCase(Locale.ROOT);
            boolean relevant = required.stream().anyMatch(skill -> hayText.contains(skill));
            if (relevant && projects.size() < 5) {
                projects.add(project.getName());
            }
        }
        return projects;
    }

    private record MatchingContext(StudentProfile profile, Resume resume,
                                   List<ResumeSkill> resumeSkills, Set<String> studentSkills,
                                   ResumeAnalysis analysis, List<ResumeProject> projects,
                                   Map<Long, String> companyNames) {
    }

    private Set<String> studentSkills(StudentProfile profile, List<ResumeSkill> resumeSkills) {
        Set<String> skills = new LinkedHashSet<>();
        if (profile != null && profile.getSkills() != null) {
            for (String skill : profile.getSkills()) skills.add(normalize(skill));
        }
        for (ResumeSkill skill : resumeSkills) {
            skills.add(normalize(skill.getSkillName()));
        }
        return skills;
    }

    private static List<String> normalizeList(List<String> values) {
        List<String> result = new ArrayList<>();
        if (values != null) {
            for (String v : values) {
                if (v != null && !v.isBlank()) result.add(normalize(v));
            }
        }
        return result;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).trim();
    }

    private static Set<String> tokens(String text) {
        Set<String> set = new LinkedHashSet<>();
        if (text == null) return set;
        for (String part : text.toLowerCase(Locale.ROOT).split("[^a-z0-9+#.]+")) {
            if (!part.isEmpty()) set.add(part);
        }
        return set;
    }
}
