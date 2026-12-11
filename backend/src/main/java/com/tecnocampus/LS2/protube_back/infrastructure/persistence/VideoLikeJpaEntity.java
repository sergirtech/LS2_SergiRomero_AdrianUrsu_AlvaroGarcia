package com.tecnocampus.LS2.protube_back.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.io.Serializable;
import java.time.Instant;

/**
 * A user likes a video (D29). The primary key is the pair (video, user), so the database itself prevents a user from
 * liking the same video twice.
 */
@Entity
@Table(name = "video_like")
class VideoLikeJpaEntity {

    @EmbeddedId
    private Id id;

    // Read-only relations that only declare the foreign keys: the database deletes the likes together with their
    // video or user. The values are written through the id.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "video_id", insertable = false, updatable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private VideoJpaEntity video;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", insertable = false, updatable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private UserJpaEntity user;

    /** Kept for analytics over time later on. */
    @Column(nullable = false)
    private Instant likedAt;

    protected VideoLikeJpaEntity() {
        // required by JPA
    }

    VideoLikeJpaEntity(Long videoId, Long userId, Instant likedAt) {
        this.id = new Id(videoId, userId);
        this.likedAt = likedAt;
    }

    @Embeddable
    record Id(@Column(name = "video_id") Long videoId, @Column(name = "user_id") Long userId)
            implements Serializable {
    }
}
