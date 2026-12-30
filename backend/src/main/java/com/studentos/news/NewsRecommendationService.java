package com.studentos.news;

import com.studentos.news.dto.NewsArticleDTO;
import com.studentos.news.dto.RecommendedNewsDTO;
import com.studentos.news.entity.NewsArticle;
import com.studentos.news.entity.NewsCategory;
import com.studentos.news.repository.NewsArticleRepository;
import com.studentos.news.repository.NewsReadHistoryRepository;
import com.studentos.news.repository.SavedNewsRepository;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import com.studentos.resume.Resume;
import com.studentos.resume.ResumeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class NewsRecommendationService {

    private final NewsArticleRepository articleRepository;
    private final ProfileRepository profileRepository;
    private final ResumeRepository resumeRepository;
    private final SavedNewsRepository savedNewsRepository;
    private final NewsReadHistoryRepository readHistoryRepository;

    public NewsRecommendationService(NewsArticleRepository articleRepository,
                                     ProfileRepository profileRepository,
                                     ResumeRepository resumeRepository,
                                     SavedNewsRepository savedNewsRepository,
                                     NewsReadHistoryRepository readHistoryRepository) {
        this.articleRepository = articleRepository;
        this.profileRepository = profileRepository;
        this.resumeRepository = resumeRepository;
        this.savedNewsRepository = savedNewsRepository;
        this.readHistoryRepository = readHistoryRepository;
    }

    @Transactional(readOnly = true)
    public List<RecommendedNewsDTO> recommend(Long userId, int limit) {
        int boundedLimit = Math.min(Math.max(1, limit), 50);

        List<NewsArticle> candidates = articleRepository.findTop100ByStatusOrderByPublishedAtDesc(NewsArticle.Status.ACTIVE);
        if (candidates.isEmpty()) {
            return Collections.emptyList();
        }

        StudentProfile profile = userId != null ? profileRepository.findByUserId(userId).orElse(null) : null;
        List<Resume> resumes = userId != null
                ? resumeRepository.findByUserIdAndIsActiveTrueOrderByUpdatedAtDesc(userId)
                : Collections.emptyList();

        Set<String> skills = new HashSet<>();
        Set<String> interests = new HashSet<>();
        String careerGoal = "";
        String dreamCompany = "";

        if (profile != null) {
            if (profile.getSkills() != null) {
                profile.getSkills().stream().filter(s -> s != null && !s.isBlank())
                        .map(s -> s.trim().toLowerCase(Locale.ROOT)).forEach(skills::add);
            }
            if (profile.getInterests() != null) {
                profile.getInterests().stream().filter(i -> i != null && !i.isBlank())
                        .map(i -> i.trim().toLowerCase(Locale.ROOT)).forEach(interests::add);
            }
            if (profile.getCareerGoal() != null) {
                careerGoal = profile.getCareerGoal().trim().toLowerCase(Locale.ROOT);
            }
            if (profile.getDreamCompany() != null) {
                dreamCompany = profile.getDreamCompany().trim().toLowerCase(Locale.ROOT);
            }
        }

        for (Resume r : resumes) {
            if (r.getCareerObjective() != null && careerGoal.isBlank()) {
                careerGoal = r.getCareerObjective().trim().toLowerCase(Locale.ROOT);
            }
        }

        List<Long> candidateIds = candidates.stream().map(NewsArticle::getId).toList();
        Set<Long> savedIds = userId != null && !candidateIds.isEmpty()
                ? savedNewsRepository.findByUserIdAndNewsArticleIdIn(userId, candidateIds).stream()
                        .map(s -> s.getNewsArticleId()).collect(Collectors.toSet())
                : Collections.emptySet();
        Set<Long> readIds = userId != null && !candidateIds.isEmpty()
                ? readHistoryRepository.findByUserIdAndNewsArticleIdIn(userId, candidateIds).stream()
                        .map(r -> r.getNewsArticleId()).collect(Collectors.toSet())
                : Collections.emptySet();

        String finalCareerGoal = careerGoal;
        String finalDreamCompany = dreamCompany;

        List<ScoredArticle> scored = new ArrayList<>();
        for (NewsArticle a : candidates) {
            RelevanceResult res = calculateRelevance(a, skills, interests, finalCareerGoal, finalDreamCompany);
            NewsArticleDTO dto = NewsSearchService.toDto(a, readIds.contains(a.getId()), savedIds.contains(a.getId()));
            scored.add(new ScoredArticle(new RecommendedNewsDTO(dto, res.score(), res.reason(), res.matchingSkills()), res.score()));
        }

        scored.sort((o1, o2) -> Integer.compare(o2.score(), o1.score()));

        return scored.stream()
                .limit(boundedLimit)
                .map(ScoredArticle::dto)
                .toList();
    }

    public RelevanceResult calculateRelevance(NewsArticle a, Set<String> skills, Set<String> interests, String careerGoal, String dreamCompany) {
        String text = (a.getTitle() + " " + (a.getDescription() != null ? a.getDescription() : "")).toLowerCase(Locale.ROOT);

        int careerScore = 0;
        String careerReason = null;
        if (!careerGoal.isBlank() && (text.contains(careerGoal) || matchesCategoryGoal(a.getCategory(), careerGoal))) {
            careerScore = 30;
            careerReason = "Relevant to your career goal in " + capitalize(careerGoal);
        } else if (!careerGoal.isBlank()) {
            for (String part : careerGoal.split("\\s+")) {
                if (part.length() > 3 && text.contains(part)) {
                    careerScore = 20;
                    careerReason = "Matches career interest in " + capitalize(part);
                    break;
                }
            }
        }

        List<String> matchingSkills = new ArrayList<>();
        int skillScore = 0;
        for (String skill : skills) {
            if (skill.length() > 2 && text.contains(skill)) {
                matchingSkills.add(skill);
            }
        }
        if (!matchingSkills.isEmpty()) {
            skillScore = Math.min(30, matchingSkills.size() * 10);
        }

        int interestScore = 0;
        for (String interest : interests) {
            if (interest.length() > 2 && text.contains(interest)) {
                interestScore = 20;
                break;
            }
        }
        if (interestScore == 0 && isCategoryRelevantToInterests(a.getCategory(), interests)) {
            interestScore = 15;
        }

        int companyScore = 0;
        if (!dreamCompany.isBlank() && text.contains(dreamCompany)) {
            companyScore = 10;
        }

        int baseFreshness = 10; // Baseline engagement/freshness score
        int totalScore = Math.min(100, Math.max(15, careerScore + skillScore + interestScore + companyScore + baseFreshness));

        String reason;
        if (careerReason != null && !matchingSkills.isEmpty()) {
            reason = careerReason + " and technologies you know (" + String.join(", ", matchingSkills.subList(0, Math.min(3, matchingSkills.size()))) + ")";
        } else if (careerReason != null) {
            reason = careerReason;
        } else if (!matchingSkills.isEmpty()) {
            reason = "Highlights relevant tools: " + String.join(", ", matchingSkills.subList(0, Math.min(3, matchingSkills.size())));
        } else if (companyScore > 0) {
            reason = "Highlights hiring and tech news from " + capitalize(dreamCompany);
        } else if (interestScore > 0) {
            reason = "Matches your declared interest in " + a.getCategory().name().replace("_", " ");
        } else {
            reason = "Trending career news in " + a.getCategory().name().replace("_", " ");
        }

        return new RelevanceResult(totalScore, reason, matchingSkills);
    }

    private boolean matchesCategoryGoal(NewsCategory category, String goal) {
        return switch (category) {
            case AI_ML -> goal.contains("ai") || goal.contains("machine learning") || goal.contains("data");
            case SOFTWARE_DEVELOPMENT, PROGRAMMING -> goal.contains("software") || goal.contains("developer") || goal.contains("engineer") || goal.contains("full stack") || goal.contains("backend") || goal.contains("frontend");
            case CLOUD_DEVOPS -> goal.contains("cloud") || goal.contains("devops") || goal.contains("sre") || goal.contains("infrastructure");
            case CYBERSECURITY -> goal.contains("security") || goal.contains("cyber") || goal.contains("infosec");
            case DATA -> goal.contains("data") || goal.contains("analytics") || goal.contains("bi");
            case PLACEMENT, CAREER, INTERNSHIP -> true;
            default -> false;
        };
    }

    private boolean isCategoryRelevantToInterests(NewsCategory category, Set<String> interests) {
        String catName = category.name().toLowerCase(Locale.ROOT);
        for (String i : interests) {
            if (catName.contains(i) || i.contains(catName)) {
                return true;
            }
        }
        return false;
    }

    private static String capitalize(String str) {
        if (str == null || str.isBlank()) return "";
        return Character.toUpperCase(str.charAt(0)) + str.substring(1);
    }

    public record RelevanceResult(int score, String reason, List<String> matchingSkills) {}
    private record ScoredArticle(RecommendedNewsDTO dto, int score) {}
}
