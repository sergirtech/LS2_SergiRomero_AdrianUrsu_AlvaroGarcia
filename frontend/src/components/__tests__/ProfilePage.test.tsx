import { act, fireEvent, render, screen, within } from '@testing-library/react';
import '@testing-library/jest-dom';
import fetchMock from 'jest-fetch-mock';
import { MemoryRouter, Route, Routes } from 'react-router';

import { mockApi, reply, userProfile } from '../../testUtils/mockApi';
import ProfilePage from '../ProfilePage';

describe('ProfilePage', () => {
  beforeEach(() => {
    fetchMock.resetMocks();
    mockApi({ '/users/1': userProfile(1, 'ana', { description: 'Travel videos', videoCount: 3 }) });
  });

  const renderProfile = async (path = '/profile') => {
    render(
      <MemoryRouter initialEntries={[path]}>
        <Routes>
          <Route
            path="/profile/*"
            element={
              <ProfilePage
                user={{ id: 1, email: 'ana@example.com', username: 'ana' }}
                stats={{ lists: 5, followers: 12 }}
                videos={[]}
                lists={[]}
                listsLoading={false}
                listsError={null}
                onCreateList={jest.fn()}
                onAddVideo={jest.fn()}
                onRemoveVideo={jest.fn()}
                onDeleteList={jest.fn()}
              />
            }
          />
          <Route path="/history" element={<p>History page</p>} />
        </Routes>
      </MemoryRouter>
    );
    await act(async () => {});
  };

  it('shows the signed-in user and profile statistics', async () => {
    await renderProfile();

    expect(screen.getByRole('heading', { name: 'ana' })).toBeInTheDocument();
    expect(screen.getByText('ana@example.com')).toBeInTheDocument();
    expect(screen.getByLabelText('Channel statistics')).toHaveTextContent('5');
    expect(screen.getByLabelText('Channel statistics')).toHaveTextContent('12');
    expect(screen.getByRole('link', { name: 'My profile' })).toHaveAttribute('href', '/profile');
  });

  it('shows the description and video count from the profile API (US-03)', async () => {
    await renderProfile();

    expect(screen.getByText('Travel videos')).toBeInTheDocument();
    expect(screen.getByLabelText('Channel statistics')).toHaveTextContent('3Videos');
    expect(screen.getByRole('link', { name: 'View public profile' })).toHaveAttribute('href', '/users/1');
  });

  it('edits the description and shows it at once (US-03)', async () => {
    await renderProfile();
    mockApi({ 'PUT /users/me': userProfile(1, 'ana', { description: 'Now mountains', videoCount: 3 }) });

    fireEvent.click(screen.getByRole('button', { name: 'Edit profile' }));
    fireEvent.change(screen.getByLabelText('Description'), { target: { value: 'Now mountains' } });
    fireEvent.click(screen.getByRole('button', { name: 'Save profile' }));
    await act(async () => {});

    expect(screen.getByText('Now mountains')).toBeInTheDocument();
    expect(screen.getByRole('status')).toHaveTextContent('Your profile was saved.');
    expect(screen.queryByRole('form', { name: 'Edit profile' })).not.toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Edit profile' }));
    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }));
    expect(screen.queryByRole('form', { name: 'Edit profile' })).not.toBeInTheDocument();
  });

  it('invites the user to write a description and retries a failed load', async () => {
    mockApi({ '/users/1': reply(503) });
    await renderProfile();
    expect(screen.getByRole('alert')).toHaveTextContent('Could not load the profile (HTTP 503).');

    mockApi({ '/users/1': userProfile(1, 'ana') });
    fireEvent.click(screen.getByRole('button', { name: 'Try again' }));
    await act(async () => {});
    expect(screen.getByText("You haven't written a description yet.")).toBeInTheDocument();
  });

  it('only offers the history shortcut', async () => {
    await renderProfile();

    const shortcuts = screen.getByRole('navigation', { name: 'Profile shortcuts' });
    expect(
      within(shortcuts)
        .getAllByRole('link')
        .map((link) => link.textContent)
    ).toEqual(['Playback history']);
    expect(screen.queryByRole('link', { name: 'Favourites' })).not.toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Downloaded videos' })).not.toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Account' })).not.toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Help and support' })).not.toBeInTheDocument();
  });

  it('opens the history page from its shortcut', async () => {
    await renderProfile();

    fireEvent.click(screen.getByRole('link', { name: 'Playback history' }));

    expect(screen.getByText('History page')).toBeInTheDocument();
  });

  it('sends the old profile history address to the history page', async () => {
    await renderProfile('/profile/history');

    expect(screen.getByText('History page')).toBeInTheDocument();
  });

  it.each(['/profile/favourites', '/profile/configuration', '/profile/unknown'])(
    'sends %s, which does not exist, back to the profile',
    async (path) => {
      await renderProfile(path);

      expect(screen.getByRole('navigation', { name: 'Profile shortcuts' })).toBeInTheDocument();
      expect(screen.queryByText('This page will be available soon.')).not.toBeInTheDocument();
    }
  );

  it('only has the profile and lists tabs', async () => {
    await renderProfile('/profile/lists');

    expect(screen.getByRole('heading', { name: 'Lists' })).toBeInTheDocument();
    const tabs = screen.getByRole('navigation', { name: 'Profile sections' });
    expect(
      within(tabs)
        .getAllByRole('link')
        .map((link) => link.textContent)
    ).toEqual(['My profile', 'Lists']);
  });

  it('shows a sign-in prompt when no user is available', () => {
    render(
      <MemoryRouter>
        <ProfilePage
          user={null}
          stats={{ lists: 0, followers: 0 }}
          videos={[]}
          lists={[]}
          listsLoading={false}
          listsError={null}
          onCreateList={jest.fn()}
          onAddVideo={jest.fn()}
          onRemoveVideo={jest.fn()}
          onDeleteList={jest.fn()}
        />
      </MemoryRouter>
    );

    expect(screen.getByRole('heading', { name: 'Your profile' })).toBeInTheDocument();
    expect(screen.getByText('Sign in to see your profile information')).toBeInTheDocument();
  });
});
