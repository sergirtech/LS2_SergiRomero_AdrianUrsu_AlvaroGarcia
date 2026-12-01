package com.tecnocampus.LS2.protube_back.infrastructure.persistence;

import com.tecnocampus.LS2.protube_back.application.port.out.CommentLikeRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Output adapter: implements the {@link CommentLikeRepository} port with Spring Data JPA. */
@Component
public class CommentLikePersistenceAdapter implements CommentLikeRepository {
    private final CommentLikeJpaRepository jpaRepository;

    CommentLikePersistenceAdapter(CommentLikeJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public void like(Long commentId, Long userId) {
        CommentLikeJpaEntity.Id id = new CommentLikeJpaEntity.Id(commentId, userId);
        if (jpaRepository.existsById(id)) {
            return;
        }
        try {
            jpaRepository.save(new CommentLikeJpaEntity(commentId, userId, Instant.now()));
        } catch (DataIntegrityViolationException alreadyLiked) {
            // A concurrent request (e.g. a double click) inserted the same like first: the result is the same.
        }
    }

    @Override
    public void unlike(Long commentId, Long userId) {
        // Spring Data 3 ignores a missing id.
        jpaRepository.deleteById(new CommentLikeJpaEntity.Id(commentId, userId));
    }

    @Override
    public long countByCommentId(Long commentId) {
        return jpaRepository.countById_CommentId(commentId);
    }

    @Override
    public Map<Long, Long> countByVideoId(Long videoId) {
        return jpaRepository.countByVideoId(videoId).stream()
                .collect(Collectors.toMap(CommentLikeJpaRepository.LikeCount::getCommentId,
                        CommentLikeJpaRepository.LikeCount::getLikes));
    }

    @Override
    public Set<Long> findLikedCommentIds(Long videoId, Long userId) {
        return jpaRepository.findLikedCommentIds(videoId, userId);
    }

    @Override
    public Map<Long, Long> countByVideoIds(Collection<Long> videoIds) {
        if (videoIds.isEmpty()) {
            return Map.of();
        }
        return jpaRepository.countByVideoIds(videoIds).stream()
                .collect(Collectors.toMap(CommentLikeJpaRepository.VideoLikeCount::getVideoId,
                        CommentLikeJpaRepository.VideoLikeCount::getLikes));
    }
}
