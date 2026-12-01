package com.tecnocampus.LS2.protube_back.domain.model;

import com.tecnocampus.LS2.protube_back.domain.exception.InvalidProfileException;

import java.time.Instant;
import java.util.Arrays;
import java.util.Objects;

/**
 * Profile picture of a user (US-03). The type comes from the file's own bytes, never from the name or the
 * Content-Type the browser sent, so a renamed file can't be served as an image. Only PNG, JPEG and WebP: SVG is
 * left out on purpose because it can carry scripts.
 */
public record Avatar(String contentType, byte[] content, Instant updatedAt) {

    public static final int MAX_BYTES = 2 * 1024 * 1024;

    public Avatar {
        content = content.clone();
    }

    /**
     * @throws InvalidProfileException if the file is empty, bigger than {@link #MAX_BYTES} or not a PNG/JPEG/WebP
     */
    public static Avatar of(byte[] content, Instant updatedAt) {
        if (content == null || content.length == 0) {
            throw new InvalidProfileException("Choose an image for your avatar");
        }
        if (content.length > MAX_BYTES) {
            throw new InvalidProfileException("The avatar must be 2 MB or smaller");
        }
        return new Avatar(detectType(content), content, updatedAt);
    }

    private static String detectType(byte[] bytes) {
        if (startsWith(bytes, 0, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)) {
            return "image/png";
        }
        if (startsWith(bytes, 0, 0xFF, 0xD8, 0xFF)) {
            return "image/jpeg";
        }
        if (startsWith(bytes, 0, 'R', 'I', 'F', 'F') && startsWith(bytes, 8, 'W', 'E', 'B', 'P')) {
            return "image/webp";
        }
        throw new InvalidProfileException("The avatar must be a PNG, JPEG or WebP image");
    }

    private static boolean startsWith(byte[] bytes, int offset, int... expected) {
        if (bytes.length < offset + expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if ((bytes[offset + i] & 0xFF) != expected[i]) {
                return false;
            }
        }
        return true;
    }

    @Override
    public byte[] content() {
        return content.clone();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Avatar avatar
                && contentType.equals(avatar.contentType)
                && Arrays.equals(content, avatar.content)
                && Objects.equals(updatedAt, avatar.updatedAt);
    }

    @Override
    public int hashCode() {
        return 31 * Objects.hash(contentType, updatedAt) + Arrays.hashCode(content);
    }

    @Override
    public String toString() {
        return "Avatar[" + contentType + ", " + content.length + " bytes, " + updatedAt + "]";
    }
}
