package com.tecnocampus.LS2.protube_back.domain.model;

import java.util.Comparator;
import java.util.List;
import java.util.function.ToLongFunction;

/**
 * Analytics of the videos a user uploaded (US-11): one row per video, most viewed first (newest first on a tie), and
 * the totals. A user without uploads has an empty analytics, not an error.
 */
public record ChannelAnalytics(List<VideoStats> videos) {

    private static final Comparator<VideoStats> MOST_VIEWED_FIRST = Comparator
            .comparingLong(VideoStats::views).reversed()
            .thenComparing(VideoStats::videoId, Comparator.reverseOrder());

    public ChannelAnalytics {
        videos = videos.stream().sorted(MOST_VIEWED_FIRST).toList();
    }

    public boolean isEmpty() {
        return videos.isEmpty();
    }

    public long totalViews() {
        return sum(VideoStats::views);
    }

    public long totalLikes() {
        return sum(VideoStats::likes);
    }

    public long totalComments() {
        return sum(VideoStats::comments);
    }

    public long totalCommentLikes() {
        return sum(VideoStats::commentLikes);
    }

    private long sum(ToLongFunction<VideoStats> metric) {
        return videos.stream().mapToLong(metric).sum();
    }
}
