import { useCallback, useEffect, useRef, useState } from 'react';
import { Route, Routes, useNavigate } from 'react-router';
import './App.css';
import { useAuth } from './useAuth';
import Navbar from './components/Navbar';
import Sidebar from './components/Sidebar';
import VideoGrid, { VideoGridSkeleton } from './components/VideoGrid';
import LoginPage from './components/LoginPage';
import RegisterPage from './components/RegisterPage';
import WatchPage from './components/WatchPage';
import ProfilePage from './components/ProfilePage';
import UploadPage from './components/UploadPage';
import MyVideosPage from './components/MyVideosPage';
import AnalyticsPage from './components/AnalyticsPage';
import UserProfilePage from './components/UserProfilePage';
import type { Video } from './components/VideoCard';
import { PROFILE_STATS_CHANGE_EVENT, type ProfileStats, type ProfileStatsChange } from './profileStats';
import { useProfileLists } from './useProfileLists';
import { useVideos } from './useVideos';
import { useDebouncedValue } from './useDebouncedValue';
import { useDarkMode } from './useDarkMode';
import { fetchVideoPage } from './videosApi';

// Fixed sample for the profile lists until US-03 reads the catalog from the API.
// ids are the database ids the import gives to files 0-4 on a fresh database.
const FEATURED_VIDEOS: Video[] = [
  {
    id: '1',
    fileKey: '0',
    title: 'Mark Ronson - Uptown Funk (Official Video) ft. Bruno Mars',
    channel: 'Mark Ronson',
    viewCount: 5909815318,
  },
  {
    id: '2',
    fileKey: '1',
    title: "Meat Loaf - I'd Do Anything For Love (But I Won't Do That) (Official Music Video)",
    channel: 'Meat Loaf',
    viewCount: 344248053,
  },
  {
    id: '3',
    fileKey: '2',
    title: 'Taylor Swift - Shake It Off',
    channel: 'Taylor Swift',
    viewCount: 3733580673,
  },
  {
    id: '4',
    fileKey: '3',
    title: 'Ed Sheeran - BLOW (with Chris Stapleton & Bruno Mars) [Official Music Video]',
    channel: 'Ed Sheeran',
    viewCount: 25260403,
  },
  {
    id: '5',
    fileKey: '4',
    title: 'Danny Ocean - Me Rehúso (Official Audio)',
    channel: 'Danny Ocean',
    viewCount: 2097733567,
  },
];

const applyStatChange = (current: number, change: number | undefined): number => {
  if (typeof change !== 'number' || !Number.isSafeInteger(change)) return current;
  const updated = current + change;
  return Number.isSafeInteger(updated) && updated >= 0 ? updated : current;
};

function App() {
  const [query, setQuery] = useState('');
  const [sidebarOpen, setSidebarOpen] = useState(true);
  const [darkMode, setDarkMode] = useDarkMode();
  const [profileStats, setProfileStats] = useState<ProfileStats>({ lists: 0, followers: 0 });
  const { user, status, logout } = useAuth();
  const profileLists = useProfileLists(user?.id ?? null);
  const navigate = useNavigate();
  const mainRef = useRef<HTMLElement>(null);

  useEffect(() => {
    const handleProfileStatsChange = (event: Event) => {
      const { detail } = event as CustomEvent<ProfileStatsChange>;
      if (!detail) return;

      setProfileStats((current) => ({ ...current, followers: applyStatChange(current.followers, detail.followers) }));
    };

    window.addEventListener(PROFILE_STATS_CHANGE_EVENT, handleProfileStatsChange);
    return () => window.removeEventListener(PROFILE_STATS_CHANGE_EVENT, handleProfileStatsChange);
  }, []);

  const handleSignOut = async () => {
    try {
      await logout();
      navigate('/');
    } catch {
      // Server unreachable: the session is still open, so the user stays signed in.
    }
  };

  return (
    <div className="pt-app">
      {/* First tab stop: lets keyboard users skip the navbar and sidebar. Focus is moved by hand so the URL stays clean. */}
      <a
        className="visually-hidden-focusable pt-skip-link"
        href="#main-content"
        onClick={(event) => {
          event.preventDefault();
          mainRef.current?.focus();
        }}
      >
        Skip to content
      </a>
      <Navbar
        query={query}
        onQueryChange={setQuery}
        onSearch={() => navigate('/')}
        onToggleSidebar={() => setSidebarOpen((open) => !open)}
        user={user}
        authReady={status === 'ready'}
        onSignOut={handleSignOut}
        darkMode={darkMode}
        onDarkModeChange={setDarkMode}
      />
      <div className="pt-layout">
        <Sidebar open={sidebarOpen} />
        <main id="main-content" className="pt-main" ref={mainRef} tabIndex={-1}>
          <Routes>
            <Route path="/" element={<ContentApp query={query} />} />
            <Route path="/watch/:videoId" element={<WatchPage />} />
            <Route path="/login" element={<LoginPage />} />
            <Route path="/register" element={<RegisterPage />} />
            <Route path="/upload" element={<UploadPage />} />
            <Route path="/my-videos" element={<MyVideosPage />} />
            <Route path="/analytics" element={<AnalyticsPage />} />
            <Route path="/users/:userId" element={<UserProfilePage />} />
            <Route
              path="/profile/*"
              element={
                <ProfilePage
                  user={user}
                  stats={{ ...profileStats, lists: profileLists.lists.length }}
                  videos={FEATURED_VIDEOS}
                  lists={profileLists.lists}
                  listsLoading={profileLists.loading}
                  listsError={profileLists.error}
                  onCreateList={profileLists.createList}
                  onAddVideo={profileLists.addVideo}
                  onRemoveVideo={profileLists.removeVideo}
                  onDeleteList={profileLists.deleteList}
                />
              }
            />
          </Routes>
        </main>
      </div>
      <footer className="pt-footer">Tube Enjoyers</footer>
    </div>
  );
}

/** Home page: the catalog, or the search results of the navbar query (US-08). */
function ContentApp({ query }: { query: string }) {
  // The backend searches the whole catalog; waiting until the user stops typing avoids a request per key.
  const search = useDebouncedValue(query.trim());
  // Keyed by the search: a new one starts again from page 0.
  return <CatalogResults key={search} search={search} />;
}

function CatalogResults({ search }: { search: string }) {
  const fetchPage = useCallback((page: number, signal: AbortSignal) => fetchVideoPage(page, signal, search), [search]);
  const { videos, status, error, hasNext, loadMore, retry } = useVideos(fetchPage);

  return (
    <>
      <h2 className="pt-section-title">{search ? `Results for "${search}"` : 'Recommended'}</h2>
      {status === 'loading' && videos.length === 0 && <VideoGridSkeleton />}
      {status === 'ready' && videos.length === 0 && (
        <p className="pt-empty" role="status">
          {search ? `No videos match "${search}". Try other words.` : 'There are no videos yet.'}
        </p>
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
      {hasNext && status !== 'error' && (
        <div className="pt-load-more">
          <button
            type="button"
            className="btn btn-outline-secondary"
            onClick={loadMore}
            disabled={status === 'loading'}
          >
            {status === 'loading' ? 'Loading...' : 'Load more'}
          </button>
        </div>
      )}
    </>
  );
}

export default App;
