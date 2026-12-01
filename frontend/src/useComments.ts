import { useEffect, useState } from 'react';
import { addComment, fetchComments, replyToComment, setCommentLike, type CommentDto } from './videosApi';

/** Applies change to the comment or reply with that id, wherever it is in the threads. */
const updateComment = (comments: CommentDto[], id: number, change: (comment: CommentDto) => CommentDto): CommentDto[] =>
  comments.map((comment) =>
    comment.id === id
      ? change(comment)
      : { ...comment, replies: comment.replies.map((reply) => (reply.id === id ? change(reply) : reply)) }
  );

/**
 * Comments of a video from GET /api/videos/{id}/comments, newest first, each with its replies (US-09, US-10).
 * add(), reply() and like() save on the backend and then show the saved result; nothing changes if they fail.
 */
export function useComments(videoId: number) {
  const [comments, setComments] = useState<CommentDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    const controller = new AbortController();
    setComments([]);
    setLoading(true);
    setError('');
    fetchComments(videoId, controller.signal)
      .then((loaded) => {
        // Keeps a comment that was added while the list was still loading.
        setComments((current) => [
          ...current.filter((added) => !loaded.some((comment) => comment.id === added.id)),
          ...loaded,
        ]);
        setLoading(false);
      })
      .catch((err: unknown) => {
        if (controller.signal.aborted) return;
        setError(err instanceof Error ? err.message : 'Could not load comments.');
        setLoading(false);
      });
    return () => controller.abort();
  }, [videoId]);

  const add = async (text: string) => {
    const created = await addComment(videoId, text);
    setComments((current) => [created, ...current.filter((comment) => comment.id !== created.id)]);
  };

  /** Replies go last in their thread (oldest first), under the top-level comment the backend put them in. */
  const reply = async (commentId: number, text: string) => {
    const created = await replyToComment(commentId, text);
    setComments((current) =>
      updateComment(current, created.parentId ?? commentId, (thread) => ({
        ...thread,
        replies: [...thread.replies.filter((existing) => existing.id !== created.id), created],
      }))
    );
  };

  const like = async (commentId: number, liked: boolean) => {
    const state = await setCommentLike(commentId, liked);
    setComments((current) =>
      updateComment(current, commentId, (comment) => ({
        ...comment,
        likeCount: state.likeCount,
        likedByMe: state.liked,
      }))
    );
  };

  return { comments, loading, error, add, reply, like };
}
