package com.studentos.profile;

import com.studentos.common.ApiResponse;
import com.studentos.profile.dto.ProfileAcademicUpdateRequest;
import com.studentos.profile.dto.ProfileResponseDTO;
import com.studentos.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public ApiResponse<ProfileResponseDTO> getProfile(@AuthenticationPrincipal UserPrincipal principal) {
        Long userId = principal.id();
        return ApiResponse.success(profileService.getProfileForUser(userId));
    }

    @PutMapping("/academic")
    public ApiResponse<ProfileResponseDTO> updateAcademic(@AuthenticationPrincipal UserPrincipal principal,
                                                          @Valid @RequestBody ProfileAcademicUpdateRequest request) {
        return ApiResponse.success(profileService.updateAcademicForUser(principal.id(), request));
    }
}