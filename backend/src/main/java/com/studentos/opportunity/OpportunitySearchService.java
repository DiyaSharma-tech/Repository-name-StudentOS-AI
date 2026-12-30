package com.studentos.opportunity;

import com.studentos.opportunity.dto.OpportunityDTO;
import com.studentos.opportunity.dto.OpportunityFilterDTO;
import com.studentos.opportunity.dto.OpportunityMatchDTO;
import com.studentos.opportunity.entity.Opportunity;
import com.studentos.opportunity.entity.OpportunityApplication;
import com.studentos.opportunity.entity.OpportunityRequirement;
import com.studentos.opportunity.repository.OpportunityApplicationRepository;
import com.studentos.opportunity.repository.OpportunityRepository;
import com.studentos.opportunity.repository.OpportunityRequirementRepository;
import com.studentos.opportunity.repository.SavedOpportunityRepository;
import com.studentos.placement.repository.CompanyRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Server-side search/filter/sort/pagination (US-OPP-03/04/05). Database
 * filters use JPA Specifications (safe query construction, never raw SQL
 * from parameters). Skill/eligibility/match-based filtering and sorting
 * require per-user computation, so those run on a bounded window of
 * ACTIVE rows (studentos.opportunity.max-scan), matching the Part 10
 * eligibleOnly approach.
 */
@Service
public class OpportunitySearchService {

    private final OpportunityRepository opportunityRepository;
    private final OpportunityRequirementRepository requirementRepository;
    private final SavedOpportunityRepository savedOpportunityRepository;
    private final OpportunityApplicationRepository applicationRepository;
    private final OpportunityMatchService matchService;
    private final OpportunityEligibilityService eligibilityService;
    private final CompanyRepository companyRepository;

    private final int maxScan;

    public OpportunitySearchService(OpportunityRepository opportunityRepository,
                                    OpportunityRequirementRepository requirementRepository,
                                    SavedOpportunityRepository savedOpportunityRepository,
                                    OpportunityApplicationRepository applicationRepository,
                                    OpportunityMatchService matchService,
                                    OpportunityEligibilityService eligibilityService,
                                    CompanyRepository companyRepository,
                                    @Value("${studentos.opportunity.max-scan:400}") int maxScan) {
        this.opportunityRepository = opportunityRepository;
        this.requirementRepository = requirementRepository;
        this.savedOpportunityRepository = savedOpportunityRepository;
        this.applicationRepository = applicationRepository;
        this.matchService = matchService;
        this.eligibilityService = eligibilityService;
        this.companyRepository = companyRepository;
        this.maxScan = Math.max(1, maxScan);
    }

