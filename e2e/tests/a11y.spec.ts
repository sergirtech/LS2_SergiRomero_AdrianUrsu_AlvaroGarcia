import AxeBuilder from '@axe-core/playwright';
import { expect, test, type Page } from '@playwright/test';
import { firstCatalogVideo, signUp } from './helpers';

/**
 * Accessibility: every main page, in both themes, must have no serious or critical axe violations against
 * WCAG 2.1 A/AA (contrast, names, labels, landmarks...). Minor/moderate findings are reported but don't fail.
 */
const THEMES = ['light', 'dark'] as const;

async function expectNoSeriousViolations(page: Page) {
  const results = await new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa']).analyze();
  const serious = results.violations.filter((v) => v.impact === 'serious' || v.impact === 'critical');
  // One line per violation and element, so a failure says what to fix and where.
  const report = serious.flatMap((v) => v.nodes.map((n) => `[${v.impact}] ${v.id}: ${v.help} -> ${n.target.join(' ')}`));
  expect(report, 'accessibility violations').toEqual([]);
}

for (const theme of THEMES) {
  test.describe(`accessibility (${theme} theme)`, () => {
    test.beforeEach(async ({ page }) => {
      // useDarkMode reads the saved theme before the first paint.
      await page.addInitScript((value) => window.localStorage.setItem('protube-theme', value), theme);
    });

    test('public pages', async ({ page }) => {
      const video = await firstCatalogVideo(page.request);
      const pages: { path: string; ready: () => Promise<void> }[] = [
        { path: '/', ready: () => expect(page.getByRole('heading', { name: 'Recommended' })).toBeVisible() },
        { path: '/login', ready: () => expect(page.getByRole('button', { name: 'Sign in' })).toBeVisible() },
        { path: '/register', ready: () => expect(page.getByRole('button', { name: 'Create account' })).toBeVisible() },
        {
          path: `/watch/${video.id}`,
          ready: () => expect(page.getByRole('heading', { level: 1, name: video.title })).toBeVisible(),
        },
      ];

      for (const { path, ready } of pages) {
        await test.step(path, async () => {
          await page.goto(path);
          await ready();
          await expect(page.locator('html')).toHaveAttribute('data-bs-theme', theme);
          await expectNoSeriousViolations(page);
        });
      }
    });

    test('signed-in pages', async ({ page }) => {
      await signUp(page);
      const pages: { path: string; ready: () => Promise<void> }[] = [
        { path: '/upload', ready: () => expect(page.getByLabel('Title')).toBeVisible() },
        { path: '/my-videos', ready: () => expect(page.getByRole('heading', { name: 'My videos' })).toBeVisible() },
        { path: '/profile', ready: () => expect(page.getByRole('heading', { level: 1 })).toBeVisible() },
        { path: '/analytics', ready: () => expect(page.getByRole('heading', { name: 'Analytics' })).toBeVisible() },
      ];

      for (const { path, ready } of pages) {
        await test.step(path, async () => {
          await page.goto(path);
          await ready();
          await expectNoSeriousViolations(page);
        });
      }
    });
  });
}
