package com.tecnocampus.LS2.protube_back.infrastructure.persistence;

import com.tecnocampus.LS2.protube_back.application.port.out.UserRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.VideoRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.WatchHistoryRepository;
import com.tecnocampus.LS2.protube_back.domain.model.PageResult;
import com.tecnocampus.LS2.protube_back.domain.model.User;
import com.tecnocampus.LS2.protube_back.domain.model.Video;
import com.tecnocampus.LS2.protube_back.domain.model.WatchedVideo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.util.List;

import static com.tecnocampus.LS2.protube_back.domain.model.VideoFixtures.video;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the JPA adapter through the {@link WatchHistoryRepository} port, against embedded H2. */
@DataJpaTest
@Import({WatchHistoryPersistenceAdapter.class, VideoPersistenceAdapter.class, UserPersistenceAdapter.class})
class WatchHistoryPersistenceAdapterTest {

    @Autowired
    WatchHistoryRepository historyRepository;

    @Autowired
    VideoRepository videoRepository;

    @Autowired
    UserRepository userRepository;

    @Autowired
    TestEntityManager entityManager;

    Video first;
    Video second;
    Video third;
    User ana;
    User bob;

    @BeforeEach
    void saveData() {
        first = videoRepository.save(video(null, "0"));
        second = videoRepository.save(video(null, "1"));
        third = videoRepository.save(video(null, "2"));
        ana = userRepository.save(new User(null, "ana@mail.com", "ana", "hash"));
        bob = userRepository.save(new User(null, "bob@mail.com", "bob", "hash"));
        entityManager.flush();
    }

    private static Instant at(long seconds) {
        return Instant.ofEpochSecond(seconds);
    }

    private List<Long> videoIdsOf(PageResult<WatchedVideo> page) {
        return page.items().stream().map(entry -> entry.video().id()).toList();
    }

    @Test
    void listsTheUsersVideosLastWatchedFirst() {
        historyRepository.record(ana.getId(), first.id(), at(10));
        historyRepository.record(ana.getId(), second.id(), at(30));
        historyRepository.record(ana.getId(), third.id(), at(20));
        historyRepository.record(bob.getId(), first.id(), at(99));

        PageResult<WatchedVideo> page = historyRepository.findPage(ana.getId(), 0, 10);

        assertEquals(List.of(second.id(), third.id(), first.id()), videoIdsOf(page));
        assertEquals(at(30), page.items().get(0).watchedAt());
        assertEquals("Title 1", page.items().get(0).video().title());
        assertEquals(3, page.totalItems());
    }

    @Test
    void watchingAVideoAgainMovesItToTheTopWithoutRepeatingIt() {
        historyRepository.record(ana.getId(), first.id(), at(10));
        historyRepository.record(ana.getId(), second.id(), at(20));

        historyRepository.record(ana.getId(), first.id(), at(30));

        PageResult<WatchedVideo> page = historyRepository.findPage(ana.getId(), 0, 10);
        assertEquals(List.of(first.id(), second.id()), videoIdsOf(page));
        assertEquals(at(30), page.items().get(0).watchedAt());
    }

    @Test
    void paginatesTheHistory() {
        historyRepository.record(ana.getId(), first.id(), at(10));
        historyRepository.record(ana.getId(), second.id(), at(20));
        historyRepository.record(ana.getId(), third.id(), at(30));

        PageResult<WatchedVideo> firstPage = historyRepository.findPage(ana.getId(), 0, 2);
        PageResult<WatchedVideo> lastPage = historyRepository.findPage(ana.getId(), 1, 2);

        assertEquals(List.of(third.id(), second.id()), videoIdsOf(firstPage));
        assertTrue(firstPage.hasNext());
        assertEquals(List.of(first.id()), videoIdsOf(lastPage));
        assertFalse(lastPage.hasNext());
    }

    @Test
    void removeDeletesOneEntryOfOneUser() {
        historyRepository.record(ana.getId(), first.id(), at(10));
        historyRepository.record(ana.getId(), second.id(), at(20));
        historyRepository.record(bob.getId(), first.id(), at(30));

        historyRepository.remove(ana.getId(), first.id());
        historyRepository.remove(ana.getId(), third.id());

        assertEquals(List.of(second.id()), videoIdsOf(historyRepository.findPage(ana.getId(), 0, 10)));
        assertEquals(List.of(first.id()), videoIdsOf(historyRepository.findPage(bob.getId(), 0, 10)));
    }

    @Test
    void clearEmptiesOnlyThatUsersHistory() {
        historyRepository.record(ana.getId(), first.id(), at(10));
        historyRepository.record(ana.getId(), second.id(), at(20));
        historyRepository.record(bob.getId(), first.id(), at(30));

        historyRepository.clear(ana.getId());

        assertEquals(0, historyRepository.findPage(ana.getId(), 0, 10).totalItems());
        assertEquals(1, historyRepository.findPage(bob.getId(), 0, 10).totalItems());
    }

    @Test
    void deletingAVideoRemovesItFromEveryHistory() {
        historyRepository.record(ana.getId(), first.id(), at(10));
        historyRepository.record(ana.getId(), second.id(), at(20));
        historyRepository.record(bob.getId(), first.id(), at(30));

        videoRepository.deleteById(first.id());
        entityManager.flush();
        entityManager.clear();

        assertEquals(List.of(second.id()), videoIdsOf(historyRepository.findPage(ana.getId(), 0, 10)));
        assertEquals(0, historyRepository.findPage(bob.getId(), 0, 10).totalItems());
    }
}
