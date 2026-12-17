import { request } from '../../../shared/api/http';
import type { AlignMode, Goal, GoalInput } from '../model/types';
export const goalsApi = {
    list: () => request<Goal[]>('/goals'),
    bySubject: (subjectId: string) => request<Goal[]>(`/subjects/${subjectId}/goals`),
    create: (subjectId: string, input: GoalInput) => request<Goal>(`/subjects/${subjectId}/goals`, 'POST', input),
    update: (id: string, input: GoalInput) => request<Goal>(`/goals/${id}`, 'PUT', input),
    archive: (id: string) => request<Goal>(`/goals/${id}/archive`, 'POST'),
    reopen: (id: string) => request<Goal>(`/goals/${id}/reopen`, 'POST'),
    align: (id: string, mode: AlignMode) => request<Goal>(`/goals/${id}/align`, 'POST', { mode }),
};
