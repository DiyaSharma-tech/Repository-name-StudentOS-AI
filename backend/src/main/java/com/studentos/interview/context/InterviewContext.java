package com.studentos.interview.context;

import java.util.List;

/**
 * Structured, personal context for interview question generation and answer
 * evaluation. Built from the existing StudentContextService plus the
 * student's real resume projects - no fabricated data.
 */
public class InterviewContext {

    private final String role;
    private final String company;
    private final String interviewType;
    private final String difficulty;

    private final List<String> skills;
    private final List<String> weakSubjects;
    private final String careerGoal;

    private final List<String> resumeProjects;
    private final List<String> resumeSkills;
    private final List<String> resumeMissingSkills;

    private final long codingSolved;
    private final int codingLevel;
    private final List<String> weakCodingTopics;
    private final String weakestCodingTopic;

    private final boolean hasRoadmap;
    private final String nextMilestone;

    private final String previousInterviewSummary;

    public InterviewContext(String role, String company, String interviewType, String difficulty,
                            List<String> skills, List<String> weakSubjects, String careerGoal,
                            List<String> resumeProjects, List<String> resumeSkills, List<String> resumeMissingSkills,
                            long codingSolved, int codingLevel, List<String> weakCodingTopics,
                            String weakestCodingTopic, boolean hasRoadmap, String nextMilestone,
                            String previousInterviewSummary) {
        this.role = role;
        this.company = company;
        this.interviewType = interviewType;
        this.difficulty = difficulty;
        this.skills = skills;
        this.weakSubjects = weakSubjects;
        this.careerGoal = careerGoal;
        this.resumeProjects = resumeProjects;
        this.resumeSkills = resumeSkills;
        this.resumeMissingSkills = resumeMissingSkills;
        this.codingSolved = codingSolved;
        this.codingLevel = codingLevel;
        this.weakCodingTopics = weakCodingTopics;
        this.weakestCodingTopic = weakestCodingTopic;
        this.hasRoadmap = hasRoadmap;
        this.nextMilestone = nextMilestone;
        this.previousInterviewSummary = previousInterviewSummary;
    }

    public String getRole() { return role; }
    public String getCompany() { return company; }
    public String getInterviewType() { return interviewType; }
    public String getDifficulty() { return difficulty; }
    public List<String> getSkills() { return skills; }
    public List<String> getWeakSubjects() { return weakSubjects; }
    public String getCareerGoal() { return careerGoal; }
    public List<String> getResumeProjects() { return resumeProjects; }
    public List<String> getResumeSkills() { return resumeSkills; }
    public List<String> getResumeMissingSkills() { return resumeMissingSkills; }
    public long getCodingSolved() { return codingSolved; }
    public int getCodingLevel() { return codingLevel; }
    public List<String> getWeakCodingTopics() { return weakCodingTopics; }
    public String getWeakestCodingTopic() { return weakestCodingTopic; }
    public boolean isHasRoadmap() { return hasRoadmap; }
    public String getNextMilestone() { return nextMilestone; }
    public String getPreviousInterviewSummary() { return previousInterviewSummary; }
}
