package com.tecnocampus.LS2.protube_back.infrastructure.web;

import com.tecnocampus.LS2.protube_back.application.port.in.EditProfileUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.GetUserProfileUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.ListUserVideosUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.ListVideosUseCase;
import com.tecnocampus.LS2.protube_back.infrastructure.config.OpenApiConfig;
import com.tecnocampus.LS2.protube_back.infrastructure.web.dto.ProfileResponse;
import com.tecnocampus.LS2.protube_back.infrastructure.web.dto.ProfileUpdateRequest;
import com.tecnocampus.LS2.protube_back.infrastructure.web.dto.VideoPageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Users", description = "Public profiles, avatars and the signed-in user's own profile")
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
    @Operation(summary = "Public profile",
            description = "Username, description, avatar version and number of uploaded videos. No email. Public.")
    @ApiResponse(responseCode = "200", description = "The profile")
    @ApiResponse(responseCode = "404", description = "No user with that id")
    public ProfileResponse getProfile(@PathVariable Long id) {
        return ProfileResponse.from(getUserProfileUseCase.getProfile(id));
    }

    // The URL carries ?v={avatarVersion}, so a long cache is safe: a new avatar gets a new URL.
    @GetMapping("/{id}/avatar")
    @Operation(summary = "Avatar image",
            description = "PNG, JPEG or WebP bytes, cached for one day (the frontend adds `?v=` with the avatar "
                    + "version). Public.")
    @ApiResponse(responseCode = "200", description = "The image",
            content = @Content(mediaType = "image/*", schema = @Schema(type = "string", format = "binary")))
    @ApiResponse(responseCode = "404", description = "The user has no avatar", content = @Content)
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
    @Operation(summary = "Videos uploaded by a user", description = "Newest first. Public.")
    @ApiResponse(responseCode = "200", description = "A page of videos")
    @ApiResponse(responseCode = "404", description = "No user with that id")
    public VideoPageResponse listVideos(
            @PathVariable Long id,
            @Parameter(description = "Page number, from 0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size (clamped by the server)")
            @RequestParam(defaultValue = "" + ListVideosUseCase.DEFAULT_PAGE_SIZE) int size) {
        return VideoPageResponse.from(listUserVideosUseCase.listUserVideos(id, page, size));
    }

    @PutMapping("/me")
    @Operation(summary = "Edit my description", description = "Up to 500 characters; empty removes it.")
    @SecurityRequirement(name = OpenApiConfig.SESSION)
    @ApiResponse(responseCode = "200", description = "The updated profile")
    @ApiResponse(responseCode = "400", description = "Description too long")
    @ApiResponse(responseCode = "401", description = "No session")
    public ProfileResponse updateProfile(Authentication authentication, @RequestBody ProfileUpdateRequest body) {
        return ProfileResponse.from(editProfileUseCase.updateDescription(authentication.getName(), body.description()));
    }

    // The file part is optional here so a missing file gets the profile message, not the video upload one.
    @PutMapping(value = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Change my avatar", description = "PNG, JPEG or WebP image, up to 2 MB.")
    @SecurityRequirement(name = OpenApiConfig.SESSION)
    @ApiResponse(responseCode = "200", description = "The updated profile")
    @ApiResponse(responseCode = "400", description = "Missing file, not an allowed image or bigger than 2 MB")
    @ApiResponse(responseCode = "401", description = "No session")
    public ProfileResponse updateAvatar(Authentication authentication,
                                        @Parameter(description = "The image file")
                                        @RequestParam(value = "file", required = false) MultipartFile file)
            throws IOException {
        byte[] content = file == null ? null : file.getBytes();
        return ProfileResponse.from(editProfileUseCase.updateAvatar(authentication.getName(), content));
    }

    @DeleteMapping("/me/avatar")
    @Operation(summary = "Remove my avatar")
    @SecurityRequirement(name = OpenApiConfig.SESSION)
    @ApiResponse(responseCode = "200", description = "The updated profile")
    @ApiResponse(responseCode = "401", description = "No session")
    public ProfileResponse deleteAvatar(Authentication authentication) {
        return ProfileResponse.from(editProfileUseCase.deleteAvatar(authentication.getName()));
    }
}
