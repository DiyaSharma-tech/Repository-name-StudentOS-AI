package com.studentos.placement.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Offer lifecycle update (authorized workflow).
 */
public record OfferStatusRequest(
        @NotBlank(message = "status is required")
        String status) {
}
