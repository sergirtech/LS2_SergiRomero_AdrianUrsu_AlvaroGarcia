package com.tecnocampus.LS2.protube_back.application.port.in;

import com.tecnocampus.LS2.protube_back.domain.model.PageResult;
import com.tecnocampus.LS2.protube_back.domain.model.Video;

/** Input port: the videos a user uploaded, newest first, for their public profile (US-03). */
public interface ListUserVideosUseCase {

    /**
     * @throws com.tecnocampus.LS2.protube_back.domain.exception.ProfileNotFoundException if no user has that id
     */
    PageResult<Video> listUserVideos(Long userId, int page, int size);
}
