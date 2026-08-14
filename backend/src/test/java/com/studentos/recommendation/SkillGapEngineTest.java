package com.studentos.recommendation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SkillGapEngineTest {

    private SkillGapEngine engine;

    @BeforeEach
    void setUp() {
        engine = new SkillGapEngine();
    }

    @Test
    void testBackendDeveloperSkillGaps() {
        Set<String> currentSkills = Set.of("Java", "Spring Boot");
        List<RecommendationDtos.SkillGapView> gaps = engine.analyzeGaps(currentSkills, "Backend Developer");

        assertNotNull(gaps);
        assertFalse(gaps.isEmpty());
        assertTrue(gaps.stream().anyMatch(g -> g.skillName().contains("MySQL") || g.skillName().contains("SQL")));
        assertTrue(gaps.stream().anyMatch(g -> g.skillName().contains("Docker")));
    }

    @Test
    void testFrontendDeveloperSkillGaps() {
        Set<String> currentSkills = Set.of("HTML", "CSS");
        List<RecommendationDtos.SkillGapView> gaps = engine.analyzeGaps(currentSkills, "Frontend Developer");

        assertNotNull(gaps);
        assertTrue(gaps.stream().anyMatch(g -> g.skillName().contains("React")));
    }
}
