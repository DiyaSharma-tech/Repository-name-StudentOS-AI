package com.studentos.news.entity;

public enum NewsCategory {
    TECHNOLOGY,
    AI_ML,
    SOFTWARE_DEVELOPMENT,
    CYBERSECURITY,
    CLOUD_DEVOPS,
    DATA,
    STARTUPS,
    BUSINESS,
    CAREER,
    PLACEMENT,
    INTERNSHIP,
    EDUCATION,
    PROGRAMMING,
    ENGINEERING;

    public static NewsCategory fromString(String value) {
        if (value == null || value.isBlank()) {
            return TECHNOLOGY;
        }
        String norm = value.trim().toUpperCase().replace("-", "_").replace(" ", "_");
        for (NewsCategory category : values()) {
            if (category.name().equalsIgnoreCase(norm)) {
                return category;
            }
        }
        return TECHNOLOGY;
    }
}
