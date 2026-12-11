package com.tecnocampus.LS2.protube_back.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

interface VideoLikeJpaRepository extends JpaRepository<VideoLikeJpaEntity, VideoLikeJpaEntity.Id> {

    long countById_VideoId(Long videoId);

    @Query("""
            select l.id.videoId as videoId, count(l) as likes from VideoLikeJpaEntity l
            where l.id.videoId in :videoIds group by l.id.videoId""")
    List<VideoLikeCount> countByVideoIds(@Param("videoIds") Collection<Long> videoIds);

    interface VideoLikeCount {
        Long getVideoId();

        long getLikes();
    }
}
