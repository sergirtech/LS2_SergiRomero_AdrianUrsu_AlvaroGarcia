package com.tecnocampus.LS2.protube_back.application.service;

import com.tecnocampus.LS2.protube_back.application.port.in.UserProfile;
import com.tecnocampus.LS2.protube_back.application.port.out.AvatarRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.UserRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.VideoRepository;
import com.tecnocampus.LS2.protube_back.domain.exception.InvalidProfileException;
import com.tecnocampus.LS2.protube_back.domain.exception.ProfileNotFoundException;
import com.tecnocampus.LS2.protube_back.domain.exception.UserNotFoundException;
import com.tecnocampus.LS2.protube_back.domain.model.Avatar;
import com.tecnocampus.LS2.protube_back.domain.model.AvatarFixtures;
import com.tecnocampus.LS2.protube_back.domain.model.PageResult;
import com.tecnocampus.LS2.protube_back.domain.model.User;
import com.tecnocampus.LS2.protube_back.domain.model.Video;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static com.tecnocampus.LS2.protube_back.domain.model.VideoFixtures.ownedVideo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProfileServiceTest {

    private static final User ANA = new User(1L, "ana@mail.com", "ana", "hash", "Travel videos");
    private static final Instant CHANGED = Instant.parse("2026-12-01T10:00:00Z");

    @Mock
    UserRepository userRepository;

    @Mock
    AvatarRepository avatarRepository;

    @Mock
    VideoRepository videoRepository;

    @InjectMocks
    ProfileService service;

    @Test
    void profileHasTheUserTheAvatarDateAndTheVideoCount() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(ANA));
        when(avatarRepository.findUpdatedAt(1L)).thenReturn(Optional.of(CHANGED));
        when(videoRepository.countByOwner(1L)).thenReturn(3L);

        UserProfile profile = service.getProfile(1L);

        assertSame(ANA, profile.user());
        assertEquals(CHANGED, profile.avatarUpdatedAt());
        assertEquals(3, profile.videoCount());
    }

    @Test
    void profileWithoutAvatarHasNoAvatarDate() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(ANA));
        when(avatarRepository.findUpdatedAt(1L)).thenReturn(Optional.empty());

        assertNull(service.getProfile(1L).avatarUpdatedAt());
    }

    @Test
    void unknownProfileIsNotFound() {
        when(userRepository.findById(9L)).thenReturn(Optional.empty());

        assertEquals("User 9 not found",
                assertThrows(ProfileNotFoundException.class, () -> service.getProfile(9L)).getMessage());
        assertThrows(ProfileNotFoundException.class, () -> service.listUserVideos(9L, 0, 12));
    }

    @Test
    void getAvatarReadsTheRepository() {
        Avatar avatar = Avatar.of(AvatarFixtures.PNG, CHANGED);
        when(avatarRepository.findByUserId(1L)).thenReturn(Optional.of(avatar));

        assertEquals(Optional.of(avatar), service.getAvatar(1L));
    }

    @Test
    void listUserVideosClampsPageAndSize() {
        PageResult<Video> page = new PageResult<>(List.of(ownedVideo(5L, 1L)), 0, 48, 1);
        when(userRepository.findById(1L)).thenReturn(Optional.of(ANA));
        when(videoRepository.findPageByOwner(1L, 0, 48)).thenReturn(page);

        assertSame(page, service.listUserVideos(1L, -3, 500));
    }

    @Test
    void updateDescriptionSavesTheSignedInUser() {
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Optional.of(ANA));
        when(userRepository.save(any())).thenAnswer(call -> call.getArgument(0));
        when(avatarRepository.findUpdatedAt(1L)).thenReturn(Optional.empty());

        UserProfile profile = service.updateDescription(" Ana@Mail.com ", "  Now I film mountains ");

        assertEquals("Now I film mountains", profile.user().getDescription());
        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertEquals(1L, saved.getValue().getId());
        assertEquals("hash", saved.getValue().getPasswordHash());
    }

    @Test
    void tooLongDescriptionIsNotSaved() {
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Optional.of(ANA));

        assertThrows(InvalidProfileException.class,
                () -> service.updateDescription("ana@mail.com", "a".repeat(User.MAX_DESCRIPTION_LENGTH + 1)));
        verify(userRepository, never()).save(any());
    }

    @Test
    void updateAvatarStoresTheImageOfTheSignedInUser() {
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Optional.of(ANA));
        when(avatarRepository.findUpdatedAt(1L)).thenReturn(Optional.of(CHANGED));

        UserProfile profile = service.updateAvatar("ana@mail.com", AvatarFixtures.PNG);

        ArgumentCaptor<Avatar> saved = ArgumentCaptor.forClass(Avatar.class);
        verify(avatarRepository).save(eq(1L), saved.capture());
        assertEquals("image/png", saved.getValue().contentType());
        assertNotNull(saved.getValue().updatedAt());
        assertEquals(CHANGED, profile.avatarUpdatedAt());
    }

    @Test
    void invalidAvatarIsNotStored() {
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Optional.of(ANA));

        assertThrows(InvalidProfileException.class, () -> service.updateAvatar("ana@mail.com", new byte[]{1, 2, 3}));
        verify(avatarRepository, never()).save(any(), any());
    }

    @Test
    void deleteAvatarRemovesIt() {
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Optional.of(ANA));
        when(avatarRepository.findUpdatedAt(1L)).thenReturn(Optional.empty());

        assertNull(service.deleteAvatar("ana@mail.com").avatarUpdatedAt());
        verify(avatarRepository).deleteByUserId(1L);
    }

    @Test
    void editingNeedsAnExistingSignedInUser() {
        when(userRepository.findByEmail("gone@mail.com")).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> service.updateDescription("gone@mail.com", "x"));
        assertThrows(UserNotFoundException.class, () -> service.updateAvatar("gone@mail.com", AvatarFixtures.PNG));
        assertThrows(UserNotFoundException.class, () -> service.deleteAvatar("gone@mail.com"));
    }
}
