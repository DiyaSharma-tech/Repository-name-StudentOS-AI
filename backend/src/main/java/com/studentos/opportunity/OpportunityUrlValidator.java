package com.studentos.opportunity;

import com.studentos.common.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Set;

/**
 * Server-side external URL validation (US-OPP-49/50/71/86). Only https:// is
 * allowed by default; javascript:/data:/file: and any other scheme are
 * rejected before a URL is stored, served or opened by the frontend.
 */
@Component
public class OpportunityUrlValidator {

    private final Set<String> allowedSchemes;

    public OpportunityUrlValidator(
            @Value("${studentos.opportunity.allowed-url-schemes:https}") String allowedSchemes) {
        this.allowedSchemes = Set.of(allowedSchemes.split(","));
    }

    /**
     * Returns the URL if valid, null if blank. Throws when the value is
     * present but uses a forbidden scheme.
     */
    public String validateOrNull(String url) {
        if (url == null || url.isBlank()) return null;
        String trimmed = url.trim();
        int colon = trimmed.indexOf(':');
        if (colon <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid application URL.");
        }
        String scheme = trimmed.substring(0, colon).toLowerCase(Locale.ROOT);
        if (!allowedSchemes.contains(scheme)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Only https:// application URLs are allowed.");
        }
        return trimmed;
    }

    /** Throws 400 if the stored URL is missing or unsafe (used at serve time). */
    public String requireSafe(String url) {
        String safe = validateOrNull(url);
        if (safe == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "This opportunity has no safe external application link.");
        }
        return safe;
    }
}
