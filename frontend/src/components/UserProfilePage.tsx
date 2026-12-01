import { useCallback } from 'react';
import { Link, useParams } from 'react-router';
import { useAuth } from '../useAuth';
import { useUserProfile } from '../useUserProfile';
import { useVideos } from '../useVideos';
import { fetchUserVideoPage, type ProfileDto } from '../profileApi';
import VideoGrid, { VideoGridSkeleton } from './VideoGrid';
import ProfileAvatar from './ProfileAvatar';

/** Videos of one user; keyed by user id in UserProfilePage so another user starts again from page 0. */
const UserVideos = ({ profile }: { profile: ProfileDto }) => {
  const fetchPage = useCallback(
    (page: number, signal: AbortSignal) => fetchUserVideoPage(profile.id, page, signal),
    [profile.id]
  );
  const { videos, status, error, hasNext, loadMore, retry } = useVideos(fetchPage);

  return (
    <section aria-label="Uploaded videos">
      <h2 className="pt-section-title">Videos</h2>
      {status === 'loading' && videos.length === 0 && <VideoGridSkeleton count={4} />}
      {status === 'ready' && videos.length === 0 && (
        <p className="pt-empty">{profile.username} hasn't uploaded any videos yet.</p>
      )}
      {videos.length > 0 && <VideoGrid videos={videos} />}
      {status === 'error' && (
        <div className="pt-error" role="alert">
          <p>{error}</p>
          <button type="button" className="btn btn-outline-secondary" onClick={retry}>
            Try again
          </button>
        </div>
      )}
      {hasNext && status === 'ready' && (
        <div className="pt-load-more">
          <button type="button" className="btn btn-outline-secondary" onClick={loadMore}>
            Load more
          </button>
        </div>
      )}
    </section>
  );
};

/**
 * US-03: public profile of any user (/users/:userId). Read only, for everyone: no email and no edit controls.
 * The owner gets a link to /profile, where editing happens.
 */
const UserProfilePage = () => {
  const { userId = '' } = useParams();
  const { user } = useAuth();
  const { profile, status, error, retry } = useUserProfile(userId);

  if (status === 'not-found') {
    return (
      <section className="pt-empty">
        <h2>User not found</h2>
        <p>This profile doesn't exist.</p>
        <Link to="/">Back to videos</Link>
      </section>
    );
  }
  if (status === 'error') {
    return (
      <div className="pt-error" role="alert">
        <p>{error}</p>
        <button type="button" className="btn btn-outline-secondary" onClick={retry}>
          Try again
        </button>
      </div>
    );
  }
  if (!profile || String(profile.id) !== userId) {
    return (
      <p className="pt-empty" role="status">
        Loading profile...
      </p>
    );
  }

  return (
    <section className="pt-user-profile" aria-label={`${profile.username}'s profile`}>
      <header className="pt-user-profile-header">
        <ProfileAvatar profile={profile} />
        <div className="pt-profile-identity">
          <h1>{profile.username}</h1>
          <p>{profile.videoCount === 1 ? '1 video' : `${profile.videoCount} videos`}</p>
          {profile.description && <p className="pt-profile-description">{profile.description}</p>}
          {user?.id === profile.id && (
            <Link to="/profile" className="btn btn-outline-secondary btn-sm">
              Edit your profile
            </Link>
          )}
        </div>
      </header>
      <UserVideos key={profile.id} profile={profile} />
    </section>
  );
};

export default UserProfilePage;
