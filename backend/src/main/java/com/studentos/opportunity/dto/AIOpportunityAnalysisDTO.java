package com.studentos.opportunity.dto;

import java.util.List;

/**
 * AI opportunity analysis (US-OPP-14). The factual skill data is injected
 * from the deterministic match computation; the AI only explains and
 * prioritizes. `mode` distinguishes AI output from the deterministic
 * fallback used when the AI provider is disabled.
 */
public record AIOpportunityAnalysisDTO(
        String mode,
        String summary,
        List<String> matchingSkills,
        List<String> missingSkills,
        List<String> resumeGaps,
        List<String> preparation,
        String priority,
        List<String> reasons) {
}
