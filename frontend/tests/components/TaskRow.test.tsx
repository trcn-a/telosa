import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { TaskRow } from '../../src/features/tasks/components/TaskRow';
import type { Task } from '../../src/features/tasks/model/types';

const task = {
    id: 't1', subjectId: 's1', parentTaskId: null, title: 'Лабораторна 4: індекси', description: '', status: 'IN_PROGRESS',
    priority: 'HIGH', dueDate: '2099-12-04', estimatedMinutes: 120, actualMinutes: 60, timerStartedAt: null,
    planningTimeSource: 'USER_ESTIMATE', taskType: 'LABORATORY', difficulty: 'MEDIUM', goalId: null, notes: '',
    source: 'LOCAL', sourceAvailable: true,
} as unknown as Task;

function setup(overrides: Partial<Task> = {}) {
    const actions = { onToggle: vi.fn(), onEdit: vi.fn(), onAddChild: vi.fn(), onDelete: vi.fn(), onTimer: vi.fn(), onLogTime: vi.fn() };
    render(<TaskRow task={{ ...task, ...overrides }} subtasks={[]} busy={false} {...actions} />);
    return actions;
}

describe('TaskRow', () => {
    it('shows the title and progress against the user estimate', () => {
        setup();
        expect(screen.getByText('Лабораторна 4: індекси')).toBeInTheDocument();
        expect(screen.getByText('50%')).toBeInTheDocument();
    });

    it('starts the timer from its button without opening the editor', async () => {
        const actions = setup();
        await userEvent.click(screen.getByRole('button', { name: /Запустити таймер/ }));
        expect(actions.onTimer).toHaveBeenCalledOnce();
        expect(actions.onEdit).not.toHaveBeenCalled();
    });

    it('opens the editor from the keyboard', async () => {
        const actions = setup();
        screen.getByRole('button', { name: 'Редагувати: Лабораторна 4: індекси' }).focus();
        await userEvent.keyboard('{Enter}');
        expect(actions.onEdit).toHaveBeenCalledOnce();
    });

    it('offers to stop a running timer', () => {
        setup({ timerStartedAt: new Date().toISOString() } as Partial<Task>);
        expect(screen.getByRole('button', { name: /Зупинити таймер/ })).toBeInTheDocument();
    });
});
