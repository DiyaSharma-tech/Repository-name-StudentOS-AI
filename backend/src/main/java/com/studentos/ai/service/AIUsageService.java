package com.studentos.ai.service;

import com.studentos.ai.entity.AIUsage;
import com.studentos.ai.repository.AIUsageRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/**
 * Tracks how many mentor requests each user makes per day so the feature
 * can be rate-limited.
 */
@Service
public class AIUsageService {

    private final AIUsageRepository usageRepository;
    private final int dailyLimit;

    public AIUsageService(AIUsageRepository usageRepository,
                          @Value("${studentos.ai.mentor.daily-limit:40}") int dailyLimit) {
        this.usageRepository = usageRepository;
        this.dailyLimit = dailyLimit;
    }

    public int getDailyLimit() {
        return dailyLimit;
    }

    @Transactional(readOnly = true)
    public int getUsageToday(Long userId) {
        return usageRepository.findByUserIdAndRequestDate(userId, LocalDate.now())
                .map(AIUsage::getRequestCount)
                .orElse(0);
    }

    public boolean canUse(Long userId) {
        return getUsageToday(userId) < dailyLimit;
    }

    @Transactional
    public void record(Long userId, long estimatedTokens) {
        AIUsage usage = usageRepository.findByUserIdAndRequestDate(userId, LocalDate.now())
                .orElseGet(() -> {
                    AIUsage u = new AIUsage();
                    u.setUserId(userId);
                    u.setRequestDate(LocalDate.now());
                    return u;
                });
        usage.setRequestCount(usage.getRequestCount() + 1);
        usage.setTokenCount(usage.getTokenCount() + Math.max(0, estimatedTokens));
        usageRepository.save(usage);
    }
}
