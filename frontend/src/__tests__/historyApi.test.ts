import fetchMock from 'jest-fetch-mock';

import { clearHistory, fetchHistoryPage, HistoryError, recordWatch, removeFromHistory } from '../historyApi';

describe('historyApi', () => {
  beforeEach(() => {
    fetchMock.resetMocks();
  });

  it('loads a page of the history with the session cookie', async () => {
    fetchMock.mockResponseOnce(JSON.stringify({ items: [], page: 1, size: 20, totalItems: 0, hasNext: false }));

    await expect(fetchHistoryPage(1)).resolves.toMatchObject({ page: 1, items: [] });
    expect(fetchMock).toHaveBeenCalledWith(
      'other/history?page=1&size=20',
      expect.objectContaining({ credentials: 'include' })
    );
  });

  it('turns a 401 into a session-expired error', async () => {
    fetchMock.mockResponseOnce('', { status: 401 });

    await expect(fetchHistoryPage(0)).rejects.toEqual(
      new HistoryError(401, 'Your session has expired. Sign in again.')
    );
  });

  it('reports other HTTP errors and an unreachable server', async () => {
    fetchMock.mockResponseOnce('', { status: 500 });
    await expect(removeFromHistory(3)).rejects.toThrow('Could not remove the video from your history (HTTP 500).');

    fetchMock.mockRejectOnce(new Error('offline'));
    await expect(clearHistory()).rejects.toThrow('Could not reach the server. Try again later.');
  });

  it('rethrows the abort of a cancelled load', async () => {
    const controller = new AbortController();
    controller.abort();
    fetchMock.mockAbortOnce();

    await expect(fetchHistoryPage(0, controller.signal)).rejects.not.toBeInstanceOf(HistoryError);
  });

  it('removes one video and clears everything with DELETE', async () => {
    fetchMock.mockResponse('', { status: 204 });

    await removeFromHistory(3);
    await clearHistory();

    expect(fetchMock).toHaveBeenNthCalledWith(1, 'other/history/3', { method: 'DELETE', credentials: 'include' });
    expect(fetchMock).toHaveBeenNthCalledWith(2, 'other/history', { method: 'DELETE', credentials: 'include' });
  });

  it('records a watch with PUT and never fails', async () => {
    fetchMock.mockResponseOnce('', { status: 204 });
    await recordWatch(5);
    expect(fetchMock).toHaveBeenCalledWith('other/history/5', { method: 'PUT', credentials: 'include' });

    fetchMock.mockRejectOnce(new Error('offline'));
    await expect(recordWatch(5)).resolves.toBeUndefined();
  });
});
