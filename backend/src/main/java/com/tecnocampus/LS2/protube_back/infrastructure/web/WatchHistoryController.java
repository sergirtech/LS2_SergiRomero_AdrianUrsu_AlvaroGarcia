package com.tecnocampus.LS2.protube_back.infrastructure.web;

import com.tecnocampus.LS2.protube_back.application.port.in.ClearWatchHistoryUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.ListWatchHistoryUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.RecordWatchUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.RemoveFromWatchHistoryUseCase;
import com.tecnocampus.LS2.protube_back.infrastructure.web.dto.WatchHistoryPageResponse;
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
    public WatchHistoryPageResponse listWatchHistory(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + ListWatchHistoryUseCase.DEFAULT_PAGE_SIZE) int size) {
        return WatchHistoryPageResponse.from(
                listWatchHistoryUseCase.listWatchHistory(authentication.getName(), page, size));
    }

    /** The watch page sends it when a signed-in user opens a video. PUT: sending it twice leaves one entry. */
    @PutMapping("/{videoId}")
    public ResponseEntity<Void> recordWatch(Authentication authentication, @PathVariable Long videoId) {
        recordWatchUseCase.recordWatch(authentication.getName(), videoId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{videoId}")
    public ResponseEntity<Void> removeFromWatchHistory(Authentication authentication, @PathVariable Long videoId) {
        removeFromWatchHistoryUseCase.removeFromWatchHistory(authentication.getName(), videoId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> clearWatchHistory(Authentication authentication) {
        clearWatchHistoryUseCase.clearWatchHistory(authentication.getName());
        return ResponseEntity.noContent().build();
    }
}
