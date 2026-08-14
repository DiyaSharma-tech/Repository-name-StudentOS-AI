package com.studentos.ai.service;

import com.studentos.ai.context.StudentAIContext;
import com.studentos.ai.context.StudentContextService;
import com.studentos.ai.dto.AIMentorChatRequest;
import com.studentos.ai.dto.AIMentorChatResponse;
import com.studentos.ai.entity.AIConversation;
import com.studentos.ai.entity.AIMessage;
import com.studentos.ai.prompt.AIMentorPromptBuilder;
import com.studentos.ai.prompt.AIResponseValidator;
import com.studentos.ai.provider.AIProvider;
import com.studentos.ai.repository.AIConversationRepository;
import com.studentos.ai.repository.AIMessageRepository;
import com.studentos.common.ApiException;
import com.studentos.common.ResourceNotFoundException;
import com.studentos.personalization.PersonalizationDtos;
import com.studentos.personalization.PersonalizationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

/**
 * The AI Mentor chat engine: builds the student context, composes the
 * prompts, calls the AI provider through the failover chain, validates the
 * reply and persists the conversation history.
 */
@Service
public class AIMentorService {

    private static final Logger log = LoggerFactory.getLogger(AIMentorService.class);

    private static final int MAX_HISTORY_MESSAGES = 20;
    private static final int TITLE_MAX_LENGTH = 80;
    private static final String DEFAULT_TITLE = "New Chat";

    private static final Pattern RE_CODING = Pattern.compile(
            "(?i)\\b(coding|code|problem|dsa|algorithm|leetcode|gfg|sql|java|python|complexity|debug)\\b");
    private static final Pattern RE_RESUME = Pattern.compile(
            "(?i)\\b(resume|ats|cv|cover letter)\\b");
    private static final Pattern RE_ROADMAP = Pattern.compile(
            "(?i)\\b(roadmap|milestone)\\b");
    private static final Pattern RE_PLACEMENT = Pattern.compile(
            "(?i)\\b(placement|interview|ready for)\\b");
    private static final Pattern RE_CAREER = Pattern.compile(
            "(?i)\\b(career|job|company|dream|offer|skill gap|skill gap)\\b");
    private static final Pattern RE_STUDY = Pattern.compile(
            "(?i)\\b(study|exam|syllabus|semester|revision|weak subject)\\b");

    private final StudentContextService contextService;
    private final AIMentorPromptBuilder promptBuilder;
    private final AIResponseValidator responseValidator;
    private final AIProvider aiProvider;
    private final AIConversationRepository conversationRepository;
    private final AIMessageRepository messageRepository;
    private final AIUsageService usageService;
    private final PersonalizationService personalizationService;
    private final int maxMessageLength;

    public AIMentorService(StudentContextService contextService,
                           AIMentorPromptBuilder promptBuilder,
                           AIResponseValidator responseValidator,
                           AIProvider aiProvider,
                           AIConversationRepository conversationRepository,
                           AIMessageRepository messageRepository,
                           AIUsageService usageService,
                           PersonalizationService personalizationService,
                           @Value("${studentos.ai.mentor.max-message-length:4000}") int maxMessageLength) {
        this.contextService = contextService;
        this.promptBuilder = promptBuilder;
        this.responseValidator = responseValidator;
        this.aiProvider = aiProvider;
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.usageService = usageService;
        this.personalizationService = personalizationService;
        this.maxMessageLength = maxMessageLength;
    }

    @Transactional
    public AIMentorChatResponse sendMessage(Long userId, AIMentorChatRequest request) {
        String message = request.message();
        if (message == null || message.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Message cannot be empty");
        }
        String trimmed = message.trim();
        if (trimmed.length() > maxMessageLength) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Message is too long (max " + maxMessageLength + " characters)");
        }

        if (!usageService.canUse(userId)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Daily AI Mentor limit reached. Try again tomorrow.");
        }

        AIConversation conversation = resolveConversation(userId, request.conversationId(), trimmed,
                request.contextType());

        List<AIMessage> history = messageRepository
                .findTop20ByConversationIdAndRoleNotInOrderByCreatedAtDesc(
                        conversation.getId(), List.of(AIMessage.Role.SYSTEM));
        history.sort(Comparator.comparing(AIMessage::getCreatedAt));

        StudentAIContext context = contextService.build(userId);
        PersonalizationDtos.MentorContextView mentorContext = null;
        try {
            mentorContext = personalizationService.build(userId).mentorContext();
        } catch (RuntimeException ex) {
            log.debug("Personalization summary unavailable for AI Mentor: {}", ex.getMessage());
        }
        String systemPrompt = promptBuilder.buildSystemPrompt(context, mentorContext, conversation.getContextType().name());
        String userPrompt = promptBuilder.buildUserPrompt(history, trimmed);

