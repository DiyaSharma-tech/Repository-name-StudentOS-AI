package com.studentos.coding;

import com.studentos.achievement.AchievementRepository;
import com.studentos.achievement.AchievementService;
import com.studentos.achievement.UserAchievement;
import com.studentos.achievement.UserAchievementRepository;
import com.studentos.activity.ActivityService;
import com.studentos.auth.User;
import com.studentos.auth.UserRepository;
import com.studentos.coding.dto.AchievementDTO;
import com.studentos.coding.dto.ActivityDayDTO;
import com.studentos.coding.dto.CodingArenaProgressDTO;
import com.studentos.coding.dto.LanguageDTO;
import com.studentos.coding.dto.LeaderboardDTO;
import com.studentos.coding.dto.PageResponse;
import com.studentos.coding.dto.ProblemDetailDTO;
import com.studentos.coding.dto.ProblemSummaryDTO;
import com.studentos.coding.dto.RecommendationDTO;
import com.studentos.coding.dto.RunRequestDTO;
import com.studentos.coding.dto.RunResultDTO;
import com.studentos.coding.dto.SubmissionDTO;
import com.studentos.coding.dto.SubmitResultDTO;
import com.studentos.coding.dto.TestCaseResultDTO;
import com.studentos.coding.dto.TopicProgressDTO;
import com.studentos.coding.exec.CodeExecutionRequest;
import com.studentos.coding.exec.CodeExecutionService;
import com.studentos.common.ApiException;
import com.studentos.notification.EventNotificationService;
import com.studentos.xp.XpService;
import com.studentos.xp.XpTransactionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.studentos.ai.provider.AIProvider;
import com.studentos.coding.dto.AICodingAssistRequestDTO;
import com.studentos.coding.dto.AICodingAssistResponseDTO;
import org.springframework.beans.factory.annotation.Autowired;

@Service
public class CodingService {

    private static final int XP_PER_LEVEL = 250;
    private static final int MAX_PAGE_SIZE = 50;
    private static final int ACTIVITY_WINDOW_DAYS = 60;

    private final CodingProblemRepository problemRepository;
    private final CodingTestCaseRepository testCaseRepository;
    private final CodingLanguageRepository languageRepository;
    private final CodingSubmissionRepository submissionRepository;
    private final UserCodingProgressRepository userCodingProgressRepository;
    private final CodingTopicProgressRepository topicProgressRepository;
    private final CodingActivityDayRepository activityDayRepository;
    private final CodingProgressRepository codingProgressRepository;
    private final XpService xpService;
    private final XpTransactionRepository xpTransactionRepository;
    private final ActivityService activityService;
    private final AchievementService achievementService;
    private final AchievementRepository achievementRepository;
    private final UserAchievementRepository userAchievementRepository;
    private final UserRepository userRepository;
    private final CodeExecutionService executionService;
    private final AIProvider aiProvider;
    private final EventNotificationService eventNotificationService;

    @Autowired
    public CodingService(CodingProblemRepository problemRepository,
                         CodingTestCaseRepository testCaseRepository,
                         CodingLanguageRepository languageRepository,
                         CodingSubmissionRepository submissionRepository,
                         UserCodingProgressRepository userCodingProgressRepository,
                         CodingTopicProgressRepository topicProgressRepository,
                         CodingActivityDayRepository activityDayRepository,
                         CodingProgressRepository codingProgressRepository,
                         XpService xpService,
                         XpTransactionRepository xpTransactionRepository,
                         ActivityService activityService,
                         AchievementService achievementService,
                         AchievementRepository achievementRepository,
                         UserAchievementRepository userAchievementRepository,
                         UserRepository userRepository,
                         CodeExecutionService executionService,
                         EventNotificationService eventNotificationService,
                         @Autowired(required = false) AIProvider aiProvider) {
        this.problemRepository = problemRepository;
        this.testCaseRepository = testCaseRepository;
        this.languageRepository = languageRepository;
        this.submissionRepository = submissionRepository;
        this.userCodingProgressRepository = userCodingProgressRepository;
        this.topicProgressRepository = topicProgressRepository;
        this.activityDayRepository = activityDayRepository;
        this.codingProgressRepository = codingProgressRepository;
        this.xpService = xpService;
        this.xpTransactionRepository = xpTransactionRepository;
        this.activityService = activityService;
        this.achievementService = achievementService;
        this.achievementRepository = achievementRepository;
        this.userAchievementRepository = userAchievementRepository;
        this.userRepository = userRepository;
        this.executionService = executionService;
        this.eventNotificationService = eventNotificationService;
        this.aiProvider = aiProvider;
    }

