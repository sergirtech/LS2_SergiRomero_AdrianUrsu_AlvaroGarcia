package com.tecnocampus.LS2.protube_back.infrastructure.persistence;

import com.tecnocampus.LS2.protube_back.application.port.out.WatchHistoryRepository;
import com.tecnocampus.LS2.protube_back.domain.model.PageResult;
import com.tecnocampus.LS2.protube_back.domain.model.WatchedVideo;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** Output adapter: implements the {@link WatchHistoryRepository} port with Spring Data JPA. */
@Component
public class WatchHistoryPersistenceAdapter implements WatchHistoryRepository {
    private final WatchHistoryJpaRepository jpaRepository;

    WatchHistoryPersistenceAdapter(WatchHistoryJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    // Not @Transactional: the UPDATE and the INSERT each run in their own transaction (see the repository), so a
    // failed INSERT doesn't leave a transaction that can only roll back.
    @Override
    public void record(Long userId, Long videoId, Instant watchedAt) {
        // Usually the video is watched again: one UPDATE. Only the first time inserts.
        if (jpaRepository.updateWatchedAt(userId, videoId, watchedAt) > 0) {
            return;
        }
        try {
            jpaRepository.saveAndFlush(new WatchHistoryJpaEntity(userId, videoId, watchedAt));
        } catch (DataIntegrityViolationException alreadyThere) {
            // A concurrent request (e.g. two tabs) inserted the same entry first: keep the newest time.
            jpaRepository.updateWatchedAt(userId, videoId, watchedAt);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<WatchedVideo> findPage(Long userId, int page, int size) {
        Page<WatchHistoryJpaRepository.Entry> result = jpaRepository.findPageByUserId(userId, PageRequest.of(page, size));
        return new PageResult<>(result.getContent().stream()
                .map(entry -> new WatchedVideo(entry.getVideo().toDomain(), entry.getWatchedAt()))
                .toList(), page, size, result.getTotalElements());
    }

    @Override
    public void remove(Long userId, Long videoId) {
        jpaRepository.deleteEntry(userId, videoId);
    }

    @Override
    public void clear(Long userId) {
        jpaRepository.deleteAllByUser(userId);
    }
}
