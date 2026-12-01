package com.tecnocampus.LS2.protube_back.application.port.in;

import com.tecnocampus.LS2.protube_back.domain.model.PageResult;
import com.tecnocampus.LS2.protube_back.domain.model.Video;

/**
 * Input port: search the catalog (US-08). Videos matching every word of the query, most relevant first; a blank
 * query returns the whole catalog, like {@link ListVideosUseCase}.
 */
public interface SearchVideosUseCase {
    PageResult<Video> searchVideos(String query, int page, int size);
}
