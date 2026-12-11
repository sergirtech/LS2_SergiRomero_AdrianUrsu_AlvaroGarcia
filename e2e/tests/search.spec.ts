import { expect, test } from '@playwright/test';
import { firstCatalogVideo, uniqueId } from './helpers';

// The backend keeps at most 8 words / 100 characters of a query (SearchQuery): search for the start of the title.
const queryFor = (title: string) => title.trim().split(/\s+/).slice(0, 8).join(' ').slice(0, 100).trim();

// US-08: search the whole catalog from the navbar.
test.describe('search', () => {
  test('searching for a video title shows it in the results', async ({ page }) => {
    const video = await firstCatalogVideo(page.request);

    const query = queryFor(video.title);

    await page.goto('/');
    await page.getByRole('searchbox', { name: 'Search videos' }).fill(query);
    await page.getByRole('button', { name: 'Search' }).click();

    await expect(page.getByRole('heading', { name: `Results for "${query}"` })).toBeVisible();
    await expect(page.locator(`a[href="/watch/${video.id}"]`).first()).toBeVisible();
  });

  test('a search with no matches shows an empty state', async ({ page }) => {
    const query = `zzz${uniqueId()}`;

    await page.goto('/');
    await page.getByRole('searchbox', { name: 'Search videos' }).fill(query);

    await expect(page.getByRole('status')).toHaveText(`No videos match "${query}". Try other words.`);
  });

  test('searching from another page goes back to the results on the home page', async ({ page }) => {
    const video = await firstCatalogVideo(page.request);

    await page.goto('/login');
    await page.getByRole('searchbox', { name: 'Search videos' }).fill(queryFor(video.title));
    await page.getByRole('button', { name: 'Search' }).click();

    await expect(page).toHaveURL(/\/$/);
    await expect(page.locator(`a[href="/watch/${video.id}"]`).first()).toBeVisible();
  });
});
