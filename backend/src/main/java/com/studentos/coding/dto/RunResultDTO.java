package com.studentos.coding.dto;

import java.util.List;

public record RunResultDTO(
        boolean accepted,
        String message,
        List<TestCaseResultDTO> cases) {
}
