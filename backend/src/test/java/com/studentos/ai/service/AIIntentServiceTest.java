package com.studentos.ai.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AIIntentServiceTest {

    private AIIntentService intentService;

    @BeforeEach
    void setup() {
        intentService = new AIIntentService();
    }

    @Test
    void detectsAtsIntent() {
        assertEquals(AIIntentService.Intent.ATS, intentService.detectIntent("Why is my ATS score low?", null));
        assertEquals(AIIntentService.Intent.ATS, intentService.detectIntent("Run an ats scan on my resume", null));
    }

    @Test
    void detectsResumeIntent() {
        assertEquals(AIIntentService.Intent.RESUME, intentService.detectIntent("Can you help me format my resume?", null));
    }

    @Test
    void detectsOpportunityIntent() {
        assertEquals(AIIntentService.Intent.OPPORTUNITY, intentService.detectIntent("Show me backend developer jobs", null));
        assertEquals(AIIntentService.Intent.OPPORTUNITY, intentService.detectIntent("Find summer internships", null));
    }

    @Test
    void detectsCodingIntent() {
        assertEquals(AIIntentService.Intent.CODING, intentService.detectIntent("Explain Dijkstra algorithm and time complexity", null));
        assertEquals(AIIntentService.Intent.CODING, intentService.detectIntent("Help me debug this Java NullPointerException", null));
    }

    @Test
    void detectsInterviewIntent() {
        assertEquals(AIIntentService.Intent.INTERVIEW, intentService.detectIntent("I have a mock interview tomorrow", null));
    }

    @Test
    void detectsNewsAndCommunityIntents() {
        assertEquals(AIIntentService.Intent.NEWS, intentService.detectIntent("What are the latest tech news headlines today?", null));
        assertEquals(AIIntentService.Intent.COMMUNITY, intentService.detectIntent("Find discussions in the community forum", null));
    }

    @Test
    void respectsExplicitValidIntentOverride() {
        assertEquals(AIIntentService.Intent.CAREER, intentService.detectIntent("Hello there", "CAREER"));
    }
}
