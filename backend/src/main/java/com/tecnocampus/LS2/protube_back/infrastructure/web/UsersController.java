package com.tecnocampus.LS2.protube_back.infrastructure.web;

import com.tecnocampus.LS2.protube_back.application.port.in.EditProfileUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.GetUserProfileUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.ListUserVideosUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.ListVideosUseCase;
import com.tecnocampus.LS2.protube_back.infrastructure.web.dto.ProfileResponse;
import com.tecnocampus.LS2.protube_back.infrastructure.web.dto.ProfileUpdateRequest;
import com.tecnocampus.LS2.protube_back.infrastructure.web.dto.VideoPageResponse;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;

/**
 * US-03 profiles. The GET endpoints are public (SecurityConfig); the {@code /me} ones edit the signed-in user's own
 * profile, so there is no way to target someone else's.
 */
@RestController
@RequestMapping("/api/users")
public class UsersController {

    private final GetUserProfileUseCase getUserProfileUseCase;
    private final EditProfileUseCase editProfileUseCase;
    private final ListUserVideosUseCase listUserVideosUseCase;

    public UsersController(GetUserProfileUseCase getUserProfileUseCase, EditProfileUseCase editProfileUseCase,
                           ListUserVideosUseCase listUserVideosUseCase) {
        this.getUserProfileUseCase = getUserProfileUseCase;
        this.editProfileUseCase = editProfileUseCase;
        this.listUserVideosUseCase = listUserVideosUseCase;
    }

    @GetMapping("/{id}")
    public ProfileResponse getProfile(@PathVariable Long id) {
        return ProfileResponse.from(getUserProfileUseCase.getProfile(id));
    }

    // The URL carries ?v={avatarVersion}, so a long cache is safe: a new avatar gets a new URL.
    @GetMapping("/{id}/avatar")
    public ResponseEntity<byte[]> getAvatar(@PathVariable Long id) {
        return getUserProfileUseCase.getAvatar(id)
                .map(avatar -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(avatar.contentType()))
                        .cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePublic())
                        .header("X-Content-Type-Options", "nosniff")
                        .body(avatar.content()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/videos")
    public VideoPageResponse listVideos(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + ListVideosUseCase.DEFAULT_PAGE_SIZE) int size) {
        return VideoPageResponse.from(listUserVideosUseCase.listUserVideos(id, page, size));
    }

    @PutMapping("/me")
    public ProfileResponse updateProfile(Authentication authentication, @RequestBody ProfileUpdateRequest body) {
        return ProfileResponse.from(editProfileUseCase.updateDescription(authentication.getName(), body.description()));
    }

    // The file part is optional here so a missing file gets the profile message, not the video upload one.
    @PutMapping(value = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProfileResponse updateAvatar(Authentication authentication,
                                        @RequestParam(value = "file", required = false) MultipartFile file)
            throws IOException {
        byte[] content = file == null ? null : file.getBytes();
        return ProfileResponse.from(editProfileUseCase.updateAvatar(authentication.getName(), content));
    }

    @DeleteMapping("/me/avatar")
    public ProfileResponse deleteAvatar(Authentication authentication) {
        return ProfileResponse.from(editProfileUseCase.deleteAvatar(authentication.getName()));
    }
}
