import { getEnv } from './utils/Env';
import { failure, send, type VideoPageDto, PAGE_SIZE } from './videosApi';

/** Public profile of a user (US-03). No email: anyone can read it. */
export interface ProfileDto {
  id: number;
  username: string;
  description: string | null;
  /** When the avatar last changed (ms); null when the user has no avatar. */
  avatarVersion: number | null;
  videoCount: number;
}

// Same limits as the backend (User.java, Avatar.java): checked here only to answer faster.
export const MAX_PROFILE_DESCRIPTION_LENGTH = 500;
export const MAX_AVATAR_BYTES = 2 * 1024 * 1024;
export const AVATAR_TYPES = ['image/png', 'image/jpeg', 'image/webp'];

/** The user doesn't exist (404) or the id is not valid (400). */
export class ProfileNotFoundError extends Error {}

const usersUrl = () => `${getEnv().API_BASE_URL}/users`;

/** URL of the user's avatar, or null without one. The version makes a new picture skip the browser cache. */
export const avatarUrl = (profile: ProfileDto): string | null =>
  profile.avatarVersion === null ? null : `${usersUrl()}/${profile.id}/avatar?v=${profile.avatarVersion}`;

/**
 * Public profile of a user (US-03).
 * @throws {ProfileNotFoundError} when the user doesn't exist
 */
export async function fetchProfile(id: string | number, signal?: AbortSignal): Promise<ProfileDto> {
  const response = await fetch(`${usersUrl()}/${encodeURIComponent(id)}`, { signal });
  // 400: the id is not a number (e.g. /users/abc), so it can't exist either.
  if (response.status === 404 || response.status === 400) {
    throw new ProfileNotFoundError(`User ${id} not found.`);
  }
  if (!response.ok) {
    throw new Error(`Could not load the profile (HTTP ${response.status}).`);
  }
  return (await response.json()) as ProfileDto;
}

/** Videos the user uploaded, newest first, for their public profile. */
export async function fetchUserVideoPage(
  id: string | number,
  page: number,
  signal?: AbortSignal
): Promise<VideoPageDto> {
  const response = await fetch(`${usersUrl()}/${encodeURIComponent(id)}/videos?page=${page}&size=${PAGE_SIZE}`, {
    signal,
  });
  if (!response.ok) {
    throw new Error(`Could not load the videos (HTTP ${response.status}).`);
  }
  return (await response.json()) as VideoPageDto;
}

/** Saves the signed-in user's description; an empty one removes it. */
export async function updateProfile(description: string): Promise<ProfileDto> {
  const response = await send(`${usersUrl()}/me`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ description }),
  });
  if (!response.ok) {
    throw await failure(response, 'Could not save your profile');
  }
  return (await response.json()) as ProfileDto;
}

/**
 * Replaces the signed-in user's avatar.
 * @param file PNG, JPEG or WebP, up to {@link MAX_AVATAR_BYTES}
 * @throws {VideoApiError} 400 invalid image, 401 no session
 */
export async function uploadAvatar(file: File): Promise<ProfileDto> {
  const body = new FormData();
  body.append('file', file);
  const response = await send(`${usersUrl()}/me/avatar`, { method: 'PUT', body });
  if (!response.ok) {
    throw await failure(response, 'Could not save your avatar');
  }
  return (await response.json()) as ProfileDto;
}

/**
 * Removes the signed-in user's avatar.
 * @throws {VideoApiError} 401 no session
 */
export async function removeAvatar(): Promise<ProfileDto> {
  const response = await send(`${usersUrl()}/me/avatar`, { method: 'DELETE' });
  if (!response.ok) {
    throw await failure(response, 'Could not remove your avatar');
  }
  return (await response.json()) as ProfileDto;
}
