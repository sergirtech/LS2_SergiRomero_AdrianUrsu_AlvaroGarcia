package com.tecnocampus.LS2.protube_back.infrastructure.web;

import com.tecnocampus.LS2.protube_back.application.port.in.LikeVideoUseCase;
import com.tecnocampus.LS2.protube_back.infrastructure.web.dto.LikeResponse;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Likes of a video (D29). Reading is public (GET /api/videos/**); liking and unliking need a session (SecurityConfig).
 * Every answer is {@code {likeCount, liked}}; 404 for an unknown video.
 */
@RestController
@RequestMapping("/api/videos/{videoId}/like")
public class VideoLikesController {

    private final LikeVideoUseCase likeVideoUseCase;

    public VideoLikesController(LikeVideoUseCase likeVideoUseCase) {
        this.likeVideoUseCase = likeVideoUseCase;
    }

    @GetMapping
    public LikeResponse getLikes(@PathVariable Long videoId, Authentication authentication) {
        String viewerEmail = authentication == null ? null : authentication.getName();
        return LikeResponse.from(likeVideoUseCase.getVideoLikes(videoId, viewerEmail));
    }

    @PutMapping
    public LikeResponse like(Authentication authentication, @PathVariable Long videoId) {
        return LikeResponse.from(likeVideoUseCase.likeVideo(authentication.getName(), videoId));
    }

    @DeleteMapping
    public LikeResponse unlike(Authentication authentication, @PathVariable Long videoId) {
        return LikeResponse.from(likeVideoUseCase.unlikeVideo(authentication.getName(), videoId));
    }
}
