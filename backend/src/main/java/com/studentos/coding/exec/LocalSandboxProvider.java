package com.studentos.coding.exec;

import com.studentos.coding.CodingSubmission;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * DEV sandbox: runs user code as OS subprocesses (never in-process) with a
 * hard wall-clock time limit, bounded output, and JVM heap cap for Java.
 * Subprocesses cannot crash the API process. Production deployments should
 * use the Judge0 provider instead (see Judge0Provider).
 */
@Component
public class LocalSandboxProvider implements CodeExecutionProvider {

    private static final Logger log = LoggerFactory.getLogger(LocalSandboxProvider.class);
    private static final int MAX_OUTPUT_BYTES = 1_048_576; // 1 MB
    private static final long COMPILE_TIMEOUT_MS = 30_000;
    private static final long RUN_GRACE_MS = 1_500;

    private final String javaBin;
    private final String javacBin;
    private final String pythonBin;
    private final String nodeBin;

    public LocalSandboxProvider(@Value("${studentos.ai.coding.local.java-bin:java}") String javaBin,
                                @Value("${studentos.ai.coding.local.javac-bin:javac}") String javacBin,
                                @Value("${studentos.ai.coding.local.python-bin:python}") String pythonBin,
                                @Value("${studentos.ai.coding.local.node-bin:node}") String nodeBin) {
        this.javaBin = javaBin;
        this.javacBin = javacBin;
        this.pythonBin = pythonBin;
        this.nodeBin = nodeBin;
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public CodeExecutionResult execute(CodeExecutionRequest request) {
        String language = request.getLanguage() == null ? "" : request.getLanguage().toLowerCase();
        Path workDir = null;
        try {
            workDir = Files.createTempDirectory("studentos-exec-");
            switch (language) {
                case "java" -> {
                    return runJava(request, workDir);
                }
                case "python" -> {
                    return runScript(request, workDir, "main.py", List.of(pythonBin, "main.py"));
                }
                case "javascript" -> {
                    return runScript(request, workDir, "main.js", List.of(nodeBin, "main.js"));
                }
                default -> {
                    return CodeExecutionResult.failure(CodingSubmission.Status.SYSTEM_ERROR,
                            "Unsupported language for execution: " + request.getLanguage());
                }
            }
        } catch (IOException e) {
            log.warn("sandbox io failure", e);
            return CodeExecutionResult.failure(CodingSubmission.Status.SYSTEM_ERROR, "Sandbox IO failure: " + e.getMessage());
        } finally {
            if (workDir != null) {
                deleteRecursively(workDir);
            }
        }
    }

    private CodeExecutionResult runJava(CodeExecutionRequest request, Path workDir) throws IOException {
        Path source = workDir.resolve("Main.java");
        Files.writeString(source, request.getSourceCode(), StandardCharsets.UTF_8);

        Process compile = new ProcessBuilder(javacBin, "-encoding", "UTF-8", "Main.java")
                .directory(workDir.toFile())
                .redirectErrorStream(true)
                .start();
        String compileOutput = drainAndWait(compile, COMPILE_TIMEOUT_MS);
        if (compile.exitValue() != 0) {
            return CodeExecutionResult.failure(CodingSubmission.Status.COMPILATION_ERROR,
                    truncate(compileOutput, 4096));
        }

        long memoryKb = Math.max(16, request.getMemoryLimitKb() / 1024);
        List<String> cmd = new ArrayList<>(List.of(
                javaBin, "-Xmx" + memoryKb + "m", "-Xss64m", "-Dfile.encoding=UTF-8", "-cp", ".", "Main"));
        return runProcess(cmd, request, workDir);
    }

    private CodeExecutionResult runScript(CodeExecutionRequest request, Path workDir, String fileName,
                                          List<String> command) throws IOException {
        Path source = workDir.resolve(fileName);
        Files.writeString(source, request.getSourceCode(), StandardCharsets.UTF_8);
        return runProcess(command, request, workDir);
    }

    private CodeExecutionResult runProcess(List<String> command, CodeExecutionRequest request, Path workDir)
            throws IOException {
        ProcessBuilder pb = new ProcessBuilder(command).directory(workDir.toFile());
        Process process = pb.start();

        try (var stdin = process.getOutputStream()) {
            stdin.write(request.getInput().getBytes(StandardCharsets.UTF_8));
        }

        String stdout = readBounded(process.getInputStream());
        String stderr = readBounded(process.getErrorStream());

        long startedAt = System.nanoTime();
        boolean finished;
        try {
            finished = process.waitFor(request.getTimeLimitMs() + RUN_GRACE_MS, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            process.destroyForcibly();
            return CodeExecutionResult.failure(CodingSubmission.Status.SYSTEM_ERROR, "Interrupted while running code");
        }
        long elapsedMs = (System.nanoTime() - startedAt) / 1_000_000;

        if (!finished) {
            process.destroyForcibly();
            return CodeExecutionResult.failure(CodingSubmission.Status.TIME_LIMIT,
                    "Execution exceeded the " + request.getTimeLimitMs() + "ms time limit.");
        }

        if (stderr != null && stderr.contains("OutOfMemoryError")) {
            return CodeExecutionResult.failure(CodingSubmission.Status.MEMORY_LIMIT,
                    "Execution exceeded the memory limit.");
        }

        if (process.exitValue() != 0) {
            String detail = truncate(stderr == null ? "" : stderr, 4096);
            return CodeExecutionResult.failure(CodingSubmission.Status.RUNTIME_ERROR,
                    detail.isEmpty() ? "Process exited with code " + process.exitValue() : detail);
        }

        return CodeExecutionResult.success(stdout == null ? "" : stdout, elapsedMs, null);
    }

    private String drainAndWait(Process process, long timeoutMs) throws IOException {
        String out = readBounded(process.getInputStream());
        try {
            if (!process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)) {
                process.destroyForcibly();
                return "Compilation timed out.";
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            process.destroyForcibly();
            return "Compilation interrupted.";
        }
        return out;
    }

    private static String readBounded(InputStream is) throws IOException {
        if (is == null) return "";
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        int kept = 0;
        while ((n = is.read(buf)) != -1) {
            if (kept + n <= MAX_OUTPUT_BYTES) {
                bos.write(buf, 0, n);
                kept += n;
            }
        }
        return bos.toString(StandardCharsets.UTF_8);
    }

    private static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max) + "...(truncated)";
    }

    private static void deleteRecursively(Path dir) {
        try (var stream = Files.walk(dir)) {
            stream.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) {
                    // best effort
                }
            });
        } catch (IOException ignored) {
            // best effort
        }
    }
}
