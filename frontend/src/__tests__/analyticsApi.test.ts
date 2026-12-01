import fetchMock from 'jest-fetch-mock';

import { recordView } from '../analyticsApi';

describe('recordView', () => {
  beforeEach(() => {
    fetchMock.resetMocks();
  });

  it('posts one view of the video', async () => {
    fetchMock.mockResponseOnce('', { status: 204 });

    await recordView(5);

    expect(fetchMock).toHaveBeenCalledWith('other/videos/5/views', { method: 'POST' });
  });

  it('never fails, even when the server cannot be reached', async () => {
    fetchMock.mockRejectOnce(new Error('offline'));

    await expect(recordView(5)).resolves.toBeUndefined();
  });
});
