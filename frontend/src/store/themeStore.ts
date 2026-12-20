import { create } from 'zustand';

export type ThemeMode = 'light' | 'dark' | 'system';

interface ThemeState {
  mode: ThemeMode;
  setMode: (mode: ThemeMode) => void;
}

function applyTheme(mode: ThemeMode) {
  const root = document.documentElement;
  const prefersDark = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;
  const isDark = mode === 'dark' || (mode === 'system' && prefersDark);
  root.classList.toggle('dark', isDark);
}

const savedMode = (localStorage.getItem('nexora_theme') as ThemeMode) || 'system';
if (typeof document !== 'undefined') {
  applyTheme(savedMode);
}

export const useThemeStore = create<ThemeState>((set) => ({
  mode: savedMode,
  setMode: (mode) => {
    localStorage.setItem('nexora_theme', mode);
    applyTheme(mode);
    set({ mode });
  },
}));
