import type { Goal } from './types';

export type GoalTab = 'all' | 'active' | 'achieved' | 'archived';

export const hasProblems = (goal: Goal) => goal.unallocatedMinutes > 0 || goal.conflicts.length > 0;

export function sortGoals(goals: Goal[]): Goal[] {
  const rank = (g: Goal) => g.achieved ? 2 : hasProblems(g) ? 0 : 1;
  return [...goals].sort((a, b) => rank(a) - rank(b)
    || (a.dueDate ?? '9999-12-31').localeCompare(b.dueDate ?? '9999-12-31')
    || a.title.localeCompare(b.title, 'uk'));
}

export function filterGoals(goals: Goal[], tab: GoalTab): Goal[] {
  if (tab === 'archived') return goals.filter(g => g.archived);
  const current = goals.filter(g => !g.archived);
  return sortGoals(tab === 'active' ? current.filter(g => !g.achieved) : tab === 'achieved' ? current.filter(g => g.achieved) : current);
}
