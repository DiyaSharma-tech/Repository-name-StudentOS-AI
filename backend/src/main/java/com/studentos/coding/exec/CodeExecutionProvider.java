package com.studentos.coding.exec;

/**
 * Sandbox abstraction for running user code. User code must NEVER be executed
 * in-process: all providers run code in an external sandbox (Judge0 containers
 * or an OS-level subprocess with resource limits).
 */
public interface CodeExecutionProvider {

    boolean isAvailable();

    CodeExecutionResult execute(CodeExecutionRequest request);
}
