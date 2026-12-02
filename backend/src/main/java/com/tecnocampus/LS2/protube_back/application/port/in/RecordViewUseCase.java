package com.tecnocampus.LS2.protube_back.application.port.in;

/** Input port: counts one view of a video when someone opens it (US-11). */
public interface RecordViewUseCase {
    /** @throws com.tecnocampus.LS2.protube_back.domain.exception.VideoNotFoundException if the video doesn't exist */
    void recordView(Long videoId);
}
