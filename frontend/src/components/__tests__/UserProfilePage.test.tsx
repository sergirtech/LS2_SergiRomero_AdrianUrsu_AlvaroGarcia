import { act, fireEvent, render, screen, within } from '@testing-library/react';
import '@testing-library/jest-dom';
import fetchMock from 'jest-fetch-mock';
import { MemoryRouter, Route, Routes } from 'react-router';

import { AuthProvider } from '../../useAuth';
import { mockApi, reply, userProfile, videoPage, videoSummary } from '../../testUtils/mockApi';
import UserProfilePage from '../UserProfilePage';

const ana = { id: 1, email: 'ana@mail.com', username: 'ana' };
const bob = userProfile(2, 'bob', { description: 'I film mountains', avatarVersion: 1700, videoCount: 2 });
const BOB_VIDEOS = '/users/2/videos?page=0&size=12';

const renderProfile = async (path = '/users/2') => {
  render(
    <AuthProvider>
      <MemoryRouter initialEntries={[path]}>
        <Routes>
          <Route path="/users/:userId" element={<UserProfilePage />} />
        </Routes>
      </MemoryRouter>
    </AuthProvider>
  );
  await act(async () => {});
};

describe('UserProfilePage', () => {
  beforeEach(() => {
    fetchMock.resetMocks();
  });

  it('shows the public profile and videos of another user without edit controls', async () => {
    mockApi({
      '/auth/me': ana,
      '/users/2': bob,
      [BOB_VIDEOS]: videoPage([videoSummary(5, 'Peak'), videoSummary(4, 'Valley')]),
    });
    await renderProfile();

    const page = screen.getByRole('region', { name: "bob's profile" });
    expect(within(page).getByRole('heading', { name: 'bob' })).toBeInTheDocument();
    expect(page).toHaveTextContent('2 videos');
    expect(page).toHaveTextContent('I film mountains');
    expect(page.querySelector('img')).toHaveAttribute('src', 'other/users/2/avatar?v=1700');
    expect(await screen.findAllByRole('article')).toHaveLength(2);
    expect(screen.queryByRole('link', { name: 'Edit your profile' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button')).not.toBeInTheDocument();
    expect(page).not.toHaveTextContent('@mail.com');
  });

  it('offers the owner a link to edit their profile', async () => {
    mockApi({
      '/auth/me': ana,
      '/users/1': userProfile(1, 'ana', { videoCount: 1 }),
      '/users/1/videos?page=0&size=12': videoPage([]),
    });
    await renderProfile('/users/1');

    expect(screen.getByRole('link', { name: 'Edit your profile' })).toHaveAttribute('href', '/profile');
    expect(screen.getByText('1 video')).toBeInTheDocument();
    expect(await screen.findByText("ana hasn't uploaded any videos yet.")).toBeInTheDocument();
    expect(screen.getByRole('region', { name: "ana's profile" }).querySelector('img')).toHaveAttribute(
      'src',
      'test-svg'
    );
  });

  it('loads more videos on demand', async () => {
    mockApi({
      '/auth/me': reply(401),
      '/users/2': bob,
      [BOB_VIDEOS]: videoPage([videoSummary(5, 'Peak')], true),
      '/users/2/videos?page=1&size=12': videoPage([videoSummary(4, 'Valley')], false, 1),
    });
    await renderProfile();

    fireEvent.click(await screen.findByRole('button', { name: 'Load more' }));

    expect(await screen.findByRole('heading', { name: 'Valley' })).toBeInTheDocument();
    expect(screen.getAllByRole('article')).toHaveLength(2);
  });

  it('shows a not-found message for an unknown user', async () => {
    mockApi({ '/auth/me': reply(401), '/users/99': reply(404) });
    await renderProfile('/users/99');

    expect(screen.getByRole('heading', { name: 'User not found' })).toBeInTheDocument();
  });

  it('retries when the profile or the videos cannot be loaded', async () => {
    mockApi({ '/auth/me': reply(401), '/users/2': reply(503) });
    await renderProfile();
    expect(screen.getByRole('alert')).toHaveTextContent('Could not load the profile (HTTP 503).');

    mockApi({ '/auth/me': reply(401), '/users/2': bob, [BOB_VIDEOS]: reply(500) });
    fireEvent.click(screen.getByRole('button', { name: 'Try again' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Could not load the videos (HTTP 500).');

    mockApi({ '/auth/me': reply(401), '/users/2': bob, [BOB_VIDEOS]: videoPage([videoSummary(5, 'Peak')]) });
    fireEvent.click(screen.getByRole('button', { name: 'Try again' }));
    expect(await screen.findByRole('heading', { name: 'Peak' })).toBeInTheDocument();
  });
});
