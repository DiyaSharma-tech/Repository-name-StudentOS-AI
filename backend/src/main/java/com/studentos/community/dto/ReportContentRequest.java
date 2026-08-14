package com.studentos.community.dto;

import com.studentos.community.entity.Report;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReportContentRequest(
        @NotNull(message = "Target type is required")
        Report.TargetType targetType,

        @NotNull(message = "Target ID is required")
        Long targetId,

        @NotBlank(message = "Report reason is required")
        @Size(max = 1000, message = "Reason cannot exceed 1000 characters")
        String reason
) {}
