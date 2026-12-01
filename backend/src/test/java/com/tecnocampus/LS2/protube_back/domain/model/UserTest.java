package com.tecnocampus.LS2.protube_back.domain.model;

import org.junit.jupiter.api.Test;

import com.tecnocampus.LS2.protube_back.domain.exception.InvalidProfileException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UserTest {

    @Test
    void normalizeEmailTrimsAndLowercases() {
        assertEquals("sergi@mail.com", User.normalizeEmail("  Sergi@MAIL.com "));
    }

    @Test
    void registerCreatesUnsavedUserWithNormalizedFields() {
        User user = User.register(" Sergi@Mail.com ", " sergi ", "hashed");

        assertNull(user.getId());
        assertEquals("sergi@mail.com", user.getEmail());
        assertEquals("sergi", user.getUsername());
        assertEquals("hashed", user.getPasswordHash());
        assertNull(user.getDescription());
    }

    @Test
    void withDescriptionTrimsAndKeepsTheOtherFields() {
        User user = new User(1L, "sergi@mail.com", "sergi", "hashed").withDescription("  I film the sea  ");

        assertEquals("I film the sea", user.getDescription());
        assertEquals(1L, user.getId());
        assertEquals("sergi@mail.com", user.getEmail());
        assertEquals("sergi", user.getUsername());
        assertEquals("hashed", user.getPasswordHash());
    }

    @Test
    void blankOrNullDescriptionClearsIt() {
        User user = new User(1L, "sergi@mail.com", "sergi", "hashed", "Old text");

        assertNull(user.withDescription("   ").getDescription());
        assertNull(user.withDescription(null).getDescription());
    }

    @Test
    void descriptionHasAMaximumLength() {
        User user = new User(1L, "sergi@mail.com", "sergi", "hashed");

        assertEquals(User.MAX_DESCRIPTION_LENGTH,
                user.withDescription("a".repeat(User.MAX_DESCRIPTION_LENGTH)).getDescription().length());
        InvalidProfileException error = assertThrows(InvalidProfileException.class,
                () -> user.withDescription("a".repeat(User.MAX_DESCRIPTION_LENGTH + 1)));
        assertEquals("The description must be 500 characters or fewer", error.getMessage());
    }
}
