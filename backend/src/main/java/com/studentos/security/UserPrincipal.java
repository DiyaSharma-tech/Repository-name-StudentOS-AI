package com.studentos.security;

public record UserPrincipal(Long id, String name, String email, String role) {
}