    @Transactional(readOnly = true)
    public Page<OpportunityDTO> search(Long userId, OpportunityFilterDTO filter) {
        boolean personalized = filter.eligible() != null || filter.saved() != null
                || hasText(filter.skills())
                || "MATCH".equalsIgnoreCase(filter.sort())
                || "RELEVANCE".equalsIgnoreCase(filter.sort());

        Specification<Opportunity> spec = buildSpec(filter);

        if (!personalized) {
            Pageable pageable = PageRequest.of(filter.page(), filter.size(), sortFor(filter.sort()));
            Page<Opportunity> page = opportunityRepository.findAll(spec, pageable);
            return new PageImpl<>(toCards(userId, page.getContent(), Map.of(), Map.of()),
                    pageable, page.getTotalElements());
        }

        Pageable scan = PageRequest.of(0, maxScan, Sort.by(Sort.Order.asc("applicationDeadline")));
        List<Opportunity> pool = opportunityRepository.findAll(spec, scan).getContent();

        Map<Long, OpportunityRequirement> scanRequirements = requirementRepository
                .findByOpportunityIdIn(pool.stream().map(Opportunity::getId).toList()).stream()
                .collect(Collectors.toMap(OpportunityRequirement::getOpportunityId, Function.identity()));
        Set<Long> scanSavedIds = savedOpportunityRepository.findByUserIdAndOpportunityIdIn(userId, pool.stream()
                .map(Opportunity::getId).toList()).stream()
                .map(s -> s.getOpportunityId()).collect(Collectors.toSet());
        Map<Long, OpportunityMatchDTO> matchResults = matchService.matchAll(userId, pool, scanRequirements);
        List<Scored> scored = pool.stream()
                .map(o -> {
                    OpportunityMatchDTO match = matchResults.get(o.getId());
                    return new Scored(o, match.overallMatch(), match.eligibilityStatus());
                })
                .collect(Collectors.toList());

        if (filter.eligible() != null) {
            scored.removeIf(s -> filter.eligible()
                    ? !"ELIGIBLE".equals(s.eligibilityStatus)
                    : "ELIGIBLE".equals(s.eligibilityStatus));
        }
        if (filter.saved() != null) {
            scored.removeIf(s -> filter.saved() != scanSavedIds.contains(s.opportunity.getId()));
        }
        if (hasText(filter.skills())) {
            Set<String> wanted = skills(filter.skills());
            scored.removeIf(s -> {
                OpportunityRequirement req = scanRequirements.get(s.opportunity.getId());
                return wanted.stream().anyMatch(w -> normalizeList(req == null ? null
                        : req.getRequiredSkills()).stream().noneMatch(skill -> skill.equals(w)));
            });
        }

        Comparator<Scored> comparator = switch (filter.sort() == null ? "RELEVANCE"
                : filter.sort().toUpperCase(Locale.ROOT)) {
            case "MATCH", "RELEVANCE" -> Comparator.comparingInt(Scored::match)
                    .reversed().thenComparing(s -> deadlineOrMax(s.opportunity));
            default -> Comparator.comparingInt(Scored::match)
                    .reversed().thenComparing(s -> deadlineOrMax(s.opportunity));
        };
        scored.sort(comparator);

        int from = Math.min(filter.page() * filter.size(), scored.size());
        int to = Math.min(from + filter.size(), scored.size());
        List<Scored> selected = scored.subList(from, to);
        List<Opportunity> selectedOpportunities = selected.stream().map(Scored::opportunity).toList();
        Map<Long, Integer> matchScores = selected.stream().collect(Collectors.toMap(
                s -> s.opportunity.getId(), Scored::match));
        Map<Long, String> eligibilityStatuses = selected.stream().collect(Collectors.toMap(
                s -> s.opportunity.getId(), Scored::eligibilityStatus));
        List<Long> selectedIds = selectedOpportunities.stream().map(Opportunity::getId).toList();
        Map<Long, OpportunityApplication> selectedApplications = applicationRepository
                .findByUserIdAndOpportunityIdIn(userId, selectedIds).stream()
                .collect(Collectors.toMap(OpportunityApplication::getOpportunityId, Function.identity()));
        List<OpportunityDTO> content = toCards(userId, selectedOpportunities,
                matchScores, eligibilityStatuses, scanRequirements, scanSavedIds, selectedApplications);
        return new PageImpl<>(content, PageRequest.of(filter.page(), filter.size()), scored.size());
    }

