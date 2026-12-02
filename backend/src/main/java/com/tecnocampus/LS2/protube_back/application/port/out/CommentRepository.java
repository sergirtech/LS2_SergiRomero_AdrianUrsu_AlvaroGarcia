package com.tecnocampus.LS2.protube_back.application.port.out;

import com.tecnocampus.LS2.protube_back.domain.model.Comment;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Output port: comment persistence. */
public interface CommentRepository {
    Comment save(Comment comment);

    /** All or nothing, so an interrupted import is repeated completely on the next startup. */
    void saveAll(List<Comment> comments);

    Optional<Comment> findById(Long id);

    /** Comments and replies of the video, newest first. */
    List<Comment> findByVideoId(Long videoId);

    /** Whether the video has comments without a ProTube author, i.e. imported from the store. */
    boolean existsImportedByVideoId(Long videoId);

    /** Comments and replies of each video, by video id; videos without comments are absent (US-11). */
    Map<Long, Long> countByVideoIds(Collection<Long> videoIds);
}
