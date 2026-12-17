import type { ReactNode } from 'react';
import { ThemeToggle } from './ThemeToggle';

export function Topbar({ title, children }: { title: string; children?: ReactNode }) {
    return <header className="topbar">
    <span>{title}</span>
    <div className="topbar-actions"><ThemeToggle/>{children}</div>
    </header>;
}
