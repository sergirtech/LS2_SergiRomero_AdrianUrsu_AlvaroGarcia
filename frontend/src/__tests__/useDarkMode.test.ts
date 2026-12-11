import { act, renderHook } from '@testing-library/react';
import { THEME_STORAGE_KEY, useDarkMode } from '../useDarkMode';

describe('useDarkMode', () => {
  beforeEach(() => {
    localStorage.clear();
    document.documentElement.dataset.bsTheme = 'light';
  });

  it('starts in light mode when nothing is saved', () => {
    const { result } = renderHook(() => useDarkMode());

    expect(result.current[0]).toBe(false);
    expect(document.documentElement.dataset.bsTheme).toBe('light');
  });

  it('restores dark mode saved by a previous visit', () => {
    localStorage.setItem(THEME_STORAGE_KEY, 'dark');

    const { result } = renderHook(() => useDarkMode());

    expect(result.current[0]).toBe(true);
    expect(document.documentElement.dataset.bsTheme).toBe('dark');
  });

  it('saves the theme when it changes', () => {
    const { result } = renderHook(() => useDarkMode());

    act(() => result.current[1](true));
    expect(localStorage.getItem(THEME_STORAGE_KEY)).toBe('dark');
    expect(document.documentElement.dataset.bsTheme).toBe('dark');

    act(() => result.current[1](false));
    expect(localStorage.getItem(THEME_STORAGE_KEY)).toBe('light');
    expect(document.documentElement.dataset.bsTheme).toBe('light');
  });
});
