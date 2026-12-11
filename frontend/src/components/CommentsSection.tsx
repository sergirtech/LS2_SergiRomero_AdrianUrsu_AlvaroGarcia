import { useState, type FormEvent } from 'react';
import { Link } from 'react-router';
import { useComments } from '../useComments';
import { MAX_COMMENT_LENGTH, type CommentDto } from '../videosApi';
import userIcon from '../assets/user/default-user.svg';

interface Props {
  videoId: number;
  signedIn: boolean;
}

const errorMessage = (err: unknown, fallback: string) => (err instanceof Error ? err.message : fallback);

const ThumbIcon = ({ filled }: { filled: boolean }) => (
  <svg
    viewBox="0 0 24 24"
    width="16"
    height="16"
    aria-hidden="true"
    fill={filled ? 'currentColor' : 'none'}
    stroke="currentColor"
    strokeWidth="2"
    strokeLinecap="round"
    strokeLinejoin="round"
  >
    <path d="M7 10v11H4a1 1 0 0 1-1-1v-9a1 1 0 0 1 1-1h3Zm0 0 4-8a3 3 0 0 1 3 3v4h5.5a2 2 0 0 1 2 2.3l-1.4 8A2 2 0 0 1 18.1 21H7" />
  </svg>
);

interface ReplyFormProps {
  replyingTo: CommentDto;
  onSend: (text: string) => Promise<void>;
  onCancel: () => void;
}

/** Replying to a reply starts with "@author " so it is clear who is answered (replies only nest one level). */
const ReplyForm = ({ replyingTo, onSend, onCancel }: ReplyFormProps) => {
  const [text, setText] = useState(replyingTo.parentId === null ? '' : `@${replyingTo.authorName} `);
  const [sending, setSending] = useState(false);
  const [error, setError] = useState('');
  const inputId = `reply-to-${replyingTo.id}`;

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const clean = text.trim();
    if (!clean || sending) return;

    setSending(true);
    setError('');
    try {
      await onSend(clean);
    } catch (err: unknown) {
      // The text stays in the box, so nothing the user wrote is lost.
      setError(errorMessage(err, 'Could not add the reply.'));
      setSending(false);
    }
  };

  return (
    <form className="pt-comment-form pt-reply-form" onSubmit={handleSubmit}>
      <label className="visually-hidden" htmlFor={inputId}>
        Write a reply
      </label>
      <input
        id={inputId}
        value={text}
        onChange={(event) => setText(event.target.value)}
        placeholder="Add a reply..."
        maxLength={MAX_COMMENT_LENGTH}
        readOnly={sending}
        // The box only appears after the user clicks "Reply", so moving focus into it is expected, not a surprise.
        // eslint-disable-next-line jsx-a11y/no-autofocus
        autoFocus
      />
      <button type="button" className="pt-comment-cancel" onClick={onCancel} disabled={sending}>
        Cancel
      </button>
      <button type="submit" disabled={sending || !text.trim()}>
        Reply
      </button>
      {error && (
        <p className="pt-comment-error" role="alert">
          {error}
        </p>
      )}
    </form>
  );
};

