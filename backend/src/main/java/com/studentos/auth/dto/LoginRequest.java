package com.studentos.auth.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;

@JsonIgnoreProperties(ignoreUnknown = true)
public record LoginRequest(
        String email,
        String phone,
        String identifier,
        @NotBlank(message = "Password is required")
        String password
) {
    public LoginRequest(String email, String identifier, String password) {
        this(email, null, identifier, password);
    }

    public LoginRequest(String identifier, String password) {
        this(null, null, identifier, password);
    }

    public String resolveIdentifier() {
        if (identifier != null && !identifier.isBlank()) {
            return identifier.trim();
        }
        if (phone != null && !phone.isBlank()) {
            return phone.trim();
        }
        if (email != null && !email.isBlank()) {
            return email.trim();
        }
        return "";
    }
}