package com.studentos.notification;

public enum NotificationType {
    APPLICATION,
    OPPORTUNITY,
    NEWS,
    COMMUNITY,
    AI,
    RECOMMENDATION,
    SECURITY,
    PROFILE,
    CAREER,
    INTERVIEW,
    CODING,
    LEARNING,
    ACHIEVEMENT,
    RESUME,
    PROJECT,
    ROADMAP,
    SYSTEM,
    ADMIN,
    MODERATION;

    public boolean isSecurityOrSystem() {
        return this == SECURITY || this == SYSTEM || this == ADMIN;
    }
}
