package com.tecnocampus.LS2.protube_back.infrastructure.web.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.tecnocampus.LS2.protube_back.domain.model.ChannelAnalytics;
import com.tecnocampus.LS2.protube_back.domain.model.VideoStats;

import java.time.Instant;
import java.util.List;

/** Body of {@code GET /api/analytics} (US-11). {@code videos} is empty when the user has no uploads. */
public record AnalyticsResponse(Totals totals, List<VideoRow> videos) {

    public static AnalyticsResponse from(ChannelAnalytics analytics) {
        return new AnalyticsResponse(
                new Totals(analytics.videos().size(), analytics.totalViews(), analytics.totalLikes(),
                        analytics.totalComments(),
                        analytics.totalCommentLikes()),
                analytics.videos().stream().map(VideoRow::from).toList());
    }

    public record Totals(int videos, long views, long likes, long comments, long commentLikes) {
    }

    public record VideoRow(Long id, String fileKey, String title, @JsonFormat(shape = JsonFormat.Shape.STRING) Instant publishedAt,
                           long views, long likes, long comments, long commentLikes) {
        static VideoRow from(VideoStats stats) {
            return new VideoRow(stats.videoId(), stats.fileKey(), stats.title(), stats.publishedAt(), stats.views(),
                    stats.likes(), stats.comments(), stats.commentLikes());
        }
    }
}
