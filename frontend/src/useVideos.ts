import { useEffect, useState } from 'react';
import type { Video } from './components/VideoCard';
import { fetchVideoPage, toVideo, type VideoPageDto } from './videosApi';

type Status = 'loading' | 'ready' | 'error';

/** Loads one page of videos; `signal` cancels it when the component unmounts or the source changes. */
export type VideoPageFetcher = (page: number, signal: AbortSignal) => Promise<VideoPageDto>;

/**
 * Paginated videos, the catalog of GET /api/videos by default (US-04). loadMore() appends the next page. A profile
 * passes its own fetcher (US-03); the component is keyed by user, so a new user starts again from page 0.
 */
export function useVideos(fetchPage: VideoPageFetcher = fetchVideoPage) {
  const [videos, setVideos] = useState<Video[]>([]);
  const [page, setPage] = useState(0);
  const [attempt, setAttempt] = useState(0);
  const [hasNext, setHasNext] = useState(false);
  const [status, setStatus] = useState<Status>('loading');
  const [error, setError] = useState('');

  useEffect(() => {
    const controller = new AbortController();
    setStatus('loading');
    setError('');
    fetchPage(page, controller.signal)
      .then((result) => {
        const loaded = result.items.map(toVideo);
        setVideos((current) => (page === 0 ? loaded : [...current, ...loaded]));
        setHasNext(result.hasNext);
        setStatus('ready');
      })
      .catch((err: unknown) => {
        if (controller.signal.aborted) return;
        setError(err instanceof Error ? err.message : 'Could not load videos.');
        setStatus('error');
      });
    return () => controller.abort();
  }, [fetchPage, page, attempt]);

  const loadMore = () => {
    if (status === 'ready' && hasNext) setPage((current) => current + 1);
  };
  const retry = () => setAttempt((current) => current + 1);

  return { videos, status, error, hasNext, loadMore, retry };
}
