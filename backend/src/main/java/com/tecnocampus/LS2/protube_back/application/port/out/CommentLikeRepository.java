package com.tecnocampus.LS2.protube_back.application.port.out;

import java.util.Collection;
import java.util.Map;
import java.util.Set;

/** Output port: likes of comments (US-10). A user likes a comment at most once. */
public interface CommentLikeRepository {
    /** Does nothing if the user already likes the comment. */
    void like(Long commentId, Long userId);

    /** Does nothing if the user doesn't like the comment. */
    void unlike(Long commentId, Long userId);

    long countByCommentId(Long commentId);

    /** Likes of every liked comment (and reply) of the video, by comment id; comments with no likes are absent. */
    Map<Long, Long> countByVideoId(Long videoId);

    /** Ids of the comments (and replies) of the video that the user likes. */
    Set<Long> findLikedCommentIds(Long videoId, Long userId);

    /** Likes of all the comments (and replies) of each video, by video id; videos without likes are absent (US-11). */
    Map<Long, Long> countByVideoIds(Collection<Long> videoIds);
}
