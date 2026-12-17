import { useState } from 'react';
import { Moon, Sun } from 'lucide-react';
import { applyTheme, storedTheme, type Theme } from '../lib/theme';

export function ThemeToggle() {
    const [theme, setTheme] = useState<Theme>(storedTheme);
    const next: Theme = theme === 'dark' ? 'light' : 'dark';
    const label = next === 'dark' ? 'Увімкнути темну тему' : 'Увімкнути світлу тему';
    return <button type="button" className="theme-toggle" aria-label={label} title={label}
        onClick={() => { applyTheme(next); setTheme(next); }}>
        {theme === 'dark' ? <Sun size={18}/> : <Moon size={18}/>}
    </button>;
}
