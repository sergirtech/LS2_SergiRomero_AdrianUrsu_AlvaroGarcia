package com.tecnocampus.LS2.protube_back.application.service;

import com.tecnocampus.LS2.protube_back.application.port.out.UserRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.VideoRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.WatchHistoryRepository;
import com.tecnocampus.LS2.protube_back.domain.exception.UserNotFoundException;
import com.tecnocampus.LS2.protube_back.domain.exception.VideoNotFoundException;
import com.tecnocampus.LS2.protube_back.domain.model.PageResult;
import com.tecnocampus.LS2.protube_back.domain.model.User;
import com.tecnocampus.LS2.protube_back.domain.model.WatchedVideo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static com.tecnocampus.LS2.protube_back.domain.model.VideoFixtures.video;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WatchHistoryServiceTest {

    private static final User ANA = new User(1L, "ana@mail.com", "ana", "hash");
    private static final Instant NOW = Instant.parse("2026-12-11T10:00:00Z");

    @Mock
    WatchHistoryRepository historyRepository;

    @Mock
    VideoRepository videoRepository;

    @Mock
    UserRepository userRepository;

    WatchHistoryService service;

    @BeforeEach
    void setUp() {
        service = new WatchHistoryService(historyRepository, videoRepository, userRepository,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private void anaExists() {
        // The email from the session is normalized before the lookup.
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Optional.of(ANA));
    }

    @Test
    void recordWatchStoresTheVideoWithTheCurrentTime() {
        anaExists();
        when(videoRepository.findById(7L)).thenReturn(Optional.of(video(7L, "7")));

        service.recordWatch(" Ana@Mail.com ", 7L);

        verify(historyRepository).record(1L, 7L, NOW);
    }

    @Test
    void recordWatchOfAMissingVideoIsNotFound() {
        anaExists();
        when(videoRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(VideoNotFoundException.class, () -> service.recordWatch("ana@mail.com", 9L));
        verify(historyRepository, never()).record(anyLong(), anyLong(), any());
    }

    @Test
    void anUnknownUserCantUseTheHistory() {
        when(userRepository.findByEmail("ghost@mail.com")).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> service.listWatchHistory("ghost@mail.com", 0, 20));
        verify(historyRepository, never()).findPage(anyLong(), anyInt(), anyInt());
    }

    @Test
    void listWatchHistoryReturnsThePageOfTheRepository() {
        anaExists();
        PageResult<WatchedVideo> page = new PageResult<>(List.of(new WatchedVideo(video(7L, "7"), NOW)), 0, 20, 1);
        when(historyRepository.findPage(1L, 0, 20)).thenReturn(page);

        assertSame(page, service.listWatchHistory("ana@mail.com", 0, 20));
    }

    @Test
    void listWatchHistoryClampsPageAndSize() {
        anaExists();
        when(historyRepository.findPage(any(), anyInt(), anyInt()))
                .thenReturn(new PageResult<>(List.of(), 0, 1, 0));

        service.listWatchHistory("ana@mail.com", -3, 0);
        service.listWatchHistory("ana@mail.com", 2, 500);

        verify(historyRepository).findPage(1L, 0, 1);
        verify(historyRepository).findPage(1L, 2, WatchHistoryService.MAX_PAGE_SIZE);
    }

    @Test
    void removeDeletesOnlyThatVideoOfTheUser() {
        anaExists();

        service.removeFromWatchHistory("ana@mail.com", 7L);

        verify(historyRepository).remove(1L, 7L);
    }

    @Test
    void clearEmptiesTheUsersHistory() {
        anaExists();

        service.clearWatchHistory("ana@mail.com");

        verify(historyRepository).clear(1L);
    }
}
