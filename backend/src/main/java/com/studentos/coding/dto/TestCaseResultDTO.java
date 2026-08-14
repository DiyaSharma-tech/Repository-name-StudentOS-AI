package com.studentos.coding.dto;

public record TestCaseResultDTO(
        boolean passed,
        String status,
        String input,
        String expectedOutput,
        String actualOutput,
        String error) {
}
