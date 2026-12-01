package com.tecnocampus.LS2.protube_back.infrastructure.web.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.tecnocampus.LS2.protube_back.domain.model.Comment;
import com.tecnocampus.LS2.protube_back.domain.model.CommentThread;

import java.time.Instant;
import java.util.List;

/**
 * A comment or reply (US-09, US-10). {@code authorId} is null for comments imported from the videoGrabber;
 * {@code parentId} is null for a top-level comment. {@code likedByMe} is always false for visitors, and
 * {@code replies} (oldest first) is always empty for a reply.
 */
// ISO-8601 string: @EnableWebMvc (MvcConfig) bypasses Boot's Jackson defaults, which would write a number.
public record CommentResponse(Long id, Long parentId, Long authorId, String authorName, String text,
                              @JsonFormat(shape = JsonFormat.Shape.STRING) Instant createdAt, long likeCount,
                              boolean likedByMe, List<CommentResponse> replies) {

    public static CommentResponse from(CommentThread thread) {
        Comment comment = thread.comment();
        return new CommentResponse(comment.id(), comment.parentId(), comment.authorId(), comment.authorName(),
                comment.text(), comment.createdAt(), thread.likeCount(), thread.likedByMe(),
                thread.replies().stream().map(CommentResponse::from).toList());
    }

    /** A comment or reply just written. */
    public static CommentResponse from(Comment comment) {
        return from(CommentThread.of(comment));
    }
}
