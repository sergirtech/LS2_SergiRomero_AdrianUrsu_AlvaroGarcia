package com.tecnocampus.LS2.protube_back.domain.model;

/**
 * Likes of a comment (US-10) or a video (D29) after a user likes or unlikes it, and whether that user likes it now.
 */
public record LikeState(long likeCount, boolean liked) {
}
