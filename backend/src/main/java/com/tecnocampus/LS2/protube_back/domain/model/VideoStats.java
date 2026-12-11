package com.tecnocampus.LS2.protube_back.domain.model;

import java.time.Instant;

/**
 * Metrics of one video for its owner's analytics (US-11): how many times it was opened, how many likes the video got
 * (D29), how many comments and replies it has, and how many likes those comments got. {@code fileKey} gives its
 * thumbnail in the video store.
 */
public record VideoStats(Long videoId, String fileKey, String title, Instant publishedAt, long views, long likes,
                         long comments, long commentLikes) {
}