const CommentsSection = ({ videoId, signedIn }: Props) => {
  const { comments, loading, error, add, reply, like } = useComments(videoId);
  const [newComment, setNewComment] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [submitError, setSubmitError] = useState('');
  const [expanded, setExpanded] = useState<ReadonlySet<number>>(new Set());
  const [replyingTo, setReplyingTo] = useState<CommentDto | null>(null);
  const [pendingLikes, setPendingLikes] = useState<ReadonlySet<number>>(new Set());
  const [likeError, setLikeError] = useState<{ commentId: number; message: string } | null>(null);

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const text = newComment.trim();
    if (!text || submitting) return;

    setSubmitting(true);
    setSubmitError('');
    try {
      await add(text);
      setNewComment('');
    } catch (err: unknown) {
      // The text stays in the box, so nothing the user wrote is lost.
      setSubmitError(errorMessage(err, 'Could not add the comment.'));
    } finally {
      setSubmitting(false);
    }
  };

  const toggleReplies = (threadId: number) =>
    setExpanded((current) => {
      const next = new Set(current);
      if (!next.delete(threadId)) next.add(threadId);
      return next;
    });

  const sendReply = async (threadId: number, target: CommentDto, text: string) => {
    await reply(target.id, text);
    setReplyingTo(null);
    // Show the thread, so the user sees the reply they just wrote.
    setExpanded((current) => new Set(current).add(threadId));
  };

  const toggleLike = async (comment: CommentDto) => {
    if (pendingLikes.has(comment.id)) return;
    setPendingLikes((current) => new Set(current).add(comment.id));
    setLikeError(null);
    try {
      await like(comment.id, !comment.likedByMe);
    } catch (err: unknown) {
      setLikeError({ commentId: comment.id, message: errorMessage(err, 'Could not update the like.') });
    } finally {
      setPendingLikes((current) => {
        const next = new Set(current);
        next.delete(comment.id);
        return next;
      });
    }
  };

  const renderComment = (comment: CommentDto, threadId: number) => (
    <>
      {comment.authorId === null ? (
        <strong>@{comment.authorName}</strong>
      ) : (
        <Link to={`/users/${comment.authorId}`} className="pt-comment-author">
          <strong>@{comment.authorName}</strong>
        </Link>
      )}
      <p>{comment.text}</p>
      <div className="pt-comment-actions">
        {signedIn && (
          <button
            type="button"
            className="pt-comment-like"
            aria-label="Like"
            aria-pressed={comment.likedByMe}
            disabled={pendingLikes.has(comment.id)}
            onClick={() => void toggleLike(comment)}
          >
            <ThumbIcon filled={comment.likedByMe} />
          </button>
        )}
        {comment.likeCount > 0 && (
          <span className="pt-comment-likes">
            {!signedIn && <ThumbIcon filled={false} />}
            {comment.likeCount}
            <span className="visually-hidden">{comment.likeCount === 1 ? ' like' : ' likes'}</span>
          </span>
        )}
        {signedIn && (
          <button
            type="button"
            className="pt-comment-reply"
            aria-label={`Reply to @${comment.authorName}`}
            onClick={() => setReplyingTo(comment)}
          >
            Reply
          </button>
        )}
      </div>
      {likeError?.commentId === comment.id && (
        <p className="pt-comment-error" role="alert">
          {likeError.message}
        </p>
      )}
      {signedIn && replyingTo?.id === comment.id && (
        <ReplyForm
          key={comment.id}
          replyingTo={comment}
          onSend={(text) => sendReply(threadId, comment, text)}
          onCancel={() => setReplyingTo(null)}
        />
      )}
    </>
  );

  return (
    <section className="pt-comments" aria-labelledby="comments-heading">
      <h2 id="comments-heading">Comments</h2>
      {signedIn ? (
        <form className="pt-comment-form" onSubmit={handleSubmit}>
          <label className="visually-hidden" htmlFor="new-comment">
            Add a comment
          </label>
          <img src={userIcon} alt="" />
          <input
            id="new-comment"
            value={newComment}
            onChange={(event) => setNewComment(event.target.value)}
            placeholder="Add a comment..."
            maxLength={MAX_COMMENT_LENGTH}
            readOnly={submitting}
          />
          <button type="submit" disabled={submitting || !newComment.trim()}>
            Comment
          </button>
        </form>
      ) : (
        <div className="pt-comment-signin">
          <img src={userIcon} alt="" />
          <Link to="/login">Sign in to add a comment</Link>
        </div>
      )}
      {submitError && (
        <p className="pt-comment-error" role="alert">
          {submitError}
        </p>
      )}

      {loading && <p role="status">Loading comments...</p>}
      {error && (
        <p className="pt-comment-error" role="alert">
          {error}
        </p>
      )}
      {!loading && !error && comments.length === 0 && <p>No comments yet.</p>}
      <ul className="pt-comment-list">
        {comments.map((thread) => {
          const open = expanded.has(thread.id);
          const count = thread.replies.length;
          return (
            <li className="pt-comment" key={thread.id}>
              <img src={userIcon} alt="" />
              <div className="pt-comment-main">
                {renderComment(thread, thread.id)}
                {count > 0 && (
                  <button
                    type="button"
                    className="pt-comment-toggle"
                    aria-expanded={open}
                    onClick={() => toggleReplies(thread.id)}
                  >
                    {open ? 'Hide replies' : `View ${count} ${count === 1 ? 'reply' : 'replies'}`}
                  </button>
                )}
                {open && count > 0 && (
                  <ul className="pt-comment-list pt-comment-replies">
                    {thread.replies.map((replyItem) => (
                      <li className="pt-comment" key={replyItem.id}>
                        <img src={userIcon} alt="" />
                        <div className="pt-comment-main">{renderComment(replyItem, thread.id)}</div>
                      </li>
                    ))}
                  </ul>
                )}
              </div>
            </li>
          );
        })}
      </ul>
    </section>
  );
};

export default CommentsSection;
