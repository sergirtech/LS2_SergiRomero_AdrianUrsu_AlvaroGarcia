package com.tecnocampus.LS2.protube_back.domain.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChannelAnalyticsTest {

    private static VideoStats stats(long id, long views, long comments, long commentLikes) {
        return stats(id, views, 0, comments, commentLikes);
    }

    private static VideoStats stats(long id, long views, long likes, long comments, long commentLikes) {
        return new VideoStats(id, "key-" + id, "Video " + id, Instant.EPOCH, views, likes, comments, commentLikes);
    }

    @Test
    void mostViewedFirstAndNewestFirstOnATie() {
        ChannelAnalytics analytics = new ChannelAnalytics(List.of(stats(1, 5, 0, 0), stats(2, 9, 0, 0),
                stats(3, 5, 0, 0)));

        assertEquals(List.of(2L, 3L, 1L), analytics.videos().stream().map(VideoStats::videoId).toList());
    }

    @Test
    void addsUpTheTotals() {
        ChannelAnalytics analytics = new ChannelAnalytics(List.of(stats(1, 5, 6, 2, 1), stats(2, 9, 1, 3, 4)));

        assertEquals(14, analytics.totalViews());
        assertEquals(7, analytics.totalLikes());
        assertEquals(5, analytics.totalComments());
        assertEquals(5, analytics.totalCommentLikes());
        assertFalse(analytics.isEmpty());
    }

    @Test
    void noVideosIsAnEmptyAnalyticsWithZeroTotals() {
        ChannelAnalytics analytics = new ChannelAnalytics(List.of());

        assertTrue(analytics.isEmpty());
        assertEquals(0, analytics.totalViews());
        assertEquals(0, analytics.totalLikes());
        assertEquals(0, analytics.totalComments());
        assertEquals(0, analytics.totalCommentLikes());
    }

    @Test
    void laterChangesToTheGivenListDontChangeIt() {
        List<VideoStats> rows = new ArrayList<>(List.of(stats(1, 5, 0, 0)));
        ChannelAnalytics analytics = new ChannelAnalytics(rows);

        rows.add(stats(2, 9, 0, 0));

        assertEquals(1, analytics.videos().size());
    }
}
