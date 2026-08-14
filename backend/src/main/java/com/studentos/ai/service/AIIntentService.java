package com.studentos.ai.service;

import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class AIIntentService {

    public enum Intent {
        CAREER,
        RESUME,
        ATS,
        CODING,
        INTERVIEW,
        OPPORTUNITY,
        NEWS,
        COMMUNITY,
        LEARNING,
        PLACEMENT,
        PROFILE,
        PROGRESS,
        NAVIGATION,
        GENERAL
    }

    private static final Pattern RE_ATS = Pattern.compile("(?i)\\b(ats|ats score|ats scan|resume score)\\b");
    private static final Pattern RE_RESUME = Pattern.compile("(?i)\\b(resume|cv|cover letter|portfolio)\\b");
    private static final Pattern RE_OPPORTUNITY = Pattern.compile("(?i)\\b(opportunity|opportunities|job|jobs|internship|internships|opening|openings|hiring|apply|applicant)\\b");
    private static final Pattern RE_NEWS = Pattern.compile("(?i)\\b(news|article|articles|tech news|headline|trend|industry update)\\b");
    private static final Pattern RE_COMMUNITY = Pattern.compile("(?i)\\b(community|communities|forum|discussion|thread|post|peer|ask question|classmate)\\b");
    private static final Pattern RE_CODING = Pattern.compile("(?i)\\b(code|coding|problem|dsa|algorithm|data structure|leetcode|gfg|java|python|sql|bug|debug|time complexity)\\b");
    private static final Pattern RE_INTERVIEW = Pattern.compile("(?i)\\b(interview|mock interview|behavioral|hr round|technical round|system design interview)\\b");
    private static final Pattern RE_PLACEMENT = Pattern.compile("(?i)\\b(placement|placement drive|drive|campus placement|offer|package|ctc)\\b");
    private static final Pattern RE_PROFILE = Pattern.compile("(?i)\\b(profile|incomplete profile|bio|graduation|college|cgpa|branch)\\b");
    private static final Pattern RE_PROGRESS = Pattern.compile("(?i)\\b(progress|stats|performance|how am i doing|dashboard summary|streak|xp)\\b");
    private static final Pattern RE_NAVIGATION = Pattern.compile("(?i)\\b(navigate|open|take me to|go to|show my)\\b.*\\b(resume|coding|interview|profile|jobs|news|community)\\b");
    private static final Pattern RE_CAREER = Pattern.compile("(?i)\\b(career|career goal|target role|dream company|skill gap|roadmap|what should i focus|today's plan|weekly plan|study plan)\\b");
    private static final Pattern RE_LEARNING = Pattern.compile("(?i)\\b(learn|course|subject|module|classroom|syllabus|semester)\\b");

    public Intent detectIntent(String message, String requestedIntent) {
        if (requestedIntent != null && !requestedIntent.isBlank()) {
            try {
                return Intent.valueOf(requestedIntent.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {}
        }

        if (message == null || message.isBlank()) {
            return Intent.GENERAL;
        }

        if (RE_ATS.matcher(message).find()) return Intent.ATS;
        if (RE_RESUME.matcher(message).find()) return Intent.RESUME;
        if (RE_OPPORTUNITY.matcher(message).find()) return Intent.OPPORTUNITY;
        if (RE_NEWS.matcher(message).find()) return Intent.NEWS;
        if (RE_COMMUNITY.matcher(message).find()) return Intent.COMMUNITY;
        if (RE_CODING.matcher(message).find()) return Intent.CODING;
        if (RE_INTERVIEW.matcher(message).find()) return Intent.INTERVIEW;
        if (RE_PLACEMENT.matcher(message).find()) return Intent.PLACEMENT;
        if (RE_NAVIGATION.matcher(message).find()) return Intent.NAVIGATION;
        if (RE_PROFILE.matcher(message).find()) return Intent.PROFILE;
        if (RE_PROGRESS.matcher(message).find()) return Intent.PROGRESS;
        if (RE_CAREER.matcher(message).find()) return Intent.CAREER;
        if (RE_LEARNING.matcher(message).find()) return Intent.LEARNING;

        return Intent.GENERAL;
    }
}
