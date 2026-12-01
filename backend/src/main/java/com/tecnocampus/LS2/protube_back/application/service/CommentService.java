package com.tecnocampus.LS2.protube_back.application.service;

import com.tecnocampus.LS2.protube_back.application.port.in.AddCommentUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.ImportCommentsUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.LikeCommentUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.ListCommentsUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.ReplyToCommentUseCase;
import com.tecnocampus.LS2.protube_back.application.port.out.CommentLikeRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.CommentRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.CommentSource;
import com.tecnocampus.LS2.protube_back.application.port.out.UserRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.VideoRepository;
import com.tecnocampus.LS2.protube_back.domain.exception.CommentNotFoundException;
import com.tecnocampus.LS2.protube_back.domain.exception.UserNotFoundException;
import com.tecnocampus.LS2.protube_back.domain.exception.VideoNotFoundException;
import com.tecnocampus.LS2.protube_back.domain.model.Comment;
import com.tecnocampus.LS2.protube_back.domain.model.CommentThread;
import com.tecnocampus.LS2.protube_back.domain.model.LikeState;
import com.tecnocampus.LS2.protube_back.domain.model.User;
import com.tecnocampus.LS2.protube_back.domain.model.Video;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CommentService implements ListCommentsUseCase, AddCommentUseCase, ReplyToCommentUseCase,
        LikeCommentUseCase, ImportCommentsUseCase {

    private final CommentRepository commentRepository;
    private final CommentLikeRepository likeRepository;
    private final VideoRepository videoRepository;
    private final UserRepository userRepository;
    private final CommentSource commentSource;

    public CommentService(CommentRepository commentRepository, CommentLikeRepository likeRepository,
                          VideoRepository videoRepository, UserRepository userRepository,
                          CommentSource commentSource) {
        this.commentRepository = commentRepository;
        this.likeRepository = likeRepository;
        this.videoRepository = videoRepository;
        this.userRepository = userRepository;
        this.commentSource = commentSource;
    }

    @Override
    public List<CommentThread> listComments(Long videoId, String viewerEmail) {
        Long id = getVideo(videoId).id();
        List<Comment> comments = commentRepository.findByVideoId(id); // newest first
        Map<Long, Long> likes = likeRepository.countByVideoId(id);
        Set<Long> liked = likedBy(viewerEmail, id);

        // Replies oldest first, so a conversation reads top to bottom.
        Map<Long, List<CommentThread>> repliesByParent = comments.reversed().stream()
                .filter(Comment::isReply)
                .collect(Collectors.groupingBy(Comment::parentId,
                        Collectors.mapping(reply -> thread(reply, likes, liked, List.of()), Collectors.toList())));
        return comments.stream()
                .filter(comment -> !comment.isReply())
                .map(comment -> thread(comment, likes, liked, repliesByParent.getOrDefault(comment.id(), List.of())))
                .toList();
    }

    @Override
    public Comment addComment(String authorEmail, Long videoId, String text) {
        User author = getUser(authorEmail);
        Video video = getVideo(videoId);
        return commentRepository.save(Comment.write(video.id(), author, text));
    }

    @Override
    public Comment replyToComment(String authorEmail, Long commentId, String text) {
        User author = getUser(authorEmail);
        Comment replyingTo = getComment(commentId);
        return commentRepository.save(Comment.reply(replyingTo, author, text));
    }

    @Override
    public LikeState likeComment(String userEmail, Long commentId) {
        User user = getUser(userEmail);
        Long id = getComment(commentId).id();
        likeRepository.like(id, user.getId());
        return new LikeState(likeRepository.countByCommentId(id), true);
    }

    @Override
    public LikeState unlikeComment(String userEmail, Long commentId) {
        User user = getUser(userEmail);
        Long id = getComment(commentId).id();
        likeRepository.unlike(id, user.getId());
        return new LikeState(likeRepository.countByCommentId(id), false);
    }

    @Override
    public int importCommentsFromStore() {
        int imported = 0;
        for (Map.Entry<String, List<CommentSource.StoredComment>> entry : commentSource.readAll().entrySet()) {
            Optional<Video> video = videoRepository.findByFileKey(entry.getKey());
            if (video.isEmpty() || commentRepository.existsImportedByVideoId(video.get().id())) {
                continue;
            }
            Long videoId = video.get().id();
            List<Comment> comments = entry.getValue().stream()
                    .map(stored -> Comment.imported(videoId, stored.author(), stored.text(), stored.createdAt()))
                    .toList();
            commentRepository.saveAll(comments);
            imported += comments.size();
        }
        return imported;
    }

    private static CommentThread thread(Comment comment, Map<Long, Long> likes, Set<Long> liked,
                                        List<CommentThread> replies) {
        return new CommentThread(comment, likes.getOrDefault(comment.id(), 0L), liked.contains(comment.id()),
                replies);
    }

    /** Comments of the video the viewer likes; none for a visitor or for a session whose user no longer exists. */
    private Set<Long> likedBy(String viewerEmail, Long videoId) {
        if (viewerEmail == null) {
            return Set.of();
        }
        return userRepository.findByEmail(User.normalizeEmail(viewerEmail))
                .map(viewer -> likeRepository.findLikedCommentIds(videoId, viewer.getId()))
                .orElse(Set.of());
    }

    private User getUser(String email) {
        return userRepository.findByEmail(User.normalizeEmail(email))
                .orElseThrow(() -> new UserNotFoundException("User not found"));
    }

    private Video getVideo(Long videoId) {
        return videoRepository.findById(videoId).orElseThrow(() -> new VideoNotFoundException(videoId));
    }

    private Comment getComment(Long commentId) {
        return commentRepository.findById(commentId).orElseThrow(() -> new CommentNotFoundException(commentId));
    }
}
