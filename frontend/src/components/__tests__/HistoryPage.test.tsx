import { act, fireEvent, render, screen, within } from '@testing-library/react';
import '@testing-library/jest-dom';
import fetchMock from 'jest-fetch-mock';
import { MemoryRouter, Route, Routes } from 'react-router';

import { AuthProvider } from '../../useAuth';
import { mockApi, reply, videoSummary } from '../../testUtils/mockApi';
import type { HistoryPageDto, WatchedVideoDto } from '../../historyApi';
import HistoryPage from '../HistoryPage';

const ana = { id: 1, email: 'ana@mail.com', username: 'ana' };

const hoursAgo = (hours: number) => new Date(Date.now() - hours * 3_600_000).toISOString();

const daysAgo = (days: number) => {
  const date = new Date();
  date.setDate(date.getDate() - days);
  date.setHours(12, 0, 0, 0);
  return date.toISOString();
};

const entry = (id: number, title: string, watchedAt: string, extra = {}): WatchedVideoDto => ({
  video: { ...videoSummary(id, title), ...extra },
  watchedAt,
});

const page = (items: WatchedVideoDto[], hasNext = false, number = 0): HistoryPageDto => ({
  items,
  page: number,
  size: 20,
  totalItems: items.length + (hasNext ? 1 : 0),
  hasNext,
});

const TODAY = entry(1, 'Watched today', new Date().toISOString(), { durationSeconds: 245 });
const TODAY_EARLIER = entry(2, 'Also today', hoursAgo(0), { durationSeconds: 3723 });
const YESTERDAY = entry(3, 'Watched yesterday', daysAgo(1), { durationSeconds: 0 });
const OLD = entry(4, 'Watched long ago', '2024-03-04T12:00:00Z');

const renderHistory = async () => {
  render(
    <AuthProvider>
      <MemoryRouter initialEntries={['/history']}>
        <Routes>
          <Route path="/history" element={<HistoryPage />} />
          <Route path="/login" element={<p>Login page</p>} />
        </Routes>
      </MemoryRouter>
    </AuthProvider>
  );
  await act(async () => {});
};

const historyCalls = (method: string) =>
  fetchMock.mock.calls.filter(([url, init]) => String(url).includes('/history') && (init?.method ?? 'GET') === method);

