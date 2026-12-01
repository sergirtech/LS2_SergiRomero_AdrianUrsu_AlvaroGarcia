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
 * A user likes a comment (US-10). The primary key is the pair (comment, user), so the database itself prevents a
 * user from liking the same comment twice.
 */
@Entity
@Table(name = "comment_like")
class CommentLikeJpaEntity {

    @EmbeddedId
    private Id id;

    // Read-only relations that only declare the foreign keys: the database deletes the likes together with their
    // comment or user. The values are written through the id.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "comment_id", insertable = false, updatable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private CommentJpaEntity comment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", insertable = false, updatable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private UserJpaEntity user;

    /** Kept for analytics (US-11). */
    @Column(nullable = false)
    private Instant likedAt;

    protected CommentLikeJpaEntity() {
        // required by JPA
    }

    CommentLikeJpaEntity(Long commentId, Long userId, Instant likedAt) {
        this.id = new Id(commentId, userId);
        this.likedAt = likedAt;
    }

    @Embeddable
    record Id(@Column(name = "comment_id") Long commentId, @Column(name = "user_id") Long userId)
            implements Serializable {
    }
}
