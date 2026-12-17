import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { SubjectSidebar } from '../../src/features/subjects/components/SubjectSidebar';

const subjects = [{ id: 's1', name: 'Бази даних', description: '', color: '#81583d' }];

describe('SubjectSidebar', () => {
    it('marks the current section and reports navigation by section name', async () => {
        const onNavigate = vi.fn();
        render(<SubjectSidebar view="kanban" onNavigate={onNavigate} subjects={subjects} selectedId=""
            initialLoading={false} onCreate={() => {}} onSelect={() => {}}/>);

        expect(screen.getByRole('button', { name: 'Канбан' })).toHaveAttribute('aria-current', 'page');
        expect(screen.getByRole('button', { name: 'Календар' })).not.toHaveAttribute('aria-current');

        await userEvent.click(screen.getByRole('button', { name: 'Налаштування' }));
        expect(onNavigate).toHaveBeenCalledWith('settings');
    });

    it('selects a subject without marking any main section', async () => {
        const onSelect = vi.fn();
        render(<SubjectSidebar view="subject" onNavigate={() => {}} subjects={subjects} selectedId="s1"
            initialLoading={false} onCreate={() => {}} onSelect={onSelect}/>);

        for (const name of ['Усі завдання', 'Календар', 'Канбан', 'Цілі', 'Аналітика', 'Профіль', 'Налаштування'])
            expect(screen.getByRole('button', { name })).not.toHaveAttribute('aria-current');

        await userEvent.click(screen.getByRole('button', { name: 'Бази даних' }));
        expect(onSelect).toHaveBeenCalledWith('s1');
    });
});