describe('HistoryPage', () => {
  beforeEach(() => {
    fetchMock.resetMocks();
  });

  it('sends visitors to the login page', async () => {
    mockApi({ '/auth/me': reply(401) });
    await renderHistory();

    expect(screen.getByText('Login page')).toBeInTheDocument();
  });

  it('groups the watched videos by day, last watched first', async () => {
    mockApi({ '/auth/me': ana, '/history?page=0&size=20': page([TODAY, TODAY_EARLIER, YESTERDAY, OLD]) });
    await renderHistory();

    const days = screen.getAllByRole('heading', { level: 3 }).map((heading) => heading.textContent);
    expect(days).toEqual(['Today', 'Yesterday', 'Monday, Mar 4, 2024']);

    const today = screen.getByRole('region', { name: 'Today' });
    const titles = within(today)
      .getAllByRole('link')
      .filter((link) => link.getAttribute('title'))
      .map((link) => link.textContent);
    expect(titles).toEqual(['Watched today', 'Also today']);
    expect(within(today).getByRole('link', { name: 'Watched today' })).toHaveAttribute('href', '/watch/1');
    expect(within(today).getByText('4:05')).toBeInTheDocument();
    expect(within(today).getByText('1:02:03')).toBeInTheDocument();
    expect(within(today).getAllByText(/Channel 1/)[0]).toHaveTextContent('Channel 1·1K views');
    expect(
      within(today)
        .getAllByText(/Watched at/)[0]
        .querySelector('time')
    ).toHaveAttribute('datetime', TODAY.watchedAt);
  });

  it('shows an empty state with a way back to the videos', async () => {
    mockApi({ '/auth/me': ana, '/history?page=0&size=20': page([]) });
    await renderHistory();

    expect(screen.getByRole('status')).toHaveTextContent('Videos you watch will show up here.');
    expect(screen.getByRole('link', { name: 'Browse videos' })).toHaveAttribute('href', '/');
    expect(screen.queryByRole('button', { name: 'Clear all history' })).not.toBeInTheDocument();
  });

  it('shows the load error and tries again', async () => {
    mockApi({ '/auth/me': ana, '/history?page=0&size=20': reply(503) });
    await renderHistory();

    expect(screen.getByRole('alert')).toHaveTextContent('Could not load your history (HTTP 503).');

    mockApi({ '/auth/me': ana, '/history?page=0&size=20': page([TODAY]) });
    fireEvent.click(screen.getByRole('button', { name: 'Try again' }));
    await act(async () => {});

    expect(screen.getByRole('link', { name: 'Watched today' })).toBeInTheDocument();
  });

  it('removes one video from the history', async () => {
    mockApi({
      '/auth/me': ana,
      '/history?page=0&size=20': page([TODAY, YESTERDAY]),
      'DELETE /history/1': reply(204),
    });
    await renderHistory();

    fireEvent.click(screen.getByRole('button', { name: 'Remove Watched today from history' }));
    await act(async () => {});

    expect(screen.queryByRole('link', { name: 'Watched today' })).not.toBeInTheDocument();
    expect(screen.queryByRole('heading', { name: 'Today' })).not.toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Watched yesterday' })).toBeInTheDocument();
    expect(historyCalls('DELETE').map(([url]) => url)).toEqual(['other/history/1']);
  });

  it('keeps the video and offers to sign in when the session has expired', async () => {
    mockApi({ '/auth/me': ana, '/history?page=0&size=20': page([TODAY]), 'DELETE /history/1': reply(401) });
    await renderHistory();

    fireEvent.click(screen.getByRole('button', { name: 'Remove Watched today from history' }));
    await act(async () => {});

    expect(screen.getByRole('alert')).toHaveTextContent('Your session has expired. Sign in again.');
    expect(within(screen.getByRole('alert')).getByRole('link', { name: 'Sign in' })).toHaveAttribute('href', '/login');
    expect(screen.getByRole('link', { name: 'Watched today' })).toBeInTheDocument();
  });

  it('asks before clearing the whole history, and can be cancelled', async () => {
    mockApi({ '/auth/me': ana, '/history?page=0&size=20': page([TODAY]), 'DELETE /history': reply(204) });
    await renderHistory();

    fireEvent.click(screen.getByRole('button', { name: 'Clear all history' }));
    const confirm = screen.getByRole('group', { name: 'Confirm clearing the history' });
    fireEvent.click(within(confirm).getByRole('button', { name: 'Keep it' }));

    expect(historyCalls('DELETE')).toHaveLength(0);
    expect(screen.getByRole('link', { name: 'Watched today' })).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Clear all history' }));
    fireEvent.click(screen.getByRole('button', { name: 'Yes, clear it' }));
    await act(async () => {});

    expect(historyCalls('DELETE').map(([url]) => url)).toEqual(['other/history']);
    expect(screen.getByRole('status')).toHaveTextContent('Videos you watch will show up here.');
  });

  it('shows the error when the history cannot be cleared', async () => {
    mockApi({ '/auth/me': ana, '/history?page=0&size=20': page([TODAY]), 'DELETE /history': reply(500) });
    await renderHistory();

    fireEvent.click(screen.getByRole('button', { name: 'Clear all history' }));
    fireEvent.click(screen.getByRole('button', { name: 'Yes, clear it' }));
    await act(async () => {});

    expect(screen.getByRole('alert')).toHaveTextContent('Could not clear your history (HTTP 500).');
    expect(screen.getByRole('link', { name: 'Watched today' })).toBeInTheDocument();
  });

  it('loads more pages without repeating videos', async () => {
    mockApi({
      '/auth/me': ana,
      '/history?page=0&size=20': page([TODAY, YESTERDAY], true),
      '/history?page=1&size=20': page([YESTERDAY, OLD], false, 1),
    });
    await renderHistory();

    fireEvent.click(screen.getByRole('button', { name: 'Load more' }));
    await act(async () => {});

    expect(screen.getAllByRole('link', { name: 'Watched yesterday' })).toHaveLength(1);
    expect(screen.getByRole('link', { name: 'Watched long ago' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Load more' })).not.toBeInTheDocument();
  });

  it('shows an error when the next page fails', async () => {
    mockApi({
      '/auth/me': ana,
      '/history?page=0&size=20': page([TODAY], true),
      '/history?page=1&size=20': reply(500),
    });
    await renderHistory();

    fireEvent.click(screen.getByRole('button', { name: 'Load more' }));
    await act(async () => {});

    expect(screen.getByRole('alert')).toHaveTextContent('Could not load your history (HTTP 500).');
    expect(screen.getByRole('button', { name: 'Load more' })).toBeEnabled();
  });
});
