package com.tecnocampus.LS2.protube_back.infrastructure.persistence;

import com.tecnocampus.LS2.protube_back.domain.model.Avatar;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

/**
 * JPA mapping of an {@link Avatar}: table {@code user_avatar}, one row per user, kept apart from {@code app_user} so
 * loading a user never loads the image. VARBINARY maps to {@code bytea} in PostgreSQL (a plain {@code @Lob} would
 * use large objects there).
 */
@Entity
@Table(name = "user_avatar")
class AvatarJpaEntity {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(nullable = false, length = 32)
    private String contentType;

    @JdbcTypeCode(SqlTypes.VARBINARY)
    @Column(nullable = false, length = Avatar.MAX_BYTES)
    private byte[] content;

    @Column(nullable = false)
    private Instant updatedAt;

    protected AvatarJpaEntity() {
        // required by JPA
    }

    static AvatarJpaEntity of(Long userId, Avatar avatar) {
        AvatarJpaEntity entity = new AvatarJpaEntity();
        entity.userId = userId;
        entity.contentType = avatar.contentType();
        entity.content = avatar.content();
        entity.updatedAt = avatar.updatedAt();
        return entity;
    }

    Avatar toDomain() {
        return new Avatar(contentType, content, updatedAt);
    }
}
