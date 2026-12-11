package com.tecnocampus.LS2.protube_back.infrastructure.web;

import com.tecnocampus.LS2.protube_back.application.port.in.ClearWatchHistoryUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.ListWatchHistoryUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.RecordWatchUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.RemoveFromWatchHistoryUseCase;
import com.tecnocampus.LS2.protube_back.infrastructure.config.OpenApiConfig;
import com.tecnocampus.LS2.protube_back.infrastructure.web.dto.WatchHistoryPageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Watch history of the signed-in user. Every endpoint needs a session (SecurityConfig, rule for /api/**). */
@RestController
@RequestMapping("/api/history")
@Tag(name = "Watch history", description = "Videos the signed-in user watched")
@SecurityRequirement(name = OpenApiConfig.SESSION)
@ApiResponse(responseCode = "401", description = "No session")
public class WatchHistoryController {

    private final ListWatchHistoryUseCase listWatchHistoryUseCase;
    private final RecordWatchUseCase recordWatchUseCase;
    private final RemoveFromWatchHistoryUseCase removeFromWatchHistoryUseCase;
    private final ClearWatchHistoryUseCase clearWatchHistoryUseCase;

    public WatchHistoryController(ListWatchHistoryUseCase listWatchHistoryUseCase,
                                  RecordWatchUseCase recordWatchUseCase,
                                  RemoveFromWatchHistoryUseCase removeFromWatchHistoryUseCase,
                                  ClearWatchHistoryUseCase clearWatchHistoryUseCase) {
        this.listWatchHistoryUseCase = listWatchHistoryUseCase;
        this.recordWatchUseCase = recordWatchUseCase;
        this.removeFromWatchHistoryUseCase = removeFromWatchHistoryUseCase;
        this.clearWatchHistoryUseCase = clearWatchHistoryUseCase;
    }

    /** Last watched first. */
    @GetMapping
    @Operation(summary = "My watch history", description = "One entry per video, last watched first.")
    @ApiResponse(responseCode = "200", description = "A page of watched videos")
    public WatchHistoryPageResponse listWatchHistory(
            Authentication authentication,
            @Parameter(description = "Page number, from 0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size (clamped by the server)")
            @RequestParam(defaultValue = "" + ListWatchHistoryUseCase.DEFAULT_PAGE_SIZE) int size) {
        return WatchHistoryPageResponse.from(
                listWatchHistoryUseCase.listWatchHistory(authentication.getName(), page, size));
    }

    /** The watch page sends it when a signed-in user opens a video. PUT: sending it twice leaves one entry. */
    @PutMapping("/{videoId}")
    @Operation(summary = "Add a video to my history",
            description = "The watch page sends it when a video opens. Watching it again moves it to the top; "
                    + "it is never repeated.")
    @ApiResponse(responseCode = "204", description = "Recorded")
    @ApiResponse(responseCode = "404", description = "No video with that id")
    public ResponseEntity<Void> recordWatch(Authentication authentication, @PathVariable Long videoId) {
        recordWatchUseCase.recordWatch(authentication.getName(), videoId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{videoId}")
    @Operation(summary = "Remove a video from my history")
    @ApiResponse(responseCode = "204", description = "Removed (or it was not there)")
    public ResponseEntity<Void> removeFromWatchHistory(Authentication authentication, @PathVariable Long videoId) {
        removeFromWatchHistoryUseCase.removeFromWatchHistory(authentication.getName(), videoId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    @Operation(summary = "Clear my history")
    @ApiResponse(responseCode = "204", description = "History cleared")
    public ResponseEntity<Void> clearWatchHistory(Authentication authentication) {
        clearWatchHistoryUseCase.clearWatchHistory(authentication.getName());
        return ResponseEntity.noContent().build();
    }
}
