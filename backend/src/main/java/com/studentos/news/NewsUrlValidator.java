package com.studentos.news;

import com.studentos.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Locale;
import java.util.Set;

@Component
public class NewsUrlValidator {

    private static final Set<String> ALLOWED_SCHEMES = Set.of("http", "https");

    public String requireSafe(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return null;
        }
        String trimmed = rawUrl.trim();
        try {
            URI uri = URI.create(trimmed);
            String scheme = uri.getScheme();
            if (scheme == null || !ALLOWED_SCHEMES.contains(scheme.toLowerCase(Locale.ROOT))) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid URL scheme. Only http/https are allowed.");
            }
            if (uri.getHost() == null || uri.getHost().isBlank()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid URL: missing host.");
            }
            if (uri.getUserInfo() != null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid URL: embedded credentials are not allowed.");
            }
            if (uri.getPort() > 65535) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid URL: port is out of range.");
            }
            return trimmed;
        } catch (IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Malformed URL: " + ex.getMessage());
        }
    }
}
