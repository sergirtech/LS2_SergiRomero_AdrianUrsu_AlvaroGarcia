package com.tecnocampus.LS2.protube_back.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

/** Spring Data repository. Only used by {@link AvatarPersistenceAdapter}. */
interface AvatarJpaRepository extends JpaRepository<AvatarJpaEntity, Long> {

    // Only the date: building a profile must not read the image bytes.
    @Query("select a.updatedAt from AvatarJpaEntity a where a.userId = :userId")
    Optional<Instant> findUpdatedAtByUserId(@Param("userId") Long userId);
}
