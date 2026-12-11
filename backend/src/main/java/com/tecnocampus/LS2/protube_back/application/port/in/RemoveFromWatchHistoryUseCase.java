package com.tecnocampus.LS2.protube_back.application.port.in;

/** Input port: removes one video from the signed-in user's watch history. Nothing happens if it isn't there. */
public interface RemoveFromWatchHistoryUseCase {
    void removeFromWatchHistory(String userEmail, Long videoId);
}
