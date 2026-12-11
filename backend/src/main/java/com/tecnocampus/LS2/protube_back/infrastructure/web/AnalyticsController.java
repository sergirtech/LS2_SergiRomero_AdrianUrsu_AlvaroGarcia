package com.tecnocampus.LS2.protube_back.infrastructure.web;

import com.tecnocampus.LS2.protube_back.application.port.in.GetMyAnalyticsUseCase;
import com.tecnocampus.LS2.protube_back.infrastructure.config.OpenApiConfig;
import com.tecnocampus.LS2.protube_back.infrastructure.web.dto.AnalyticsResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** US-11: metrics of the signed-in user's videos. Needs a session (SecurityConfig, rule for /api/**). */
@RestController
@RequestMapping("/api/analytics")
@Tag(name = "Analytics", description = "Metrics of the signed-in user's videos")
public class AnalyticsController {

    private final GetMyAnalyticsUseCase getMyAnalyticsUseCase;

    public AnalyticsController(GetMyAnalyticsUseCase getMyAnalyticsUseCase) {
        this.getMyAnalyticsUseCase = getMyAnalyticsUseCase;
    }

    @GetMapping
    @Operation(summary = "My analytics",
            description = "Totals and per-video views, comments and comment likes of the videos the user "
                    + "uploaded, most viewed first. Empty when the user has no uploads.")
    @SecurityRequirement(name = OpenApiConfig.SESSION)
    @ApiResponse(responseCode = "200", description = "The user's analytics")
    @ApiResponse(responseCode = "401", description = "No session")
    public AnalyticsResponse getMyAnalytics(Authentication authentication) {
        return AnalyticsResponse.from(getMyAnalyticsUseCase.getMyAnalytics(authentication.getName()));
    }
}
