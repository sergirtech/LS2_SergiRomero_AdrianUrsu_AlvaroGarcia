import { act, fireEvent, render, screen } from '@testing-library/react';
import '@testing-library/jest-dom';
import fetchMock from 'jest-fetch-mock';

import { mockApi, reply, userProfile } from '../../testUtils/mockApi';
import ProfileEditor from '../ProfileEditor';

const ana = userProfile(1, 'ana', { description: 'Old bio', avatarVersion: 100 });
const png = (size = 10) => {
  const file = new File(['x'], 'me.png', { type: 'image/png' });
  Object.defineProperty(file, 'size', { value: size });
  return file;
};

const renderEditor = (profile = ana) => {
  const onSaved = jest.fn();
  const onCancel = jest.fn();
  render(<ProfileEditor profile={profile} onSaved={onSaved} onCancel={onCancel} />);
  return { onSaved, onCancel };
};

const calls = (method: string) => fetchMock.mock.calls.filter(([, init]) => init?.method === method);
const save = async () => {
  fireEvent.click(screen.getByRole('button', { name: 'Save profile' }));
  await act(async () => {});
};

describe('ProfileEditor', () => {
  beforeEach(() => {
    fetchMock.resetMocks();
  });

  it('saves a new description and returns the updated profile', async () => {
    const saved = { ...ana, description: 'New bio' };
    mockApi({ 'PUT /users/me': saved });
    const { onSaved } = renderEditor();

    expect(screen.getByLabelText('Description')).toHaveValue('Old bio');
    fireEvent.change(screen.getByLabelText('Description'), { target: { value: '  New bio ' } });
    expect(screen.getByText('7/500')).toBeInTheDocument();
    await save();

    expect(onSaved).toHaveBeenCalledWith(saved);
    const [url, init] = calls('PUT')[0];
    expect(url).toBe('other/users/me');
    expect(init?.credentials).toBe('include');
    expect(JSON.parse(String(init?.body))).toEqual({ description: '  New bio ' });
  });

  it('uploads a new avatar, and sends nothing else when the description did not change', async () => {
    const saved = { ...ana, avatarVersion: 200 };
    mockApi({ 'PUT /users/me/avatar': saved });
    const { onSaved } = renderEditor();

    fireEvent.change(screen.getByLabelText('Avatar'), { target: { files: [png()] } });
    expect(screen.queryByRole('button', { name: 'Remove avatar' })).not.toBeInTheDocument();
    await save();

    expect(onSaved).toHaveBeenCalledWith(saved);
    expect(calls('PUT')).toHaveLength(1);
    const body = calls('PUT')[0][1]?.body as FormData;
    expect((body.get('file') as File).name).toBe('me.png');
  });

  it('removes the current avatar', async () => {
    const saved = { ...ana, avatarVersion: null };
    mockApi({ 'DELETE /users/me/avatar': saved });
    const { onSaved } = renderEditor();

    fireEvent.click(screen.getByRole('button', { name: 'Remove avatar' }));
    expect(screen.getByText('Your avatar will be removed when you save.')).toBeInTheDocument();
    await save();

    expect(onSaved).toHaveBeenCalledWith(saved);
    expect(calls('DELETE')).toHaveLength(1);
  });

  it('closes without sending anything when nothing was edited', async () => {
    const { onSaved } = renderEditor();

    await save();

    expect(onSaved).toHaveBeenCalledWith(ana);
    expect(fetchMock.mock.calls).toHaveLength(0);
  });

  it('cancels', () => {
    const { onCancel } = renderEditor();

    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }));

    expect(onCancel).toHaveBeenCalled();
  });

  it('checks the avatar before sending it', async () => {
    const { onSaved } = renderEditor(userProfile(1, 'ana'));

    fireEvent.change(screen.getByLabelText('Avatar'), {
      target: { files: [new File(['<svg/>'], 'me.svg', { type: 'image/svg+xml' })] },
    });
    expect(screen.getByText('Choose a PNG, JPEG or WebP image')).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText('Avatar'), { target: { files: [png(3 * 1024 * 1024)] } });
    expect(screen.getByText('The image must be 2 MB or smaller')).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText('Avatar'), { target: { files: [png(0)] } });
    await save();
    expect(screen.getByText('The image is empty')).toBeInTheDocument();
    expect(onSaved).not.toHaveBeenCalled();
    expect(fetchMock.mock.calls).toHaveLength(0);
  });

  it('checks the description length', async () => {
    renderEditor();

    fireEvent.change(screen.getByLabelText('Description'), { target: { value: 'a'.repeat(501) } });
    await save();

    expect(screen.getByText('The description must be 500 characters or fewer')).toBeInTheDocument();
    expect(fetchMock.mock.calls).toHaveLength(0);
  });

  it('shows the server error and lets the user try again', async () => {
    mockApi({ 'PUT /users/me/avatar': reply(400, { message: 'The avatar must be a PNG, JPEG or WebP image' }) });
    const { onSaved } = renderEditor();

    fireEvent.change(screen.getByLabelText('Avatar'), { target: { files: [png()] } });
    await save();

    expect(screen.getByRole('alert')).toHaveTextContent('The avatar must be a PNG, JPEG or WebP image');
    expect(screen.getByRole('button', { name: 'Save profile' })).toBeEnabled();
    expect(onSaved).not.toHaveBeenCalled();
  });

  it('explains an expired session and an unreachable server', async () => {
    mockApi({ 'PUT /users/me': reply(401) });
    renderEditor();
    fireEvent.change(screen.getByLabelText('Description'), { target: { value: 'New' } });
    await save();
    expect(screen.getByRole('alert')).toHaveTextContent('Your session has expired. Sign in again.');

    fetchMock.mockReject(new Error('offline'));
    await save();
    expect(screen.getByRole('alert')).toHaveTextContent('Could not reach the server. Try again later.');
  });

  it('reports other remove failures with a fallback message', async () => {
    mockApi({ 'DELETE /users/me/avatar': reply(500) });
    renderEditor();

    fireEvent.click(screen.getByRole('button', { name: 'Remove avatar' }));
    await save();

    expect(screen.getByRole('alert')).toHaveTextContent('Could not remove your avatar (HTTP 500).');
  });
});
