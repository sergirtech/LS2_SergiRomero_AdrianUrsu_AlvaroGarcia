package com.tecnocampus.LS2.protube_back.infrastructure.persistence;

import com.tecnocampus.LS2.protube_back.application.port.out.VideoLikeRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;

/** Output adapter: implements the {@link VideoLikeRepository} port with Spring Data JPA. */
@Component
public class VideoLikePersistenceAdapter implements VideoLikeRepository {
    private final VideoLikeJpaRepository jpaRepository;

    VideoLikePersistenceAdapter(VideoLikeJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public void like(Long videoId, Long userId) {
        VideoLikeJpaEntity.Id id = new VideoLikeJpaEntity.Id(videoId, userId);
        if (jpaRepository.existsById(id)) {
            return;
        }
        try {
            jpaRepository.save(new VideoLikeJpaEntity(videoId, userId, Instant.now()));
        } catch (DataIntegrityViolationException alreadyLiked) {
            // A concurrent request (e.g. a double click) inserted the same like first: the result is the same.
        }
    }

    @Override
    public void unlike(Long videoId, Long userId) {
        // Spring Data 3 ignores a missing id.
        jpaRepository.deleteById(new VideoLikeJpaEntity.Id(videoId, userId));
    }

    @Override
    public long countByVideoId(Long videoId) {
        return jpaRepository.countById_VideoId(videoId);
    }

    @Override
    public boolean isLikedBy(Long videoId, Long userId) {
        return jpaRepository.existsById(new VideoLikeJpaEntity.Id(videoId, userId));
    }

    @Override
    public Map<Long, Long> countByVideoIds(Collection<Long> videoIds) {
        if (videoIds.isEmpty()) {
            return Map.of();
        }
        return jpaRepository.countByVideoIds(videoIds).stream()
                .collect(Collectors.toMap(VideoLikeJpaRepository.VideoLikeCount::getVideoId,
                        VideoLikeJpaRepository.VideoLikeCount::getLikes));
    }
}
