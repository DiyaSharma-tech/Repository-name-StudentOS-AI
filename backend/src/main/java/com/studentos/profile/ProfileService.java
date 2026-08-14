package com.studentos.profile;

import com.studentos.common.ResourceNotFoundException;
import com.studentos.profile.dto.ProfileAcademicUpdateRequest;
import com.studentos.profile.dto.ProfileResponseDTO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileService {

    private final ProfileRepository profileRepository;

    public ProfileService(ProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Transactional(readOnly = true)
    public ProfileResponseDTO getProfileForUser(Long userId) {
        StudentProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
        return ProfileResponseDTO.from(profile);
    }

    /**
     * Academic data used by the placement eligibility engine. Students must
     * keep this current - a missing value makes eligibility UNKNOWN rather
     * than silently eligible.
     */
    @Transactional
    public ProfileResponseDTO updateAcademicForUser(Long userId, ProfileAcademicUpdateRequest request) {
        StudentProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
        profile.setCgpa(request.cgpa());
        profile.setBacklogs(request.backlogs());
        profile.setGraduationYear(request.graduationYear());
        profile.setYearsOfExperience(request.yearsOfExperience());
        return ProfileResponseDTO.from(profile);
    }
}