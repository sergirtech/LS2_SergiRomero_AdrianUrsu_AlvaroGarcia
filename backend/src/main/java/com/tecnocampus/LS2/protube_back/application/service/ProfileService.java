package com.tecnocampus.LS2.protube_back.application.service;

import com.tecnocampus.LS2.protube_back.application.port.in.EditProfileUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.GetUserProfileUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.ListUserVideosUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.ListVideosUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.UserProfile;
import com.tecnocampus.LS2.protube_back.application.port.out.AvatarRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.UserRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.VideoRepository;
import com.tecnocampus.LS2.protube_back.domain.exception.ProfileNotFoundException;
import com.tecnocampus.LS2.protube_back.domain.exception.UserNotFoundException;
import com.tecnocampus.LS2.protube_back.domain.model.Avatar;
import com.tecnocampus.LS2.protube_back.domain.model.PageResult;
import com.tecnocampus.LS2.protube_back.domain.model.User;
import com.tecnocampus.LS2.protube_back.domain.model.Video;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

/** US-03: view any user's public profile and edit your own (description and avatar). */
@Service
public class ProfileService implements GetUserProfileUseCase, EditProfileUseCase, ListUserVideosUseCase {

    private final UserRepository userRepository;
    private final AvatarRepository avatarRepository;
    private final VideoRepository videoRepository;

    public ProfileService(UserRepository userRepository, AvatarRepository avatarRepository,
                          VideoRepository videoRepository) {
        this.userRepository = userRepository;
        this.avatarRepository = avatarRepository;
        this.videoRepository = videoRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfile getProfile(Long userId) {
        return profileOf(findById(userId));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Avatar> getAvatar(Long userId) {
        return avatarRepository.findByUserId(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Video> listUserVideos(Long userId, int page, int size) {
        User user = findById(userId);
        return videoRepository.findPageByOwner(user.getId(), Math.max(page, 0),
                Math.clamp(size, 1, ListVideosUseCase.MAX_PAGE_SIZE));
    }

    @Override
    @Transactional
    public UserProfile updateDescription(String email, String description) {
        User updated = findSignedIn(email).withDescription(description);
        return profileOf(userRepository.save(updated));
    }

    @Override
    @Transactional
    public UserProfile updateAvatar(String email, byte[] content) {
        User user = findSignedIn(email);
        avatarRepository.save(user.getId(), Avatar.of(content, Instant.now()));
        return profileOf(user);
    }

    @Override
    @Transactional
    public UserProfile deleteAvatar(String email) {
        User user = findSignedIn(email);
        avatarRepository.deleteByUserId(user.getId());
        return profileOf(user);
    }

    private UserProfile profileOf(User user) {
        return new UserProfile(user, avatarRepository.findUpdatedAt(user.getId()).orElse(null),
                videoRepository.countByOwner(user.getId()));
    }

    private User findById(Long userId) {
        return userRepository.findById(userId).orElseThrow(() -> new ProfileNotFoundException(userId));
    }

    // The session's user: if it no longer exists the session is stale (401, like GET /api/auth/me).
    private User findSignedIn(String email) {
        return userRepository.findByEmail(User.normalizeEmail(email))
                .orElseThrow(() -> new UserNotFoundException("User not found"));
    }
}
