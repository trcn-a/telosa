import { request } from '../../../shared/api/http';
export interface ClassroomCourse { id: string; externalId: string; name: string; section: string; url: string | null; selected: boolean; subjectId: string | null; available: boolean }
export interface ClassroomStatus { configured: boolean; connected: boolean; autoSync: boolean; lastSync: string | null; lastResult: string | null; error: string | null; courses: ClassroomCourse[] }
export interface SyncResult { courses: number; created: number; updated: number; restored: number; unavailable: number; error: string | null }
export interface CourseInput { selected: boolean; subjectId: string | null; createSubject: boolean }
const call = <T,>(path = '', method = 'GET', body?: unknown) => request<T>('/classroom' + path, method, body);
export const classroomApi = {
    status: () => call<ClassroomStatus>(),
    connect: () => call<{ url: string }>('/connect', 'POST'),
    refreshCourses: () => call<ClassroomStatus>('/courses/refresh', 'POST'),
    configure: (id: string, input: CourseInput) => call<ClassroomCourse>(`/courses/${id}`, 'PUT', input),
    sync: () => call<SyncResult>('/sync', 'POST'),
    disconnect: () => call<ClassroomStatus>('', 'DELETE'),
};
