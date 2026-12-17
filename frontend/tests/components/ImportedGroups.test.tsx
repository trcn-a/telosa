import { describe, expect, it } from 'vitest';
import { eventsWord, groupImported } from '../../src/features/planning/model/importedGroups';
import type { ScheduleBlock } from '../../src/features/planning/model/types';

const ev = (title: string, start: string): ScheduleBlock => ({ id: title + start, taskId: null, title, start, end: start, source: 'EXTERNAL' });

describe('imported calendar groups', () => {
  it('groups repeats by title, most frequent first, with date range', () => {
    const groups = groupImported([ev('Англійська', '2026-11-11T10:00'), ev('Лекція', '2026-11-03T08:30'), ev('Англійська', '2026-11-04T10:00'), ev('Англійська', '2026-11-18T10:00')]);
    expect(groups).toEqual([
      { title: 'Англійська', count: 3, first: '2026-11-04T10:00', last: '2026-11-18T10:00' },
      { title: 'Лекція', count: 1, first: '2026-11-03T08:30', last: '2026-11-03T08:30' },
    ]);
  });
  it('declines the word for events', () => {
    expect([1, 3, 5, 11, 22, 70].map(n => `${n} ${eventsWord(n)}`)).toEqual(['1 подія', '3 події', '5 подій', '11 подій', '22 події', '70 подій']);
  });
});
