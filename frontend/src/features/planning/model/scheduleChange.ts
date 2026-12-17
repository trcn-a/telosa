import type { ScheduleBlock } from './types';

const lessons = (n: number) => n % 10 >= 1 && n % 10 <= 4 && (n % 100 < 11 || n % 100 > 14) ? 'заняття' : 'занять';
export function scheduleChange(before: ScheduleBlock[], after: ScheduleBlock[]): string {
  const key = (b: ScheduleBlock) => `${b.taskId}|${b.start}|${b.end}`;
  const planned = (list: ScheduleBlock[]) => list.filter(b => b.source !== 'RUNNING' && b.source !== 'COMPLETED').map(key);
  const old = new Set(planned(before)), next = new Set(planned(after));
  const changed = Math.max([...next].filter(k => !old.has(k)).length, [...old].filter(k => !next.has(k)).length);
  return changed ? `Графік оновлено: змінено ${changed} ${lessons(changed)}` : 'Графік уже актуальний — змін немає';
}
