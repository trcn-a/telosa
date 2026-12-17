export type Theme = 'light' | 'dark';
const KEY = 'telosa-theme';

export function storedTheme(): Theme {
    try { return localStorage.getItem(KEY) === 'dark' ? 'dark' : 'light'; } catch { return 'light'; }
}

export function applyTheme(theme: Theme) {
    document.documentElement.dataset.theme = theme;
    document.querySelector('meta[name="theme-color"]')?.setAttribute('content', theme === 'dark' ? '#15131f' : '#f6f2ec');
    try { localStorage.setItem(KEY, theme); } catch {}
}
