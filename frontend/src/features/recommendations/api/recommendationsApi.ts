import { request } from '../../../shared/api/http';
export interface Criterion { id: string; label: string; value: number; weight: number }
export interface Recommendation { taskId: string; title: string; score: number; current: boolean; reasons: string[]; criteria: Criterion[] }
export interface RecommendationReport { at: string; windowMinutes: number; outsideStudyHours: boolean; items: Recommendation[]; weights: Criterion[]; message: string | null }
export const recommendationsApi = { now: () => request<RecommendationReport>('/recommendations/now') };
