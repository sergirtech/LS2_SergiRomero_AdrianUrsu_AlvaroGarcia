import { getEnv } from './utils/Env';
import type { Video } from './components/VideoCard';

/** A video in a list (catalog, search, profile, history), as `GET /api/videos` returns it. */
export interface VideoSummaryDto {
  id: number;
  fileKey: string;
  title: string;
  author: string;
  durationSeconds: number;
  viewCount: number;
  publishedAt: string | null;
}

/** Everything the watch page shows about a video, as `GET /api/videos/{id}` returns it. */
export interface VideoDetailDto extends VideoSummaryDto {
  description: string | null;
  width: number;
  height: number;
  likeCount: number;
  /** Uploader's user id; null for videos imported from the videoGrabber. */
  ownerId: number | null;
  tags: string[];
  category: string | null;
}

/** One page of videos. `hasNext` tells the "Load more" button whether there are more. */
export interface VideoPageDto {
  items: VideoSummaryDto[];
  page: number;
  size: number;
  totalItems: number;
  hasNext: boolean;
}

/**
 * Comment on a video (US-09) or reply to one (US-10). authorId is null when it was imported from the videoGrabber,
 * parentId is null for a top-level comment, likedByMe is always false for visitors, and replies (oldest first) is
 * always empty for a reply: replies only nest one level.
 */
export interface CommentDto {
  id: number;
  parentId: number | null;
  authorId: number | null;
  authorName: string;
  text: string;
  createdAt: string;
  likeCount: number;
  likedByMe: boolean;
  replies: CommentDto[];
}

/** Likes of a comment (US-10) or a video (D29), and whether the signed-in user likes it. */
export interface LikeDto {
  likeCount: number;
  liked: boolean;
}

/** What the owner can set on a video (US-06, US-07). */
export interface VideoMetadataInput {
  title: string;
  description: string;
  tags: string[];
  category: string;
}

/** Videos per page in the catalog, search and profile lists. */
export const PAGE_SIZE = 12;

// Same limits as the backend (Video.java, Comment.java, UploadVideoUseCase): checked here only to answer faster.
export const MAX_UPLOAD_BYTES = 100 * 1024 * 1024;
export const MAX_TITLE_LENGTH = 150;
export const MAX_DESCRIPTION_LENGTH = 10_000;
export const MAX_TAGS = 10;
export const MAX_COMMENT_LENGTH = 1000;
export const VIDEO_CATEGORIES = ['Music', 'Gaming', 'Education', 'Entertainment', 'Sports', 'News', 'Other'];

/** The video doesn't exist (404) or the id is not valid (400). */
export class VideoNotFoundError extends Error {}

/** Error answered by the videos API, with the backend's message ({message}) when there is one. */
export class VideoApiError extends Error {
  readonly status: number;

  constructor(status: number, message: string) {
    super(message);
    this.name = 'VideoApiError';
    this.status = status;
  }
}

const videosUrl = () => `${getEnv().API_BASE_URL}/videos`;
const commentsUrl = () => `${getEnv().API_BASE_URL}/comments`;

/**
 * Turns an API video into the shape the video cards use.
 * @param dto video from the API
 * @returns the card data (the id as a string, for the routes)
 */
export const toVideo = (dto: VideoSummaryDto): Video => ({
  id: String(dto.id),
  fileKey: dto.fileKey,
  title: dto.title,
  channel: dto.author,
  viewCount: dto.viewCount,
});

/** "Rock, live ,, Pop" -> ["Rock", "live", "Pop"]. The backend lowercases and removes duplicates. */
export const parseTags = (text: string): string[] =>
  text
    .split(',')
    .map((tag) => tag.trim())
    .filter((tag) => tag.length > 0);

/** Turns an error response into a VideoApiError with the backend message (also used by profileApi). */
export const failure = async (response: Response, fallback: string): Promise<VideoApiError> => {
  const data = (await response.json().catch(() => ({}))) as { message?: string };
  if (response.status === 401) {
    return new VideoApiError(401, 'Your session has expired. Sign in again.');
  }
  return new VideoApiError(response.status, data.message ?? `${fallback} (HTTP ${response.status}).`);
};

/**
 * `fetch` with the session cookie (JSESSIONID), for the calls that need a signed-in user (decisions D17).
 * @throws {VideoApiError} with status 0 when the server can't be reached
 */
export const send = async (url: string, init: RequestInit): Promise<Response> => {
  try {
    return await fetch(url, { ...init, credentials: 'include' });
  } catch {
    throw new VideoApiError(0, 'Could not reach the server. Try again later.');
  }
};

/**
 * One page of the catalog. With a query, the videos matching it, most relevant first (US-08); a blank query is the
 * whole catalog.
 */
export async function fetchVideoPage(page: number, signal?: AbortSignal, query = ''): Promise<VideoPageDto> {
  const search = query.trim() ? `q=${encodeURIComponent(query.trim())}&` : '';
  const response = await fetch(`${videosUrl()}?${search}page=${page}&size=${PAGE_SIZE}`, { signal });
  if (!response.ok) {
    throw new Error(`Could not load videos (HTTP ${response.status}).`);
  }
  return (await response.json()) as VideoPageDto;
}

/**
 * Details of one video for the watch page.
 * @param id video id from the URL
 * @param signal cancels the request when the page changes
 * @throws {VideoNotFoundError} when it doesn't exist or the id is not a number
 */
