import { getEnv } from './utils/Env';

/** Totals over every video the user uploaded (US-11). */
export interface AnalyticsTotals {
  videos: number;
  views: number;
  likes: number;
  comments: number;
  commentLikes: number;
}

/**
 * Metrics of one of the user's videos. likes are the likes of the video (D29); comments includes the replies;
 * commentLikes are the likes of all of them.
 */
export interface VideoAnalyticsDto {
  id: number;
  /** Base name of its files in the video store: the thumbnail is {fileKey}.webp. */
  fileKey: string;
  title: string;
  publishedAt: string | null;
  views: number;
  likes: number;
  comments: number;
  commentLikes: number;
}

/** GET /api/analytics: videos is most viewed first, and empty when the user has no uploads. */
export interface AnalyticsDto {
  totals: AnalyticsTotals;
  videos: VideoAnalyticsDto[];
}

/** Error of the analytics API: 0 network failure, 401 session expired, otherwise the HTTP status. */
export class AnalyticsError extends Error {
  readonly status: number;

  constructor(status: number, message: string) {
    super(message);
    this.name = 'AnalyticsError';
    this.status = status;
  }
}

const apiUrl = () => getEnv().API_BASE_URL;

/** The signed-in user's analytics. Needs the session cookie (D17). */
export async function fetchAnalytics(signal?: AbortSignal): Promise<AnalyticsDto> {
  let response: Response;
  try {
    response = await fetch(`${apiUrl()}/analytics`, { signal, credentials: 'include' });
  } catch (error) {
    if (signal?.aborted) throw error;
    throw new AnalyticsError(0, 'Could not reach the server. Try again later.');
  }
  if (response.status === 401) {
    throw new AnalyticsError(401, 'Your session has expired. Sign in again.');
  }
  if (!response.ok) {
    throw new AnalyticsError(response.status, `Could not load your analytics (HTTP ${response.status}).`);
  }
  return (await response.json()) as AnalyticsDto;
}

/** Counts one view of the video (US-11). Best effort: if it fails, the video still plays. */
export async function recordView(videoId: number): Promise<void> {
  try {
    await fetch(`${apiUrl()}/videos/${videoId}/views`, { method: 'POST' });
  } catch {
    // A lost view is not worth an error message.
  }
}
