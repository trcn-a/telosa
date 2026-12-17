import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { RiskSummary, collectRisks } from '../../src/features/planning/components/RiskSummary';
import { shortReason } from '../../src/features/recommendations/components/NextUp';
import type { TaskCushion } from '../../src/features/planning/model/types';

const cushion = (taskId: string, level: TaskCushion['level']): TaskCushion =>
  ({ taskId, title: `Завдання ${taskId}`, due: '2026-12-05', remainingMinutes: 60, availableMinutes: 120, cushionMinutes: 60, level });

describe('RiskSummary', () => {
  it('shows only risky tasks, one row per task, worst first', () => {
    const risks = collectRisks(
      [{ taskId: 'a', title: 'Завдання a', reason: 'Дедлайн минув. Оновіть дату виконання', remainingMinutes: 40 }],
      [cushion('a', 'LATE'), cushion('b', 'TIGHT'), cushion('c', 'OK'), cushion('d', 'LATE')],
    );
    expect(risks.map(r => [r.taskId, r.kind])).toEqual([['a', 'overdue'], ['d', 'late'], ['b', 'tight']]);
  });
  it('summarises risks in one line', () => {
    render(<RiskSummary issues={[]} cushions={[cushion('b', 'TIGHT'), cushion('d', 'LATE')]}/>);
    expect(screen.getByText('1 не встигаєте · 1 мало часу')).toBeTruthy();
    expect(screen.queryByText('Завдання c')).toBeNull();
  });
  it('renders nothing when every task has enough time', () => {
    const { container } = render(<RiskSummary issues={[]} cushions={[cushion('c', 'OK')]}/>);
    expect(container.innerHTML).toBe('');
  });

  it('shows the subject from the matching task id', () => {
    render(<RiskSummary issues={[]} cushions={[cushion('b', 'TIGHT')]}
      tasks={[{ id: 'b', subjectId: 'web' }]}
      subjects={[{ id: 'web', name: 'Веброзробка' }]}/>);
    expect(screen.getByText('Веброзробка').closest('li')).toBe(screen.getByText('Завдання b').closest('li'));
  });
});

describe('shortReason', () => {
  it('prefers the deadline over technical criteria', () => {
    expect(shortReason(['Заплановане заняття зараз: 15:24–16:24', 'Вікно 22 хв коротше за сесію 60 хв', 'Дедлайн сьогодні'])).toBe('Дедлайн сьогодні');
    expect(shortReason(['Дедлайну немає', 'Високий пріоритет'])).toBe('Високий пріоритет');
  });
});
