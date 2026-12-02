import { useEffect, useState } from 'react';
import { fetchProfile, ProfileNotFoundError, type ProfileDto } from './profileApi';

type Status = 'idle' | 'loading' | 'ready' | 'not-found' | 'error';

/**
 * Public profile of a user from GET /api/users/{id} (US-03). With a null id (nobody signed in) it does nothing.
 * setProfile shows an edit at once, with what the server answered.
 */
export function useUserProfile(userId: string | number | null) {
  const [profile, setProfile] = useState<ProfileDto | null>(null);
  const [status, setStatus] = useState<Status>('idle');
  const [error, setError] = useState('');
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    if (userId === null) {
      setProfile(null);
      setStatus('idle');
      return undefined;
    }
    const controller = new AbortController();
    setStatus('loading');
    setError('');
    fetchProfile(userId, controller.signal)
      .then((loaded) => {
        setProfile(loaded);
        setStatus('ready');
      })
      .catch((err: unknown) => {
        if (controller.signal.aborted) return;
        if (err instanceof ProfileNotFoundError) {
          setStatus('not-found');
          return;
        }
        setError(err instanceof Error ? err.message : 'Could not load the profile.');
        setStatus('error');
      });
    return () => controller.abort();
  }, [userId, attempt]);

  const retry = () => setAttempt((current) => current + 1);

  return { profile, status, error, setProfile, retry };
}