export async function fetchVideo(id: string, signal?: AbortSignal): Promise<VideoDetailDto> {
  const response = await fetch(`${videosUrl()}/${encodeURIComponent(id)}`, { signal });
  // 400: the id is not a number (e.g. /watch/abc), so it can't exist either.
  if (response.status === 404 || response.status === 400) {
    throw new VideoNotFoundError(`Video ${id} not found.`);
  }
  if (!response.ok) {
    throw new Error(`Could not load the video (HTTP ${response.status}).`);
  }
  return (await response.json()) as VideoDetailDto;
}

/**
 * Videos the signed-in user uploaded, newest first (US-07).
 * @throws {VideoApiError} 401 when the session expired
 */
export async function fetchMyVideoPage(page: number, signal?: AbortSignal): Promise<VideoPageDto> {
  const response = await send(`${videosUrl()}/mine?page=${page}&size=${PAGE_SIZE}`, { signal });
  if (!response.ok) {
    throw await failure(response, 'Could not load your videos');
  }
  return (await response.json()) as VideoPageDto;
}

/**
 * Multipart upload (US-06). The browser sets the Content-Type with the multipart boundary.
 * @param file MP4 file, up to {@link MAX_UPLOAD_BYTES}
 * @param metadata title, description, tags and category
 * @returns the new video
 * @throws {VideoApiError} 400 invalid file or data, 401 no session, 413 file too big
 */
export async function uploadVideo(file: File, metadata: VideoMetadataInput): Promise<VideoDetailDto> {
  const form = new FormData();
  form.append('file', file);
  form.append('title', metadata.title);
  form.append('description', metadata.description);
  metadata.tags.forEach((tag) => form.append('tags', tag));
  if (metadata.category) form.append('category', metadata.category);

  const response = await send(videosUrl(), { method: 'POST', body: form });
  if (!response.ok) {
    throw await failure(response, 'Could not upload the video');
  }
  return (await response.json()) as VideoDetailDto;
}

/**
 * Saves the metadata of a video the signed-in user owns (US-07). An empty category is sent as null.
 * @throws {VideoApiError} 400 invalid data, 401 no session, 403 not the owner, 404 not found
 */
export async function updateVideo(id: number, metadata: VideoMetadataInput): Promise<VideoDetailDto> {
  const response = await send(`${videosUrl()}/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ ...metadata, category: metadata.category || null }),
  });
  if (!response.ok) {
    throw await failure(response, 'Could not save the changes');
  }
  return (await response.json()) as VideoDetailDto;
}

/**
 * Deletes a video the signed-in user owns, with its files and comments (US-07).
 * @throws {VideoApiError} 401 no session, 403 not the owner, 404 not found
 */
export async function deleteVideo(id: number): Promise<void> {
  const response = await send(`${videosUrl()}/${id}`, { method: 'DELETE' });
  if (!response.ok) {
    throw await failure(response, 'Could not delete the video');
  }
}

/**
 * Comments of a video with their replies (US-09, US-10). Sends the session so `likedByMe` is right.
 * @throws {VideoApiError} when they can't be loaded
 */
export async function fetchComments(videoId: number, signal?: AbortSignal): Promise<CommentDto[]> {
  const response = await send(`${videosUrl()}/${videoId}/comments`, { signal });
  if (!response.ok) {
    throw await failure(response, 'Could not load the comments');
  }
  return (await response.json()) as CommentDto[];
}

/**
 * Adds a top-level comment to a video (US-09).
 * @param text 1 to {@link MAX_COMMENT_LENGTH} characters
 * @throws {VideoApiError} 400 empty or too long, 401 no session, 404 video not found
 */
export async function addComment(videoId: number, text: string): Promise<CommentDto> {
  const response = await send(`${videosUrl()}/${videoId}/comments`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ text }),
  });
  if (!response.ok) {
    throw await failure(response, 'Could not add the comment');
  }
  return (await response.json()) as CommentDto;
}

/** Replying to a reply adds the new reply to the same top-level comment (the backend sets parentId). */
export async function replyToComment(commentId: number, text: string): Promise<CommentDto> {
  const response = await send(`${commentsUrl()}/${commentId}/replies`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ text }),
  });
  if (!response.ok) {
    throw await failure(response, 'Could not add the reply');
  }
  return (await response.json()) as CommentDto;
}

/** Likes (PUT) or unlikes (DELETE) a comment or reply; both can be repeated safely. */
export async function setCommentLike(commentId: number, like: boolean): Promise<LikeDto> {
  const response = await send(`${commentsUrl()}/${commentId}/like`, { method: like ? 'PUT' : 'DELETE' });
  if (!response.ok) {
    throw await failure(response, like ? 'Could not like the comment' : 'Could not remove the like');
  }
  return (await response.json()) as LikeDto;
}

/** Likes of a video (imported + ProTube likes) and whether the viewer likes it; public, liked is false for visitors. */
export async function fetchVideoLikes(videoId: number, signal?: AbortSignal): Promise<LikeDto> {
  let response: Response;
  try {
    response = await fetch(`${videosUrl()}/${videoId}/like`, { credentials: 'include', signal });
  } catch (error) {
    if (signal?.aborted) throw error;
    throw new VideoApiError(0, 'Could not reach the server. Try again later.');
  }
  if (!response.ok) {
    throw await failure(response, 'Could not load the likes');
  }
  return (await response.json()) as LikeDto;
}

/** Likes (PUT) or unlikes (DELETE) a video; both can be repeated safely. */
export async function setVideoLike(videoId: number, like: boolean): Promise<LikeDto> {
  const response = await send(`${videosUrl()}/${videoId}/like`, { method: like ? 'PUT' : 'DELETE' });
  if (!response.ok) {
    throw await failure(response, like ? 'Could not like the video' : 'Could not remove the like');
  }
  return (await response.json()) as LikeDto;
}
