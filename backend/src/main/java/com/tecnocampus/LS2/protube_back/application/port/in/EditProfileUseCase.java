package com.tecnocampus.LS2.protube_back.application.port.in;

/**
 * Input port: the signed-in user edits their own profile (US-03). The user is always the one of the session, so
 * nobody can edit someone else's profile. Every method returns the updated profile so the page can show it at once.
 */
public interface EditProfileUseCase {

    /**
     * @throws com.tecnocampus.LS2.protube_back.domain.exception.InvalidProfileException if the description is too long
     */
    UserProfile updateDescription(String email, String description);

    /**
     * @throws com.tecnocampus.LS2.protube_back.domain.exception.InvalidProfileException if it is not a supported image
     */
    UserProfile updateAvatar(String email, byte[] content);

    UserProfile deleteAvatar(String email);
}
