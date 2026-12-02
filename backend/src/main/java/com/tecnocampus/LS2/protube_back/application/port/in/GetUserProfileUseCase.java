package com.tecnocampus.LS2.protube_back.application.port.in;

import com.tecnocampus.LS2.protube_back.domain.model.Avatar;

import java.util.Optional;

/** Input port: public profile data, readable by anyone (US-03). */
public interface GetUserProfileUseCase {

    /**
     * @throws com.tecnocampus.LS2.protube_back.domain.exception.ProfileNotFoundException if no user has that id
     */
    UserProfile getProfile(Long userId);

    /** The user's avatar, empty when the user has none or doesn't exist. */
    Optional<Avatar> getAvatar(Long userId);
}
