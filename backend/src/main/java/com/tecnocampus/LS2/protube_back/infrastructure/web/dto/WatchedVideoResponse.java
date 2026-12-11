package com.tecnocampus.LS2.protube_back.infrastructure.web.dto;

import com.tecnocampus.LS2.protube_back.domain.model.WatchedVideo;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.Instant;

/** One entry of the watch history: the video and when the user last watched it (ISO-8601). */
public record WatchedVideoResponse(VideoSummaryResponse video,
                                   @JsonFormat(shape = JsonFormat.Shape.STRING) Instant watchedAt) {
    public static WatchedVideoResponse from(WatchedVideo entry) {
        return new WatchedVideoResponse(VideoSummaryResponse.from(entry.video()), entry.watchedAt());
    }
}
