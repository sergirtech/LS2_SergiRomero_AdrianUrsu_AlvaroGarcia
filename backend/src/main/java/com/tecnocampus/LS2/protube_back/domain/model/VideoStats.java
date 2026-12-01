package com.tecnocampus.LS2.protube_back.domain.model;

import java.time.Instant;

/**
 * Metrics of one video for its owner's analytics (US-11): how many times it was opened, how many comments and
 * replies it has, and how many likes those comments got.
 */
public record VideoStats(Long videoId, String title, Instant publishedAt, long views, long comments,
                         long commentLikes) {
}
