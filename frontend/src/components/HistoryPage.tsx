import { useCallback, useEffect, useState } from 'react';
import { Link, Navigate } from 'react-router';
import { useAuth } from '../useAuth';
import { clearHistory, fetchHistoryPage, HistoryError, removeFromHistory, type WatchedVideoDto } from '../historyApi';
import VideoThumbnail from './VideoThumbnail';

type Status = 'loading' | 'ready' | 'error';

interface DayGroup {
  key: string;
  label: string;
  entries: WatchedVideoDto[];
}

interface ActionError {
  message: string;
  /** 401: the session ended, so the page offers to sign in again. */
  sessionExpired: boolean;
}

const errorMessage = (error: unknown, fallback: string) => (error instanceof Error ? error.message : fallback);

const toActionError = (error: unknown, fallback: string): ActionError => ({
  message: errorMessage(error, fallback),
  sessionExpired: error instanceof HistoryError && error.status === 401,
});

const dayKey = (date: Date) => `${date.getFullYear()}-${date.getMonth()}-${date.getDate()}`;

/** "Today", "Yesterday" or the full date, in the user's time zone. */
const dayLabel = (date: Date, now: Date) => {
  const yesterday = new Date(now);
  yesterday.setDate(now.getDate() - 1);
  if (dayKey(date) === dayKey(now)) return 'Today';
  if (dayKey(date) === dayKey(yesterday)) return 'Yesterday';
  return date.toLocaleDateString('en-US', {
    weekday: 'long',
    month: 'short',
    day: 'numeric',
    ...(date.getFullYear() === now.getFullYear() ? {} : { year: 'numeric' }),
  });
};

/** The entries come last watched first, so consecutive entries of the same day form a group. */
const groupByDay = (entries: WatchedVideoDto[], now = new Date()): DayGroup[] => {
  const groups: DayGroup[] = [];
  for (const entry of entries) {
    const date = new Date(entry.watchedAt);
    const key = dayKey(date);
    const last = groups[groups.length - 1];
    if (last?.key === key) {
      last.entries.push(entry);
    } else {
      groups.push({ key, label: dayLabel(date, now), entries: [entry] });
    }
  }
  return groups;
};

const formatTime = (iso: string) => new Date(iso).toLocaleTimeString('en-US', { hour: 'numeric', minute: '2-digit' });

const formatViews = (views: number) =>
  `${new Intl.NumberFormat('en', { notation: 'compact', maximumFractionDigits: 1 }).format(views)} views`;

/** "4:05" or "1:02:03"; nothing for uploads, which have no duration yet. */
const formatDuration = (seconds: number) => {
  if (!seconds || seconds <= 0) return null;
  const total = Math.round(seconds);
  const h = Math.floor(total / 3600);
  const m = Math.floor((total % 3600) / 60);
  const s = String(total % 60).padStart(2, '0');
  return h > 0 ? `${h}:${String(m).padStart(2, '0')}:${s}` : `${m}:${s}`;
};

