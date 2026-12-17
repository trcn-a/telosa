import { describe, expect, it } from 'vitest';
import { act, render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ThemeToggle } from '../../src/shared/ui/ThemeToggle';
import { OfflineBanner } from '../../src/shared/ui/OfflineBanner';

describe('ThemeToggle', () => {
    it('switches to the dark theme and remembers the choice', async () => {
        render(<ThemeToggle />);
        await userEvent.click(screen.getByRole('button', { name: 'Увімкнути темну тему' }));

        expect(document.documentElement.dataset.theme).toBe('dark');
        expect(localStorage.getItem('telosa-theme')).toBe('dark');
        expect(screen.getByRole('button', { name: 'Увімкнути світлу тему' })).toBeInTheDocument();
    });
});

describe('OfflineBanner', () => {
    it('appears when the server is unreachable and hides after it answers again', () => {
        render(<OfflineBanner />);
        expect(screen.queryByRole('alert')).not.toBeInTheDocument();

        act(() => { window.dispatchEvent(new Event('server-unreachable')); });
        expect(screen.getByRole('alert')).toHaveTextContent('Сервер не відповідає');

        act(() => { window.dispatchEvent(new Event('server-reachable')); });
        expect(screen.queryByRole('alert')).not.toBeInTheDocument();
    });
});
