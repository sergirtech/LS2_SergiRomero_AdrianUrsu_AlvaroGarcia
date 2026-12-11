package com.tecnocampus.LS2.protube_back.infrastructure.web.dto;

import com.tecnocampus.LS2.protube_back.domain.model.LikeState;

/** Answer of PUT / DELETE /api/comments/{id}/like (US-10) and GET / PUT / DELETE /api/videos/{id}/like (D29). */
public record LikeResponse(long likeCount, boolean liked) {
    public static LikeResponse from(LikeState state) {
        return new LikeResponse(state.likeCount(), state.liked());
    }
}
