package com.tecnocampus.LS2.protube_back.application.port.out;

import com.tecnocampus.LS2.protube_back.domain.model.PageResult;
import com.tecnocampus.LS2.protube_back.domain.model.WatchedVideo;

import java.time.Instant;

/** Output port: users' watch history. One entry per user and video, with the last time it was watched. */
public interface WatchHistoryRepository {
    /** Adds the entry, or updates its time if the user already watched the video. */
    void record(Long userId, Long videoId, Instant watchedAt);

    /** The user's entries, last watched first. */
    PageResult<WatchedVideo> findPage(Long userId, int page, int size);

    /** Does nothing if the video is not in the user's history. */
    void remove(Long userId, Long videoId);

    void clear(Long userId);
}
