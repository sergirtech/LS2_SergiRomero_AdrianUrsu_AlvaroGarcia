package com.tecnocampus.LS2.protube_back.application.port.in;

/** Input port: empties the signed-in user's watch history. */
public interface ClearWatchHistoryUseCase {
    void clearWatchHistory(String userEmail);
}
