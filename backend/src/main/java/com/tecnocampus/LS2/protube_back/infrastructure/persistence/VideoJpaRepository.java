package com.tecnocampus.LS2.protube_back.infrastructure.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface VideoJpaRepository extends JpaRepository<VideoJpaEntity, Long> {
    Optional<VideoJpaEntity> findByFileKey(String fileKey);

    boolean existsByFileKey(String fileKey);

    Page<VideoJpaEntity> findByOwnerId(Long ownerId, Pageable pageable);

    List<VideoJpaEntity> findByOwnerIdOrderByIdDesc(Long ownerId);

    /**
     * One UPDATE in the database, so two views at the same time both count. Clearing afterwards makes the next
     * read in the same transaction see the new count.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update VideoJpaEntity v set v.viewCount = v.viewCount + 1 where v.id = :id")
    int incrementViewCount(@Param("id") Long id);
    long countByOwnerId(Long ownerId);
}
