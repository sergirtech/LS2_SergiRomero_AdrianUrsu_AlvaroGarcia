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
import java.util.List;
import java.util.Map;

import static com.tecnocampus.LS2.protube_back.domain.model.VideoFixtures.ownedVideo;
import static com.tecnocampus.LS2.protube_back.domain.model.VideoFixtures.video;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The queries behind the analytics (US-11) through the output ports, against embedded H2. */
@DataJpaTest
@Import({VideoPersistenceAdapter.class, CommentPersistenceAdapter.class, CommentLikePersistenceAdapter.class,
        UserPersistenceAdapter.class})
class AnalyticsQueriesTest {

    @Autowired
    VideoRepository videoRepository;

    @Autowired
    CommentRepository commentRepository;

    @Autowired
    CommentLikeRepository likeRepository;

    @Autowired
    UserRepository userRepository;

    @Autowired
    TestEntityManager entityManager;

    User ana;
    User bob;
    Video first;
    Video second;
    Video bobsVideo;

    @BeforeEach
    void saveData() {
        ana = userRepository.save(new User(null, "ana@mail.com", "ana", "hash"));
        bob = userRepository.save(new User(null, "bob@mail.com", "bob", "hash"));
        first = videoRepository.save(withKey(ownedVideo(null, ana.getId()), "upload-a"));
        second = videoRepository.save(withKey(ownedVideo(null, ana.getId()), "upload-b"));
        bobsVideo = videoRepository.save(withKey(ownedVideo(null, bob.getId()), "upload-c"));
        videoRepository.save(video(null, "0"));
        entityManager.flush();
    }

    private static Video withKey(Video video, String fileKey) {
        return new Video(null, fileKey, video.title(), video.author(), video.description(), 0, 0, 0, 0, 0,
                video.publishedAt(), video.ownerId(), video.tags(), video.category());
    }

    private Comment comment(Video video, Long parentId, User author) {
        return commentRepository.save(new Comment(null, video.id(), parentId, author.getId(), author.getUsername(),
                "Hi", Instant.EPOCH));
    }

    @Test
    void findsEveryVideoOfTheOwnerNewestFirst() {
        assertEquals(List.of(second.id(), first.id()),
                videoRepository.findAllByOwner(ana.getId()).stream().map(Video::id).toList());
        assertEquals(List.of(), videoRepository.findAllByOwner(-1L));
    }

    @Test
    void incrementsTheViewsInTheDatabase() {
        assertTrue(videoRepository.incrementViewCount(first.id()));
        assertTrue(videoRepository.incrementViewCount(first.id()));
        entityManager.clear();

        assertEquals(2, videoRepository.findById(first.id()).orElseThrow().viewCount());
        assertEquals(0, videoRepository.findById(second.id()).orElseThrow().viewCount());
        assertFalse(videoRepository.incrementViewCount(-1L));
    }

    @Test
    void countsCommentsAndRepliesAndTheirLikesPerVideo() {
        Comment top = comment(first, null, bob);
        Comment reply = comment(first, top.id(), ana);
        comment(second, null, bob);
        Comment other = comment(bobsVideo, null, ana);
        likeRepository.like(top.id(), ana.getId());
        likeRepository.like(top.id(), bob.getId());
        likeRepository.like(reply.id(), bob.getId());
        likeRepository.like(other.id(), bob.getId());
        entityManager.flush();

        List<Long> ids = List.of(first.id(), second.id());
        assertEquals(Map.of(first.id(), 2L, second.id(), 1L), commentRepository.countByVideoIds(ids));
        assertEquals(Map.of(first.id(), 3L), likeRepository.countByVideoIds(ids));
    }

    @Test
    void noVideosMeansNoCounts() {
        assertEquals(Map.of(), commentRepository.countByVideoIds(List.of()));
        assertEquals(Map.of(), likeRepository.countByVideoIds(List.of()));
    }
}
