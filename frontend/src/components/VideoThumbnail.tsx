import { useState } from 'react';
import { getEnv } from '../utils/Env';

interface Props {
  fileKey: string;
}

/** Thumbnail from the video store, or the play-icon placeholder of the video cards when it's missing. */
const VideoThumbnail = ({ fileKey }: Props) => {
  const [failed, setFailed] = useState(false);
  if (failed) {
    return (
      <div className="pt-thumb-placeholder" data-testid="thumb-placeholder">
        <svg viewBox="0 0 24 24" width="28" height="28" aria-hidden="true">
          <path d="M8 5v14l11-7z" fill="currentColor" />
        </svg>
      </div>
    );
  }
  return (
    <img
      src={`${getEnv().MEDIA_BASE_URL}/${encodeURIComponent(fileKey)}.webp`}
      alt=""
      loading="lazy"
      onError={() => setFailed(true)}
    />
  );
};

export default VideoThumbnail;