    public CodingService(CodingProblemRepository problemRepository,
                         CodingTestCaseRepository testCaseRepository,
                         CodingLanguageRepository languageRepository,
                         CodingSubmissionRepository submissionRepository,
                         UserCodingProgressRepository userCodingProgressRepository,
                         CodingTopicProgressRepository topicProgressRepository,
                         CodingActivityDayRepository activityDayRepository,
                         CodingProgressRepository codingProgressRepository,
                         XpService xpService,
                         XpTransactionRepository xpTransactionRepository,
                         ActivityService activityService,
                         AchievementService achievementService,
                         AchievementRepository achievementRepository,
                         UserAchievementRepository userAchievementRepository,
                         UserRepository userRepository,
                         CodeExecutionService executionService,
                         EventNotificationService eventNotificationService) {
        this(problemRepository, testCaseRepository, languageRepository, submissionRepository,
                userCodingProgressRepository, topicProgressRepository, activityDayRepository,
                codingProgressRepository, xpService, xpTransactionRepository, activityService,
                achievementService, achievementRepository, userAchievementRepository, userRepository,
                executionService, eventNotificationService, null);
    }

    // ------------------------------------------------------------------
    // Problems
    // ------------------------------------------------------------------

    public PageResponse<ProblemSummaryDTO> listProblems(Long userId, int page, int size,
                                                        String difficulty, String topic, String search) {
        int pageIndex = Math.max(0, page - 1);
        int pageSize = Math.min(Math.max(1, size), MAX_PAGE_SIZE);
        CodingProblem.Difficulty diff = parseDifficulty(difficulty);
        CodingProblem.Topic top = parseTopic(topic);
        String query = (search == null || search.isBlank()) ? null : search.trim();

        Page<CodingProblem> result = problemRepository.search(diff, top, query, PageRequest.of(pageIndex, pageSize));
        Set<Long> solvedIds = solvedProblemIds(userId);

        List<ProblemSummaryDTO> items = result.getContent().stream()
                .map(p -> new ProblemSummaryDTO(p.getId(), p.getSlug(), p.getTitle(),
                        p.getDifficulty().name(), p.getTopic().name(), p.getXpReward(),
                        solvedIds.contains(p.getId())))
                .toList();
        return new PageResponse<>(items, result.getNumber() + 1, result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    public ProblemDetailDTO getProblem(Long userId, Long problemId) {
        CodingProblem problem = findActiveProblem(problemId);
        UserCodingProgress progress = userCodingProgressRepository.findByUserIdAndProblemId(userId, problemId)
                .orElse(null);

        List<LanguageDTO> languages = languageRepository.findByActiveTrueOrderByIdAsc().stream()
                .map(lang -> new LanguageDTO(lang.getId(), lang.getName(), lang.getDisplayName(),
                        lang.getVersion(), starterCodeFor(problem, lang)))
                .toList();

        return new ProblemDetailDTO(problem.getId(), problem.getSlug(), problem.getTitle(),
                problem.getDescription(), problem.getDifficulty().name(), problem.getTopic().name(),
                problem.getXpReward(), problem.getTimeLimitMs(), problem.getMemoryLimitKb(),
                problem.getSampleInput(), problem.getSampleOutput(),
                progress != null && progress.isSolved(),
                progress == null ? 0 : progress.getAttempts(),
                languages);
    }

    // ------------------------------------------------------------------
    // Run (sample/public tests only, never persisted)
    // ------------------------------------------------------------------

    public RunResultDTO run(Long userId, Long problemId, RunRequestDTO request) {
        CodingProblem problem = findActiveProblem(problemId);
        CodingLanguage language = findActiveLanguage(request.languageId());
        executionService.validateSource(request.sourceCode());
        executionService.checkRateLimit(userId, "run", CodeExecutionService.RUNS_PER_MINUTE);

        boolean isCustom = request.customInput() != null && !request.customInput().isBlank();
        List<String> inputs;
        List<String> expected;

        if (isCustom) {
            inputs = List.of(request.customInput());
            expected = List.of("");
        } else {
            List<CodingTestCase> publicCases = testCaseRepository
                    .findByProblemIdAndHiddenFalseOrderByDisplayOrderAsc(problemId);
            inputs = publicCases.stream().map(CodingTestCase::getInput).toList();
            expected = publicCases.stream().map(CodingTestCase::getExpectedOutput).toList();
        }

        CodeExecutionRequest base = new CodeExecutionRequest(language.getName(), request.sourceCode(),
                "", problem.getTimeLimitMs(), problem.getMemoryLimitKb());
        CodeExecutionService.ExecutionSummary summary = executionService.runTestCases(base, inputs, expected);

        List<TestCaseResultDTO> cases = new ArrayList<>();
        for (int i = 0; i < summary.outcomes().size(); i++) {
            CodeExecutionService.CaseOutcome outcome = summary.outcomes().get(i);
            cases.add(new TestCaseResultDTO(outcome.passed(), outcome.status().name(),
                    inputs.get(i), expected.get(i), outcome.actualOutput(), outcome.error()));
        }

        boolean accepted = summary.status() == CodingSubmission.Status.ACCEPTED;
        String message;
        if (isCustom) {
            message = accepted
                    ? "Custom test case execution completed."
                    : "Custom execution status: " + summary.status();
        } else {
            message = accepted
                    ? "All " + summary.passed() + " sample test" + (summary.passed() == 1 ? "" : "s") + " passed."
                    : summary.passed() + "/" + inputs.size() + " sample test" + (inputs.size() == 1 ? "" : "s")
                    + " passed. Fix the failures and try again.";
        }
        return new RunResultDTO(accepted, message, cases);
    }

    public AICodingAssistResponseDTO aiAssist(Long userId, Long problemId, AICodingAssistRequestDTO request) {
        CodingProblem problem = findActiveProblem(problemId);
        executionService.checkRateLimit(userId, "ai-assist", 15);

        String action = (request.action() == null || request.action().isBlank()) ? "HINT" : request.action().trim().toUpperCase();
        String source = request.sourceCode() != null ? request.sourceCode() : "";
        String errorOutput = request.errorOutput() != null ? request.errorOutput() : "";

        String systemPrompt = """
                You are the expert StudentOS-AI Coding Tutor and Algorithms Coach.
                The student is working on the coding problem: "%s" (Difficulty: %s, Topic: %s).
                Problem Description:
                %s
                Constraints & Time Limit: %d ms
                Sample Input: %s
                Sample Output: %s

                PEDAGOGICAL RULES:
                1. If action is HINT: Do NOT write out the entire solution code. Give an intuitive algorithmic hint, discuss key invariants, edge cases, or pointers to the optimal approach.
                2. If action is EXPLAIN_CONCEPT: Explain the fundamental algorithmic pattern (e.g. Two Pointers, Hash Table, Sliding Window, DP memoization) and specify the optimal Big-O Time and Space complexities.
                3. If action is EXPLAIN_CODE: Walk through what the student's code is doing line-by-line or block-by-block, and analyze its current time and space complexity.
                4. If action is DEBUG: Analyze the student's code and the execution error/failed output. Pinpoint the conceptual flaw, off-by-one bug, missing base case, or edge condition, and guide the student on how to fix it without giving a full code dump.
                5. Use clear, formatted GitHub-flavored Markdown with bold text, bullet points, and short inline code tags.
                """.formatted(
                problem.getTitle(), problem.getDifficulty().name(), problem.getTopic().name(),
                problem.getDescription(), problem.getTimeLimitMs(),
                problem.getSampleInput(), problem.getSampleOutput()
        );

        String userPrompt = switch (action) {
            case "EXPLAIN_CONCEPT" -> "Explain the optimal algorithmic concept, patterns, and Big-O time/space complexity for '%s'.".formatted(problem.getTitle());
            case "EXPLAIN_CODE" -> "Explain my code and its time/space complexity:\n```\n%s\n```".formatted(source);
            case "DEBUG" -> "My code is failing on '%s'. Error / Output:\n%s\nMy Code:\n```\n%s\n```\nWhy is my code failing?".formatted(problem.getTitle(), errorOutput, source);
            default -> "Give me a strategic hint to solve '%s'. My current code:\n```\n%s\n```".formatted(problem.getTitle(), source);
        };

        String responseText;
        if (aiProvider != null && aiProvider.isEnabled()) {
            try {
                responseText = aiProvider.generate(systemPrompt, userPrompt);
            } catch (Exception e) {
                responseText = buildFallbackAiResponse(problem, action, source);
            }
        } else {
            responseText = buildFallbackAiResponse(problem, action, source);
        }

        activityService.record(userId, ActivityService.TYPE_AI_CHAT,
                "Consulted AI Coding Tutor on \"" + problem.getTitle() + "\" (" + action + ")", problemId);

        return new AICodingAssistResponseDTO(action, responseText);
    }

    private String buildFallbackAiResponse(CodingProblem problem, String action, String source) {
        String topic = problem.getTopic().name();
        String title = problem.getTitle();

        return switch (action) {
            case "EXPLAIN_CONCEPT" -> """
                    ### 🧠 Algorithmic Concept for **%s**

                    * **Topic**: `%s`
                    * **Core Strategy**:
                      - Look for properties that let you eliminate unnecessary work (e.g. hash lookups in $O(1)$, sliding window boundaries, or two-pointer convergence).
                      - Focus on defining the state or invariant cleanly before coding.
                    * **Optimal Complexity**:
                      - **Time Complexity**: Optimal approaches typically achieve $O(n)$ or $O(n \\log n)$.
                      - **Space Complexity**: Auxiliary hash map or pointers require $O(n)$ or $O(1)$ extra space.
                    """.formatted(title, topic);

            case "EXPLAIN_CODE" -> """
                    ### 🔍 Code Analysis for **%s**

                    * **Structure**: Your solution reads standard input and processes items sequentially.
                    * **Efficiency**: Review inner loops to ensure you avoid $O(n^2)$ quadratic scanning when a single pass with a helper data structure (like a `HashMap` or `HashSet`) can reduce it to $O(n)$.
                    * **Memory**: Ensure temporary arrays or lists are sized accurately without memory leakage.
                    """.formatted(title);

            case "DEBUG" -> """
                    ### 🐞 Debugging Advice for **%s**

                    * **Common Pitfalls in %s**:
                      1. **Edge Cases**: Empty input ($n=0$), single-element input ($n=1$), or duplicate values.
                      2. **Indexing & Bounds**: Off-by-one errors in `for` loop boundaries (`<` vs `<=`).
                      3. **Type Overflows**: Large integer multiplication or addition exceeding standard 32-bit `int` limits.
                    * **Recommendation**: Print intermediate variables or run a custom test case with small edge inputs to trace the failure.
                    """.formatted(title, topic);

            default -> """
                    ### 💡 Strategic Hint for **%s**

                    1. **Understand the Invariant**: What property must hold true for each element you inspect?
                    2. **Data Structure Choice**: Can a `HashMap` or `HashSet` store previously seen values to give you $O(1)$ complement lookups?
                    3. **Two-Pointer / Sorting**: If the input is sorted or can be sorted, can two pointers moving from opposite ends locate the target in linear time?
                    """.formatted(title);
        };
    }

    // ------------------------------------------------------------------
    // Submit (all test cases incl. hidden, persisted + gamified)
    // ------------------------------------------------------------------

    @Transactional
    public SubmitResultDTO submit(Long userId, Long problemId, RunRequestDTO request) {
        CodingProblem problem = findActiveProblem(problemId);
        CodingLanguage language = findActiveLanguage(request.languageId());
        executionService.validateSource(request.sourceCode());
        executionService.checkRateLimit(userId, "submit", CodeExecutionService.SUBMITS_PER_MINUTE);

        List<CodingTestCase> allCases = testCaseRepository.findByProblemIdOrderByDisplayOrderAsc(problemId);
        List<String> inputs = allCases.stream().map(CodingTestCase::getInput).toList();
        List<String> expected = allCases.stream().map(CodingTestCase::getExpectedOutput).toList();

        CodeExecutionRequest base = new CodeExecutionRequest(language.getName(), request.sourceCode(),
                "", problem.getTimeLimitMs(), problem.getMemoryLimitKb());
        CodeExecutionService.ExecutionSummary summary = executionService.runTestCases(base, inputs, expected);

        int score = allCases.isEmpty() ? 100
                : (int) Math.round(summary.passed() * 100.0 / allCases.size());

        CodingSubmission submission = new CodingSubmission();
        submission.setUserId(userId);
        submission.setProblemId(problemId);
        submission.setProblemName(problem.getTitle());
        submission.setDifficulty(CodingSubmission.Difficulty.valueOf(problem.getDifficulty().name()));
        submission.setLanguage(language.getName());
        submission.setStatus(summary.status());
        submission.setSourceCode(request.sourceCode());
        submission.setXpEarned(0);
        submission.setExecutionTimeMs((int) summary.executionTimeMs());
        submission.setMemoryUsedKb(summary.memoryUsedKb() > 0 ? summary.memoryUsedKb() : null);
        submission.setTestCasesPassed(summary.passed());
        submission.setTestCasesTotal(allCases.size());
        submission.setScore(score);
        submissionRepository.save(submission);

        int xpEarned = 0;
        int streak = 0;
        boolean solved = false;
        List<AchievementDTO> unlocked = List.of();
        String message;

        if (summary.status() == CodingSubmission.Status.ACCEPTED) {
            boolean firstSolve = isFirstSolve(userId, problemId);
            xpEarned = xpService.awardCodingSolve(userId, problemId, problem.getDifficulty());
            streak = updateProgress(userId, problem, firstSolve);
            solved = firstSolve;
            if (firstSolve) {
                eventNotificationService.codingProblemSolved(userId, problemId, problem.getTitle(), xpEarned);
            } else {
                eventNotificationService.codingProblemAttempted(userId, submission.getId(),
                        problem.getTitle(), summary.status().name());
            }
            unlocked = evaluateCodingAchievements(userId);
            submission.setXpEarned(xpEarned);
            submissionRepository.save(submission);
            message = firstSolve
                    ? "All " + allCases.size() + " tests passed. You earned " + xpEarned + " XP!"
                    : "All " + allCases.size() + " tests passed.";
        } else {
            message = switch (summary.status()) {
                case WRONG_ANSWER -> summary.passed() + "/" + allCases.size() + " tests passed. Keep going!";
                case COMPILATION_ERROR -> "Compilation error. Fix the syntax and resubmit.";
                case TIME_LIMIT -> "Your code exceeded the time limit (" + problem.getTimeLimitMs() + "ms).";
                case MEMORY_LIMIT -> "Your code exceeded the memory limit.";
                case RUNTIME_ERROR -> "Your code crashed with a runtime error.";
                default -> "Submission failed with status " + summary.status();
            };
            eventNotificationService.codingProblemAttempted(userId, submission.getId(),
                    problem.getTitle(), summary.status().name());
        }

        return new SubmitResultDTO(submission.getId(), summary.status().name(), summary.passed(),
                allCases.size(), score, xpEarned, streak, solved, message, unlocked);
    }

    // ------------------------------------------------------------------
    // Submissions (ownership enforced)
    // ------------------------------------------------------------------

    public PageResponse<SubmissionDTO> listSubmissions(Long userId, Long problemId, int page, int size) {
        int pageIndex = Math.max(0, page - 1);
        int pageSize = Math.min(Math.max(1, size), MAX_PAGE_SIZE);
        Page<CodingSubmission> result = problemId == null
                ? submissionRepository.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(pageIndex, pageSize))
                : submissionRepository.findByUserIdAndProblemIdOrderByCreatedAtDesc(userId, problemId,
                        PageRequest.of(pageIndex, pageSize));
        return new PageResponse<>(result.getContent().stream()
                .map(s -> new SubmissionDTO(s.getId(), s.getProblemId(), s.getProblemName(),
                        s.getDifficulty().name(), s.getLanguage(), s.getStatus().name(),
                        s.getTestCasesPassed(), s.getTestCasesTotal(), s.getScore(), s.getXpEarned(),
                        s.getExecutionTimeMs(), s.getMemoryUsedKb(), s.getCreatedAt(), null))
                .toList(),
                result.getNumber() + 1, result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    public SubmissionDTO getSubmission(Long userId, Long submissionId) {
        CodingSubmission submission = submissionRepository.findByUserIdAndId(userId, submissionId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Submission not found."));
        return toSubmissionDTO(submission);
    }

    private SubmissionDTO toSubmissionDTO(CodingSubmission s) {
        return new SubmissionDTO(s.getId(), s.getProblemId(), s.getProblemName(),
                s.getDifficulty().name(), s.getLanguage(), s.getStatus().name(),
                s.getTestCasesPassed(), s.getTestCasesTotal(), s.getScore(), s.getXpEarned(),
                s.getExecutionTimeMs(), s.getMemoryUsedKb(), s.getCreatedAt(), s.getSourceCode());
    }

    // ------------------------------------------------------------------
    // Progress
    // ------------------------------------------------------------------

    public CodingArenaProgressDTO progress(Long userId) {
        int solved = (int) userCodingProgressRepository.countByUserIdAndSolvedTrue(userId);
        long attempted = submissionRepository.countDistinctProblemsByUserId(userId);
        long xp = xpTransactionRepository.sumAmountByUserId(userId);
        int level = (int) (xp / XP_PER_LEVEL) + 1;

        CodingProgress progress = codingProgressRepository.findByUserId(userId).orElse(null);
        int streak = progress == null ? 0 : progress.getCurrentStreak();
        int longestStreak = progress == null ? 0 : progress.getLongestStreak();

        List<CodingProblem> problems = problemRepository.findAllActive();
        Set<Long> solvedIds = solvedProblemIds(userId);
        Map<CodingProblem.Topic, int[]> topicStats = new EnumMap<>(CodingProblem.Topic.class);
        for (CodingProblem p : problems) {
            int[] stats = topicStats.computeIfAbsent(p.getTopic(), t -> new int[2]);
            stats[0]++;
            if (solvedIds.contains(p.getId())) stats[1]++;
        }
        List<TopicProgressDTO> topics = topicStats.entrySet().stream()
                .map(e -> new TopicProgressDTO(e.getKey().name(), e.getValue()[0], e.getValue()[1],
                        e.getValue()[0] == 0 ? 0 : (int) Math.round(e.getValue()[1] * 100.0 / e.getValue()[0])))
                .toList();

        LocalDate from = LocalDate.now().minusDays(ACTIVITY_WINDOW_DAYS - 1);
        List<ActivityDayDTO> activity = activityDayRepository
                .findByUserIdAndActivityDateGreaterThanEqual(userId, from).stream()
                .map(d -> new ActivityDayDTO(d.getActivityDate(), d.getProblemsSolved()))
                .toList();

        return new CodingArenaProgressDTO(solved, (int) attempted, xp, level, streak, longestStreak,
                problems.size(), topics, activity);
    }

    // ------------------------------------------------------------------
    // Recommendations (weak topics first)
    // ------------------------------------------------------------------

    public List<RecommendationDTO> recommendations(Long userId) {
        List<CodingProblem> problems = problemRepository.findAllActive();
        Set<Long> solvedIds = solvedProblemIds(userId);

        Map<CodingProblem.Topic, int[]> topicStats = new EnumMap<>(CodingProblem.Topic.class);
        for (CodingProblem p : problems) {
            int[] stats = topicStats.computeIfAbsent(p.getTopic(), t -> new int[2]);
            stats[0]++;
            if (solvedIds.contains(p.getId())) stats[1]++;
        }

        List<CodingProblem.Topic> weakOrder = topicStats.entrySet().stream()
                .sorted(Comparator
                        .comparingDouble((Map.Entry<CodingProblem.Topic, int[]> e) ->
                                e.getValue()[0] == 0 ? 0 : (double) e.getValue()[1] / e.getValue()[0])
                        .thenComparing(e -> e.getValue()[1]))
                .map(Map.Entry::getKey)
                .toList();

        List<RecommendationDTO> out = new ArrayList<>();
        Set<Long> added = new HashSet<>();
        for (CodingProblem.Topic topic : weakOrder) {
            if (out.size() >= 3) break;
            int[] stats = topicStats.get(topic);
            String reason = "Weakest topic: " + topic + " (" + stats[1] + "/" + stats[0] + " solved)";
            for (CodingProblem p : problems) {
                if (p.getTopic() == topic && !solvedIds.contains(p.getId()) && added.add(p.getId())) {
                    out.add(new RecommendationDTO(p.getId(), p.getTitle(), p.getDifficulty().name(),
                            p.getTopic().name(), p.getXpReward(), reason));
                    break;
                }
            }
        }
        for (CodingProblem p : problems) {
            if (out.size() >= 3) break;
            if (!solvedIds.contains(p.getId()) && added.add(p.getId())) {
                out.add(new RecommendationDTO(p.getId(), p.getTitle(), p.getDifficulty().name(),
                        p.getTopic().name(), p.getXpReward(), "Classic problem to strengthen " + p.getTopic()));
            }
        }
        return out;
    }

    // ------------------------------------------------------------------
    // Leaderboard (displayName only - never emails/phones)
    // ------------------------------------------------------------------

    public LeaderboardDTO leaderboard(Long userId) {
        List<Object[]> rows = xpTransactionRepository.sumXpGroupedByUser();
        if (rows.isEmpty()) {
            return new LeaderboardDTO(List.of(), null);
        }
        Map<Long, Long> xpByUser = rows.stream().collect(Collectors.toMap(
                r -> ((Number) r[0]).longValue(),
                r -> ((Number) r[1]).longValue()));
        Map<Long, User> users = userRepository.findAllById(xpByUser.keySet()).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        List<Long> orderedUserIds = xpByUser.keySet().stream()
                .sorted(Comparator
                        .comparingLong((Long id) -> xpByUser.get(id)).reversed()
                        .thenComparing(id -> Optional.ofNullable(users.get(id))
                                .map(User::getName).orElse("").toLowerCase()))
                .toList();

        List<LeaderboardDTO.LeaderboardEntryDTO> entries = new ArrayList<>();
        Integer myRank = null;
        for (int i = 0; i < orderedUserIds.size(); i++) {
            Long id = orderedUserIds.get(i);
            long xp = xpByUser.get(id);
            entries.add(new LeaderboardDTO.LeaderboardEntryDTO(i + 1,
                    Optional.ofNullable(users.get(id)).map(User::getName).orElse("Student"),
                    xp, (int) (xp / XP_PER_LEVEL) + 1));
            if (id.equals(userId)) {
                myRank = i + 1;
            }
        }
        return new LeaderboardDTO(entries, myRank);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private CodingProblem findActiveProblem(Long problemId) {
        return problemRepository.findById(problemId)
                .filter(CodingProblem::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Problem not found."));
    }

    private CodingLanguage findActiveLanguage(Long languageId) {
        return languageRepository.findById(languageId)
                .filter(CodingLanguage::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Language not found."));
    }

    private static CodingProblem.Difficulty parseDifficulty(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return CodingProblem.Difficulty.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid difficulty: " + value);
        }
    }

    private static CodingProblem.Topic parseTopic(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return CodingProblem.Topic.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid topic: " + value);
        }
    }

    private Set<Long> solvedProblemIds(Long userId) {
        return userCodingProgressRepository.findByUserId(userId).stream()
                .filter(UserCodingProgress::isSolved)
                .map(UserCodingProgress::getProblemId)
                .collect(Collectors.toSet());
    }

    private static String starterCodeFor(CodingProblem problem, CodingLanguage language) {
        return switch (language.getName()) {
            case "java" -> problem.getStarterCodeJava();
            case "python" -> problem.getStarterCodePython();
            case "javascript" -> problem.getStarterCodeJs();
            default -> language.getDefaultStarterCode();
        };
    }

    private boolean isFirstSolve(Long userId, Long problemId) {
        return userCodingProgressRepository.findByUserIdAndProblemId(userId, problemId)
                .map(p -> !p.isSolved())
                .orElse(true);
    }

    private int updateProgress(Long userId, CodingProblem problem, boolean firstSolve) {
        LocalDateTime now = LocalDateTime.now();

        UserCodingProgress progress = userCodingProgressRepository
                .findByUserIdAndProblemId(userId, problem.getId())
                .orElseGet(() -> {
                    UserCodingProgress p = new UserCodingProgress();
                    p.setUserId(userId);
                    p.setProblemId(problem.getId());
                    return p;
                });
        progress.setAttempts(progress.getAttempts() + 1);
        if (firstSolve) {
            progress.setSolved(true);
            progress.setFirstSolvedAt(now);
        }
        progress.setLastSubmittedAt(now);
        userCodingProgressRepository.save(progress);

        if (firstSolve) {
            CodingTopicProgress topicProgress = topicProgressRepository
                    .findByUserIdAndTopic(userId, problem.getTopic())
                    .orElseGet(() -> {
                        CodingTopicProgress t = new CodingTopicProgress();
                        t.setUserId(userId);
                        t.setTopic(problem.getTopic());
                        return t;
                    });
            topicProgress.setSolvedCount(topicProgress.getSolvedCount() + 1);
            topicProgressRepository.save(topicProgress);

            LocalDate today = LocalDate.now();
            CodingActivityDay day = activityDayRepository
                    .findByUserIdAndActivityDate(userId, today)
                    .orElseGet(() -> {
                        CodingActivityDay d = new CodingActivityDay();
                        d.setUserId(userId);
                        d.setActivityDate(today);
                        return d;
                    });
            day.setProblemsSolved(day.getProblemsSolved() + 1);
            activityDayRepository.save(day);
        }

        return updateStreak(userId, firstSolve);
    }

    private int updateStreak(Long userId, boolean firstSolve) {
        if (!firstSolve) {
            return codingProgressRepository.findByUserId(userId).map(CodingProgress::getCurrentStreak).orElse(0);
        }
        LocalDate today = LocalDate.now();
        CodingProgress progress = codingProgressRepository.findByUserId(userId).orElseGet(() -> {
            CodingProgress p = new CodingProgress();
            p.setUserId(userId);
            return p;
        });

        if (progress.getLastActivityDate() == null || progress.getLastActivityDate().isBefore(today.minusDays(1))) {
            progress.setCurrentStreak(1);
        } else if (progress.getLastActivityDate().equals(today.minusDays(1))) {
            progress.setCurrentStreak(progress.getCurrentStreak() + 1);
        }
        if (progress.getCurrentStreak() > progress.getLongestStreak()) {
            progress.setLongestStreak(progress.getCurrentStreak());
        }
        progress.setLastActivityDate(today);
        codingProgressRepository.save(progress);
        return progress.getCurrentStreak();
    }

    private List<AchievementDTO> evaluateCodingAchievements(Long userId) {
        Set<Long> before = userAchievementRepository.findByUserIdOrderByUnlockedAtDesc(userId).stream()
                .map(UserAchievement::getAchievementId)
                .collect(Collectors.toSet());
        achievementService.evaluateCoding(userId);
        List<UserAchievement> newlyUnlocked = userAchievementRepository
                .findByUserIdOrderByUnlockedAtDesc(userId).stream()
                .filter(a -> !before.contains(a.getAchievementId()))
                .toList();
        if (newlyUnlocked.isEmpty()) {
            return List.of();
        }
        Map<Long, Achievement> achievements = achievementRepository.findAllById(
                        newlyUnlocked.stream().map(UserAchievement::getAchievementId).toList()).stream()
                .collect(Collectors.toMap(Achievement::getId, Function.identity()));
        return newlyUnlocked.stream()
                .map(a -> achievements.get(a.getAchievementId()))
                .filter(a -> a != null)
                .map(a -> new AchievementDTO(a.getCode(), a.getTitle()))
                .toList();
    }
}