/** Videos the signed-in user watched, last first and grouped by day. Visitors are sent to log in. */
const HistoryPage = () => {
  const { user, status: authStatus } = useAuth();
  const [entries, setEntries] = useState<WatchedVideoDto[]>([]);
  const [nextPage, setNextPage] = useState(0);
  const [hasNext, setHasNext] = useState(false);
  const [status, setStatus] = useState<Status>('loading');
  const [error, setError] = useState('');
  const [loadingMore, setLoadingMore] = useState(false);
  const [actionError, setActionError] = useState<ActionError | null>(null);
  const [removing, setRemoving] = useState<ReadonlySet<number>>(new Set());
  const [confirmingClear, setConfirmingClear] = useState(false);
  const [clearing, setClearing] = useState(false);
  const [attempt, setAttempt] = useState(0);
  const userId = user?.id;

  useEffect(() => {
    if (userId === undefined) return;
    const controller = new AbortController();
    setStatus('loading');
    setError('');
    fetchHistoryPage(0, controller.signal)
      .then((page) => {
        setEntries(page.items);
        setHasNext(page.hasNext);
        setNextPage(1);
        setStatus('ready');
      })
      .catch((reason: unknown) => {
        if (controller.signal.aborted) return;
        setError(errorMessage(reason, 'Could not load your history.'));
        setStatus('error');
      });
    return () => controller.abort();
  }, [userId, attempt]);

  const loadMore = useCallback(async () => {
    setLoadingMore(true);
    setActionError(null);
    try {
      const page = await fetchHistoryPage(nextPage);
      setEntries((current) => {
        // Removing entries shifts the pages: skip any video that is already on screen.
        const shown = new Set(current.map((entry) => entry.video.id));
        return [...current, ...page.items.filter((entry) => !shown.has(entry.video.id))];
      });
      setHasNext(page.hasNext);
      setNextPage((current) => current + 1);
    } catch (reason) {
      setActionError(toActionError(reason, 'Could not load more videos.'));
    } finally {
      setLoadingMore(false);
    }
  }, [nextPage]);

  const remove = async (entry: WatchedVideoDto) => {
    const id = entry.video.id;
    setRemoving((current) => new Set(current).add(id));
    setActionError(null);
    try {
      await removeFromHistory(id);
      setEntries((current) => current.filter((item) => item.video.id !== id));
    } catch (reason) {
      setActionError(toActionError(reason, 'Could not remove the video from your history.'));
    } finally {
      setRemoving((current) => {
        const next = new Set(current);
        next.delete(id);
        return next;
      });
    }
  };

  const clearAll = async () => {
    setClearing(true);
    setActionError(null);
    try {
      await clearHistory();
      setEntries([]);
      setHasNext(false);
      setConfirmingClear(false);
    } catch (reason) {
      setActionError(toActionError(reason, 'Could not clear your history.'));
    } finally {
      setClearing(false);
    }
  };

  if (authStatus === 'loading') {
    return (
      <p className="pt-empty" role="status">
        Loading...
      </p>
    );
  }
  if (!user) {
    return <Navigate to="/login" replace />;
  }

  const renderContent = () => {
    if (status === 'loading') {
      return (
        <p className="pt-empty" role="status">
          Loading your history...
        </p>
      );
    }
    if (status === 'error') {
      return (
        <div className="pt-error" role="alert">
          <p>{error}</p>
          <button type="button" className="btn btn-outline-secondary" onClick={() => setAttempt((n) => n + 1)}>
            Try again
          </button>
        </div>
      );
    }
    if (entries.length === 0) {
      return (
        <div className="pt-history-empty" role="status">
          <svg viewBox="0 0 24 24" width="40" height="40" aria-hidden="true">
            <path
              d="M12 7v5l3 3M3 12a9 9 0 1 0 3-6.7M3 4v4h4"
              stroke="currentColor"
              strokeWidth="1.6"
              fill="none"
              strokeLinecap="round"
              strokeLinejoin="round"
            />
          </svg>
          <p>Videos you watch will show up here.</p>
          <Link to="/" className="btn btn-primary btn-sm">
            Browse videos
          </Link>
        </div>
      );
    }

    return (
      <>
        {groupByDay(entries).map((group) => (
          <section key={group.key} className="pt-history-day" aria-labelledby={`history-day-${group.key}`}>
            <h3 id={`history-day-${group.key}`} className="pt-history-day-title">
              {group.label}
            </h3>
            <ul className="pt-history-list">
              {group.entries.map((entry) => {
                const { video } = entry;
                const duration = formatDuration(video.durationSeconds);
                return (
                  <li key={video.id} className="pt-history-row">
                    <Link to={`/watch/${video.id}`} className="pt-history-thumb" tabIndex={-1} aria-hidden="true">
                      <VideoThumbnail fileKey={video.fileKey} />
                      {duration && <span className="pt-history-duration">{duration}</span>}
                    </Link>
                    <div className="pt-history-info">
                      <Link to={`/watch/${video.id}`} className="pt-history-title" title={video.title}>
                        {video.title}
                      </Link>
                      <p className="pt-history-meta">
                        {video.author}
                        <span className="pt-meta-separator" aria-hidden="true">
                          ·
                        </span>
                        {formatViews(video.viewCount)}
                      </p>
                      <p className="pt-history-time">
                        Watched at <time dateTime={entry.watchedAt}>{formatTime(entry.watchedAt)}</time>
                      </p>
                    </div>
                    <button
                      type="button"
                      className="pt-history-remove"
                      aria-label={`Remove ${video.title} from history`}
                      title="Remove from history"
                      disabled={removing.has(video.id) || clearing}
                      onClick={() => void remove(entry)}
                    >
                      <svg viewBox="0 0 24 24" width="18" height="18" aria-hidden="true">
                        <path d="M6 6l12 12M18 6 6 18" stroke="currentColor" strokeWidth="2" strokeLinecap="round" />
                      </svg>
                    </button>
                  </li>
                );
              })}
            </ul>
          </section>
        ))}
        {hasNext && (
          <div className="pt-load-more">
            <button
              type="button"
              className="btn btn-outline-secondary"
              onClick={() => void loadMore()}
              disabled={loadingMore}
            >
              {loadingMore ? 'Loading...' : 'Load more'}
            </button>
          </div>
        )}
      </>
    );
  };

  return (
    <section className="pt-history">
      <header className="pt-history-header">
        <h2 className="pt-section-title">History</h2>
        {status === 'ready' &&
          entries.length > 0 &&
          (confirmingClear ? (
            <div className="pt-history-confirm" role="group" aria-label="Confirm clearing the history">
              <span>Clear your whole history?</span>
              <button
                type="button"
                className="btn btn-danger btn-sm"
                disabled={clearing}
                onClick={() => void clearAll()}
              >
                {clearing ? 'Clearing...' : 'Yes, clear it'}
              </button>
              <button
                type="button"
                className="btn btn-outline-secondary btn-sm"
                disabled={clearing}
                onClick={() => setConfirmingClear(false)}
              >
                Keep it
              </button>
            </div>
          ) : (
            <button
              type="button"
              className="btn btn-outline-danger btn-sm"
              onClick={() => {
                setConfirmingClear(true);
                setActionError(null);
              }}
            >
              Clear all history
            </button>
          ))}
      </header>
      {actionError && (
        <div className="alert alert-danger" role="alert">
          {actionError.message} {actionError.sessionExpired && <Link to="/login">Sign in</Link>}
        </div>
      )}
      {renderContent()}
    </section>
  );
};

export default HistoryPage;
