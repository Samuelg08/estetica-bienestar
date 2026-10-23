export type ThemeMode = 'dark' | 'light';

const THEME_STORAGE_KEY = 'aura.theme';

function obtenerTemaInicial(): ThemeMode {
  if (typeof window === 'undefined') return 'dark';
  try {
    const persistido = localStorage.getItem(THEME_STORAGE_KEY);
    if (persistido === 'light' || persistido === 'dark') {
      return persistido;
    }
    if (window.matchMedia && window.matchMedia('(prefers-color-scheme: light)').matches) {
      return 'light';
    }
  } catch {
    return 'dark';
  }
  return 'dark';
}

class ThemeManager {
  current = $state<ThemeMode>(obtenerTemaInicial());

  constructor() {
    if (typeof window !== 'undefined') {
      this.aplicar(this.current);
    }
  }

  aplicar(tema: ThemeMode): void {
    this.current = tema;
    if (typeof document === 'undefined') return;
    const root = document.documentElement;
    if (tema === 'dark') {
      root.classList.add('dark');
      root.classList.remove('light');
      root.setAttribute('data-theme', 'dark');
    } else {
      root.classList.remove('dark');
      root.classList.add('light');
      root.setAttribute('data-theme', 'light');
    }
    try {
      localStorage.setItem(THEME_STORAGE_KEY, tema);
    } catch {
      return;
    }
  }

  toggle(): void {
    this.aplicar(this.current === 'dark' ? 'light' : 'dark');
  }
}

export const theme = new ThemeManager();
