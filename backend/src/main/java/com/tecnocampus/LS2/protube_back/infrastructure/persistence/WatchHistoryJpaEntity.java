package com.tecnocampus.LS2.protube_back.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.io.Serializable;
import java.time.Instant;

/**
 * A user watched a video. The primary key is the pair (user, video): watching it again only moves the entry to the
 * top (a newer watched_at), so the history never repeats a video.
 */
@Entity
@Table(name = "watch_history", indexes = @Index(name = "idx_watch_history_user_time",
        columnList = "user_id, watched_at"))
class WatchHistoryJpaEntity {

    @EmbeddedId
    private Id id;

    // Read-only relations that declare the foreign keys: the database deletes the entries together with their
    // user or video. The values are written through the id.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", insertable = false, updatable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private UserJpaEntity user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "video_id", insertable = false, updatable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private VideoJpaEntity video;

    @Column(name = "watched_at", nullable = false)
    private Instant watchedAt;

    protected WatchHistoryJpaEntity() {
        // required by JPA
    }

    WatchHistoryJpaEntity(Long userId, Long videoId, Instant watchedAt) {
        this.id = new Id(userId, videoId);
        this.watchedAt = watchedAt;
    }

    @Embeddable
    record Id(@Column(name = "user_id") Long userId, @Column(name = "video_id") Long videoId)
            implements Serializable {
    }
}
