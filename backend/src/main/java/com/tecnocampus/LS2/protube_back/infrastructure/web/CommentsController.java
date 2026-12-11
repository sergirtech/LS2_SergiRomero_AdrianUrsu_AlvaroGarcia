package com.tecnocampus.LS2.protube_back.infrastructure.web;

import com.tecnocampus.LS2.protube_back.application.port.in.AddCommentUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.LikeCommentUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.ListCommentsUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.ReplyToCommentUseCase;
import com.tecnocampus.LS2.protube_back.infrastructure.config.OpenApiConfig;
import com.tecnocampus.LS2.protube_back.infrastructure.web.dto.CommentRequest;
import com.tecnocampus.LS2.protube_back.infrastructure.web.dto.CommentResponse;
import com.tecnocampus.LS2.protube_back.infrastructure.web.dto.LikeResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Comments of a video (US-09), replies and likes (US-10). Reading is public (GET /api/videos/**); everything else
 * needs a session (SecurityConfig: the rest of /api/**).
 */
@RestController
@Tag(name = "Comments", description = "Comments of a video, replies and comment likes")
public class CommentsController {

    private final ListCommentsUseCase listCommentsUseCase;
    private final AddCommentUseCase addCommentUseCase;
    private final ReplyToCommentUseCase replyToCommentUseCase;
    private final LikeCommentUseCase likeCommentUseCase;

    public CommentsController(ListCommentsUseCase listCommentsUseCase, AddCommentUseCase addCommentUseCase,
                              ReplyToCommentUseCase replyToCommentUseCase, LikeCommentUseCase likeCommentUseCase) {
        this.listCommentsUseCase = listCommentsUseCase;
        this.addCommentUseCase = addCommentUseCase;
        this.replyToCommentUseCase = replyToCommentUseCase;
        this.likeCommentUseCase = likeCommentUseCase;
    }

    /** {@code authentication} is null for a visitor. */
    @GetMapping("/api/videos/{videoId}/comments")
    @Operation(summary = "Comments of a video",
            description = "Comments with their replies and like counts. Public; with a session, `likedByMe` "
                    + "says whether the user liked each one.")
    @ApiResponse(responseCode = "200", description = "The comments, each with its replies")
    @ApiResponse(responseCode = "404", description = "No video with that id")
    public List<CommentResponse> listComments(@PathVariable Long videoId, Authentication authentication) {
        String viewerEmail = authentication == null ? null : authentication.getName();
        return listCommentsUseCase.listComments(videoId, viewerEmail).stream().map(CommentResponse::from).toList();
    }

    @PostMapping("/api/videos/{videoId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Comment on a video")
    @SecurityRequirement(name = OpenApiConfig.SESSION)
    @ApiResponse(responseCode = "201", description = "Comment added")
    @ApiResponse(responseCode = "400", description = "Empty text or longer than 1000 characters")
    @ApiResponse(responseCode = "401", description = "No session")
    @ApiResponse(responseCode = "404", description = "No video with that id")
    public CommentResponse addComment(Authentication authentication, @PathVariable Long videoId,
                                      @RequestBody CommentRequest body) {
        return CommentResponse.from(addCommentUseCase.addComment(authentication.getName(), videoId, body.text()));
    }

    @PostMapping("/api/comments/{commentId}/replies")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Reply to a comment",
            description = "Replies have one level: replying to a reply adds the answer to the same thread.")
    @SecurityRequirement(name = OpenApiConfig.SESSION)
    @ApiResponse(responseCode = "201", description = "Reply added")
    @ApiResponse(responseCode = "400", description = "Empty text or longer than 1000 characters")
    @ApiResponse(responseCode = "401", description = "No session")
    @ApiResponse(responseCode = "404", description = "No comment with that id")
    public CommentResponse reply(Authentication authentication, @PathVariable Long commentId,
                                 @RequestBody CommentRequest body) {
        return CommentResponse.from(
                replyToCommentUseCase.replyToComment(authentication.getName(), commentId, body.text()));
    }

    @PutMapping("/api/comments/{commentId}/like")
    @Operation(summary = "Like a comment", description = "Idempotent: liking twice keeps one like.")
    @SecurityRequirement(name = OpenApiConfig.SESSION)
    @ApiResponse(responseCode = "200", description = "New like count and state")
    @ApiResponse(responseCode = "401", description = "No session")
    @ApiResponse(responseCode = "404", description = "No comment with that id")
    public LikeResponse like(Authentication authentication, @PathVariable Long commentId) {
        return LikeResponse.from(likeCommentUseCase.likeComment(authentication.getName(), commentId));
    }

    @DeleteMapping("/api/comments/{commentId}/like")
    @Operation(summary = "Remove a like from a comment", description = "Idempotent.")
    @SecurityRequirement(name = OpenApiConfig.SESSION)
    @ApiResponse(responseCode = "200", description = "New like count and state")
    @ApiResponse(responseCode = "401", description = "No session")
    @ApiResponse(responseCode = "404", description = "No comment with that id")
    public LikeResponse unlike(Authentication authentication, @PathVariable Long commentId) {
        return LikeResponse.from(likeCommentUseCase.unlikeComment(authentication.getName(), commentId));
    }
}
