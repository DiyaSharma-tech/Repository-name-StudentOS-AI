package com.studentos.dashboard.dto;

public record StudentSummaryDTO(
        Long id,
        String name,
        String email,
        String careerGoal,
        String dreamCompany,
        String college,
        String branch,
        Integer semester) {
}
