package com.studentos.opportunity;

import com.studentos.opportunity.dto.OpportunityDTO;
import com.studentos.opportunity.dto.OpportunityMatchDTO;
import com.studentos.opportunity.dto.RecommendationDTO;
import com.studentos.opportunity.entity.Opportunity;
import com.studentos.opportunity.entity.OpportunityRequirement;
import com.studentos.opportunity.repository.OpportunityRepository;
import com.studentos.opportunity.repository.OpportunityRequirementRepository;
import com.studentos.opportunity.repository.SavedOpportunityRepository;
import com.studentos.placement.repository.CompanyRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.function.Function;

/**
 * Personalized recommendations (US-OPP-15/41/42). Ranking priority:
 * eligible first, then deterministic match score, then deadline. Every
 * recommendation carries a short deterministic reason built from real
 * student/opportunity data - never AI-invented.
 */
@Service
public class OpportunityRecommendationService {

    private final OpportunityRepository opportunityRepository;
    private final OpportunityRequirementRepository requirementRepository;
    private final OpportunityMatchService matchService;
    private final OpportunityEligibilityService eligibilityService;
    private final OpportunitySearchService searchService;
    private final CompanyRepository companyRepository;
    private final SavedOpportunityRepository savedOpportunityRepository;

    private final int defaultLimit;
    private final int maxScan;

    public OpportunityRecommendationService(OpportunityRepository opportunityRepository,
                                            OpportunityRequirementRepository requirementRepository,
                                            OpportunityMatchService matchService,
                                            OpportunityEligibilityService eligibilityService,
                                            OpportunitySearchService searchService,
                                            CompanyRepository companyRepository,
                                            SavedOpportunityRepository savedOpportunityRepository,
                                            @Value("${studentos.opportunity.recommended.limit:8}") int defaultLimit,
                                            @Value("${studentos.opportunity.max-scan:400}") int maxScan) {
        this.opportunityRepository = opportunityRepository;
        this.requirementRepository = requirementRepository;
        this.matchService = matchService;
        this.eligibilityService = eligibilityService;
        this.searchService = searchService;
        this.companyRepository = companyRepository;
        this.savedOpportunityRepository = savedOpportunityRepository;
        this.defaultLimit = defaultLimit;
        this.maxScan = maxScan;
    }

    @Transactional(readOnly = true)
    public List<RecommendationDTO> recommend(Long userId, Integer limit) {
        int take = Math.min(limit == null ? defaultLimit : limit, 10);
        List<Opportunity> pool = opportunityRepository.findAll(
                        (root, query, cb) -> cb.equal(root.get("status"), Opportunity.Status.ACTIVE),
                        PageRequest.of(0, maxScan)).getContent();

        List<Candidate> candidates = new ArrayList<>();
        for (Opportunity opportunity : pool) {
            if (opportunity.effectiveStatus(LocalDateTime.now()) != Opportunity.Status.ACTIVE) continue;
            OpportunityMatchDTO match = matchService.match(userId, opportunity);
            String eligibility = eligibilityService.check(userId, opportunity).status();
            candidates.add(new Candidate(opportunity, match, eligibility));
        }

        int eligibilityRank = 0;
        candidates.sort(Comparator
                .comparingInt((Candidate c) -> eligibilityRank(c.eligibility))
                .thenComparingInt(c -> -c.match.overallMatch())
                .thenComparing(c -> c.opportunity.getApplicationDeadline() == null
                        ? LocalDateTime.of(9999, 1, 1, 0, 0)
                        : c.opportunity.getApplicationDeadline())
                .thenComparing(c -> c.opportunity.getPublishedAt() == null
                        ? LocalDateTime.of(1970, 1, 1, 0, 0)
                        : c.opportunity.getPublishedAt(), Comparator.reverseOrder()));

        List<RecommendationDTO> result = new ArrayList<>();
        int rank = 1;
        for (Candidate c : candidates) {
            if (rank > take) break;
            result.add(new RecommendationDTO(
                    toCard(userId, c.opportunity, c.match, c.eligibility),
                    reasons(c), rank));
            rank++;
        }
        return result;
    }

    private int eligibilityRank(String status) {
        return switch (status) {
            case "ELIGIBLE" -> 0;
            case "UNKNOWN" -> 1;
            default -> 2;
        };
    }

