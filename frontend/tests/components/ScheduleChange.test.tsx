import { describe, expect, it } from 'vitest';
import { scheduleChange } from '../../src/features/planning/model/scheduleChange';
import type { ScheduleBlock } from '../../src/features/planning/model/types';

const block = (id: string, taskId: string, start: string, end: string): ScheduleBlock => ({ id, taskId, title: 't', start, end, source: 'AUTO' });

describe('scheduleChange', () => {
  const a = block('1', 'x', '2026-12-03T17:00', '2026-12-03T18:00');
  const b = block('2', 'y', '2026-12-04T17:00', '2026-12-04T18:00');
  it('reports an up-to-date schedule even when ids are regenerated', () => {
    expect(scheduleChange([a, b], [{ ...a, id: '9' }, { ...b, id: '8' }])).toBe('Графік уже актуальний — змін немає');
  });
  it('counts a moved session once', () => {
    expect(scheduleChange([a, b], [a, { ...b, start: '2026-12-05T17:00', end: '2026-12-05T18:00' }])).toBe('Графік оновлено: змінено 1 заняття');
  });
  it('uses the right plural form', () => {
    const many = Array.from({ length: 5 }, (_, i) => block(String(i), 'z', `2026-12-1${i}T10:00`, `2026-12-1${i}T11:00`));
    expect(scheduleChange([], many)).toBe('Графік оновлено: змінено 5 занять');
  });
});
