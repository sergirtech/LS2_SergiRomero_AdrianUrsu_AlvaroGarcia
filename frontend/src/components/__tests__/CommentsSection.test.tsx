import { act, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import '@testing-library/jest-dom';
import fetchMock from 'jest-fetch-mock';
import { MemoryRouter } from 'react-router';

import { mockApi, reply, videoComment } from '../../testUtils/mockApi';
import CommentsSection from '../CommentsSection';

const COMMENTS = '/videos/1/comments';
const POST_COMMENT = `POST ${COMMENTS}`;

const renderSection = async (signedIn = true) => {
  render(
    <MemoryRouter>
      <CommentsSection videoId={1} signedIn={signedIn} />
    </MemoryRouter>
  );
  await act(async () => {});
};

const input = () => screen.getByRole('textbox', { name: 'Add a comment' });
const button = () => screen.getByRole('button', { name: 'Comment' });
const write = (text: string) => fireEvent.change(input(), { target: { value: text } });
const postCalls = () => fetchMock.mock.calls.filter(([, init]) => init?.method === 'POST');
const texts = () => screen.getAllByRole('listitem').map((item) => item.querySelector('p')?.textContent);

describe('CommentsSection', () => {
  beforeEach(() => {
    fetchMock.resetMocks();
  });

  it('shows the comments of the video in the order of the API', async () => {
    mockApi({ [COMMENTS]: [videoComment(2, 'Newest', 'bob'), videoComment(1, 'Oldest')] });
    await renderSection();

    expect(texts()).toEqual(['Newest', 'Oldest']);
    expect(screen.getByText('@bob')).toBeInTheDocument();
    expect(screen.queryByRole('status')).not.toBeInTheDocument();
  });

  it('links the author of a user comment to their profile (US-03)', async () => {
    mockApi({ [COMMENTS]: [{ ...videoComment(2, 'Mine', 'ana'), authorId: 7 }, videoComment(1, 'Imported')] });
    await renderSection();

    expect(screen.getByRole('link', { name: '@ana' })).toHaveAttribute('href', '/users/7');
    expect(screen.queryByRole('link', { name: '@viewer' })).not.toBeInTheDocument();
  });

  it('shows an empty state', async () => {
    mockApi({ [COMMENTS]: [] });
    await renderSection();

    expect(screen.getByText('No comments yet.')).toBeInTheDocument();
  });

  it('shows an error when the comments cannot be loaded', async () => {
    mockApi({ [COMMENTS]: reply(503) });
    await renderSection();

    expect(screen.getByRole('alert')).toHaveTextContent('Could not load the comments (HTTP 503).');
    expect(screen.queryByText('No comments yet.')).not.toBeInTheDocument();
  });

  it('saves a trimmed comment with the session and shows the saved one first', async () => {
    mockApi({
      [COMMENTS]: [videoComment(1, 'Oldest')],
      [POST_COMMENT]: reply(201, videoComment(2, 'My comment', 'ana')),
    });
    await renderSection();

    write('  My comment  ');
    fireEvent.click(button());

    expect(await screen.findByText('My comment')).toBeInTheDocument();
    expect(texts()).toEqual(['My comment', 'Oldest']);
    expect(input()).toHaveValue('');
    expect(postCalls()).toHaveLength(1);
    expect(postCalls()[0][1]).toMatchObject({
      credentials: 'include',
      body: JSON.stringify({ text: 'My comment' }),
    });
  });

  it('does not send blank comments', async () => {
    mockApi({ [COMMENTS]: [] });
    await renderSection();

    expect(button()).toBeDisabled();
    write('   ');
    expect(button()).toBeDisabled();
    fireEvent.submit(input().closest('form')!);

    expect(postCalls()).toHaveLength(0);
  });

  it('sends the comment only once while it is being saved', async () => {
    mockApi({ [COMMENTS]: [], [POST_COMMENT]: reply(201, videoComment(2, 'Once')) });
    await renderSection();

    write('Once');
    fireEvent.click(button());
    expect(button()).toBeDisabled();
    fireEvent.submit(input().closest('form')!);

    expect(await screen.findByText('Once')).toBeInTheDocument();
    expect(postCalls()).toHaveLength(1);
  });

  it.each([
    ['the backend message', reply(400, { message: 'Comment must have between 1 and 1000 characters' }), /between 1/],
    ['an expired session', reply(401), 'Your session has expired. Sign in again.'],
    ['another error', reply(500), 'Could not add the comment (HTTP 500).'],
  ])('keeps the text and shows %s when saving fails', async (_case, response, message) => {
    mockApi({ [COMMENTS]: [], [POST_COMMENT]: response });
    await renderSection();

    write('Do not lose me');
    fireEvent.click(button());

    expect(await screen.findByRole('alert')).toHaveTextContent(message);
    expect(input()).toHaveValue('Do not lose me');
    expect(screen.queryAllByRole('listitem')).toHaveLength(0);
    await waitFor(() => expect(button()).toBeEnabled());
  });

  it('keeps a comment added while the list was still loading, without duplicates', async () => {
    let answerList: (body: string) => void = () => {};
    const list = new Promise<string>((resolve) => (answerList = resolve));
    fetchMock.mockResponse((request) =>
      request.method === 'POST' ? Promise.resolve(JSON.stringify(videoComment(3, 'Fast'))) : list
    );
    await renderSection();

    write('Fast');
    fireEvent.click(button());
    expect(await screen.findByText('Fast')).toBeInTheDocument();
    await act(async () => answerList(JSON.stringify([videoComment(3, 'Fast'), videoComment(1, 'Oldest')])));

    expect(await screen.findByText('Oldest')).toBeInTheDocument();
    expect(texts()).toEqual(['Fast', 'Oldest']);
  });

  it('asks visitors to sign in and still shows the comments', async () => {
    mockApi({ [COMMENTS]: [videoComment(1, 'Public comment')] });
    await renderSection(false);

    expect(screen.getByRole('link', { name: 'Sign in to add a comment' })).toHaveAttribute('href', '/login');
    expect(screen.queryByRole('textbox')).not.toBeInTheDocument();
    expect(screen.getByText('Public comment')).toBeInTheDocument();
  });
});

describe('CommentsSection replies and likes (US-10)', () => {
  const question = () =>
    videoComment(1, 'Question?', 'bob', {
      likeCount: 2,
      replies: [
        videoComment(2, 'First answer', 'carla', { parentId: 1, likeCount: 1, likedByMe: true }),
        videoComment(3, 'Second answer', 'dani', { parentId: 1 }),
      ],
    });
  const threadOf = (text: string) => screen.getByText(text).closest('li') as HTMLElement;
  const callsTo = (method: string) => fetchMock.mock.calls.filter(([, init]) => init?.method === method);
  // The like count of one comment, e.g. "2 likes" (the word is only for screen readers).
  const likesOf = (text: string) => {
    const main = threadOf(text).querySelector(':scope > .pt-comment-main > .pt-comment-actions');
    return main?.querySelector('.pt-comment-likes')?.textContent ?? null;
  };

  beforeEach(() => {
    fetchMock.resetMocks();
  });

  it('shows likes to visitors, without like or reply buttons', async () => {
    mockApi({ [COMMENTS]: [question()] });
    await renderSection(false);

    expect(likesOf('Question?')).toBe('2 likes');
    expect(screen.queryByRole('button', { name: 'Like' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /^Reply to/ })).not.toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'View 2 replies' }));
    expect(likesOf('First answer')).toBe('1 like');
    expect(screen.queryByRole('button', { name: 'Like' })).not.toBeInTheDocument();
  });

  it('keeps replies collapsed until asked and shows them oldest first', async () => {
    mockApi({ [COMMENTS]: [question(), videoComment(4, 'Lonely comment')] });
    await renderSection();

    expect(screen.queryByText('First answer')).not.toBeInTheDocument();
    expect(within(threadOf('Lonely comment')).queryByRole('button', { name: /replies/ })).not.toBeInTheDocument();

    const toggle = screen.getByRole('button', { name: 'View 2 replies' });
    expect(toggle).toHaveAttribute('aria-expanded', 'false');
    fireEvent.click(toggle);

    expect(toggle).toHaveAttribute('aria-expanded', 'true');
    expect(toggle).toHaveTextContent('Hide replies');
    const replies = within(threadOf('Question?')).getAllByRole('listitem');
    expect(replies.map((item) => item.querySelector('p')?.textContent)).toEqual(['First answer', 'Second answer']);

    fireEvent.click(toggle);
    expect(screen.queryByText('First answer')).not.toBeInTheDocument();
  });

  it('says "1 reply" for a single reply', async () => {
    mockApi({
      [COMMENTS]: [videoComment(1, 'Hi', 'bob', { replies: [videoComment(2, 'Hello', 'ana', { parentId: 1 })] })],
    });
    await renderSection();

    expect(screen.getByRole('button', { name: 'View 1 reply' })).toBeInTheDocument();
  });

  it('likes and unlikes a comment with the session', async () => {
    mockApi({
      [COMMENTS]: [videoComment(1, 'Like me', 'bob')],
      'PUT /comments/1/like': { likeCount: 1, liked: true },
      'DELETE /comments/1/like': { likeCount: 0, liked: false },
    });
    await renderSection();
    const like = screen.getByRole('button', { name: 'Like' });
    expect(like).toHaveAttribute('aria-pressed', 'false');
    expect(likesOf('Like me')).toBeNull();

    fireEvent.click(like);
    await waitFor(() => expect(like).toHaveAttribute('aria-pressed', 'true'));
    expect(likesOf('Like me')).toBe('1 like');
    expect(callsTo('PUT')[0][1]).toMatchObject({ credentials: 'include' });

    fireEvent.click(like);
    await waitFor(() => expect(like).toHaveAttribute('aria-pressed', 'false'));
    expect(likesOf('Like me')).toBeNull();
    expect(callsTo('DELETE')).toHaveLength(1);
  });

  it('likes a reply and sends a like only once while it is being saved', async () => {
    mockApi({ [COMMENTS]: [question()], 'DELETE /comments/2/like': { likeCount: 0, liked: false } });
    await renderSection();
    fireEvent.click(screen.getByRole('button', { name: 'View 2 replies' }));

    const like = within(threadOf('First answer')).getByRole('button', { name: 'Like' });
    expect(like).toHaveAttribute('aria-pressed', 'true');
    fireEvent.click(like);
    expect(like).toBeDisabled();
    fireEvent.click(like);

    await waitFor(() => expect(like).toHaveAttribute('aria-pressed', 'false'));
    expect(like).toBeEnabled();
    expect(callsTo('DELETE')).toHaveLength(1);
    expect(likesOf('First answer')).toBeNull();
    expect(likesOf('Question?')).toBe('2 likes');
  });

  it('shows an error under the comment when the like fails and keeps the count', async () => {
    mockApi({ [COMMENTS]: [question()], 'PUT /comments/1/like': reply(401) });
    await renderSection();

    const like = screen.getByRole('button', { name: 'Like' });
    fireEvent.click(like);

    expect(await screen.findByRole('alert')).toHaveTextContent('Your session has expired. Sign in again.');
    await waitFor(() => expect(like).toBeEnabled());
    expect(like).toHaveAttribute('aria-pressed', 'false');
    expect(likesOf('Question?')).toBe('2 likes');
  });

  it('replies to a comment and shows the reply at the end of its open thread', async () => {
    mockApi({
      [COMMENTS]: [question()],
      'POST /comments/1/replies': reply(201, videoComment(5, 'My answer', 'ana', { parentId: 1 })),
    });
    await renderSection();

    fireEvent.click(screen.getByRole('button', { name: 'Reply to @bob' }));
    const box = screen.getByRole('textbox', { name: 'Write a reply' });
    expect(box).toHaveValue('');
    expect(box).toHaveFocus();
    expect(screen.getByRole('button', { name: 'Reply' })).toBeDisabled();
    fireEvent.change(box, { target: { value: '  My answer ' } });
    fireEvent.click(screen.getByRole('button', { name: 'Reply' }));

    expect(await screen.findByText('My answer')).toBeInTheDocument();
    expect(screen.queryByRole('textbox', { name: 'Write a reply' })).not.toBeInTheDocument();
    const replies = within(threadOf('Question?')).getAllByRole('listitem');
    expect(replies.map((item) => item.querySelector('p')?.textContent)).toEqual([
      'First answer',
      'Second answer',
      'My answer',
    ]);
    expect(callsTo('POST')[0][1]).toMatchObject({
      credentials: 'include',
      body: JSON.stringify({ text: 'My answer' }),
    });
  });

  it('starts a reply to a reply with the mention and sends it to that reply', async () => {
    mockApi({
      [COMMENTS]: [question()],
      'POST /comments/3/replies': reply(201, videoComment(6, '@dani thanks', 'ana', { parentId: 1 })),
    });
    await renderSection();
    fireEvent.click(screen.getByRole('button', { name: 'View 2 replies' }));

    fireEvent.click(screen.getByRole('button', { name: 'Reply to @dani' }));
    const box = within(threadOf('Second answer')).getByRole('textbox', { name: 'Write a reply' });
    expect(box).toHaveValue('@dani ');
    fireEvent.change(box, { target: { value: '@dani thanks' } });
    fireEvent.submit(box.closest('form')!);

    expect(await screen.findByText('@dani thanks')).toBeInTheDocument();
    expect(within(threadOf('Question?')).getAllByRole('listitem')).toHaveLength(3);
  });

  it('keeps the reply text when sending fails, and cancel closes the box', async () => {
    mockApi({
      [COMMENTS]: [question()],
      'POST /comments/1/replies': reply(400, { message: 'Comment must have between 1 and 1000 characters' }),
    });
    await renderSection();

    fireEvent.click(screen.getByRole('button', { name: 'Reply to @bob' }));
    const box = screen.getByRole('textbox', { name: 'Write a reply' });
    fireEvent.change(box, { target: { value: 'Keep me' } });
    fireEvent.click(screen.getByRole('button', { name: 'Reply' }));

    expect(await screen.findByRole('alert')).toHaveTextContent(/between 1/);
    expect(box).toHaveValue('Keep me');
    await waitFor(() => expect(screen.getByRole('button', { name: 'Reply' })).toBeEnabled());

    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }));
    expect(screen.queryByRole('textbox', { name: 'Write a reply' })).not.toBeInTheDocument();
  });

  it('does not send blank replies', async () => {
    mockApi({ [COMMENTS]: [question()] });
    await renderSection();

    fireEvent.click(screen.getByRole('button', { name: 'Reply to @bob' }));
    const box = screen.getByRole('textbox', { name: 'Write a reply' });
    fireEvent.change(box, { target: { value: '   ' } });
    fireEvent.submit(box.closest('form')!);

    expect(callsTo('POST')).toHaveLength(0);
  });
});
