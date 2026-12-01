package com.tecnocampus.LS2.protube_back.domain.model;

import com.tecnocampus.LS2.protube_back.domain.exception.InvalidProfileException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AvatarTest {

    private static final byte[] PNG = AvatarFixtures.PNG;
    private static final byte[] JPEG = AvatarFixtures.JPEG;
    private static final byte[] WEBP = AvatarFixtures.WEBP;
    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    @Test
    void detectsTheTypeFromTheBytes() {
        assertEquals("image/png", Avatar.of(PNG, NOW).contentType());
        assertEquals("image/jpeg", Avatar.of(JPEG, NOW).contentType());
        assertEquals("image/webp", Avatar.of(WEBP, NOW).contentType());
        assertEquals(NOW, Avatar.of(PNG, NOW).updatedAt());
    }

    @Test
    void rejectsFilesThatAreNotASupportedImage() {
        byte[] svg = "<svg xmlns=\"http://www.w3.org/2000/svg\"><script/></svg>".getBytes(StandardCharsets.UTF_8);
        byte[] gif = "GIF89a....".getBytes(StandardCharsets.ISO_8859_1);
        byte[] riffNotWebp = "RIFF\0\0\0\0WAVEfmt ".getBytes(StandardCharsets.ISO_8859_1);

        for (byte[] content : new byte[][]{svg, gif, riffNotWebp, {(byte) 0x89, 'P'}}) {
            InvalidProfileException error = assertThrows(InvalidProfileException.class, () -> Avatar.of(content, NOW));
            assertEquals("The avatar must be a PNG, JPEG or WebP image", error.getMessage());
        }
    }

    @Test
    void rejectsEmptyAndTooBigFiles() {
        assertEquals("Choose an image for your avatar",
                assertThrows(InvalidProfileException.class, () -> Avatar.of(new byte[0], NOW)).getMessage());
        assertEquals("Choose an image for your avatar",
                assertThrows(InvalidProfileException.class, () -> Avatar.of(null, NOW)).getMessage());

        byte[] big = Arrays.copyOf(PNG, Avatar.MAX_BYTES + 1);
        assertEquals("The avatar must be 2 MB or smaller",
                assertThrows(InvalidProfileException.class, () -> Avatar.of(big, NOW)).getMessage());
        assertEquals("image/png", Avatar.of(Arrays.copyOf(PNG, Avatar.MAX_BYTES), NOW).contentType());
    }

    @Test
    void contentCannotBeChangedFromOutside() {
        byte[] original = PNG.clone();
        Avatar avatar = Avatar.of(original, NOW);

        original[10] = 99;
        avatar.content()[9] = 99;

        assertArrayEquals(PNG, avatar.content());
    }

    @Test
    void equalityComparesTheBytes() {
        Avatar avatar = Avatar.of(PNG, NOW);

        assertEquals(avatar, Avatar.of(PNG.clone(), NOW));
        assertEquals(avatar.hashCode(), Avatar.of(PNG.clone(), NOW).hashCode());
        assertNotEquals(avatar, Avatar.of(JPEG, NOW));
        assertNotEquals(avatar, Avatar.of(PNG, NOW.plusSeconds(1)));
        assertNotEquals(avatar, "not an avatar");
        assertTrue(avatar.toString().contains("image/png, 11 bytes"));
    }
}
