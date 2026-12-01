package com.tecnocampus.LS2.protube_back.domain.model;

/** Likes of a comment after a user likes or unlikes it (US-10), and whether that user likes it now. */
public record LikeState(long likeCount, boolean liked) {
}
