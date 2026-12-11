import { useEffect, useState } from 'react';
import { Link } from 'react-router';
import { fetchVideoLikes, setVideoLike, type LikeDto } from '../videosApi';
import ThumbIcon from './ThumbIcon';

interface Props {
  videoId: number;
  signedIn: boolean;
}

const formatLikes = (count: number) =>
  new Intl.NumberFormat('en', { notation: 'compact', maximumFractionDigits: 1 }).format(count);

/**
 * Like button of the watch page (D29). Everyone sees the count; signed-in users like and unlike, visitors are sent to
 * log in. The count only changes once the backend has saved the like, so it never shows a like that failed.
 */
const VideoLikeButton = ({ videoId, signedIn }: Props) => {
  const [likes, setLikes] = useState<LikeDto | null>(null);
  const [pending, setPending] = useState(false);
  const [error, setError] = useState('');

  // Loaded again when the session changes, so "liked" belongs to the current user.
  useEffect(() => {
    const controller = new AbortController();
    setError('');
    fetchVideoLikes(videoId, controller.signal)
      .then(setLikes)
      .catch(() => {
        if (!controller.signal.aborted) setLikes(null);
      });
    return () => controller.abort();
  }, [videoId, signedIn]);

  if (likes === null) return null;

  const count = formatLikes(likes.likeCount);
  const unit = likes.likeCount === 1 ? ' like' : ' likes';

  if (!signedIn) {
    return (
      <Link to="/login" className="pt-video-like" title="Sign in to like this video">
        <ThumbIcon filled={false} size={18} />
        <span>{count}</span>
        <span className="visually-hidden">{unit}</span>
      </Link>
    );
  }

  const toggle = async () => {
    setPending(true);
    setError('');
    try {
      setLikes(await setVideoLike(videoId, !likes.liked));
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Could not update the like.');
    } finally {
      setPending(false);
    }
  };

  return (
    <div className="pt-video-like-wrapper">
      <button
        type="button"
        className="pt-video-like"
        aria-label={likes.liked ? 'Remove like' : 'Like this video'}
        aria-pressed={likes.liked}
        disabled={pending}
        onClick={() => void toggle()}
      >
        <ThumbIcon filled={likes.liked} size={18} />
        <span aria-hidden="true">{count}</span>
      </button>
      <span className="visually-hidden" aria-live="polite">
        {likes.likeCount}
        {unit}
      </span>
      {error && (
        <p className="pt-video-like-error" role="alert">
          {error}
        </p>
      )}
    </div>
  );
};

export default VideoLikeButton;
