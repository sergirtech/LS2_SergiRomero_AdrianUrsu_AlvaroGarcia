import { getEnv } from './utils/Env';
import type { VideoSummaryDto } from './videosApi';

/** One entry of the watch history: the video and when the user last watched it (ISO-8601). */
export interface WatchedVideoDto {
  video: VideoSummaryDto;
  watchedAt: string;
}

/** GET /api/history: last watched first, one entry per video. */
export interface HistoryPageDto {
  items: WatchedVideoDto[];
  page: number;
  size: number;
  totalItems: number;
  hasNext: boolean;
}

/** Entries per page on the History page. */
export const HISTORY_PAGE_SIZE = 20;

/** Error of the history API: 0 network failure, 401 session expired, otherwise the HTTP status. */
export class HistoryError extends Error {
  readonly status: number;

  constructor(status: number, message: string) {
    super(message);
    this.name = 'HistoryError';
    this.status = status;
  }
}

const historyUrl = () => `${getEnv().API_BASE_URL}/history`;

/** Every call needs the session cookie: the history belongs to the signed-in user. */
async function send(url: string, init: RequestInit, failure: string): Promise<Response> {
  let response: Response;
  try {
    response = await fetch(url, { ...init, credentials: 'include' });
  } catch (error) {
    if (init.signal?.aborted) throw error;
    throw new HistoryError(0, 'Could not reach the server. Try again later.');
  }
  if (response.status === 401) {
    throw new HistoryError(401, 'Your session has expired. Sign in again.');
  }
  if (!response.ok) {
    throw new HistoryError(response.status, `${failure} (HTTP ${response.status}).`);
  }
  return response;
}

/**
 * One page of the signed-in user's history, last watched first.
 * @throws {HistoryError}
 */
export async function fetchHistoryPage(page: number, signal?: AbortSignal): Promise<HistoryPageDto> {
  const response = await send(
    `${historyUrl()}?page=${page}&size=${HISTORY_PAGE_SIZE}`,
    { signal },
    'Could not load your history'
  );
  return (await response.json()) as HistoryPageDto;
}

/**
 * Removes one video from the history.
 * @throws {HistoryError}
 */
export async function removeFromHistory(videoId: number): Promise<void> {
  await send(`${historyUrl()}/${videoId}`, { method: 'DELETE' }, 'Could not remove the video from your history');
}

/**
 * Removes every entry of the history.
 * @throws {HistoryError}
 */
export async function clearHistory(): Promise<void> {
  await send(historyUrl(), { method: 'DELETE' }, 'Could not clear your history');
}

/** Puts the video at the top of the signed-in user's history. Best effort: if it fails, the video still plays. */
export async function recordWatch(videoId: number): Promise<void> {
  try {
    await fetch(`${historyUrl()}/${videoId}`, { method: 'PUT', credentials: 'include' });
  } catch {
    // A missing history entry is not worth an error message.
  }
}
