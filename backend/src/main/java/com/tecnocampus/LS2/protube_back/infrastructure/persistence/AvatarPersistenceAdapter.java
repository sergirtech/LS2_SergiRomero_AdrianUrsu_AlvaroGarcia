package com.tecnocampus.LS2.protube_back.infrastructure.persistence;

import com.tecnocampus.LS2.protube_back.application.port.out.AvatarRepository;
import com.tecnocampus.LS2.protube_back.domain.model.Avatar;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;

/** Output adapter: implements the {@link AvatarRepository} port with Spring Data JPA. */
@Component
public class AvatarPersistenceAdapter implements AvatarRepository {

    private final AvatarJpaRepository jpaRepository;

    AvatarPersistenceAdapter(AvatarJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<Avatar> findByUserId(Long userId) {
        return jpaRepository.findById(userId).map(AvatarJpaEntity::toDomain);
    }

    @Override
    public Optional<Instant> findUpdatedAt(Long userId) {
        return jpaRepository.findUpdatedAtByUserId(userId);
    }

    @Override
    public void save(Long userId, Avatar avatar) {
        jpaRepository.save(AvatarJpaEntity.of(userId, avatar));
    }

    @Override
    public void deleteByUserId(Long userId) {
        jpaRepository.deleteById(userId);
    }
}
