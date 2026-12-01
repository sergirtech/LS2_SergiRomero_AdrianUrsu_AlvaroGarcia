package com.tecnocampus.LS2.protube_back.application.port.in;

import com.tecnocampus.LS2.protube_back.domain.model.CommentThread;

import java.util.List;

/** Input port: comments of a video, newest first, each with its likes and replies (US-09, US-10). */
public interface ListCommentsUseCase {
    /** @param viewerEmail the signed-in user, to tell which comments they like; {@code null} for a visitor. */
    List<CommentThread> listComments(Long videoId, String viewerEmail);
}
