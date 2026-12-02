package com.tecnocampus.LS2.protube_back.application.port.in;

import com.tecnocampus.LS2.protube_back.domain.model.ChannelAnalytics;

/** Input port: the metrics of the videos the authenticated user uploaded (US-11). */
public interface GetMyAnalyticsUseCase {
    ChannelAnalytics getMyAnalytics(String ownerEmail);
}
