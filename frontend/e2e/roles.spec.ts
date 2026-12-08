import { expect, test } from '@playwright/test';
import { loginAs } from './helpers';

/**
 * The roles added by D50: what the major incident manager and the problem manager see and may open.
 * Read only: these tests log in and look; they create nothing in ServiceNow.
 */

async function menuOf(page: import('@playwright/test').Page) {
  const menu = page.getByRole('navigation', { name: 'Main menu' });
  return (await menu.getByRole('link').allTextContents()).map((text) => text.trim());
}

test('a major incident manager in a team has both roles: the manager menu and the team queue', async ({ page }) => {
  await loginAs(page, 'kavya@icc.com');
  expect(await menuOf(page)).toEqual(['Home', 'Dashboard', 'Incidents', 'Major incidents', 'Problems']);
  await page.getByRole('link', { name: 'Incidents', exact: true }).click();
  // she is also an engineer of her team, so the list starts with the team queue
  await expect(page.getByRole('heading', { level: 1, name: 'Incident queue' })).toBeVisible();
});

test('a major incident manager may open the dashboard but not the administrator pages', async ({ page }) => {
  await loginAs(page, 'kavya@icc.com');
  await page.getByRole('link', { name: 'Dashboard', exact: true }).click();
  await expect(page.getByRole('heading', { level: 1 })).toHaveCount(1);
  await page.goto('/admin/rules');
  await expect(page.getByText('Not available for your role')).toBeVisible();
  await page.goto('/admin/audit');
  await expect(page.getByText('Not available for your role')).toBeVisible();
});

test('a problem manager sees the problem menu, the dashboard, and may report a problem', async ({ page }) => {
  await loginAs(page, 'neha@icc.com');
  expect(await menuOf(page)).toEqual(['Home', 'Dashboard', 'All incidents', 'Major incidents', 'Problems and RCA']);
  await page.getByRole('link', { name: 'Problems and RCA', exact: true }).click();
  await expect(page.getByRole('heading', { level: 1, name: 'Problems and RCA' })).toBeVisible();
  await expect(page.getByRole('link', { name: 'New problem' })).toBeVisible();
});

test('a problem manager cannot open the administrator pages', async ({ page }) => {
  await loginAs(page, 'neha@icc.com');
  await page.goto('/admin/audit');
  await expect(page.getByText('Not available for your role')).toBeVisible();
});

test('an engineer has no dashboard', async ({ page }) => {
  await loginAs(page, 'sai@icc.com');
  expect(await menuOf(page)).toEqual(['Home', 'Incident queue', 'Major incidents', 'Problems']);
  await page.goto('/dashboard');
  await expect(page.getByText('Not available for your role')).toBeVisible();
});

test('the home page of a manager lists what the manager can do', async ({ page }) => {
  await loginAs(page, 'neha@icc.com');
  await expect(page.getByText('Record the root cause (RCA) and the corrective actions')).toBeVisible();
});
