package com.tecnocampus.LS2.protube_back.infrastructure.persistence;

import com.tecnocampus.LS2.protube_back.application.port.out.AvatarRepository;
import com.tecnocampus.LS2.protube_back.domain.model.Avatar;
import com.tecnocampus.LS2.protube_back.domain.model.AvatarFixtures;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the JPA adapter through the {@link AvatarRepository} port, against embedded H2. */
@DataJpaTest
@Import(AvatarPersistenceAdapter.class)
class AvatarPersistenceAdapterTest {

    // Microseconds: what the database keeps of an Instant.
    private static final Instant FIRST = Instant.parse("2026-12-01T10:00:00Z");
    private static final Instant SECOND = FIRST.plus(5, ChronoUnit.MINUTES);

    @Autowired
    AvatarRepository avatarRepository;

    @Test
    void savesAndReadsTheAvatar() {
        avatarRepository.save(1L, Avatar.of(AvatarFixtures.PNG, FIRST));

        Avatar found = avatarRepository.findByUserId(1L).orElseThrow();

        assertEquals("image/png", found.contentType());
        assertArrayEquals(AvatarFixtures.PNG, found.content());
        assertEquals(FIRST, avatarRepository.findUpdatedAt(1L).orElseThrow());
    }

    @Test
    void savingAgainReplacesTheAvatar() {
        avatarRepository.save(1L, Avatar.of(AvatarFixtures.PNG, FIRST));

        avatarRepository.save(1L, Avatar.of(AvatarFixtures.JPEG, SECOND));

        assertEquals("image/jpeg", avatarRepository.findByUserId(1L).orElseThrow().contentType());
        assertEquals(SECOND, avatarRepository.findUpdatedAt(1L).orElseThrow());
    }

    @Test
    void storesAnImageOfTheMaximumSize() {
        byte[] big = Arrays.copyOf(AvatarFixtures.PNG, Avatar.MAX_BYTES);

        avatarRepository.save(1L, Avatar.of(big, FIRST));

        assertEquals(Avatar.MAX_BYTES, avatarRepository.findByUserId(1L).orElseThrow().content().length);
    }

    @Test
    void deleteRemovesItAndUnknownUsersHaveNoAvatar() {
        avatarRepository.save(1L, Avatar.of(AvatarFixtures.PNG, FIRST));

        avatarRepository.deleteByUserId(1L);
        avatarRepository.deleteByUserId(42L);

        assertTrue(avatarRepository.findByUserId(1L).isEmpty());
        assertTrue(avatarRepository.findUpdatedAt(1L).isEmpty());
    }
}
