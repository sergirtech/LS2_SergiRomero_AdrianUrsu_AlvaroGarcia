package com.tecnocampus.LS2.protube_back.domain.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static com.tecnocampus.LS2.protube_back.domain.model.VideoFixtures.video;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WatchedVideoTest {

    @Test
    void keepsTheVideoAndTheTime() {
        WatchedVideo entry = new WatchedVideo(video(1L, "1"), Instant.EPOCH);

        assertEquals(1L, entry.video().id());
        assertEquals(Instant.EPOCH, entry.watchedAt());
    }

    @Test
    void needsAVideoAndATime() {
        assertThrows(NullPointerException.class, () -> new WatchedVideo(null, Instant.EPOCH));
        assertThrows(NullPointerException.class, () -> new WatchedVideo(video(1L, "1"), null));
    }
}
