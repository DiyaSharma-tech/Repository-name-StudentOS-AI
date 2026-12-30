package com.studentos.opportunity;

import com.studentos.common.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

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
        this.allowedSchemes = Arrays.stream(allowedSchemes.split(","))
                .map(value -> value.trim().toLowerCase(Locale.ROOT))
                .filter(value -> !value.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Returns the URL if valid, null if blank. Throws when the value is
     * present but uses a forbidden scheme.
     */
    public String validateOrNull(String url) {
        if (url == null || url.isBlank()) return null;
        String trimmed = url.trim();
        try {
            URI uri = URI.create(trimmed);
            String scheme = uri.getScheme();
            if (scheme == null || !allowedSchemes.contains(scheme.toLowerCase(Locale.ROOT))) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Only configured HTTP/HTTPS application URLs are allowed.");
            }
            if (uri.getHost() == null || uri.getHost().isBlank()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid application URL: missing host.");
            }
            if (uri.getUserInfo() != null) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Invalid application URL: embedded credentials are not allowed.");
            }
            if (uri.getPort() > 65535) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid application URL: port is out of range.");
            }
            return trimmed;
        } catch (IllegalArgumentException ex) {
            if (ex instanceof ApiException apiException) throw apiException;
            throw new ApiException(HttpStatus.BAD_REQUEST, "Malformed application URL.");
        }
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
