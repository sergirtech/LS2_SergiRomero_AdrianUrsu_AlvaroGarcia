import { useEffect, useState } from 'react';
import { Link, Navigate } from 'react-router';
import { useAuth } from '../useAuth';
import { fetchAnalytics, type AnalyticsDto } from '../analyticsApi';

type Status = 'loading' | 'ready' | 'error';

const formatNumber = (value: number) => value.toLocaleString('en-US');

const formatDate = (iso: string | null) =>
  iso ? new Date(iso).toLocaleDateString('en-US', { year: 'numeric', month: 'short', day: 'numeric' }) : '-';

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
        <div className="pt-analytics-table-wrap">
          <table className="table pt-analytics-table">
            <caption>Your videos, most viewed first</caption>
            <thead>
              <tr>
                <th scope="col">Video</th>
                <th scope="col">Published</th>
                <th scope="col" className="pt-analytics-number">
                  Views
                </th>
                <th scope="col" className="pt-analytics-number">
                  Comments
                </th>
                <th scope="col" className="pt-analytics-number">
                  Comment likes
                </th>
              </tr>
            </thead>
            <tbody>
              {analytics.videos.map((video) => (
                <tr key={video.id}>
                  <th scope="row">
                    <Link to={`/watch/${video.id}`}>{video.title}</Link>
                  </th>
                  <td>{formatDate(video.publishedAt)}</td>
                  <td className="pt-analytics-number">{formatNumber(video.views)}</td>
                  <td className="pt-analytics-number">{formatNumber(video.comments)}</td>
                  <td className="pt-analytics-number">{formatNumber(video.commentLikes)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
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
