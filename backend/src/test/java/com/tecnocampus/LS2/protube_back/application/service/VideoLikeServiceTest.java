package com.tecnocampus.LS2.protube_back.application.service;

import com.tecnocampus.LS2.protube_back.application.port.out.UserRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.VideoLikeRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.VideoRepository;
import com.tecnocampus.LS2.protube_back.domain.exception.UserNotFoundException;
import com.tecnocampus.LS2.protube_back.domain.exception.VideoNotFoundException;
import com.tecnocampus.LS2.protube_back.domain.model.LikeState;
import com.tecnocampus.LS2.protube_back.domain.model.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static com.tecnocampus.LS2.protube_back.domain.model.VideoFixtures.ownedVideo;
import static com.tecnocampus.LS2.protube_back.domain.model.VideoFixtures.video;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VideoLikeServiceTest {

    private static final User ANA = new User(1L, "ana@mail.com", "ana", "hash");

    @Mock
    VideoRepository videoRepository;

    @Mock
    VideoLikeRepository likeRepository;

    @Mock
    UserRepository userRepository;

    @InjectMocks
    VideoLikeService videoLikeService;

    @Test
    void countsTheImportedLikesPlusTheProTubeLikes() {
        // VideoFixtures.video brings 1 like from the videoGrabber.
        when(videoRepository.findById(5L)).thenReturn(Optional.of(video(5L, "4")));
        when(likeRepository.countByVideoId(5L)).thenReturn(2L);
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Optional.of(ANA));
        when(likeRepository.isLikedBy(5L, 1L)).thenReturn(true);

        assertEquals(new LikeState(3, true), videoLikeService.getVideoLikes(5L, " Ana@Mail.com "));
    }

    @Test
    void visitorsAndUsersThatNoLongerExistDontLikeIt() {
        when(videoRepository.findById(5L)).thenReturn(Optional.of(ownedVideo(5L, 2L)));
        when(likeRepository.countByVideoId(5L)).thenReturn(4L);
        when(userRepository.findByEmail("gone@mail.com")).thenReturn(Optional.empty());

        assertEquals(new LikeState(4, false), videoLikeService.getVideoLikes(5L, null));
        assertEquals(new LikeState(4, false), videoLikeService.getVideoLikes(5L, "gone@mail.com"));
        verify(likeRepository, never()).isLikedBy(any(), any());
    }

    @Test
    void likesAndUnlikesAVideo() {
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Optional.of(ANA));
        when(videoRepository.findById(5L)).thenReturn(Optional.of(ownedVideo(5L, 2L)));
        when(likeRepository.countByVideoId(5L)).thenReturn(1L, 0L);

        assertEquals(new LikeState(1, true), videoLikeService.likeVideo(" Ana@Mail.com ", 5L));
        verify(likeRepository).like(5L, 1L);

        assertEquals(new LikeState(0, false), videoLikeService.unlikeVideo("ana@mail.com", 5L));
        verify(likeRepository).unlike(5L, 1L);
    }

    @Test
    void unknownVideosAreNotFound() {
        when(videoRepository.findById(8L)).thenReturn(Optional.empty());
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Optional.of(ANA));

        assertThrows(VideoNotFoundException.class, () -> videoLikeService.getVideoLikes(8L, null));
        assertThrows(VideoNotFoundException.class, () -> videoLikeService.likeVideo("ana@mail.com", 8L));
        assertThrows(VideoNotFoundException.class, () -> videoLikeService.unlikeVideo("ana@mail.com", 8L));
        verifyNoInteractions(likeRepository);
    }

    @Test
    void aUserThatNoLongerExistsCannotLike() {
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> videoLikeService.likeVideo("ana@mail.com", 5L));
        assertThrows(UserNotFoundException.class, () -> videoLikeService.unlikeVideo("ana@mail.com", 5L));
        verifyNoInteractions(likeRepository);
    }
}
