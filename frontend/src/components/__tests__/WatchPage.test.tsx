import { act, fireEvent, render, screen } from '@testing-library/react';
import '@testing-library/jest-dom';
import fetchMock from 'jest-fetch-mock';
import { MemoryRouter, Route, Routes } from 'react-router';

import { AuthProvider } from '../../useAuth';
import { mockApi, reply, videoComment, videoDetail, videoPage, videoSummary } from '../../testUtils/mockApi';
import WatchPage from '../WatchPage';

const ana = { id: 1, email: 'ana@mail.com', username: 'ana' };

const api = (overrides: Record<string, unknown> = {}) =>
  mockApi({
    '/auth/me': ana,
    '/videos/1': videoDetail(1, 'Featured video'),
    '/videos?page=0&size=12': videoPage([videoSummary(1, 'Featured video'), videoSummary(2, 'Recommended video')]),
    '/videos/1/comments': [videoComment(1, 'A stored comment')],
    ...overrides,
  });

const renderWatchPage = async (path = '/watch/1') => {
  render(
    <AuthProvider>
      <MemoryRouter initialEntries={[path]}>
        <Routes>
          <Route path="/watch/:videoId" element={<WatchPage />} />
        </Routes>
      </MemoryRouter>
    </AuthProvider>
  );
  await act(async () => {});
};

describe('WatchPage', () => {
  beforeEach(() => {
    fetchMock.resetMocks();
  });

  it('plays the video from the API, loads its comments and shows recommendations', async () => {
    api();
    await renderWatchPage();

    const player = await screen.findByLabelText('Featured video');
    expect(player).toHaveAttribute('src', 'development/key-1.mp4');
    expect(player).toHaveAttribute('poster', 'development/key-1.webp');
    expect(player).toHaveAttribute('autoplay');
    expect(player).toHaveAttribute('controls');
    expect(screen.getByText('Channel 1')).toBeInTheDocument();
    expect(await screen.findByText('A stored comment')).toBeInTheDocument();
    expect(await screen.findAllByRole('article')).toHaveLength(1);
    expect(screen.getByRole('link', { name: /Recommended video/ })).toHaveAttribute('href', '/watch/2');
  });

  it('counts one view when the video opens (US-11)', async () => {
    api({ 'POST /videos/1/views': reply(204) });
    await renderWatchPage();

    expect(await screen.findByLabelText('Featured video')).toBeInTheDocument();
    const views = fetchMock.mock.calls.filter(([url]) => String(url).endsWith('/videos/1/views'));
    expect(views).toHaveLength(1);
    expect(views[0][1]?.method).toBe('POST');
  });

  it('still plays the video when the view cannot be counted', async () => {
    api({ 'POST /videos/1/views': reply(500) });
    await renderWatchPage();

    expect(await screen.findByLabelText('Featured video')).toBeInTheDocument();
  });

  it('does not count a view for an unknown video', async () => {
    api({ '/videos/1': reply(404) });
    await renderWatchPage();

    expect(await screen.findByRole('heading', { name: 'Video not found' })).toBeInTheDocument();
    expect(fetchMock.mock.calls.some(([url]) => String(url).endsWith('/views'))).toBe(false);
  });

  it("adds the video to a signed-in user's history", async () => {
    api({ 'PUT /history/1': reply(204) });
    await renderWatchPage();

    expect(await screen.findByLabelText('Featured video')).toBeInTheDocument();
    const watches = fetchMock.mock.calls.filter(([url]) => String(url).endsWith('/history/1'));
    expect(watches).toHaveLength(1);
    expect(watches[0][1]).toMatchObject({ method: 'PUT', credentials: 'include' });
  });

  it('keeps no history for visitors or unknown videos', async () => {
    api({ '/auth/me': reply(401) });
    await renderWatchPage();
    expect(await screen.findByLabelText('Featured video')).toBeInTheDocument();

    fetchMock.resetMocks();
    api({ '/videos/1': reply(404) });
    await renderWatchPage();
    expect(await screen.findByRole('heading', { name: 'Video not found' })).toBeInTheDocument();

    expect(fetchMock.mock.calls.some(([url]) => String(url).includes('/history'))).toBe(false);
  });

  it('lets a signed-in user add a comment (US-09)', async () => {
    api({ 'POST /videos/1/comments': reply(201, videoComment(2, 'My comment', 'ana')) });
    await renderWatchPage();

    fireEvent.change(await screen.findByRole('textbox', { name: 'Add a comment' }), {
      target: { value: '  My comment  ' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Comment' }));

    expect(await screen.findByText('My comment')).toBeInTheDocument();
    expect(screen.getByText('@ana')).toBeInTheDocument();
    expect(screen.getByRole('textbox', { name: 'Add a comment' })).toHaveValue('');
  });

  it('prompts signed-out users to sign in before commenting', async () => {
    api({ '/auth/me': reply(401) });
    await renderWatchPage();

    expect(await screen.findByRole('link', { name: 'Sign in to add a comment' })).toHaveAttribute('href', '/login');
    expect(await screen.findByText('A stored comment')).toBeInTheDocument();
  });

  it('still plays the video when the comments cannot be loaded', async () => {
    api({ '/videos/1/comments': reply(503) });
    await renderWatchPage();

    expect(await screen.findByRole('alert')).toHaveTextContent('Could not load the comments (HTTP 503).');
    expect(screen.getByLabelText('Featured video')).toBeInTheDocument();
  });

  it('shows the description, category and tags, and the edit link only to the owner (US-07)', async () => {
    const uploaded = { ...videoDetail(1, 'Featured video'), ownerId: 1, tags: ['travel', 'beach'], category: 'Music' };
    api({ '/videos/1': uploaded });
    await renderWatchPage();

    const details = await screen.findByRole('region', { name: 'Video details' });
    expect(details).toHaveTextContent('A description');
    expect(details).toHaveTextContent('Music');
    expect(screen.getByRole('list', { name: 'Tags' })).toHaveTextContent('#travel#beach');
    expect(screen.getByRole('link', { name: 'Edit video' })).toHaveAttribute('href', '/my-videos?edit=1');
    expect(screen.getByRole('link', { name: 'Channel 1' })).toHaveAttribute('href', '/users/1');
  });

  it('hides the edit link from other users and on imported videos', async () => {
    api({ '/videos/1': { ...videoDetail(1, 'Featured video'), ownerId: 2 } });
    await renderWatchPage();
    expect(await screen.findByLabelText('Featured video')).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Edit video' })).not.toBeInTheDocument();
  });

  it('shows a not-found message for an unknown video', async () => {
    api({ '/videos/1': reply(404) });
    await renderWatchPage();

    expect(await screen.findByRole('heading', { name: 'Video not found' })).toBeInTheDocument();
  });

  it('shows an error when the video cannot be loaded', async () => {
    api({ '/videos/1': reply(500) });
    await renderWatchPage();

    expect(await screen.findByRole('alert')).toHaveTextContent('Could not load the video (HTTP 500).');
  });
});
