import { useEffect, useState } from 'react';
import { Link, Navigate } from 'react-router';
import { useAuth } from '../useAuth';
import { getEnv } from '../utils/Env';
import { fetchAnalytics, type AnalyticsDto } from '../analyticsApi';

type Status = 'loading' | 'ready' | 'error';

const formatNumber = (value: number) => value.toLocaleString('en-US');

const formatDate = (iso: string | null) =>
  iso ? new Date(iso).toLocaleDateString('en-US', { year: 'numeric', month: 'short', day: 'numeric' }) : '-';

/** Width of a video's views bar, relative to the most viewed one. A video with views always shows a sliver. */
const barWidth = (views: number, maxViews: number) =>
  maxViews === 0 || views === 0 ? 0 : Math.max(3, Math.round((views / maxViews) * 100));

/** Thumbnail from the video store, or the play-icon placeholder of the video cards when it's missing. */
const AnalyticsThumbnail = ({ fileKey }: { fileKey: string }) => {
  const [failed, setFailed] = useState(false);
  if (failed) {
    return (
      <div className="pt-thumb-placeholder" data-testid="thumb-placeholder">
        <svg viewBox="0 0 24 24" width="28" height="28" aria-hidden="true">
          <path d="M8 5v14l11-7z" fill="currentColor" />
        </svg>
      </div>
    );
  }
  return (
    <img
      src={`${getEnv().MEDIA_BASE_URL}/${encodeURIComponent(fileKey)}.webp`}
      alt=""
      loading="lazy"
      onError={() => setFailed(true)}
    />
  );
};

/** US-11: views, comments and comment likes of the signed-in user's videos. Visitors are sent to log in. */
const AnalyticsPage = () => {
  const { user, status: authStatus } = useAuth();
  const [analytics, setAnalytics] = useState<AnalyticsDto | null>(null);
  const [status, setStatus] = useState<Status>('loading');
  const [error, setError] = useState('');
  const [attempt, setAttempt] = useState(0);
  const userId = user?.id;

  useEffect(() => {
    if (userId === undefined) return;
    const controller = new AbortController();
    setStatus('loading');
    fetchAnalytics(controller.signal)
      .then((result) => {
        setAnalytics(result);
        setStatus('ready');
      })
      .catch((reason: unknown) => {
        if (controller.signal.aborted) return;
        setError(reason instanceof Error ? reason.message : 'Could not load your analytics.');
        setStatus('error');
      });
    return () => controller.abort();
  }, [userId, attempt]);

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
          Loading your analytics...
        </p>
      );
    }
    if (status === 'error' || !analytics) {
      return (
        <div className="pt-error" role="alert">
          <p>{error}</p>
          <button type="button" className="btn btn-outline-secondary" onClick={() => setAttempt((n) => n + 1)}>
            Try again
          </button>
        </div>
      );
    }
    if (analytics.videos.length === 0) {
      return (
        <p className="pt-empty" role="status">
          You haven't uploaded any videos yet, so there is nothing to measure.{' '}
          <Link to="/upload">Upload your first one</Link>.
        </p>
      );
    }

    const { totals } = analytics;
    const maxViews = Math.max(...analytics.videos.map((video) => video.views));
    const cards = [
      { label: 'Videos', value: totals.videos },
      { label: 'Views', value: totals.views },
      { label: 'Comments', value: totals.comments },
      { label: 'Comment likes', value: totals.commentLikes },
    ];
    return (
      <>
        <dl className="pt-analytics-totals" aria-label="Totals">
          {cards.map((card) => (
            <div key={card.label} className="pt-analytics-card">
              <dt>{card.label}</dt>
              <dd>{formatNumber(card.value)}</dd>
            </div>
          ))}
        </dl>
        <h3 className="pt-analytics-list-title" id="analytics-videos">
          Your videos <span>most viewed first</span>
        </h3>
        <ol className="pt-analytics-list" aria-labelledby="analytics-videos">
          {analytics.videos.map((video, index) => (
            <li key={video.id} className="pt-analytics-row">
              <Link to={`/watch/${video.id}`} className="pt-analytics-thumb" tabIndex={-1} aria-hidden="true">
                <AnalyticsThumbnail fileKey={video.fileKey} />
                <span className="pt-analytics-rank">#{index + 1}</span>
              </Link>
              <div className="pt-analytics-info">
                <Link to={`/watch/${video.id}`} className="pt-analytics-title" title={video.title}>
                  {video.title}
                </Link>
                <p className="pt-analytics-date">Published {formatDate(video.publishedAt)}</p>
                <div className="pt-analytics-bar" aria-hidden="true">
                  <span style={{ width: `${barWidth(video.views, maxViews)}%` }} />
                </div>
              </div>
              <dl className="pt-analytics-metrics">
                <div>
                  <dt>Views</dt>
                  <dd>{formatNumber(video.views)}</dd>
                </div>
                <div>
                  <dt>Comments</dt>
                  <dd>{formatNumber(video.comments)}</dd>
                </div>
                <div>
                  <dt>Comment likes</dt>
                  <dd>{formatNumber(video.commentLikes)}</dd>
                </div>
              </dl>
            </li>
          ))}
        </ol>
      </>
    );
  };

  return (
    <section className="pt-analytics">
      <h2 className="pt-section-title">Analytics</h2>
      {renderContent()}
    </section>
  );
};

export default AnalyticsPage;
