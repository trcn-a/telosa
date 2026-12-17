import type { Availability } from './types';

const toMinutes = (time: string) => { const [h, m] = time.slice(0, 5).split(':').map(Number); return h * 60 + m; };
const toTime = (minutes: number) => `${String(Math.floor(minutes / 60)).padStart(2, '0')}:${String(minutes % 60).padStart(2, '0')}`;

export function weeklyMinutes(availability: Availability[]): number {
  return availability.reduce((sum, a) => sum + Math.max(0, toMinutes(a.end) - toMinutes(a.start)), 0);
}

export function nextRange(availability: Availability[], day: number): Availability {
  const last = availability.filter(a => a.dayOfWeek === day).map(a => toMinutes(a.end)).sort((a, b) => b - a)[0];
  if (last === undefined) return { dayOfWeek: day, start: '16:00', end: '18:00' };
  const start = Math.min(last, 22 * 60);
  return { dayOfWeek: day, start: toTime(start), end: toTime(Math.min(start + 60, 23 * 60 + 59)) };
}

export const invalidRange = (a: Availability) => toMinutes(a.end) <= toMinutes(a.start);
