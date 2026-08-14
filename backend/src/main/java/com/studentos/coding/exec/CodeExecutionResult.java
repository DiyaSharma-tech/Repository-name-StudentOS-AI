package com.studentos.coding.exec;

import com.studentos.coding.CodingSubmission;

/**
 * A single execution of one source program against one input.
 * The provider is responsible only for running the code inside a sandbox;
 * verdict mapping to test-case pass/fail is done by CodeExecutionService.
 */
public class CodeExecutionResult {

    private CodingSubmission.Status status;
    private String output;
    private String error;
    private Long executionTimeMs;
    private Integer memoryUsedKb;

    public static CodeExecutionResult success(String output, long executionTimeMs, Integer memoryUsedKb) {
        CodeExecutionResult r = new CodeExecutionResult();
        r.status = CodingSubmission.Status.ACCEPTED;
        r.output = output;
        r.executionTimeMs = executionTimeMs;
        r.memoryUsedKb = memoryUsedKb;
        return r;
    }

    public static CodeExecutionResult failure(CodingSubmission.Status status, String error) {
        CodeExecutionResult r = new CodeExecutionResult();
        r.status = status;
        r.error = error;
        return r;
    }

    public CodingSubmission.Status getStatus() { return status; }
    public void setStatus(CodingSubmission.Status status) { this.status = status; }
    public String getOutput() { return output; }
    public void setOutput(String output) { this.output = output; }
    public String getError() { return error; }
    public void setError(String error) { this.error = error; }
    public Long getExecutionTimeMs() { return executionTimeMs; }
    public void setExecutionTimeMs(Long executionTimeMs) { this.executionTimeMs = executionTimeMs; }
    public Integer getMemoryUsedKb() { return memoryUsedKb; }
    public void setMemoryUsedKb(Integer memoryUsedKb) { this.memoryUsedKb = memoryUsedKb; }
}
