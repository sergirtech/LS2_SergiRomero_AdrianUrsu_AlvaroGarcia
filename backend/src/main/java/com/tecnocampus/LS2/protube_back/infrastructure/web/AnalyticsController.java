package com.tecnocampus.LS2.protube_back.infrastructure.web;

import com.tecnocampus.LS2.protube_back.application.port.in.GetMyAnalyticsUseCase;
import com.tecnocampus.LS2.protube_back.infrastructure.web.dto.AnalyticsResponse;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** US-11: metrics of the signed-in user's videos. Needs a session (SecurityConfig, rule for /api/**). */
@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final GetMyAnalyticsUseCase getMyAnalyticsUseCase;

    public AnalyticsController(GetMyAnalyticsUseCase getMyAnalyticsUseCase) {
        this.getMyAnalyticsUseCase = getMyAnalyticsUseCase;
    }

    @GetMapping
    public AnalyticsResponse getMyAnalytics(Authentication authentication) {
        return AnalyticsResponse.from(getMyAnalyticsUseCase.getMyAnalytics(authentication.getName()));
    }
}
