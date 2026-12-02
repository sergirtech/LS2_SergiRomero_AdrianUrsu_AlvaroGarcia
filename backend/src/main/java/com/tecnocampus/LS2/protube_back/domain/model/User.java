package com.tecnocampus.LS2.protube_back.domain.model;

import com.tecnocampus.LS2.protube_back.domain.exception.InvalidProfileException;

import java.util.Locale;

/**
 * Domain user: plain Java, no JPA or Spring. The persistence adapter maps it to the {@code app_user} table.
 * The description is the public "about" text of the profile (US-03); {@code null} when the user hasn't written one.
 */
public class User {

    public static final int MAX_DESCRIPTION_LENGTH = 500;

    private final Long id;
    private final String email;
    private final String username;
    private final String passwordHash;
    private final String description;

    public User(Long id, String email, String username, String passwordHash) {
        this(id, email, username, passwordHash, null);
    }

    public User(Long id, String email, String username, String passwordHash, String description) {
        this.id = id;
        this.email = email;
        this.username = username;
        this.passwordHash = passwordHash;
        this.description = description;
    }

    /** New user that is not stored yet (no id), with the email normalized and the username trimmed. */
    public static User register(String email, String username, String passwordHash) {
        return new User(null, normalizeEmail(email), username.trim(), passwordHash);
    }

    /** Trim + lowercase with {@link Locale#ROOT} (docs/decisions.md D4). Use it wherever an email is stored or looked up. */
    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Same user with a new profile description: trimmed, blank means "no description".
     *
     * @throws InvalidProfileException if it is longer than {@link #MAX_DESCRIPTION_LENGTH}
     */
    public User withDescription(String newDescription) {
        String trimmed = newDescription == null ? "" : newDescription.trim();
        if (trimmed.length() > MAX_DESCRIPTION_LENGTH) {
            throw new InvalidProfileException(
                    "The description must be " + MAX_DESCRIPTION_LENGTH + " characters or fewer");
        }
        return new User(id, email, username, passwordHash, trimmed.isEmpty() ? null : trimmed);
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getDescription() {
        return description;
    }
}