    /**
     * Similar opportunities (US-OPP-16): same type + required-skill overlap
     * + role/title token overlap + same experience level. Similarity is a
     * deterministic 0..100 score surfaced in the card's matchScore field.
     */
    @Transactional(readOnly = true)
    public List<OpportunityDTO> similar(Long userId, Long opportunityId, int limit) {
        Opportunity base = opportunityRepository.findById(opportunityId).orElse(null);
        if (base == null) return List.of();
        List<Opportunity> pool = opportunityRepository.findAll(
                        (root, query, cb) -> cb.equal(root.get("status"), Opportunity.Status.ACTIVE),
                        PageRequest.of(0, maxScan)).getContent();
        List<Long> candidateIds = pool.stream().map(Opportunity::getId).toList();
        List<Long> requirementIds = new ArrayList<>(candidateIds);
        requirementIds.add(base.getId());
        Map<Long, OpportunityRequirement> requirements = requirementRepository
                .findByOpportunityIdIn(requirementIds).stream()
                .collect(Collectors.toMap(OpportunityRequirement::getOpportunityId, Function.identity()));
        List<String> baseSkills = normalizeList(requirements.containsKey(base.getId())
                ? requirements.get(base.getId()).getRequiredSkills() : null);
        Set<String> baseTokens = tokens(base.getTitle() + " " + orEmpty(base.getRole()));
        int baseLevelOrdinal = base.getExperienceLevel() == null ? -1
                : base.getExperienceLevel().ordinal();

        List<Opportunity> similar = new ArrayList<>();
        List<Integer> scores = new ArrayList<>();
        for (Opportunity candidate : pool) {
            if (candidate.getId().equals(base.getId())) continue;
            if (candidate.effectiveStatus(LocalDateTime.now()) != Opportunity.Status.ACTIVE) continue;
            OpportunityRequirement candidateRequirement = requirements.get(candidate.getId());
            List<String> candSkills = normalizeList(candidateRequirement == null
                    ? null : candidateRequirement.getRequiredSkills());
            Set<String> candTokens = tokens(candidate.getTitle() + " " + orEmpty(candidate.getRole()));

            long shared = baseSkills.stream().filter(candSkills::contains).count();
            int skillOverlap = baseSkills.isEmpty() ? 0
                    : Math.round(100f * shared / baseSkills.size());
            int tokenOverlap = 0;
            if (!baseTokens.isEmpty() && !candTokens.isEmpty()) {
                long hit = baseTokens.stream().filter(candTokens::contains).count();
                tokenOverlap = Math.round(100f * hit / Math.max(baseTokens.size(), candTokens.size()));
            }
            int typeMatch = candidate.getType() == base.getType() ? 100 : 0;
            int levelMatch = candidate.getExperienceLevel() == base.getExperienceLevel() ? 100 : 0;

            int score = Math.round(0.35f * skillOverlap + 0.25f * tokenOverlap
                    + 0.25f * typeMatch + 0.15f * levelMatch);
            if (score > 0) {
                similar.add(candidate);
                scores.add(score);
            }
        }

        Set<Long> similarCompanyIds = similar.stream().map(Opportunity::getCompanyId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> companyNames = companyRepository.findAllById(similarCompanyIds).stream()
                .collect(Collectors.toMap(company -> company.getId(), company -> company.getName()));
        Set<Long> savedIds = savedOpportunityRepository.findByUserIdAndOpportunityIdIn(
                        userId, similar.stream().map(Opportunity::getId).toList()).stream()
                .map(saved -> saved.getOpportunityId()).collect(Collectors.toSet());

        List<OpportunityDTO> result = new ArrayList<>();
        while (!similar.isEmpty()) {
            int best = 0;
            for (int i = 1; i < similar.size(); i++) {
                if (scores.get(i) > scores.get(best)) best = i;
            }
            Opportunity c = similar.remove(best);
            int score = scores.remove(best);
            OpportunityRequirement req = requirements.get(c.getId());
            result.add(toCard(c, score, req,
                    c.getCompanyId() == null ? null : companyNames.get(c.getCompanyId()),
                    savedIds.contains(c.getId())));
            if (result.size() >= limit) break;
        }
        return result;
    }

    private OpportunityDTO toCard(Opportunity o, int similarity, OpportunityRequirement req,
                                      String companyName, boolean saved) {
        Long days = o.getApplicationDeadline() == null ? null
                : java.time.temporal.ChronoUnit.DAYS.between(LocalDateTime.now().toLocalDate(),
                        o.getApplicationDeadline().toLocalDate());
        return OpportunityDTO.card(o, companyName, "ACTIVE",
                req == null ? List.of() : req.getRequiredSkills(),
                req == null ? List.of() : req.getPreferredSkills(),
                days, saved, false, null, null, similarity);
    }

    private OpportunityDTO toCard(Long userId, Opportunity o, int similarity) {
        OpportunityRequirement req = requirementRepository.findByOpportunityId(o.getId()).orElse(null);
        String companyName = o.getCompanyId() == null ? null
                : searchService.companyName(o.getCompanyId());
        boolean saved = savedOpportunityRepository.existsByUserIdAndOpportunityId(userId, o.getId());
        Long days = o.getApplicationDeadline() == null ? null
                : java.time.temporal.ChronoUnit.DAYS.between(LocalDateTime.now().toLocalDate(),
                        o.getApplicationDeadline().toLocalDate());
        return OpportunityDTO.card(o, companyName, "ACTIVE",
                req == null ? List.of() : req.getRequiredSkills(),
                req == null ? List.of() : req.getPreferredSkills(),
                days, saved, false, null, null, similarity);
    }

    private List<String> reasons(Candidate c) {
        List<String> reasons = new ArrayList<>();
        switch (c.eligibility) {
            case "ELIGIBLE" -> reasons.add("You meet the academic and skill requirements");
            case "UNKNOWN" -> reasons.add("Eligibility is not yet verifiable from your profile");
            default -> reasons.add("You do not currently meet all requirements");
        }
        int shown = 0;
        for (String skill : c.match.matchingSkills()) {
            if (shown++ >= 2) break;
            reasons.add(capitalize(skill) + " matches your skills");
        }
        if (c.match.careerRelevance() >= 70) {
            reasons.add("This role aligns with your career goal");
        }
        if (c.match.resumeMatch() >= 70) {
            reasons.add("Your resume covers this profile well");
        }
        if (c.opportunity.getApplicationDeadline() != null) {
            long days = java.time.temporal.ChronoUnit.DAYS.between(
                    LocalDateTime.now().toLocalDate(),
                    c.opportunity.getApplicationDeadline().toLocalDate());
            if (days <= 7 && days >= 0) {
                reasons.add("Deadline is in " + days + " day" + (days == 1 ? "" : "s"));
            }
        }
        return reasons;
    }

    private OpportunityDTO toCard(Long userId, Opportunity o, OpportunityMatchDTO match, String eligibility) {
        OpportunityRequirement req = requirementRepository.findByOpportunityId(o.getId()).orElse(null);
        String companyName = o.getCompanyId() == null ? null
                : searchService.companyName(o.getCompanyId());
        boolean saved = savedOpportunityRepository.existsByUserIdAndOpportunityId(userId, o.getId());
        Long days = o.getApplicationDeadline() == null ? null
                : java.time.temporal.ChronoUnit.DAYS.between(LocalDateTime.now().toLocalDate(),
                        o.getApplicationDeadline().toLocalDate());
        return OpportunityDTO.card(o, companyName, "ACTIVE",
                req == null ? List.of() : req.getRequiredSkills(),
                req == null ? List.of() : req.getPreferredSkills(),
                days, saved, false, null, eligibility, match.overallMatch());
    }

    private static String capitalize(String value) {
        if (value.isEmpty()) return value;
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    private static String orEmpty(String value) {
        return value == null ? "" : value;
    }

    private static List<String> normalizeList(List<String> values) {
        List<String> result = new ArrayList<>();
        if (values != null) {
            for (String v : values) {
                if (v != null && !v.isBlank()) result.add(v.toLowerCase(Locale.ROOT).trim());
            }
        }
        return result;
    }

    private static java.util.Set<String> tokens(String text) {
        java.util.Set<String> set = new java.util.LinkedHashSet<>();
        if (text == null) return set;
        for (String part : text.toLowerCase(Locale.ROOT).split("[^a-z0-9+#.]+")) {
            if (!part.isEmpty()) set.add(part);
        }
        return set;
    }

    private record Candidate(Opportunity opportunity, OpportunityMatchDTO match, String eligibility) {
    }
}
