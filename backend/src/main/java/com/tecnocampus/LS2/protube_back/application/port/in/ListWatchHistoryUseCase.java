package com.tecnocampus.LS2.protube_back.application.port.in;

import com.tecnocampus.LS2.protube_back.domain.model.PageResult;
import com.tecnocampus.LS2.protube_back.domain.model.WatchedVideo;

/** Input port: the signed-in user's watch history, last watched first. */
public interface ListWatchHistoryUseCase {
    int DEFAULT_PAGE_SIZE = 20;
    int MAX_PAGE_SIZE = 50;

    /** Out-of-range page and size values are clamped, like the catalog. */
    PageResult<WatchedVideo> listWatchHistory(String userEmail, int page, int size);
}
