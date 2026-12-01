package com.tecnocampus.LS2.protube_back.application.port.out;

import com.tecnocampus.LS2.protube_back.domain.model.Avatar;

import java.time.Instant;
import java.util.Optional;

/** Output port: profile pictures, one per user. */
public interface AvatarRepository {

    Optional<Avatar> findByUserId(Long userId);

    /** When the avatar last changed, without loading the image. */
    Optional<Instant> findUpdatedAt(Long userId);

    /** Creates or replaces the user's avatar. */
    void save(Long userId, Avatar avatar);

    void deleteByUserId(Long userId);
}
