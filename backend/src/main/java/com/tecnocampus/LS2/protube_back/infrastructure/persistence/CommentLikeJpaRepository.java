package com.tecnocampus.LS2.protube_back.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Set;

interface CommentLikeJpaRepository extends JpaRepository<CommentLikeJpaEntity, CommentLikeJpaEntity.Id> {

    long countById_CommentId(Long commentId);

    @Query("""
            select l.id.commentId as commentId, count(l) as likes from CommentLikeJpaEntity l
            where l.comment.video.id = :videoId group by l.id.commentId""")
    List<LikeCount> countByVideoId(@Param("videoId") Long videoId);

    @Query("""
            select l.id.commentId from CommentLikeJpaEntity l
            where l.comment.video.id = :videoId and l.id.userId = :userId""")
    Set<Long> findLikedCommentIds(@Param("videoId") Long videoId, @Param("userId") Long userId);

    interface LikeCount {
        Long getCommentId();

        long getLikes();
    }
}
