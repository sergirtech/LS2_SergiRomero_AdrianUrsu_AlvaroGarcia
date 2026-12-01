package com.tecnocampus.LS2.protube_back.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

interface CommentJpaRepository extends JpaRepository<CommentJpaEntity, Long> {
    List<CommentJpaEntity> findByVideo_IdOrderByCreatedAtDescIdDesc(Long videoId);

    boolean existsByVideo_IdAndAuthorIdIsNull(Long videoId);

    @Query("""
            select c.video.id as videoId, count(c) as total from CommentJpaEntity c
            where c.video.id in :videoIds group by c.video.id""")
    List<VideoCount> countByVideoIds(@Param("videoIds") Collection<Long> videoIds);

    interface VideoCount {
        Long getVideoId();

        long getTotal();
    }
}
