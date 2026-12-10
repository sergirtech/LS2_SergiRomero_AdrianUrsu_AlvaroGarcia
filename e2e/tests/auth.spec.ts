import { expect, test } from '@playwright/test';
import { expectSignedInAs, newUserData } from './helpers';

// US-01 and US-02: register, keep the session, sign out and sign in again.
test.describe('authentication', () => {
  test('a visitor registers, stays signed in after a reload, signs out and signs in again', async ({ page }) => {
    const user = newUserData();

    await page.goto('/register');
    await page.getByLabel('Email').fill(user.email);
    await page.getByLabel('Username').fill(user.username);
    await page.getByLabel('Password').fill(user.password);
    await page.getByRole('button', { name: 'Create account' }).click();

    await expect(page).toHaveURL(/\/$/);
    await expectSignedInAs(page, user.username);

    // The session lives in the JSESSIONID cookie, so a reload keeps it.
    await page.reload();
    await expectSignedInAs(page, user.username);

    await page.getByRole('button', { name: 'User access' }).click();
    await page.getByRole('button', { name: 'Sign out' }).click();
    await expectSignedInAs(page, null);

    await page.goto('/login');
    await page.getByLabel('Email').fill(user.email);
    await page.getByLabel('Password').fill(user.password);
    await page.getByRole('button', { name: 'Sign in' }).click();

    await expect(page).toHaveURL(/\/$/);
    await expectSignedInAs(page, user.username);
  });

  test('a wrong password shows a generic error and does not sign in', async ({ page }) => {
    await page.goto('/login');
    await page.getByLabel('Email').fill(`nobody-${Date.now()}@protube.test`);
    await page.getByLabel('Password').fill('wrong-password');
    await page.getByRole('button', { name: 'Sign in' }).click();

    await expect(page.getByRole('alert')).toBeVisible();
    await expect(page).toHaveURL(/\/login$/);
    await expectSignedInAs(page, null);
  });

  test('registering an email that is already taken is rejected', async ({ page }) => {
    const user = newUserData();

    for (const attempt of [1, 2]) {
      await page.context().clearCookies();
      await page.goto('/register');
      await page.getByLabel('Email').fill(user.email);
      await page.getByLabel('Username').fill(`${user.username.slice(0, 27)}_${attempt}`);
      await page.getByLabel('Password').fill(user.password);
      await page.getByRole('button', { name: 'Create account' }).click();
      if (attempt === 1) await expect(page).toHaveURL(/\/$/);
    }

    await expect(page.getByRole('alert')).toBeVisible();
    await expect(page).toHaveURL(/\/register$/);
  });
});
