package com.tecnocampus.LS2.protube_back.application.port.in;

import com.tecnocampus.LS2.protube_back.domain.model.User;

import java.time.Instant;

/**
 * What a profile page shows (US-03): the user, when the avatar last changed ({@code null} without avatar, used to
 * build a cache-busting avatar URL) and how many videos the user uploaded.
 */
public record UserProfile(User user, Instant avatarUpdatedAt, long videoCount) {
}
