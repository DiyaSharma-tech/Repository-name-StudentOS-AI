package com.studentos.coding.exec;

public class CodeExecutionRequest {

    private final String language;
    private final String sourceCode;
    private final String input;
    private final int timeLimitMs;
    private final int memoryLimitKb;

    public CodeExecutionRequest(String language, String sourceCode, String input, int timeLimitMs, int memoryLimitKb) {
        this.language = language;
        this.sourceCode = sourceCode;
        this.input = input;
        this.timeLimitMs = timeLimitMs;
        this.memoryLimitKb = memoryLimitKb;
    }

    public String getLanguage() { return language; }
    public String getSourceCode() { return sourceCode; }
    public String getInput() { return input; }
    public int getTimeLimitMs() { return timeLimitMs; }
    public int getMemoryLimitKb() { return memoryLimitKb; }
}
