import { act, fireEvent, render, screen, within } from '@testing-library/react';
import '@testing-library/jest-dom';
import fetchMock from 'jest-fetch-mock';
import { MemoryRouter, Route, Routes } from 'react-router';

import { AuthProvider } from '../../useAuth';
import { mockApi, reply } from '../../testUtils/mockApi';
import type { AnalyticsDto } from '../../analyticsApi';
import AnalyticsPage from '../AnalyticsPage';

const ana = { id: 1, email: 'ana@mail.com', username: 'ana' };

const ANALYTICS: AnalyticsDto = {
  totals: { videos: 2, views: 1250, likes: 9, comments: 3, commentLikes: 4 },
  videos: [
    {
      id: 7,
      fileKey: 'upload-7',
      title: 'Popular clip',
      publishedAt: '2026-11-20T10:00:00Z',
      views: 1200,
      likes: 9,
      comments: 3,
      commentLikes: 4,
    },
    {
      id: 5,
      fileKey: 'upload-5',
      title: 'Quiet clip',
      publishedAt: null,
      views: 50,
      likes: 0,
      comments: 0,
      commentLikes: 0,
    },
  ],
};

const EMPTY: AnalyticsDto = {
  totals: { videos: 0, views: 0, likes: 0, comments: 0, commentLikes: 0 },
  videos: [],
};

const renderAnalytics = async () => {
  render(
    <AuthProvider>
      <MemoryRouter initialEntries={['/analytics']}>
        <Routes>
          <Route path="/analytics" element={<AnalyticsPage />} />
          <Route path="/login" element={<p>Login page</p>} />
        </Routes>
      </MemoryRouter>
    </AuthProvider>
  );
  await act(async () => {});
};

describe('AnalyticsPage', () => {
  beforeEach(() => {
    fetchMock.resetMocks();
  });

  it('sends visitors to the login page', async () => {
    mockApi({ '/auth/me': reply(401) });
    await renderAnalytics();

    expect(screen.getByText('Login page')).toBeInTheDocument();
  });

  it('shows the totals and one row per video, most viewed first', async () => {
    mockApi({ '/auth/me': ana, '/analytics': ANALYTICS });
    await renderAnalytics();

    const cards = within(await screen.findByLabelText('Totals'));
    expect(cards.getByText('Views').nextSibling).toHaveTextContent('1,250');
    expect(cards.getByText('Videos').nextSibling).toHaveTextContent('2');
    expect(cards.getByText('Likes').nextSibling).toHaveTextContent('9');
    expect(cards.getByText('Comments').nextSibling).toHaveTextContent('3');
    expect(cards.getByText('Comment likes').nextSibling).toHaveTextContent('4');

    const rows = within(screen.getByRole('list', { name: /Your videos/ })).getAllByRole('listitem');
    expect(rows).toHaveLength(2);
    expect(rows[0]).toHaveTextContent('#1');
    expect(rows[0]).toHaveTextContent('Popular clip');
    expect(rows[0]).toHaveTextContent('Published Nov 20, 2026');
    expect(within(rows[0]).getByText('Views').nextSibling).toHaveTextContent('1,200');
    expect(within(rows[0]).getByText('Likes').nextSibling).toHaveTextContent('9');
    expect(within(rows[0]).getByText('Comments').nextSibling).toHaveTextContent('3');
    expect(within(rows[0]).getByText('Comment likes').nextSibling).toHaveTextContent('4');
    expect(within(rows[0]).getByRole('link', { name: 'Popular clip' })).toHaveAttribute('href', '/watch/7');
    // No publish date shows "-".
    expect(rows[1]).toHaveTextContent('#2');
    expect(rows[1]).toHaveTextContent('Published -');
    expect(within(rows[1]).getByText('Views').nextSibling).toHaveTextContent('50');
    expect(fetchMock.mock.calls.find(([url]) => String(url).endsWith('/analytics'))?.[1]?.credentials).toBe('include');
  });

  it('shows an empty state with a link to upload when the user has no videos', async () => {
    mockApi({ '/auth/me': ana, '/analytics': EMPTY });
    await renderAnalytics();

    expect(await screen.findByRole('status')).toHaveTextContent("You haven't uploaded any videos yet");
    expect(screen.getByRole('link', { name: 'Upload your first one' })).toHaveAttribute('href', '/upload');
    expect(screen.queryByRole('list', { name: /Your videos/ })).not.toBeInTheDocument();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('shows the error and loads again on "Try again"', async () => {
    mockApi({ '/auth/me': ana, '/analytics': reply(500) });
    await renderAnalytics();

    expect(await screen.findByRole('alert')).toHaveTextContent('Could not load your analytics (HTTP 500).');

    mockApi({ '/auth/me': ana, '/analytics': ANALYTICS });
    fireEvent.click(screen.getByRole('button', { name: 'Try again' }));

    expect(await screen.findByRole('list', { name: /Your videos/ })).toBeInTheDocument();
  });

  it('shows each thumbnail, the play placeholder when it is missing, and views bars relative to the top video', async () => {
    mockApi({ '/auth/me': ana, '/analytics': ANALYTICS });
    const { container } = render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/analytics']}>
          <Routes>
            <Route path="/analytics" element={<AnalyticsPage />} />
          </Routes>
        </MemoryRouter>
      </AuthProvider>
    );
    await act(async () => {});

    const thumbnails = container.querySelectorAll<HTMLImageElement>('.pt-analytics-thumb img');
    expect(thumbnails[0]).toHaveAttribute('src', 'development/upload-7.webp');
    fireEvent.error(thumbnails[1]);
    expect(screen.getByTestId('thumb-placeholder')).toBeInTheDocument();

    const bars = container.querySelectorAll<HTMLElement>('.pt-analytics-bar span');
    expect(bars[0].style.width).toBe('100%');
    expect(bars[1].style.width).toBe('4%');
  });

  it('shows empty views bars when no video has views yet', async () => {
    const noViews: AnalyticsDto = {
      totals: { ...ANALYTICS.totals, views: 0 },
      videos: ANALYTICS.videos.map((video) => ({ ...video, views: 0 })),
    };
    mockApi({ '/auth/me': ana, '/analytics': noViews });
    const { container } = render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/analytics']}>
          <Routes>
            <Route path="/analytics" element={<AnalyticsPage />} />
          </Routes>
        </MemoryRouter>
      </AuthProvider>
    );
    await act(async () => {});

    container
      .querySelectorAll<HTMLElement>('.pt-analytics-bar span')
      .forEach((bar) => expect(bar.style.width).toBe('0%'));
  });

  it('asks to sign in again when the session expired', async () => {
    mockApi({ '/auth/me': ana, '/analytics': reply(401) });
    await renderAnalytics();

    expect(await screen.findByRole('alert')).toHaveTextContent('Your session has expired. Sign in again.');
  });

  it('says when the server cannot be reached', async () => {
    mockApi({ '/auth/me': ana });
    fetchMock.mockResponse(async (request) => {
      if (request.url.endsWith('/analytics')) throw new Error('offline');
      return { status: 200, body: JSON.stringify(ana) };
    });
    await renderAnalytics();

    expect(await screen.findByRole('alert')).toHaveTextContent('Could not reach the server. Try again later.');
  });
});
