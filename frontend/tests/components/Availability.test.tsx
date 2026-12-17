import { describe, expect, it } from 'vitest';
import { invalidRange, nextRange, weeklyMinutes } from '../../src/features/planning/model/availability';

describe('weekly availability', () => {
  const week = [1, 2, 3, 4, 5].map(d => ({ dayOfWeek: d, start: '15:00:00', end: '21:00:00' })).concat({ dayOfWeek: 6, start: '10:00', end: '14:00' });
  it('sums the week (5 × 6 h + 4 h = 34 h)', () => expect(weeklyMinutes(week)).toBe(34 * 60));
  it('ignores ranges that end before they start', () => expect(weeklyMinutes([{ dayOfWeek: 1, start: '18:00', end: '17:00' }])).toBe(0));
  it('adds a new range after the last one, or 16–18 on a free day', () => {
    expect(nextRange(week, 1)).toEqual({ dayOfWeek: 1, start: '21:00', end: '22:00' });
    expect(nextRange(week, 7)).toEqual({ dayOfWeek: 7, start: '16:00', end: '18:00' });
  });
  it('flags an empty or reversed range', () => {
    expect(invalidRange({ dayOfWeek: 1, start: '10:00', end: '10:00' })).toBe(true);
    expect(invalidRange({ dayOfWeek: 1, start: '10:00', end: '11:00' })).toBe(false);
  });
});
