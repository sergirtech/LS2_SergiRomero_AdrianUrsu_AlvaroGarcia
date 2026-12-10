import { expect, test } from '@playwright/test';
import { firstCatalogVideo, signUp, uniqueId } from './helpers';

// US-09 and US-10: comment on a video, reply and like.
test.describe('comments', () => {
  test('a visitor sees the comments and is asked to sign in to add one', async ({ page }) => {
    const video = await firstCatalogVideo(page.request);

    await page.goto(`/watch/${video.id}`);

    await expect(page.getByRole('heading', { name: 'Comments' })).toBeVisible();
    await expect(page.getByRole('link', { name: 'Sign in to add a comment' })).toBeVisible();
    await expect(page.getByLabel('Add a comment')).toHaveCount(0);
  });

  test('a signed-in user comments, replies and likes, and everything is kept after a reload', async ({ page }) => {
    const user = await signUp(page);
    const video = await firstCatalogVideo(page.request);
    const comment = `E2E comment ${uniqueId()}`;
    const reply = `E2E reply ${uniqueId()}`;

    await page.goto(`/watch/${video.id}`);
    await page.getByLabel('Add a comment').fill(comment);
    await page.getByRole('button', { name: 'Comment', exact: true }).click();

    const thread = page.locator('.pt-comment-list > li').filter({ hasText: comment });
    await expect(thread).toBeVisible();
    await expect(thread).toContainText(`@${user.username}`);
    await expect(page.getByLabel('Add a comment')).toHaveValue('');

    // Reply: the thread opens so the new reply is visible.
    await thread.getByRole('button', { name: `Reply to @${user.username}` }).first().click();
    await thread.getByLabel('Write a reply').fill(reply);
    await thread.getByRole('button', { name: 'Reply', exact: true }).click();
    await expect(thread.getByText(reply)).toBeVisible();

    // Like the comment (the first Like button of the thread is the comment's own).
    const like = thread.getByRole('button', { name: 'Like' }).first();
    await like.click();
    await expect(like).toHaveAttribute('aria-pressed', 'true');

    await page.reload();
    const savedThread = page.locator('.pt-comment-list > li').filter({ hasText: comment });
    await expect(savedThread).toBeVisible();
    await expect(savedThread.getByRole('button', { name: 'Like' }).first()).toHaveAttribute('aria-pressed', 'true');
    await savedThread.getByRole('button', { name: 'View 1 reply' }).click();
    await expect(savedThread.getByText(reply)).toBeVisible();
  });
});
