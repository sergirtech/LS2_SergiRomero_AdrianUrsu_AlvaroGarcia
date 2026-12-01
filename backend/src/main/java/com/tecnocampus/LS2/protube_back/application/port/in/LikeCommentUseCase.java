package com.tecnocampus.LS2.protube_back.application.port.in;

import com.tecnocampus.LS2.protube_back.domain.model.LikeState;

/** Input port: a registered user likes or unlikes a comment or reply (US-10). Both can be repeated safely. */
public interface LikeCommentUseCase {
    LikeState likeComment(String userEmail, Long commentId);

    LikeState unlikeComment(String userEmail, Long commentId);
}
