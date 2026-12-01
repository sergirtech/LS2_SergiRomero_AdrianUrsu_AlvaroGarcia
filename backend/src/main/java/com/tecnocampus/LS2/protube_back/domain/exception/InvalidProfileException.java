package com.tecnocampus.LS2.protube_back.domain.exception;

/** A profile change breaks a rule (description too long, avatar not a supported image...). Answered with 400. */
public class InvalidProfileException extends RuntimeException {

    public InvalidProfileException(String message) {
        super(message);
    }
}
