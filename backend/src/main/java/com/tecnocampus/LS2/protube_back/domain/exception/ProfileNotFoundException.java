package com.tecnocampus.LS2.protube_back.domain.exception;

/**
 * No user has that id. Separate from {@link UserNotFoundException}, which means "the signed-in user no longer exists"
 * and is answered with 401: an unknown public profile is a 404.
 */
public class ProfileNotFoundException extends RuntimeException {

    public ProfileNotFoundException(Long userId) {
        super("User " + userId + " not found");
    }
}
