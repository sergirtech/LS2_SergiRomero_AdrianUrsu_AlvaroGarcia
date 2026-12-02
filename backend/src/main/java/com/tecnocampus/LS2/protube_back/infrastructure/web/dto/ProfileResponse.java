package com.tecnocampus.LS2.protube_back.infrastructure.web.dto;

import com.tecnocampus.LS2.protube_back.application.port.in.UserProfile;

/**
 * Public profile (US-03). No email: anyone can read it. {@code avatarVersion} is {@code null} without avatar; the
 * frontend adds it to {@code /api/users/{id}/avatar?v=} so a new picture is never hidden by the browser cache.
 */
public record ProfileResponse(Long id, String username, String description, Long avatarVersion, long videoCount) {

    public static ProfileResponse from(UserProfile profile) {
        return new ProfileResponse(
                profile.user().getId(),
                profile.user().getUsername(),
                profile.user().getDescription(),
                profile.avatarUpdatedAt() == null ? null : profile.avatarUpdatedAt().toEpochMilli(),
                profile.videoCount());
    }
}
