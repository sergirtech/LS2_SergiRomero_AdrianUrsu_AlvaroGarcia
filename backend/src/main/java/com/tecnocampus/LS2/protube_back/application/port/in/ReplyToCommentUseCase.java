package com.tecnocampus.LS2.protube_back.application.port.in;

import com.tecnocampus.LS2.protube_back.domain.model.Comment;

/** Input port: a registered user replies to a comment or to a reply (US-10). */
public interface ReplyToCommentUseCase {
    Comment replyToComment(String authorEmail, Long commentId, String text);
}
