package com.tecnocampus.LS2.protube_back.application.service;

import com.tecnocampus.LS2.protube_back.application.port.out.CommentLikeRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.CommentRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.CommentSource;
import com.tecnocampus.LS2.protube_back.application.port.out.CommentSource.StoredComment;
import com.tecnocampus.LS2.protube_back.application.port.out.UserRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.VideoRepository;
import com.tecnocampus.LS2.protube_back.domain.exception.CommentNotFoundException;
import com.tecnocampus.LS2.protube_back.domain.exception.InvalidCommentException;
import com.tecnocampus.LS2.protube_back.domain.exception.UserNotFoundException;
import com.tecnocampus.LS2.protube_back.domain.exception.VideoNotFoundException;
import com.tecnocampus.LS2.protube_back.domain.model.Comment;
import com.tecnocampus.LS2.protube_back.domain.model.CommentThread;
import com.tecnocampus.LS2.protube_back.domain.model.LikeState;
import com.tecnocampus.LS2.protube_back.domain.model.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static com.tecnocampus.LS2.protube_back.domain.model.VideoFixtures.video;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommentServiceTest {

    private static final User ANA = new User(1L, "ana@mail.com", "ana", "hash");

    @Mock
    CommentRepository commentRepository;

    @Mock
    CommentLikeRepository likeRepository;

    @Mock
    VideoRepository videoRepository;

    @Mock
    UserRepository userRepository;

    @Mock
    CommentSource commentSource;

    @InjectMocks
    CommentService commentService;

    private static Comment comment(long id, Long parentId, String text) {
        return new Comment(id, 5L, parentId, 2L, "bob", text, Instant.ofEpochSecond(id));
    }

    @Test
    void listsTopLevelCommentsNewestFirstWithTheirRepliesOldestFirstAndLikes() {
        Comment first = comment(1, null, "first");
        Comment second = comment(2, null, "second");
        Comment firstReply = comment(3, 1L, "first reply");
        Comment secondReply = comment(4, 1L, "second reply");
        when(videoRepository.findById(5L)).thenReturn(Optional.of(video(5L, "4")));
        when(commentRepository.findByVideoId(5L)).thenReturn(List.of(secondReply, firstReply, second, first));
        when(likeRepository.countByVideoId(5L)).thenReturn(Map.of(1L, 2L, 3L, 1L));
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Optional.of(ANA));
        when(likeRepository.findLikedCommentIds(5L, 1L)).thenReturn(Set.of(3L));

        List<CommentThread> threads = commentService.listComments(5L, " Ana@Mail.com ");

        assertEquals(List.of(
                new CommentThread(second, 0, false, List.of()),
                new CommentThread(first, 2, false, List.of(
                        new CommentThread(firstReply, 1, true, List.of()),
                        new CommentThread(secondReply, 0, false, List.of())))), threads);
    }

    @Test
    void visitorsAndUsersThatNoLongerExistLikeNothing() {
        Comment first = comment(1, null, "first");
        when(videoRepository.findById(5L)).thenReturn(Optional.of(video(5L, "4")));
        when(commentRepository.findByVideoId(5L)).thenReturn(List.of(first));
        when(likeRepository.countByVideoId(5L)).thenReturn(Map.of(1L, 3L));
        when(userRepository.findByEmail("gone@mail.com")).thenReturn(Optional.empty());

        List<CommentThread> expected = List.of(new CommentThread(first, 3, false, List.of()));
        assertEquals(expected, commentService.listComments(5L, null));
        assertEquals(expected, commentService.listComments(5L, "gone@mail.com"));
        verify(likeRepository, never()).findLikedCommentIds(any(), any());
    }

    @Test
    void commentsOfAnUnknownVideoAreNotFound() {
        when(videoRepository.findById(5L)).thenReturn(Optional.empty());

        assertThrows(VideoNotFoundException.class, () -> commentService.listComments(5L, null));
        verifyNoInteractions(commentRepository, likeRepository);
    }

    @Test
    void addsACommentByTheSignedInUser() {
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Optional.of(ANA));
        when(videoRepository.findById(5L)).thenReturn(Optional.of(video(5L, "4")));
        when(commentRepository.save(any())).thenAnswer(call -> call.getArgument(0));

        Comment comment = commentService.addComment(" Ana@Mail.com ", 5L, " Hi ");

        assertEquals(5L, comment.videoId());
        assertEquals(1L, comment.authorId());
        assertEquals("ana", comment.authorName());
        assertEquals("Hi", comment.text());
    }

    @Test
    void invalidCommentsAreNotSaved() {
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Optional.of(ANA));
        when(videoRepository.findById(5L)).thenReturn(Optional.of(video(5L, "4")));
        when(videoRepository.findById(6L)).thenReturn(Optional.empty());

        assertThrows(InvalidCommentException.class, () -> commentService.addComment("ana@mail.com", 5L, "  "));
        assertThrows(VideoNotFoundException.class, () -> commentService.addComment("ana@mail.com", 6L, "Hi"));
        verify(commentRepository, never()).save(any());
    }

    @Test
    void aUserThatNoLongerExistsCannotComment() {
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> commentService.addComment("ana@mail.com", 5L, "Hi"));
        verifyNoInteractions(commentRepository);
    }

    @Test
    void importsTheStoreCommentsOfCatalogVideosOnlyOnce() {
        StoredComment stored = new StoredComment("someone", "Hello", Instant.EPOCH);
        when(commentSource.readAll()).thenReturn(Map.of(
                "new", List.of(stored, stored),
                "already-imported", List.of(stored),
                "not-in-catalog", List.of(stored)));
        when(videoRepository.findByFileKey("new")).thenReturn(Optional.of(video(5L, "new")));
        when(videoRepository.findByFileKey("already-imported")).thenReturn(Optional.of(video(6L, "already-imported")));
        when(videoRepository.findByFileKey("not-in-catalog")).thenReturn(Optional.empty());
        when(commentRepository.existsImportedByVideoId(5L)).thenReturn(false);
        when(commentRepository.existsImportedByVideoId(6L)).thenReturn(true);

        assertEquals(2, commentService.importCommentsFromStore());

        Comment expected = new Comment(null, 5L, null, null, "someone", "Hello", Instant.EPOCH);
        verify(commentRepository).saveAll(List.of(expected, expected));
    }

    @Test
    void repliesToACommentByTheSignedInUser() {
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Optional.of(ANA));
        when(commentRepository.findById(9L)).thenReturn(Optional.of(comment(9, null, "Question?")));
        when(commentRepository.save(any())).thenAnswer(call -> call.getArgument(0));

        Comment reply = commentService.replyToComment("ana@mail.com", 9L, " Answer ");

        assertEquals(5L, reply.videoId());
        assertEquals(9L, reply.parentId());
        assertEquals(1L, reply.authorId());
        assertEquals("Answer", reply.text());
    }

    @Test
    void replyToAReplyGoesToItsTopLevelComment() {
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Optional.of(ANA));
        when(commentRepository.findById(10L)).thenReturn(Optional.of(comment(10, 9L, "Answer")));
        when(commentRepository.save(any())).thenAnswer(call -> call.getArgument(0));

        assertEquals(9L, commentService.replyToComment("ana@mail.com", 10L, "@bob thanks").parentId());
    }

    @Test
    void invalidRepliesAreNotSaved() {
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Optional.of(ANA));
        when(commentRepository.findById(9L)).thenReturn(Optional.of(comment(9, null, "Question?")));
        when(commentRepository.findById(8L)).thenReturn(Optional.empty());

        assertThrows(InvalidCommentException.class, () -> commentService.replyToComment("ana@mail.com", 9L, " "));
        assertThrows(CommentNotFoundException.class, () -> commentService.replyToComment("ana@mail.com", 8L, "Hi"));
        verify(commentRepository, never()).save(any());
    }

    @Test
    void likesAndUnlikesAComment() {
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Optional.of(ANA));
        when(commentRepository.findById(9L)).thenReturn(Optional.of(comment(9, null, "Hi")));
        when(likeRepository.countByCommentId(9L)).thenReturn(3L, 2L);

        assertEquals(new LikeState(3, true), commentService.likeComment(" Ana@Mail.com ", 9L));
        verify(likeRepository).like(9L, 1L);

        assertEquals(new LikeState(2, false), commentService.unlikeComment("ana@mail.com", 9L));
        verify(likeRepository).unlike(9L, 1L);
    }

    @Test
    void unknownCommentsCannotBeLiked() {
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Optional.of(ANA));
        when(commentRepository.findById(8L)).thenReturn(Optional.empty());

        assertThrows(CommentNotFoundException.class, () -> commentService.likeComment("ana@mail.com", 8L));
        assertThrows(CommentNotFoundException.class, () -> commentService.unlikeComment("ana@mail.com", 8L));
        verifyNoInteractions(likeRepository);
    }

    @Test
    void aUserThatNoLongerExistsCannotReplyOrLike() {
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> commentService.replyToComment("ana@mail.com", 9L, "Hi"));
        assertThrows(UserNotFoundException.class, () -> commentService.likeComment("ana@mail.com", 9L));
        assertThrows(UserNotFoundException.class, () -> commentService.unlikeComment("ana@mail.com", 9L));
        verifyNoInteractions(commentRepository, likeRepository);
    }
}
