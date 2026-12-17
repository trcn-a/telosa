import { describe, expect, it } from 'vitest';
import { filterGoals, sortGoals } from '../../src/features/goals/model/goalOrder';
import type { Goal } from '../../src/features/goals/model/types';

const goal = (title: string, over: Partial<Goal> = {}): Goal => ({ id: title, subjectId: 's', title, description: '', dueDate: null, archived: false,
  totalTasks: 1, doneTasks: 0, progressPercent: 0, achieved: false, unallocatedMinutes: 0, conflicts: [], ...over });

describe('goal order', () => {
  const done = goal('Done', { achieved: true, dueDate: '2026-11-01' });
  const late = goal('Late', { dueDate: '2026-12-20' });
  const soon = goal('Soon', { dueDate: '2026-12-05' });
  const problem = goal('Problem', { dueDate: '2026-12-30', unallocatedMinutes: 90 });
  const noDate = goal('NoDate');
  const archived = goal('Old', { archived: true });
  it('puts planning problems first, then nearest deadline, then achieved', () => {
    expect(sortGoals([done, late, noDate, soon, problem]).map(g => g.title)).toEqual(['Problem', 'Soon', 'Late', 'NoDate', 'Done']);
  });
  it('filters by tab and keeps archived goals apart', () => {
    const all = [done, late, archived, problem];
    expect(filterGoals(all, 'all').map(g => g.title)).toEqual(['Problem', 'Late', 'Done']);
    expect(filterGoals(all, 'active').map(g => g.title)).toEqual(['Problem', 'Late']);
    expect(filterGoals(all, 'achieved').map(g => g.title)).toEqual(['Done']);
    expect(filterGoals(all, 'archived').map(g => g.title)).toEqual(['Old']);
  });
});
