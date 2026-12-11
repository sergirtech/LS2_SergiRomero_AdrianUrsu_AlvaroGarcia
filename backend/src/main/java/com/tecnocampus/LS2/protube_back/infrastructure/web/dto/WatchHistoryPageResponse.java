package com.tecnocampus.LS2.protube_back.infrastructure.web.dto;

import com.tecnocampus.LS2.protube_back.domain.model.PageResult;
import com.tecnocampus.LS2.protube_back.domain.model.WatchedVideo;

import java.util.List;

public record WatchHistoryPageResponse(List<WatchedVideoResponse> items, int page, int size, long totalItems,
                                       boolean hasNext) {
    public static WatchHistoryPageResponse from(PageResult<WatchedVideo> result) {
        return new WatchHistoryPageResponse(result.items().stream().map(WatchedVideoResponse::from).toList(),
                result.page(), result.size(), result.totalItems(), result.hasNext());
    }
}
