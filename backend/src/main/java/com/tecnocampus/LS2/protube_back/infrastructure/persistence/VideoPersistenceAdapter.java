package com.tecnocampus.LS2.protube_back.infrastructure.persistence;

import com.tecnocampus.LS2.protube_back.application.port.out.VideoRepository;
import com.tecnocampus.LS2.protube_back.domain.model.PageResult;
import com.tecnocampus.LS2.protube_back.domain.model.SearchQuery;
import com.tecnocampus.LS2.protube_back.domain.model.Video;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** Output adapter: implements the {@link VideoRepository} port with Spring Data JPA. */
@Component
public class VideoPersistenceAdapter implements VideoRepository {
    private final VideoJpaRepository jpaRepository;
    private final EntityManager entityManager;

    VideoPersistenceAdapter(VideoJpaRepository jpaRepository, EntityManager entityManager) {
        this.jpaRepository = jpaRepository;
        this.entityManager = entityManager;
    }

    @Override
    public Video save(Video video) {
        return jpaRepository.save(VideoJpaEntity.fromDomain(video)).toDomain();
    }

    @Override
    public Optional<Video> findById(Long id) {
        return jpaRepository.findById(id).map(VideoJpaEntity::toDomain);
    }

    @Override
    public PageResult<Video> findPage(int page, int size) {
        Page<VideoJpaEntity> result = jpaRepository.findAll(PageRequest.of(page, size, Sort.by("id")));
        return new PageResult<>(result.map(VideoJpaEntity::toDomain).getContent(), page, size,
                result.getTotalElements());
    }

    @Override
    public PageResult<Video> findPageByOwner(Long ownerId, int page, int size) {
        Page<VideoJpaEntity> result = jpaRepository.findByOwnerId(ownerId,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id")));
        return new PageResult<>(result.map(VideoJpaEntity::toDomain).getContent(), page, size,
                result.getTotalElements());
    }

    @Override
    public List<Video> findAllByOwner(Long ownerId) {
        return jpaRepository.findByOwnerIdOrderByIdDesc(ownerId).stream().map(VideoJpaEntity::toDomain).toList();
    }

    @Override
    @SuppressWarnings("unchecked")
    public PageResult<Video> search(SearchQuery query, int page, int size) {
        VideoSearchQuery search = new VideoSearchQuery(query);
        long total = (Long) search.count(entityManager).getSingleResult();
        long first = (long) page * size;
        if (first >= total) {
            return new PageResult<>(List.of(), page, size, total);
        }
        List<VideoJpaEntity> rows = search.select(entityManager)
                .setFirstResult((int) first)
                .setMaxResults(size)
                .getResultList();
        return new PageResult<>(rows.stream().map(VideoJpaEntity::toDomain).toList(), page, size, total);
    }

    @Override
    public long countByOwner(Long ownerId) {
        return jpaRepository.countByOwnerId(ownerId);
    }

    @Override
    public Optional<Video> findByFileKey(String fileKey) {
        return jpaRepository.findByFileKey(fileKey).map(VideoJpaEntity::toDomain);
    }

    @Override
    public boolean existsByFileKey(String fileKey) {
        return jpaRepository.existsByFileKey(fileKey);
    }

    @Override
    public void deleteById(Long id) {
        jpaRepository.deleteById(id);
    }

    @Override
    @Transactional
    public boolean incrementViewCount(Long id) {
        return jpaRepository.incrementViewCount(id) > 0;
    }
}