    private Specification<Opportunity> buildSpec(OpportunityFilterDTO f) {
        Specification<Opportunity> spec = (root, query, cb) -> cb.notEqual(root.get("status"),
                Opportunity.Status.DRAFT);

        if (hasText(f.type())) {
            Opportunity.Type type = parseType(f.type());
            if (type != null) {
                spec = spec.and((root, query, cb) -> cb.equal(root.get("type"), type));
            }
        }
        if (hasText(f.role())) {
            spec = spec.and((root, query, cb) ->
                    cb.like(cb.lower(root.get("role")), "%" + f.role().toLowerCase(Locale.ROOT) + "%"));
        }
        if (hasText(f.location())) {
            spec = spec.and((root, query, cb) ->
                    cb.like(cb.lower(root.get("location")), "%" + f.location().toLowerCase(Locale.ROOT) + "%"));
        }
        if (f.remote() != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("remote"), f.remote()));
        }
        if (hasText(f.experienceLevel())) {
            Opportunity.ExperienceLevel level = parseExperience(f.experienceLevel());
            if (level != null) {
                spec = spec.and((root, query, cb) -> cb.equal(root.get("experienceLevel"), level));
            }
        }
        if (f.salaryMin() != null) {
            spec = spec.and((root, query, cb) ->
                    cb.greaterThanOrEqualTo(root.get("salaryMax"), f.salaryMin()));
        }
        if (f.salaryMax() != null) {
            spec = spec.and((root, query, cb) ->
                    cb.lessThanOrEqualTo(root.get("salaryMin"), f.salaryMax()));
        }
        if (hasText(f.deadlineBefore())) {
            LocalDateTime before = parseDeadline(f.deadlineBefore());
            if (before != null) {
                spec = spec.and((root, query, cb) ->
                        cb.lessThanOrEqualTo(root.get("applicationDeadline"), before));
            }
        }
        if (hasText(f.deadlineAfter())) {
            LocalDateTime after = parseDeadline(f.deadlineAfter());
            if (after != null) {
                spec = spec.and((root, query, cb) ->
                        cb.greaterThanOrEqualTo(root.get("applicationDeadline"), after));
            }
        }
        if (hasText(f.company())) {
            List<Long> ids = companyRepository.findByNameLike("%" + f.company() + "%").stream()
                    .map(c -> c.getId()).toList();
            spec = spec.and((root, query, cb) -> root.get("companyId").in(ids));
        }
        String search = hasText(f.search()) ? f.search() : f.keyword();
        if (hasText(search)) {
            String like = "%" + search.toLowerCase(Locale.ROOT) + "%";
            List<Long> companyIds = companyRepository.findByNameLike("%" + search + "%").stream()
                    .map(c -> c.getId()).toList();
            List<Long> skillOpportunityIds = opportunityIdsBySkillSearch(search);
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("title")), like),
                    cb.like(cb.lower(root.get("role")), like),
                    cb.like(cb.lower(root.get("location")), like),
                    cb.like(cb.lower(root.get("description")), like),
                    companyIds.isEmpty() ? cb.disjunction() : root.get("companyId").in(companyIds),
                    skillOpportunityIds.isEmpty() ? cb.disjunction()
                            : root.get("id").in(skillOpportunityIds)));
        }
        return spec;
    }

    private Sort sortFor(String sort) {
        return switch (sort == null ? "NEWEST" : sort.toUpperCase(Locale.ROOT)) {
            case "DEADLINE", "DEADLINE_SOONEST" -> Sort.by(Sort.Order.asc("applicationDeadline"));
            case "SALARY", "HIGHEST_SALARY" -> Sort.by(Sort.Order.desc("salaryMax"));
            default -> Sort.by(Sort.Order.desc("publishedAt"));
        };
    }

    private List<Long> opportunityIdsBySkillSearch(String search) {
        Set<String> wanted = skills(search.replace(' ', ','));
        if (wanted.isEmpty()) return List.of();
        return requirementRepository.findAll().stream()
                .filter(req -> {
                    List<String> all = new ArrayList<>();
                    all.addAll(normalizeList(req.getRequiredSkills()));
                    all.addAll(normalizeList(req.getPreferredSkills()));
                    return wanted.stream().anyMatch(w -> all.stream().anyMatch(skill -> skill.contains(w)));
                })
                .map(OpportunityRequirement::getOpportunityId)
                .toList();
    }

    /**
     * Build a page of cards with bounded bulk reads instead of querying
     * requirements, company, saved state and applications once per card.
     */
    List<OpportunityDTO> cardsForRecommendations(Long userId, List<Opportunity> opportunities,
                                                   Map<Long, Integer> matches,
                                                   Map<Long, String> eligibilityStatuses) {
        return toCards(userId, opportunities, matches, eligibilityStatuses);
    }

    private List<OpportunityDTO> toCards(Long userId, List<Opportunity> opportunities,
                                         Map<Long, Integer> matches,
                                         Map<Long, String> eligibilityStatuses) {
        if (opportunities.isEmpty()) return List.of();
        List<Long> ids = opportunities.stream().map(Opportunity::getId).toList();
        Map<Long, OpportunityRequirement> requirements = requirementRepository.findByOpportunityIdIn(ids)
                .stream().collect(Collectors.toMap(OpportunityRequirement::getOpportunityId, Function.identity()));
        return toCards(userId, opportunities, matches, eligibilityStatuses, requirements);
    }

    private List<OpportunityDTO> toCards(Long userId, List<Opportunity> opportunities,
                                         Map<Long, Integer> matches,
                                         Map<Long, String> eligibilityStatuses,
                                         Map<Long, OpportunityRequirement> requirements) {
        if (opportunities.isEmpty()) return List.of();
        List<Long> ids = opportunities.stream().map(Opportunity::getId).toList();
        Set<Long> saved = savedOpportunityRepository.findByUserIdAndOpportunityIdIn(userId, ids).stream()
                .map(s -> s.getOpportunityId()).collect(Collectors.toSet());
        Map<Long, OpportunityApplication> applications = applicationRepository
                .findByUserIdAndOpportunityIdIn(userId, ids).stream()
                .collect(Collectors.toMap(OpportunityApplication::getOpportunityId, Function.identity()));
        return toCards(userId, opportunities, matches, eligibilityStatuses, requirements, saved, applications);
    }

    private List<OpportunityDTO> toCards(Long userId, List<Opportunity> opportunities,
                                         Map<Long, Integer> matches,
                                         Map<Long, String> eligibilityStatuses,
                                         Map<Long, OpportunityRequirement> requirements,
                                         Set<Long> saved,
                                         Map<Long, OpportunityApplication> applications) {
        if (opportunities.isEmpty()) return List.of();
        List<Long> companyIds = opportunities.stream().map(Opportunity::getCompanyId)
                .filter(java.util.Objects::nonNull).distinct().toList();
        Map<Long, String> companyNames = companyRepository.findAllById(companyIds).stream()
                .collect(Collectors.toMap(c -> c.getId(), c -> c.getName()));

        return opportunities.stream().map(o -> {
            OpportunityRequirement req = requirements.get(o.getId());
            OpportunityApplication app = applications.get(o.getId());
            return OpportunityDTO.card(o, companyNames.get(o.getCompanyId()),
                    o.effectiveStatus(LocalDateTime.now()).name(),
                    req == null ? List.of() : req.getRequiredSkills(),
                    req == null ? List.of() : req.getPreferredSkills(),
                    deadlineDays(o.getApplicationDeadline()), saved.contains(o.getId()),
                    app != null, app == null ? null : app.getStatus().name(),
                    eligibilityStatuses.get(o.getId()), matches.get(o.getId()));
        }).toList();
    }

    private OpportunityDTO toCard(Long userId, Opportunity o, Integer match, String eligibilityStatus) {
        OpportunityRequirement req = requirementOf(o.getId());
        String companyName = null;
        if (o.getCompanyId() != null) {
            companyName = companyRepository.findById(o.getCompanyId()).map(c -> c.getName()).orElse(null);
        }
        boolean saved = savedOpportunityRepository.existsByUserIdAndOpportunityId(userId, o.getId());
        OpportunityApplication app = applicationOf(userId, o.getId());
        String status = o.effectiveStatus(LocalDateTime.now()).name();
        Long days = deadlineDays(o.getApplicationDeadline());
        return OpportunityDTO.card(o, companyName, status,
                req == null ? List.of() : req.getRequiredSkills(),
                req == null ? List.of() : req.getPreferredSkills(),
                days, saved, app != null, app == null ? null : app.getStatus().name(),
                eligibilityStatus, match);
    }

    private OpportunityApplication applicationOf(Long userId, Long opportunityId) {
        return applicationRepository.findByUserIdAndOpportunityId(userId, opportunityId).orElse(null);
    }

    private OpportunityRequirement requirementOf(Long opportunityId) {
        return requirementRepository.findByOpportunityId(opportunityId).orElse(null);
    }

    private static Long deadlineDays(LocalDateTime deadline) {
        if (deadline == null) return null;
        return java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), deadline.toLocalDate());
    }

    private static LocalDateTime deadlineOrMax(Opportunity o) {
        return o.getApplicationDeadline() == null
                ? LocalDateTime.of(9999, 12, 31, 23, 59) : o.getApplicationDeadline();
    }

    private record Scored(Opportunity opportunity, int match, String eligibilityStatus) {
    }

    static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    static Set<String> skills(String commaSeparated) {
        Set<String> set = new LinkedHashSet<>();
        for (String part : commaSeparated.split(",")) {
            String t = part.trim().toLowerCase(Locale.ROOT);
            if (!t.isEmpty()) set.add(t);
        }
        return set;
    }

    static List<String> normalizeList(List<String> values) {
        List<String> result = new ArrayList<>();
        if (values != null) {
            for (String v : values) {
                if (v != null && !v.isBlank()) result.add(v.toLowerCase(Locale.ROOT).trim());
            }
        }
        return result;
    }

    public String companyName(Long companyId) {
        return companyId == null ? null
                : companyRepository.findById(companyId).map(c -> c.getName()).orElse(null);
    }

    /**
     * Build saved-opportunity cards in bounded bulk queries. Preserve the
     * caller's saved ordering while avoiding one match/card query per item.
     */
    @Transactional(readOnly = true)
    public List<OpportunityDTO> cardsForSaved(Long userId, List<Opportunity> opportunities) {
        if (opportunities.isEmpty()) return List.of();
        List<Long> ids = opportunities.stream().map(Opportunity::getId).toList();
        Map<Long, OpportunityRequirement> requirements = requirementRepository.findByOpportunityIdIn(ids)
                .stream().collect(Collectors.toMap(OpportunityRequirement::getOpportunityId, Function.identity()));
        Map<Long, OpportunityMatchDTO> matchResults = matchService.matchAll(userId, opportunities, requirements);
        Map<Long, Integer> matches = new LinkedHashMap<>();
        Map<Long, String> eligibility = new LinkedHashMap<>();
        matchResults.forEach((id, result) -> {
            matches.put(id, result.overallMatch());
            eligibility.put(id, result.eligibilityStatus());
        });
        return toCards(userId, opportunities, matches, eligibility, requirements);
    }

    /** Personalized card for a single opportunity (saved list / details). */
    @Transactional(readOnly = true)
    public OpportunityDTO card(Long userId, Opportunity opportunity) {
        OpportunityMatchDTO match = matchService.match(userId, opportunity);
        return card(userId, opportunity, match);
    }

    /** Build a card from a match result already computed by the caller. */
    @Transactional(readOnly = true)
    public OpportunityDTO card(Long userId, Opportunity opportunity, OpportunityMatchDTO match) {
        return toCard(userId, opportunity, match.overallMatch(), match.eligibilityStatus());
    }

    static Opportunity.Type parseType(String value) {
        try {
            return Opportunity.Type.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    static Opportunity.ExperienceLevel parseExperience(String value) {
        try {
            return Opportunity.ExperienceLevel.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    static LocalDateTime parseDeadline(String value) {
        try {
            return LocalDateTime.parse(value);
        } catch (Exception ex) {
            try {
                return LocalDate.parse(value).atStartOfDay();
            } catch (Exception ignored) {
                return null;
            }
        }
    }
}
