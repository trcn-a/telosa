import type { ScheduleBlock } from './types';

export interface ImportedGroup { title: string; count: number; first: string; last: string }

export function groupImported(events: ScheduleBlock[]): ImportedGroup[] {
  const groups = new Map<string, ImportedGroup>();
  for (const e of events) {
    const g = groups.get(e.title);
    if (!g) groups.set(e.title, { title: e.title, count: 1, first: e.start, last: e.start });
    else { g.count++; if (e.start < g.first) g.first = e.start; if (e.start > g.last) g.last = e.start; }
  }
  return [...groups.values()].sort((a, b) => b.count - a.count || a.title.localeCompare(b.title, 'uk'));
}

export const eventsWord = (n: number) => n % 10 === 1 && n % 100 !== 11 ? 'подія' : n % 10 >= 2 && n % 10 <= 4 && (n % 100 < 12 || n % 100 > 14) ? 'події' : 'подій';
export const lessonsWord = (n: number) => n % 10 >= 1 && n % 10 <= 4 && (n % 100 < 11 || n % 100 > 14) ? 'заняття' : 'занять';
