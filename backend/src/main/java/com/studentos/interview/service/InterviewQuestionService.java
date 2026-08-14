package com.studentos.interview.service;

import com.studentos.coding.CodingProblem;
import com.studentos.coding.CodingProblemRepository;
import com.studentos.interview.context.InterviewContext;
import com.studentos.interview.entity.InterviewQuestion;
import com.studentos.interview.entity.MockInterview;
import com.studentos.interview.provider.InterviewAIService;
import com.studentos.interview.repository.InterviewQuestionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Creates the interview's question set. Coding interviews reuse real
 * problems from the Part 6 arena (referenced by problem_id, never copied);
 * all other types are AI-generated and validated before being saved.
 */
@Service
public class InterviewQuestionService {

    private final InterviewQuestionRepository questionRepository;
    private final CodingProblemRepository codingProblemRepository;
    private final InterviewAIService aiService;

    public InterviewQuestionService(InterviewQuestionRepository questionRepository,
                                    CodingProblemRepository codingProblemRepository,
                                    InterviewAIService aiService) {
        this.questionRepository = questionRepository;
        this.codingProblemRepository = codingProblemRepository;
        this.aiService = aiService;
    }

    @Transactional
    public List<InterviewQuestion> generateAndSave(MockInterview interview, InterviewContext context) {
        List<InterviewQuestion> questions = interview.getInterviewType() == MockInterview.InterviewType.CODING
                ? codingQuestions(interview)
                : aiQuestions(interview, context);
        return questionRepository.saveAll(questions);
    }

    private List<InterviewQuestion> aiQuestions(MockInterview interview, InterviewContext context) {
        int count = interview.getTotalQuestions();
        List<InterviewAIService.GeneratedQuestion> generated = aiService.generateQuestions(context, count);
        if (generated.size() < Math.min(5, count)) {
            throw new com.studentos.aithics.AiUnavailableException(
                    "The AI generated too few valid questions (" + generated.size() + "). Please try again.");
        }
        if (generated.size() > count) {
            generated = generated.subList(0, count);
        }
        List<InterviewQuestion> questions = new ArrayList<>();
        int number = 1;
        for (InterviewAIService.GeneratedQuestion g : generated) {
            InterviewQuestion q = new InterviewQuestion();
            q.setInterviewId(interview.getId());
            q.setQuestionNumber(number++);
            q.setQuestionText(g.question());
            q.setQuestionType(InterviewQuestion.QuestionType.valueOf(g.type()));
            q.setDifficulty(g.difficulty().isEmpty() ? interview.getDifficulty().name() : g.difficulty());
            q.setTopic(g.topic().isEmpty() ? null : g.topic());
            q.setExpectedConcepts(toJson(g.expectedConcepts()));
            questions.add(q);
        }
        return questions;
    }

    private List<InterviewQuestion> codingQuestions(MockInterview interview) {
        CodingProblem.Difficulty base = switch (interview.getDifficulty()) {
            case BEGINNER -> CodingProblem.Difficulty.EASY;
            case ADVANCED -> CodingProblem.Difficulty.HARD;
            default -> CodingProblem.Difficulty.MEDIUM;
        };
        List<CodingProblem> pool = codingProblemRepository.findAllActive().stream()
                .filter(p -> difficultyWithin(p.getDifficulty(), base))
                .toList();
        if (pool.isEmpty()) {
            pool = codingProblemRepository.findAllActive();
        }
        if (pool.isEmpty()) {
            throw new com.studentos.aithics.AiUnavailableException(
                    "No coding problems are available for a coding interview. Please try another interview type.");
        }

        // Difficulty progression: easier questions first, harder later.
        List<CodingProblem> sorted = new ArrayList<>(pool);
        sorted.sort(Comparator.comparing(CodingProblem::getDifficulty).thenComparing(CodingProblem::getDisplayOrder));

        List<InterviewQuestion> questions = new ArrayList<>();
        for (int i = 0; i < interview.getTotalQuestions() && i < sorted.size(); i++) {
            CodingProblem problem = sorted.get(i);
            InterviewQuestion q = new InterviewQuestion();
            q.setInterviewId(interview.getId());
            q.setQuestionNumber(i + 1);
            q.setQuestionText(problem.getTitle());
            q.setQuestionType(InterviewQuestion.QuestionType.CODING);
            q.setDifficulty(problem.getDifficulty().name());
            q.setTopic(problem.getTopic().name());
            q.setProblemId(problem.getId());
            questions.add(q);
        }
        return questions;
    }

    private static boolean difficultyWithin(CodingProblem.Difficulty candidate, CodingProblem.Difficulty base) {
        if (base == CodingProblem.Difficulty.EASY) {
            return candidate == CodingProblem.Difficulty.EASY;
        }
        if (base == CodingProblem.Difficulty.HARD) {
            return candidate != CodingProblem.Difficulty.EASY;
        }
        return true;
    }

    private static String toJson(List<String> values) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append('"').append(values.get(i).replace("\"", "\\\"").replace("\n", " ")).append('"');
        }
        return sb.append(']').toString();
    }
}
