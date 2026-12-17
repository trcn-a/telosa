import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MenuSidebar } from '../../src/pages/planner/components/MenuSidebar';

const subjects = [{ id: 's1', name: 'Бази даних', description: '', color: '#81583d' }];

describe('MenuSidebar', () => {
    it('marks the current section and reports navigation by section name', async () => {
        const onNavigate = vi.fn();
        render(<MenuSidebar view="kanban" onNavigate={onNavigate} subjects={subjects} selectedId=""
            initialLoading={false} onCreate={() => {}} onSelect={() => {}}/>);

        expect(screen.getByRole('button', { name: 'Канбан' })).toHaveAttribute('aria-current', 'page');
        expect(screen.getByRole('button', { name: 'Календар' })).not.toHaveAttribute('aria-current');

        await userEvent.click(screen.getByRole('button', { name: 'Налаштування' }));
        expect(onNavigate).toHaveBeenCalledWith('settings');
    });

    it('selects a subject without marking any main section', async () => {
        const onSelect = vi.fn();
        render(<MenuSidebar view="subject" onNavigate={() => {}} subjects={subjects} selectedId="s1"
            initialLoading={false} onCreate={() => {}} onSelect={onSelect}/>);

        for (const name of ['Усі завдання', 'Календар', 'Канбан', 'Цілі', 'Аналітика', 'Профіль', 'Налаштування'])
            expect(screen.getByRole('button', { name })).not.toHaveAttribute('aria-current');

        await userEvent.click(screen.getByRole('button', { name: 'Бази даних' }));
        expect(onSelect).toHaveBeenCalledWith('s1');
    });
});
