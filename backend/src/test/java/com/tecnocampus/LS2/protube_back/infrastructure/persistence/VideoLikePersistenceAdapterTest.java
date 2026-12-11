package com.tecnocampus.LS2.protube_back.infrastructure.persistence;

import com.tecnocampus.LS2.protube_back.application.port.out.UserRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.VideoLikeRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.VideoRepository;
import com.tecnocampus.LS2.protube_back.domain.model.User;
import com.tecnocampus.LS2.protube_back.domain.model.Video;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;

import java.util.List;
import java.util.Map;

import static com.tecnocampus.LS2.protube_back.domain.model.VideoFixtures.video;
import static org.junit.jupiter.api.Assertions.*;

/** Tests the JPA adapter through the {@link VideoLikeRepository} port, against embedded H2. */
@DataJpaTest
@Import({VideoLikePersistenceAdapter.class, VideoPersistenceAdapter.class, UserPersistenceAdapter.class})
class VideoLikePersistenceAdapterTest {

    @Autowired
    VideoLikeRepository likeRepository;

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

    @BeforeEach
    void saveData() {
        video = videoRepository.save(video(null, "0"));
        otherVideo = videoRepository.save(video(null, "1"));
        ana = userRepository.save(new User(null, "ana@mail.com", "ana", "hash"));
        bob = userRepository.save(new User(null, "bob@mail.com", "bob", "hash"));
        entityManager.flush();
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void likingCountsOncePerUser() {
        likeRepository.like(video.id(), ana.getId());
        likeRepository.like(video.id(), bob.getId());
        flushAndClear();
        likeRepository.like(video.id(), ana.getId());
        flushAndClear();

        assertEquals(2, likeRepository.countByVideoId(video.id()));
        assertEquals(0, likeRepository.countByVideoId(otherVideo.id()));
        assertTrue(likeRepository.isLikedBy(video.id(), ana.getId()));
        assertFalse(likeRepository.isLikedBy(otherVideo.id(), ana.getId()));
    }

    @Test
    void unlikingRemovesOnlyThatUsersLike() {
        likeRepository.like(video.id(), ana.getId());
        likeRepository.like(video.id(), bob.getId());
        flushAndClear();

        likeRepository.unlike(video.id(), ana.getId());
        likeRepository.unlike(video.id(), ana.getId());
        likeRepository.unlike(otherVideo.id(), ana.getId());
        flushAndClear();

        assertEquals(1, likeRepository.countByVideoId(video.id()));
        assertFalse(likeRepository.isLikedBy(video.id(), ana.getId()));
        assertTrue(likeRepository.isLikedBy(video.id(), bob.getId()));
    }

    @Test
    void countsTheLikesOfSeveralVideosAtOnce() {
        likeRepository.like(video.id(), ana.getId());
        likeRepository.like(video.id(), bob.getId());
        likeRepository.like(otherVideo.id(), bob.getId());
        flushAndClear();

        assertEquals(Map.of(video.id(), 2L, otherVideo.id(), 1L),
                likeRepository.countByVideoIds(List.of(video.id(), otherVideo.id(), otherVideo.id() + 1000)));
        assertEquals(Map.of(), likeRepository.countByVideoIds(List.of()));
    }

    @Test
    void deletingAVideoDeletesItsLikes() {
        likeRepository.like(video.id(), ana.getId());
        likeRepository.like(otherVideo.id(), ana.getId());
        flushAndClear();

        videoRepository.deleteById(video.id());
        flushAndClear();

        assertEquals(0, likeRepository.countByVideoId(video.id()));
        assertEquals(1, likeRepository.countByVideoId(otherVideo.id()));
    }
}
