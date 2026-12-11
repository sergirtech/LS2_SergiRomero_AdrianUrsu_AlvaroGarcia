package com.tecnocampus.LS2.protube_back.application.port.out;

import java.util.Collection;
import java.util.Map;

/** Output port: likes users give to videos in ProTube (D29). A user likes a video at most once. */
public interface VideoLikeRepository {
    /** Does nothing if the user already likes the video. */
    void like(Long videoId, Long userId);

    /** Does nothing if the user doesn't like the video. */
    void unlike(Long videoId, Long userId);

    long countByVideoId(Long videoId);

    boolean isLikedBy(Long videoId, Long userId);

    /** ProTube likes of each video, by video id; videos without likes are absent (analytics, US-11). */
    Map<Long, Long> countByVideoIds(Collection<Long> videoIds);
}
