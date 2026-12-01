package com.tecnocampus.LS2.protube_back.domain.model;

import com.tecnocampus.LS2.protube_back.domain.exception.InvalidCommentException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class CommentTest {

    private static final User ANA = new User(1L, "ana@mail.com", "ana", "hash");

    @Test
    void writtenCommentIsTrimmedAndBelongsToItsAuthor() {
        Comment comment = Comment.write(5L, ANA, "  Nice video \n");

        assertNull(comment.id());
        assertEquals(5L, comment.videoId());
        assertEquals(1L, comment.authorId());
        assertEquals("ana", comment.authorName());
        assertEquals("Nice video", comment.text());
        assertNotNull(comment.createdAt());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  \n\t "})
    void blankTextIsRejected(String text) {
        assertThrows(InvalidCommentException.class, () -> Comment.write(5L, ANA, text));
    }

    @Test
    void textLengthIsLimited() {
        String longest = "a".repeat(Comment.MAX_TEXT_LENGTH);

        assertEquals(longest, Comment.write(5L, ANA, " " + longest + " ").text());
        assertThrows(InvalidCommentException.class, () -> Comment.write(5L, ANA, longest + "a"));
    }

    @Test
    void writtenCommentIsNotAReply() {
        Comment comment = Comment.write(5L, ANA, "Hi");

        assertNull(comment.parentId());
        assertFalse(comment.isReply());
    }

    @Test
    void replyBelongsToTheCommentAndItsVideo() {
        Comment parent = new Comment(9L, 5L, null, 2L, "bob", "Question?", Instant.EPOCH);

        Comment reply = Comment.reply(parent, ANA, "  Answer \n");

        assertNull(reply.id());
        assertEquals(5L, reply.videoId());
        assertEquals(9L, reply.parentId());
        assertTrue(reply.isReply());
        assertEquals(1L, reply.authorId());
        assertEquals("ana", reply.authorName());
        assertEquals("Answer", reply.text());
        assertNotNull(reply.createdAt());
    }

    @Test
    void replyToAReplyGoesToTheSameTopLevelComment() {
        Comment reply = new Comment(10L, 5L, 9L, 2L, "bob", "Answer", Instant.EPOCH);

        assertEquals(9L, Comment.reply(reply, ANA, "@bob thanks").parentId());
    }

    @Test
    void replyToAnImportedCommentIsAllowed() {
        Comment imported = new Comment(9L, 5L, null, null, "someone", "Hello", Instant.EPOCH);

        assertEquals(9L, Comment.reply(imported, ANA, "Hi").parentId());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  \n\t "})
    void replyFollowsTheSameTextRules(String text) {
        Comment parent = new Comment(9L, 5L, null, 2L, "bob", "Question?", Instant.EPOCH);

        assertThrows(InvalidCommentException.class, () -> Comment.reply(parent, ANA, text));
        assertThrows(InvalidCommentException.class,
                () -> Comment.reply(parent, ANA, "a".repeat(Comment.MAX_TEXT_LENGTH + 1)));
    }

    @Test
    void importedCommentHasNoUserAndKeepsItsDate() {
        Comment comment = Comment.imported(5L, "someone", " Hello ", Instant.EPOCH);

        assertNull(comment.authorId());
        assertEquals("someone", comment.authorName());
        assertEquals("Hello", comment.text());
        assertEquals(Instant.EPOCH, comment.createdAt());
    }

    @Test
    void importedTextThatIsTooLongIsCutWithoutBreakingAnEmoji() {
        String plain = "a".repeat(Comment.MAX_TEXT_LENGTH + 10);
        String beforeEmoji = "a".repeat(Comment.MAX_TEXT_LENGTH - 1);

        assertEquals(Comment.MAX_TEXT_LENGTH, Comment.imported(5L, "x", plain, Instant.EPOCH).text().length());
        assertEquals(beforeEmoji, Comment.imported(5L, "x", beforeEmoji + "😀", Instant.EPOCH).text());
    }
}
