package com.studentos.resume.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class JobMatchRequest {

    @NotBlank(message = "Job description is required")
    @Size(max = 50000, message = "Job description must be at most 50000 characters")
    private String jobDescription;

    public String getJobDescription() { return jobDescription; }
    public void setJobDescription(String jobDescription) { this.jobDescription = jobDescription; }
}
