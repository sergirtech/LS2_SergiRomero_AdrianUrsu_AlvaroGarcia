package com.tecnocampus.LS2.protube_back.application.port.in;

/** Input port: the signed-in user opened a video, so it goes to the top of their watch history. */
public interface RecordWatchUseCase {
    /**
     * Adds the video to the history, or moves it to the top if it is already there (one entry per video).
     *
     * @throws com.tecnocampus.LS2.protube_back.domain.exception.VideoNotFoundException if the video doesn't exist
     */
    void recordWatch(String userEmail, Long videoId);
}
