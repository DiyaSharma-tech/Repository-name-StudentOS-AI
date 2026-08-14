package com.studentos.notification;

import com.studentos.auth.User;
import com.studentos.auth.UserRepository;
import com.studentos.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationPreferenceService {

    private final NotificationPreferenceRepository preferenceRepository;
    private final UserRepository userRepository;

    public NotificationPreferenceService(NotificationPreferenceRepository preferenceRepository,
                                         UserRepository userRepository) {
        this.preferenceRepository = preferenceRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public NotificationDtos.NotificationPreferenceDto getPreferences(Long userId) {
        NotificationPreference pref = preferenceRepository.findByUserId(userId)
                .orElseGet(() -> createDefaultPreferences(userId));
        return toDto(pref);
    }

    @Transactional
    public NotificationDtos.NotificationPreferenceDto updatePreferences(Long userId, NotificationDtos.NotificationPreferenceDto dto) {
        NotificationPreference pref = preferenceRepository.findByUserId(userId)
                .orElseGet(() -> createDefaultPreferences(userId));

        pref.setOpportunityEnabled(dto.opportunityEnabled());
        pref.setApplicationEnabled(dto.applicationEnabled());
        pref.setNewsEnabled(dto.newsEnabled());
        pref.setCommunityEnabled(dto.communityEnabled());
        pref.setRecommendationEnabled(dto.recommendationEnabled());
        pref.setAiEnabled(dto.aiEnabled());
        pref.setEmailEnabled(dto.emailEnabled());
        pref.setPushEnabled(dto.pushEnabled());

        NotificationPreference saved = preferenceRepository.save(pref);
        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public boolean isNotificationAllowed(Long userId, NotificationType type) {
        if (type == null || type.isSecurityOrSystem()) return true;
        return preferenceRepository.findByUserId(userId)
                .map(p -> p.isTypeEnabled(type))
                .orElse(true);
    }

    private NotificationPreference createDefaultPreferences(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        NotificationPreference pref = new NotificationPreference();
        pref.setUser(user);
        return preferenceRepository.save(pref);
    }

    private NotificationDtos.NotificationPreferenceDto toDto(NotificationPreference p) {
        return new NotificationDtos.NotificationPreferenceDto(
                p.isOpportunityEnabled(),
                p.isApplicationEnabled(),
                p.isNewsEnabled(),
                p.isCommunityEnabled(),
                p.isRecommendationEnabled(),
                p.isAiEnabled(),
                p.isEmailEnabled(),
                p.isPushEnabled()
        );
    }
}
