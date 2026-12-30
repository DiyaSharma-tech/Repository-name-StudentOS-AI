package com.studentos.opportunity.controller;

import com.studentos.common.ApiResponse;
import com.studentos.common.ResourceNotFoundException;
import com.studentos.opportunity.OpportunityActivityService;
import com.studentos.opportunity.OpportunityAnalysisService;
import com.studentos.opportunity.OpportunityApplicationService;
import com.studentos.opportunity.OpportunityEligibilityService;
import com.studentos.opportunity.OpportunityMatchService;
import com.studentos.opportunity.OpportunityRateLimiter;
import com.studentos.opportunity.OpportunityRecommendationService;
import com.studentos.opportunity.OpportunitySearchService;
import com.studentos.opportunity.OpportunityUrlValidator;
import com.studentos.opportunity.dto.AIOpportunityAnalysisDTO;
import com.studentos.opportunity.dto.OpportunityApplicationDTO;
import com.studentos.opportunity.dto.OpportunityDetailDTO;
import com.studentos.opportunity.dto.OpportunityDTO;
import com.studentos.opportunity.dto.OpportunityEligibilityDTO;
import com.studentos.opportunity.dto.OpportunityFilterDTO;
import com.studentos.opportunity.dto.OpportunityMatchDTO;
import com.studentos.opportunity.dto.RecommendationDTO;
import com.studentos.opportunity.entity.Opportunity;
import com.studentos.opportunity.entity.OpportunityActivity;
import com.studentos.opportunity.repository.OpportunityRepository;
import com.studentos.opportunity.repository.SavedOpportunityRepository;
import com.studentos.security.UserPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

/**
 * Opportunities marketplace API (Part 11). Every endpoint resolves the
 * student from the JWT (UserPrincipal.id) - the browser never sends a
 * userId. All personalized records are scoped to that id.
 */
@RestController
@RequestMapping("/api/opportunities")
public class OpportunityController {

    private final OpportunityRepository opportunityRepository;
    private final SavedOpportunityRepository savedOpportunityRepository;
    private final OpportunitySearchService searchService;
    private final OpportunityMatchService matchService;
    private final OpportunityEligibilityService eligibilityService;
    private final OpportunityRecommendationService recommendationService;
    private final OpportunityApplicationService applicationService;
    private final OpportunityActivityService activityService;
    private final OpportunityAnalysisService analysisService;
    private final OpportunityUrlValidator urlValidator;
    private final OpportunityRateLimiter rateLimiter;

    public OpportunityController(OpportunityRepository opportunityRepository,
                                 SavedOpportunityRepository savedOpportunityRepository,
                                 OpportunitySearchService searchService,
                                 OpportunityMatchService matchService,
                                 OpportunityEligibilityService eligibilityService,
                                 OpportunityRecommendationService recommendationService,
                                 OpportunityApplicationService applicationService,
                                 OpportunityActivityService activityService,
                                 OpportunityAnalysisService analysisService,
                                 OpportunityUrlValidator urlValidator,
                                 OpportunityRateLimiter rateLimiter) {
        this.opportunityRepository = opportunityRepository;
        this.savedOpportunityRepository = savedOpportunityRepository;
        this.searchService = searchService;
        this.matchService = matchService;
        this.eligibilityService = eligibilityService;
        this.recommendationService = recommendationService;
        this.applicationService = applicationService;
        this.activityService = activityService;
        this.analysisService = analysisService;
        this.urlValidator = urlValidator;
        this.rateLimiter = rateLimiter;
    }

    // ------------------------------------------------------------------
    // Listing, search, filtering, sorting, pagination (US-OPP-02..05)
    // ------------------------------------------------------------------

