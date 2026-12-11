package com.tecnocampus.LS2.protube_back.infrastructure.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

interface WatchHistoryJpaRepository extends JpaRepository<WatchHistoryJpaEntity, WatchHistoryJpaEntity.Id> {

    /**
     * The video comes in the same query, so a page of history is one select (plus the count). It selects the video
     * itself, not the entry's read-only relation, which is empty on an entry created in the same persistence context.
     */
    @Query(value = """
            select v as video, h.watchedAt as watchedAt from WatchHistoryJpaEntity h join h.video v
            where h.id.userId = :userId order by h.watchedAt desc, h.id.videoId desc""",
            countQuery = "select count(h) from WatchHistoryJpaEntity h where h.id.userId = :userId")
    Page<Entry> findPageByUserId(@Param("userId") Long userId, Pageable pageable);

    interface Entry {
        VideoJpaEntity getVideo();

        Instant getWatchedAt();
    }

    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update WatchHistoryJpaEntity h set h.watchedAt = :watchedAt
            where h.id.userId = :userId and h.id.videoId = :videoId""")
    int updateWatchedAt(@Param("userId") Long userId, @Param("videoId") Long videoId,
                        @Param("watchedAt") Instant watchedAt);

    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from WatchHistoryJpaEntity h where h.id.userId = :userId and h.id.videoId = :videoId")
    int deleteEntry(@Param("userId") Long userId, @Param("videoId") Long videoId);

    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from WatchHistoryJpaEntity h where h.id.userId = :userId")
    int deleteAllByUser(@Param("userId") Long userId);
}
