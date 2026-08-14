package com.studentos.personalization;

import com.studentos.common.ApiResponse;
import com.studentos.security.UserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/personalization")
public class PersonalizationController {

    private final PersonalizationService personalizationService;

    public PersonalizationController(PersonalizationService personalizationService) {
        this.personalizationService = personalizationService;
    }

    @GetMapping
    public ApiResponse<PersonalizationDtos.PersonalizationResponse> get(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(personalizationService.build(principal.id()));
    }
}
