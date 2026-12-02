package com.tecnocampus.LS2.protube_back.application.service;

import com.tecnocampus.LS2.protube_back.application.port.out.CommentLikeRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.CommentRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.UserRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.VideoRepository;
import com.tecnocampus.LS2.protube_back.domain.exception.UserNotFoundException;
import com.tecnocampus.LS2.protube_back.domain.model.ChannelAnalytics;
import com.tecnocampus.LS2.protube_back.domain.model.User;
import com.tecnocampus.LS2.protube_back.domain.model.Video;
import com.tecnocampus.LS2.protube_back.domain.model.VideoStats;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    private static final User ANA = new User(1L, "ana@mail.com", "ana", "hash");

    @Mock
    VideoRepository videoRepository;

    @Mock
    CommentRepository commentRepository;

    @Mock
    CommentLikeRepository commentLikeRepository;

    @Mock
    UserRepository userRepository;

    @InjectMocks
    AnalyticsService analyticsService;

    private static Video upload(long id, long views) {
        return new Video(id, "upload-" + id, "Upload " + id, "ana", "", 0, 0, 0, views, 0,
                Instant.ofEpochSecond(id), ANA.getId(), List.of(), null);
    }

    @Test
    void combinesViewsCommentsAndCommentLikesOfEachVideo() {
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Optional.of(ANA));
        when(videoRepository.findAllByOwner(1L)).thenReturn(List.of(upload(7, 3), upload(5, 10)));
        when(commentRepository.countByVideoIds(List.of(7L, 5L))).thenReturn(Map.of(7L, 4L));
        when(commentLikeRepository.countByVideoIds(List.of(7L, 5L))).thenReturn(Map.of(7L, 2L, 5L, 1L));

        // The email is normalized like on login.
        ChannelAnalytics analytics = analyticsService.getMyAnalytics(" ANA@mail.com ");

        assertEquals(List.of(
                new VideoStats(5L, "upload-5", "Upload 5", Instant.ofEpochSecond(5), 10, 0, 1),
                new VideoStats(7L, "upload-7", "Upload 7", Instant.ofEpochSecond(7), 3, 4, 2)), analytics.videos());
        assertEquals(13, analytics.totalViews());
    }

    @Test
    void aUserWithoutUploadsGetsAnEmptyAnalytics() {
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Optional.of(ANA));
        when(videoRepository.findAllByOwner(1L)).thenReturn(List.of());

        assertTrue(analyticsService.getMyAnalytics("ana@mail.com").isEmpty());
        verifyNoInteractions(commentRepository, commentLikeRepository);
    }

    @Test
    void anUnknownUserIsAnError() {
        when(userRepository.findByEmail("ghost@mail.com")).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> analyticsService.getMyAnalytics("ghost@mail.com"));
    }
}
