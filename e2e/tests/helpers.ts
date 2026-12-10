import { expect, type APIRequestContext, type Page } from '@playwright/test';

/** Where the REST API lives: the same origin in docker compose, :8080 when the SPA runs on the Vite dev server. */
export const API_URL = process.env.E2E_API_URL ?? process.env.E2E_BASE_URL?.replace(':5173', ':8080') ?? 'http://localhost:8080';

export const PASSWORD = 'e2e-password-123';

export interface TestUser {
  id: number;
  email: string;
  username: string;
  password: string;
}

/** Unique per test and run, so tests can run in parallel and against a database that already has data. */
export const uniqueId = () => `${Date.now().toString(36)}${Math.random().toString(36).slice(2, 7)}`;

export const newUserData = () => {
  const id = uniqueId();
  return { email: `e2e-${id}@protube.test`, username: `e2e_${id}`.slice(0, 30), password: PASSWORD };
};

/**
 * Registers a user through the API. The request shares the page's cookies, so the page is signed in afterwards
 * (register also starts the session). Used by tests whose subject is not registration itself.
 */
export async function signUp(page: Page): Promise<TestUser> {
  const data = newUserData();
  const response = await page.request.post(`${API_URL}/api/auth/register`, { data });
  expect(response.status(), await response.text()).toBe(201);
  const body = (await response.json()) as { id: number };
  return { ...data, id: body.id };
}

export interface CatalogVideo {
  id: number;
  fileKey: string;
  title: string;
}

/** A video from the catalog (imported from the video store on startup). */
export async function firstCatalogVideo(request: APIRequestContext): Promise<CatalogVideo> {
  const response = await request.get(`${API_URL}/api/videos?page=0&size=1`);
  expect(response.ok()).toBeTruthy();
  const body = (await response.json()) as { items: CatalogVideo[] };
  expect(body.items.length, 'the catalog needs at least one video (tooling/videos)').toBeGreaterThan(0);
  return body.items[0];
}

/** Opens the account panel of the navbar and checks who is signed in (or that nobody is). */
export async function expectSignedInAs(page: Page, username: string | null) {
  const toggle = page.getByRole('button', { name: 'User access' });
  // The panel may still be open (e.g. right after "Sign out"): only open it when it is closed.
  if ((await toggle.getAttribute('aria-expanded')) !== 'true') await toggle.click();
  const panel = page.getByRole('region', { name: 'User access panel' });
  if (username) {
    await expect(panel).toContainText(username);
    await expect(panel.getByRole('button', { name: 'Sign out' })).toBeVisible();
  } else {
    await expect(panel.getByRole('link', { name: 'Sign in' })).toBeVisible();
  }
  // Close it again so it doesn't cover the page.
  await toggle.click();
}

/**
 * Checks the player can load its file: the <video> points at /media and the server answers a range request
 * (what the browser sends while playing) with MP4 bytes. Headless Chromium has no H.264 decoder, so checking the
 * element's playback state would test the browser build, not ProTube.
 */
export async function expectPlayableVideo(page: Page) {
  const player = page.locator('video.pt-player');
  await expect(player).toBeVisible();
  const src = await player.getAttribute('src');
  expect(src).toMatch(/\/media\/.+\.mp4$/);
  const media = await page.request.get(new URL(src!, page.url()).toString(), { headers: { Range: 'bytes=0-1023' } });
  expect(media.status()).toBe(206);
  expect(media.headers()['content-type']).toContain('video/mp4');
  // Bytes 4-7 of an MP4 are "ftyp".
  expect((await media.body()).subarray(4, 8).toString('ascii')).toBe('ftyp');
}
