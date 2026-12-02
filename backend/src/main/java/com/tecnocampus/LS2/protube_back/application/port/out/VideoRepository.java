package com.tecnocampus.LS2.protube_back.application.port.out;

import com.tecnocampus.LS2.protube_back.domain.model.PageResult;
import com.tecnocampus.LS2.protube_back.domain.model.SearchQuery;
import com.tecnocampus.LS2.protube_back.domain.model.Video;

import java.util.List;
import java.util.Optional;

/** Output port: video persistence. */
public interface VideoRepository {
    Video save(Video video);

    Optional<Video> findById(Long id);

    PageResult<Video> findPage(int page, int size);

    /** Videos of one owner, newest first. */
    PageResult<Video> findPageByOwner(Long ownerId, int page, int size);

    /** Every video of one owner, newest first (US-11). */
    List<Video> findAllByOwner(Long ownerId);

    /** Videos matching every term of a non-empty query, most relevant first (US-08). */
    PageResult<Video> search(SearchQuery query, int page, int size);
    long countByOwner(Long ownerId);

    Optional<Video> findByFileKey(String fileKey);

    boolean existsByFileKey(String fileKey);

    void deleteById(Long id);

    /** Adds one view in the database, safe with concurrent views (US-11). @return false if the video doesn't exist */
    boolean incrementViewCount(Long id);
}
