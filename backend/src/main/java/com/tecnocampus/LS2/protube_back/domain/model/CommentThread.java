package com.tecnocampus.LS2.protube_back.domain.model;

import java.util.List;

/**
 * A comment as a viewer sees it (US-10): its likes, whether the viewer likes it, and its replies, oldest first.
 * Replies only nest one level, so the replies of a reply are always empty.
 */
public record CommentThread(Comment comment, long likeCount, boolean likedByMe, List<CommentThread> replies) {

    public CommentThread {
        replies = List.copyOf(replies);
    }

    /** A comment or reply just written: nobody likes it and it has no replies yet. */
    public static CommentThread of(Comment comment) {
        return new CommentThread(comment, 0, false, List.of());
    }
}
