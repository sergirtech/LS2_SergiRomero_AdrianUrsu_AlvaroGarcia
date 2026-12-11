import path from 'node:path';
import { expect, test } from '@playwright/test';
import { API_URL, expectPlayableVideo, firstCatalogVideo, signUp, uniqueId } from './helpers';

// A 2-second, 9 KB H.264 clip made with ffmpeg, so the suite doesn't depend on the grabber videos.
const SAMPLE_VIDEO = path.join(__dirname, '..', 'fixtures', 'e2e-sample.mp4');

// US-04 and US-05: browse the catalog and play a video.
test.describe('catalog and playback', () => {
  test('a visitor opens a video from the home page and sees the player and its details', async ({ page }) => {
    const video = await firstCatalogVideo(page.request);

    await page.goto('/');
    await expect(page.getByRole('heading', { name: 'Recommended' })).toBeVisible();
    await page.locator(`a[href="/watch/${video.id}"]`).first().click();

    await expect(page).toHaveURL(new RegExp(`/watch/${video.id}$`));
    await expect(page.getByRole('heading', { level: 1, name: video.title })).toBeVisible();
    await expect(page.getByRole('heading', { name: 'Comments' })).toBeVisible();
    await expectPlayableVideo(page);
  });

  test('an unknown video id shows a not-found state instead of a player', async ({ page }) => {
    await page.goto('/watch/999999999');

    await expect(page.getByRole('heading', { name: 'Video not found' })).toBeVisible();
    await expect(page.locator('video')).toHaveCount(0);
  });
});

// US-06: upload a video and play it.
test.describe('upload', () => {
  test('a visitor who opens the upload page is sent to sign in', async ({ page }) => {
    await page.goto('/upload');
    await expect(page).toHaveURL(/\/login$/);
  });

  test('a signed-in user uploads an MP4, watches it and finds it in My videos', async ({ page }) => {
    await signUp(page);
    const title = `E2E upload ${uniqueId()}`;
    let uploadedId: string | undefined;

    try {
      await page.goto('/upload');
      await page.getByLabel('Video file').setInputFiles(SAMPLE_VIDEO);
      await page.getByLabel('Title').fill(title);
      await page.getByLabel('Description').fill('Uploaded by the E2E suite.');
      await page.getByLabel('Tags').fill('e2e, test');
      await page.getByRole('button', { name: 'Upload' }).click();

      await expect(page).toHaveURL(/\/watch\/\d+$/);
      uploadedId = page.url().split('/').pop();

      await expect(page.getByRole('heading', { level: 1, name: title })).toBeVisible();
      await expect(page.getByText('Uploaded by the E2E suite.')).toBeVisible();
      await expect(page.getByRole('list', { name: 'Tags' })).toContainText('#e2e');
      await expect(page.getByRole('link', { name: 'Edit video' })).toBeVisible();
      await expectPlayableVideo(page);

      await page.goto('/my-videos');
      await expect(page.getByText(title)).toBeVisible();
    } finally {
      // Uploads are written to the video store folder (tooling/videos in docker compose): remove the files again.
      if (uploadedId) {
        const response = await page.request.delete(`${API_URL}/api/videos/${uploadedId}`);
        expect(response.ok()).toBeTruthy();
      }
    }
  });
});
