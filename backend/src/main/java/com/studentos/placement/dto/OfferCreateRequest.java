package com.studentos.placement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Create an offer for a selected candidate (authorized workflow).
 */
public record OfferCreateRequest(
        @NotBlank(message = "role is required")
        @Size(max = 200, message = "role must be at most 200 characters")
        String role,

        BigDecimal salary,

        @Size(max = 200, message = "location must be at most 200 characters")
        String location,

        LocalDate offerDate,

        LocalDate joiningDate) {
}
