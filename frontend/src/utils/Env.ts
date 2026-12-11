/**
 * Base URLs of the backend, from the Vite env variables (`frontend/.env.development` and `.env.production`):
 * `API_BASE_URL` = `${VITE_API_DOMAIN}/api` (REST API) and `MEDIA_BASE_URL` = `${VITE_MEDIA_DOMAIN}/media` (video,
 * thumbnail and metadata files). In production both domains are empty, so the URLs are relative to the same server.
 */
export const getEnv = () => {
  const { VITE_API_DOMAIN, VITE_MEDIA_DOMAIN, ...otherViteConfig } = import.meta.env;

  return {
    API_BASE_URL: `${VITE_API_DOMAIN}/api`,
    MEDIA_BASE_URL: `${VITE_MEDIA_DOMAIN}/media`,
    __vite__: otherViteConfig,
  };
};
