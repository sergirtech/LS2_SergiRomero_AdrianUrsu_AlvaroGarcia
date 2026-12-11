package com.tecnocampus.LS2.protube_back.domain.model;

import java.time.Instant;
import java.util.Objects;

/** A video in a user's watch history, with the last time the user opened it. */
public record WatchedVideo(Video video, Instant watchedAt) {

    public WatchedVideo {
        Objects.requireNonNull(video, "video");
        Objects.requireNonNull(watchedAt, "watchedAt");
    }
}
