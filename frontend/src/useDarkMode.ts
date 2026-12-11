import { useEffect, useState } from 'react';

/** localStorage key that keeps the theme across reloads. index.html reads it too, to avoid a light flash. */
export const THEME_STORAGE_KEY = 'protube-theme';

const readStoredDarkMode = (): boolean => {
  try {
    return localStorage.getItem(THEME_STORAGE_KEY) === 'dark';
  } catch {
    // Storage blocked (private mode, disabled cookies): fall back to the light theme.
    return false;
  }
};

/** Dark mode on/off, applied to Bootstrap's `data-bs-theme` and remembered between visits. */
export function useDarkMode(): [boolean, (enabled: boolean) => void] {
  const [darkMode, setDarkMode] = useState(readStoredDarkMode);

  useEffect(() => {
    const theme = darkMode ? 'dark' : 'light';
    document.documentElement.dataset.bsTheme = theme;
    try {
      localStorage.setItem(THEME_STORAGE_KEY, theme);
    } catch {
      // Storage blocked: the theme still applies, it just won't survive a reload.
    }
  }, [darkMode]);

  return [darkMode, setDarkMode];
}
