package com.tecnocampus.LS2.protube_back.application.port.in;

import com.tecnocampus.LS2.protube_back.domain.model.LikeState;

/**
 * Input port: likes of a video (improvement, docs/decisions.md D29). Anyone can read them; a registered user likes or
 * unlikes a video, and both can be repeated safely.
 */
public interface LikeVideoUseCase {
    /** Likes of the video and whether the viewer likes it; {@code viewerEmail} is null for a visitor. */
    LikeState getVideoLikes(Long videoId, String viewerEmail);

    LikeState likeVideo(String userEmail, Long videoId);

    LikeState unlikeVideo(String userEmail, Long videoId);
}