    @GetMapping
    public ApiResponse<Page<OpportunityDTO>> list(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) Boolean remote,
            @RequestParam(required = false) String company,
            @RequestParam(required = false) String experienceLevel,
            @RequestParam(required = false) String skills,
            @RequestParam(required = false) BigDecimal salaryMin,
            @RequestParam(required = false) BigDecimal salaryMax,
            @RequestParam(required = false) String deadlineBefore,
            @RequestParam(required = false) String deadlineAfter,
            @RequestParam(required = false) Boolean eligible,
            @RequestParam(required = false) Boolean saved,
            @RequestParam(defaultValue = "RELEVANCE") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        int cappedSize = Math.min(Math.max(size, 1), 50); // maximum page size: 50
        OpportunityFilterDTO filter = new OpportunityFilterDTO(search, keyword, type, role,
                location, remote, company, experienceLevel, skills, salaryMin, salaryMax,
                deadlineBefore, deadlineAfter, eligible, saved, sort, page, cappedSize);
        return ApiResponse.success(searchService.search(principal.id(), filter));
    }

    @GetMapping("/recommended")
    public ApiResponse<List<RecommendationDTO>> recommended(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Integer limit) {
        rateLimiter.check(principal.id(), "recommended");
        return ApiResponse.success(recommendationService.recommend(principal.id(), limit));
    }

    @GetMapping("/{opportunityId}/similar")
    public ApiResponse<List<OpportunityDTO>> similar(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long opportunityId,
            @RequestParam(defaultValue = "6") int limit) {
        return ApiResponse.success(recommendationService.similar(
                principal.id(), opportunityId, Math.min(Math.max(limit, 1), 12)));
    }

    // ------------------------------------------------------------------
    // Details + deterministic match/eligibility (US-OPP-06/07/08/09/10)
    // ------------------------------------------------------------------

    @GetMapping("/{opportunityId}")
    public ApiResponse<OpportunityDetailDTO> detail(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long opportunityId) {
        Opportunity opportunity = opportunityRepository.findById(opportunityId)
                .orElseThrow(() -> new ResourceNotFoundException("Opportunity not found"));
        activityService.record(principal.id(), opportunityId, OpportunityActivity.ActivityType.VIEWED);
        OpportunityMatchDTO match = matchService.match(principal.id(), opportunity);
        OpportunityDTO card = searchService.card(principal.id(), opportunity, match);
        OpportunityEligibilityDTO eligibility = eligibilityService.check(principal.id(), opportunity);
        String applicationUrl = opportunity.getApplicationUrl();
        if (applicationUrl != null) {
            try {
                applicationUrl = urlValidator.validateOrNull(applicationUrl);
            } catch (RuntimeException ex) {
                applicationUrl = null; // never serve an unsafe stored URL
            }
        }
        return ApiResponse.success(new OpportunityDetailDTO(card, opportunity.getDescription(),
                applicationUrl, eligibility, match));
    }

    @GetMapping("/{opportunityId}/match")
    public ApiResponse<OpportunityMatchDTO> match(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long opportunityId) {
        Opportunity opportunity = opportunityRepository.findById(opportunityId)
                .orElseThrow(() -> new ResourceNotFoundException("Opportunity not found"));
        return ApiResponse.success(matchService.match(principal.id(), opportunity));
    }

    @PostMapping("/{opportunityId}/match")
    public ApiResponse<OpportunityMatchDTO> matchPost(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long opportunityId) {
        return match(principal, opportunityId);
    }

    @GetMapping("/{opportunityId}/eligibility")
    public ApiResponse<OpportunityEligibilityDTO> eligibility(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long opportunityId) {
        Opportunity opportunity = opportunityRepository.findById(opportunityId)
                .orElseThrow(() -> new ResourceNotFoundException("Opportunity not found"));
        return ApiResponse.success(eligibilityService.check(principal.id(), opportunity));
    }

    // ------------------------------------------------------------------
    // Saved opportunities (US-OPP-11/28)
    // ------------------------------------------------------------------

    @PostMapping("/{opportunityId}/save")
    public ApiResponse<Void> save(@AuthenticationPrincipal UserPrincipal principal,
                                  @PathVariable Long opportunityId) {
        requireOpportunity(opportunityId);
        if (savedOpportunityRepository.existsByUserIdAndOpportunityId(principal.id(), opportunityId)) {
            return ApiResponse.successMessage("Already saved.");
        }
        var saved = new com.studentos.opportunity.entity.SavedOpportunity();
        saved.setUserId(principal.id());
        saved.setOpportunityId(opportunityId);
        savedOpportunityRepository.save(saved);
        activityService.record(principal.id(), opportunityId, OpportunityActivity.ActivityType.SAVED);
        return ApiResponse.successMessage("Opportunity saved.");
    }

    @DeleteMapping("/{opportunityId}/save")
    public ApiResponse<Void> unsave(@AuthenticationPrincipal UserPrincipal principal,
                                    @PathVariable Long opportunityId) {
        savedOpportunityRepository.deleteByUserIdAndOpportunityId(principal.id(), opportunityId);
        return ApiResponse.successMessage("Removed from saved.");
    }

    @GetMapping("/saved")
    public ApiResponse<List<OpportunityDTO>> saved(
            @AuthenticationPrincipal UserPrincipal principal) {
        List<com.studentos.opportunity.entity.SavedOpportunity> saved =
                savedOpportunityRepository.findByUserIdOrderBySavedAtDesc(principal.id());
        List<Long> opportunityIds = saved.stream()
                .map(com.studentos.opportunity.entity.SavedOpportunity::getOpportunityId)
                .distinct().toList();
        java.util.Map<Long, Opportunity> opportunities = opportunityRepository.findAllById(opportunityIds)
                .stream()
                .filter(o -> o.getStatus() != Opportunity.Status.DRAFT)
                .collect(java.util.stream.Collectors.toMap(Opportunity::getId, o -> o));
        List<Opportunity> ordered = saved.stream()
                .map(item -> opportunities.get(item.getOpportunityId()))
                .filter(java.util.Objects::nonNull)
                .toList();
        return ApiResponse.success(searchService.cardsForSaved(principal.id(), ordered));
    }

    // ------------------------------------------------------------------
    // Applications (US-OPP-12/17/30/31/32)
    // ------------------------------------------------------------------

    @PostMapping("/{opportunityId}/apply")
    public ApiResponse<OpportunityApplicationService.ApplyResult> apply(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long opportunityId,
            @RequestBody(required = false) OpportunityApplicationService.ApplyRequest request) {
        return ApiResponse.success(applicationService.apply(principal.id(), opportunityId, request));
    }

    @PostMapping("/applications/{applicationId}/confirm")
    public ApiResponse<OpportunityApplicationDTO> confirm(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long applicationId,
            @RequestBody ConfirmRequest request) {
        return ApiResponse.success(applicationService.confirm(
                principal.id(), applicationId, request.applied()));
    }

    @PostMapping("/applications/{applicationId}/withdraw")
    public ApiResponse<OpportunityApplicationDTO> withdraw(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long applicationId) {
        return ApiResponse.success(applicationService.withdraw(principal.id(), applicationId));
    }

    @GetMapping("/applications")
    public ApiResponse<List<OpportunityApplicationDTO>> applications(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(applicationService.listFor(principal.id()));
    }

    @GetMapping("/applications/{applicationId}")
    public ApiResponse<OpportunityApplicationDTO> applicationDetail(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long applicationId) {
        return ApiResponse.success(applicationService.detailFor(principal.id(), applicationId));
    }

    @GetMapping("/applications/{applicationId}/history")
    public ApiResponse<List<OpportunityApplicationDTO.HistoryEntry>> applicationHistory(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long applicationId) {
        return ApiResponse.success(applicationService.historyFor(principal.id(), applicationId, principal));
    }

    // ------------------------------------------------------------------
    // AI analysis & explanation (US-OPP-14)
    // ------------------------------------------------------------------

    @PostMapping("/{opportunityId}/analyze")
    public ApiResponse<AIOpportunityAnalysisDTO> analyze(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long opportunityId) {
        return ApiResponse.success(analysisService.analyze(principal.id(), opportunityId));
    }

    @PostMapping("/{opportunityId}/explain")
    public ApiResponse<AIOpportunityAnalysisDTO> explain(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long opportunityId) {
        return ApiResponse.success(analysisService.analyze(principal.id(), opportunityId));
    }

    private void requireOpportunity(Long opportunityId) {
        opportunityRepository.findById(opportunityId)
                .orElseThrow(() -> new ResourceNotFoundException("Opportunity not found"));
    }

    public record ConfirmRequest(boolean applied) {
    }
}