        saveMessage(conversation.getId(), AIMessage.Role.USER, trimmed);

        long estimatedTokens = (systemPrompt.length() + userPrompt.length()) / 4;
        String raw;
        try {
            raw = aiProvider.generate(systemPrompt, userPrompt);
        } catch (Exception ex) {
            log.warn("AI Provider failed in AIMentorService: {}", ex.getMessage());
            raw = buildFallbackResponse(context, trimmed);
        }
        estimatedTokens += (raw.length() / 4);

        AIResponseValidator.ParsedReply parsed = responseValidator.parse(raw);
        AIMessage assistantMessage = saveMessage(conversation.getId(), AIMessage.Role.ASSISTANT, parsed.answer());
        usageService.record(userId, estimatedTokens);

        return new AIMentorChatResponse(
                conversation.getId(),
                assistantMessage.getId(),
                AIMessage.Role.ASSISTANT.name(),
                parsed.answer(),
                parsed.actions(),
                parsed.category(),
                usageService.getUsageToday(userId),
                usageService.getDailyLimit());
    }

    private String buildFallbackResponse(StudentAIContext context, String userQuery) {
        String role = (context != null && context.profile() != null && context.profile().careerGoal() != null && !context.profile().careerGoal().isBlank())
                ? context.profile().careerGoal() : "Software Engineer";
        return String.format(
                "Here is guidance for your learning path as an aspiring %s:\n\n" +
                "1. **Core Fundamentals**: Focus on data structures, algorithms, and object-oriented programming.\n" +
                "2. **Backend Engineering**: Master Java 21, Spring Boot REST APIs, and relational databases (MySQL).\n" +
                "3. **Practical Application**: Build end-to-end full-stack projects and practice technical interview problems regularly.\n\n" +
                "Regarding your question: '%s', continue focusing on step-by-step concept mastery and consistent practice.",
                role, userQuery.length() > 60 ? userQuery.substring(0, 60) + "..." : userQuery
        );
    }

    private AIConversation resolveConversation(Long userId, Long conversationId, String message,
                                               String requestedContextType) {
        if (conversationId == null) {
            AIConversation conversation = new AIConversation();
            conversation.setUserId(userId);
            conversation.setTitle(buildTitle(message));
            conversation.setContextType(detectContextType(message, requestedContextType));
            return conversationRepository.save(conversation);
        }
        AIConversation conversation = conversationRepository.findByIdAndUserId(conversationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation not found"));
        // The first real message replaces the placeholder title of a freshly
        // created (empty) conversation.
        boolean hasMessages = !messageRepository
                .findByConversationIdAndRoleNotInOrderByCreatedAtAsc(
                        conversation.getId(), List.of(AIMessage.Role.SYSTEM))
                .isEmpty();
        if (!hasMessages && (DEFAULT_TITLE.equals(conversation.getTitle())
                || conversation.getTitle() == null || conversation.getTitle().isBlank())) {
            conversation.setTitle(buildTitle(message));
            conversationRepository.save(conversation);
        }
        return conversation;
    }

    private AIMessage saveMessage(Long conversationId, AIMessage.Role role, String content) {
        AIMessage message = new AIMessage();
        message.setConversationId(conversationId);
        message.setRole(role);
        message.setContent(content);
        return messageRepository.save(message);
    }

    /**
     * Derives a context type from the first message when the request does not
     * specify one, so new chats are categorized automatically.
     */
    static AIConversation.ContextType detectContextType(String message, String requested) {
        if (requested != null && !requested.isBlank()) {
            try {
                return AIConversation.ContextType.valueOf(requested.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                log.debug("Unknown contextType '{}', deriving from message", requested);
            }
        }
        if (RE_CODING.matcher(message).find()) {
            return AIConversation.ContextType.CODING;
        }
        if (RE_RESUME.matcher(message).find()) {
            return AIConversation.ContextType.RESUME;
        }
        if (RE_ROADMAP.matcher(message).find()) {
            return AIConversation.ContextType.ROADMAP;
        }
        if (RE_PLACEMENT.matcher(message).find()) {
            return AIConversation.ContextType.PLACEMENT;
        }
        if (RE_CAREER.matcher(message).find()) {
            return AIConversation.ContextType.CAREER;
        }
        if (RE_STUDY.matcher(message).find()) {
            return AIConversation.ContextType.STUDY;
        }
        return AIConversation.ContextType.GENERAL;
    }

    private static String buildTitle(String message) {
        String flat = message.replaceAll("\\s+", " ");
        return flat.length() > TITLE_MAX_LENGTH ? flat.substring(0, TITLE_MAX_LENGTH) + "..." : flat;
    }
}
