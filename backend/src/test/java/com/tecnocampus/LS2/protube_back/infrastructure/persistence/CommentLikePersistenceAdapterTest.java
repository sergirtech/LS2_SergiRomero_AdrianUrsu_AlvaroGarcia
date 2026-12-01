package com.tecnocampus.LS2.protube_back.infrastructure.persistence;

import com.tecnocampus.LS2.protube_back.application.port.out.CommentLikeRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.CommentRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.UserRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.VideoRepository;
import com.tecnocampus.LS2.protube_back.domain.model.Comment;
import com.tecnocampus.LS2.protube_back.domain.model.User;
import com.tecnocampus.LS2.protube_back.domain.model.Video;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

import static com.tecnocampus.LS2.protube_back.domain.model.VideoFixtures.video;
import static org.junit.jupiter.api.Assertions.*;

/** Tests the JPA adapter through the {@link CommentLikeRepository} port, against embedded H2. */
@DataJpaTest
@Import({CommentLikePersistenceAdapter.class, CommentPersistenceAdapter.class, VideoPersistenceAdapter.class,
        UserPersistenceAdapter.class})
class CommentLikePersistenceAdapterTest {

    @Autowired
    CommentLikeRepository likeRepository;

    @Autowired
    CommentRepository commentRepository;

    @Autowired
    VideoRepository videoRepository;

    @Autowired
    UserRepository userRepository;

    @Autowired
    TestEntityManager entityManager;

    Video video;
    Video otherVideo;
    User ana;
    User bob;
    Comment comment;
    Comment reply;
    Comment otherVideoComment;

    @BeforeEach
    void saveData() {
        video = videoRepository.save(video(null, "0"));
        otherVideo = videoRepository.save(video(null, "1"));
        ana = userRepository.save(new User(null, "ana@mail.com", "ana", "hash"));
        bob = userRepository.save(new User(null, "bob@mail.com", "bob", "hash"));
        comment = commentRepository.save(new Comment(null, video.id(), null, ana.getId(), "ana", "Hi", Instant.EPOCH));
        reply = commentRepository.save(
                new Comment(null, video.id(), comment.id(), bob.getId(), "bob", "Hello", Instant.EPOCH));
        otherVideoComment = commentRepository.save(
                new Comment(null, otherVideo.id(), null, ana.getId(), "ana", "Other", Instant.EPOCH));
        entityManager.flush();
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void likingCountsOncePerUser() {
        likeRepository.like(comment.id(), ana.getId());
        likeRepository.like(comment.id(), bob.getId());
        flushAndClear();
        likeRepository.like(comment.id(), ana.getId());
        flushAndClear();

        assertEquals(2, likeRepository.countByCommentId(comment.id()));
        assertEquals(0, likeRepository.countByCommentId(reply.id()));
    }

    @Test
    void unlikingRemovesOnlyThatUsersLike() {
        likeRepository.like(comment.id(), ana.getId());
        likeRepository.like(comment.id(), bob.getId());
        flushAndClear();

        likeRepository.unlike(comment.id(), ana.getId());
        likeRepository.unlike(comment.id(), ana.getId());
        likeRepository.unlike(reply.id(), ana.getId());
        flushAndClear();

        assertEquals(1, likeRepository.countByCommentId(comment.id()));
        assertEquals(Set.of(), likeRepository.findLikedCommentIds(video.id(), ana.getId()));
        assertEquals(Set.of(comment.id()), likeRepository.findLikedCommentIds(video.id(), bob.getId()));
    }

    @Test
    void countsTheLikesOfTheCommentsAndRepliesOfOneVideo() {
        likeRepository.like(comment.id(), ana.getId());
        likeRepository.like(comment.id(), bob.getId());
        likeRepository.like(reply.id(), ana.getId());
        likeRepository.like(otherVideoComment.id(), bob.getId());
        flushAndClear();

        assertEquals(Map.of(comment.id(), 2L, reply.id(), 1L), likeRepository.countByVideoId(video.id()));
        assertEquals(Set.of(comment.id(), reply.id()), likeRepository.findLikedCommentIds(video.id(), ana.getId()));
        assertEquals(Set.of(comment.id()), likeRepository.findLikedCommentIds(video.id(), bob.getId()));
        assertEquals(Map.of(), likeRepository.countByVideoId(video.id() + 1000));
    }

    @Test
    void deletingAVideoDeletesTheLikesOfItsCommentsAndReplies() {
        likeRepository.like(comment.id(), ana.getId());
        likeRepository.like(reply.id(), ana.getId());
        likeRepository.like(otherVideoComment.id(), ana.getId());
        flushAndClear();

        videoRepository.deleteById(video.id());
        flushAndClear();

        assertEquals(0, likeRepository.countByCommentId(comment.id()));
        assertEquals(0, likeRepository.countByCommentId(reply.id()));
        assertEquals(1, likeRepository.countByCommentId(otherVideoComment.id()));
    }
}
