package com.tecnocampus.LS2.protube_back.domain.model;

import java.nio.charset.StandardCharsets;

/** Smallest byte arrays each image type is recognised by (their file signatures). */
public final class AvatarFixtures {

    public static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3};
    public static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 1, 2};
    public static final byte[] WEBP = "RIFF\0\0\0\0WEBPVP8 ".getBytes(StandardCharsets.ISO_8859_1);

    private AvatarFixtures() {
    }
}
