package com.tecnocampus.LS2.protube_back.domain.exception;

/** No comment with that id (US-10: reply to or like a comment). Mapped to 404. */
public class CommentNotFoundException extends RuntimeException {
    public CommentNotFoundException(Long commentId) {
        super("Comment " + commentId + " not found");
    }
}
