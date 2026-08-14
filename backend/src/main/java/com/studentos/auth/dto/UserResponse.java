package com.studentos.auth.dto;

public record UserResponse(
        Long id,
        String name,
        String email,
        String phone,
        String role,
        boolean emailVerified,
        boolean phoneVerified
) {}