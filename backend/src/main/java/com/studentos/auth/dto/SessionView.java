package com.studentos.auth.dto;

import java.time.LocalDateTime;

public record SessionView(
        Long id,
        LocalDateTime createdAt,
        LocalDateTime expiresAt,
        boolean isCurrent
) {}
