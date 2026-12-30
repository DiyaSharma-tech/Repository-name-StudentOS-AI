package com.studentos.coding.exec;

import com.studentos.common.ApiException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;

class CodeExecutionServiceTest {

    private final CodeExecutionService service = new CodeExecutionService(List.of());

    @Test
    void rejectsMissingInputList() {
        assertThrows(ApiException.class, () -> service.runTestCases(request(), null, List.of("expected")));
    }

    @Test
    void rejectsMissingExpectedOutputList() {
        assertThrows(ApiException.class, () -> service.runTestCases(request(), List.of("input"), null));
    }

    @Test
    void rejectsMismatchedTestCasePairsBeforeExecuting() {
        assertThrows(ApiException.class,
                () -> service.runTestCases(request(), List.of("one", "two"), List.of("expected")));
    }

    @Test
    void rejectsEmptyTestCaseSetInsteadOfReportingFalseSuccess() {
        assertThrows(ApiException.class, () -> service.runTestCases(request(), List.of(), List.of()));
    }

    private CodeExecutionRequest request() {
        return new CodeExecutionRequest("java", "class Main {}", "", 1000, 65536);
    }
}
