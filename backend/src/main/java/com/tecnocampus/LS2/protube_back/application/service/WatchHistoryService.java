package com.tecnocampus.LS2.protube_back.application.service;

import com.tecnocampus.LS2.protube_back.application.port.in.ClearWatchHistoryUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.ListWatchHistoryUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.RecordWatchUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.RemoveFromWatchHistoryUseCase;
import com.tecnocampus.LS2.protube_back.application.port.out.UserRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.VideoRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.WatchHistoryRepository;
import com.tecnocampus.LS2.protube_back.domain.exception.UserNotFoundException;
import com.tecnocampus.LS2.protube_back.domain.exception.VideoNotFoundException;
import com.tecnocampus.LS2.protube_back.domain.model.PageResult;
import com.tecnocampus.LS2.protube_back.domain.model.User;
import com.tecnocampus.LS2.protube_back.domain.model.WatchedVideo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;

/** Watch history of the signed-in user: what they opened, last watched first. */
@Service
public class WatchHistoryService implements RecordWatchUseCase, ListWatchHistoryUseCase,
        RemoveFromWatchHistoryUseCase, ClearWatchHistoryUseCase {

    private final WatchHistoryRepository historyRepository;
    private final VideoRepository videoRepository;
    private final UserRepository userRepository;
    private final Clock clock;

    @Autowired
    public WatchHistoryService(WatchHistoryRepository historyRepository, VideoRepository videoRepository,
                               UserRepository userRepository) {
        this(historyRepository, videoRepository, userRepository, Clock.systemUTC());
    }

    /** For tests: a fixed clock makes the watch time predictable. */
    WatchHistoryService(WatchHistoryRepository historyRepository, VideoRepository videoRepository,
                        UserRepository userRepository, Clock clock) {
        this.historyRepository = historyRepository;
        this.videoRepository = videoRepository;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    @Override
    public void recordWatch(String userEmail, Long videoId) {
        Long userId = userIdOf(userEmail);
        if (videoRepository.findById(videoId).isEmpty()) {
            throw new VideoNotFoundException(videoId);
        }
        historyRepository.record(userId, videoId, Instant.now(clock));
    }

    @Override
    public PageResult<WatchedVideo> listWatchHistory(String userEmail, int page, int size) {
        return historyRepository.findPage(userIdOf(userEmail), Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE));
    }

    @Override
    public void removeFromWatchHistory(String userEmail, Long videoId) {
        historyRepository.remove(userIdOf(userEmail), videoId);
    }

    @Override
    public void clearWatchHistory(String userEmail) {
        historyRepository.clear(userIdOf(userEmail));
    }

    private Long userIdOf(String email) {
        return userRepository.findByEmail(User.normalizeEmail(email))
                .map(User::getId)
                .orElseThrow(() -> new UserNotFoundException("User not found"));
    }
}
