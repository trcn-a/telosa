import { useEffect, useState } from 'react';
import { ChevronLeft, ChevronRight, Clock, Play, Sparkles, Square } from 'lucide-react';
import { TimerClock } from '../../tasks/components/TimerClock';
import { recommendationsApi, type Recommendation } from '../api/recommendationsApi';
import type { Task } from '../../tasks/model/types';
import type { Subject } from '../../subjects/model/types';
import { subjectColor } from '../../subjects/model/colors';

interface Props { revision: string; tasks: Task[]; subjects: Subject[]; busy: boolean; onEdit: (task: Task) => void; onTimer: (task: Task) => void }

export function shortReason(reasons: string[]): string {
  return reasons.find(r => /^(Прострочено|Дедлайн сьогодні|До дедлайну)/.test(r)) ?? reasons.find(r => r !== 'Дедлайну немає' && !r.startsWith('Заплановане заняття')) ?? '';
}

function sessionTime(reasons: string[]): string {
  return reasons.find(r => r.startsWith('Заплановане заняття'))?.split(': ')[1] ?? '';
}

function sessionMinutes(time: string): number {
  const [a, b] = time.split('–').map(t => { const [h, m] = t.split(':').map(Number); return h * 60 + m; });
  return Number.isFinite(a) && Number.isFinite(b) ? b - a : 0;
}

let cached: Recommendation[] | null = null;

export function NextUp({ revision, tasks, subjects, busy, onEdit, onTimer }: Props) {
  const [items, setItems] = useState<Recommendation[] | null>(cached);
  const [index, setIndex] = useState(0);
  useEffect(() => {
    let active = true;
    const load = () => recommendationsApi.now().then(r => { cached = r.items; if (active) setItems(r.items); }).catch(() => { if (active) setItems(i => i ?? []); });
    void load(); const timer = setInterval(() => void load(), 60000);
    return () => { active = false; clearInterval(timer); };
  }, [revision]);
  if (!items) return <div className="insight-banner next-up card-placeholder" aria-hidden="true"/>;
  const rows = items.flatMap(item => { const task = tasks.find(t => t.id === item.taskId); return task && task.status !== 'DONE' ? [{ item, task }] : []; });
  const current = rows.find(r => r.item.current);
  const list = current ? [current] : rows.slice(0, 3);
  if (!list.length) return null;
  const { item, task } = list[Math.min(index, list.length - 1)];
  const go = (step: number) => setIndex(i => (i + step + list.length) % list.length);
  const time = current ? sessionTime(item.reasons) : '';
  const minutes = time ? sessionMinutes(time) : 0;
  const subject = subjects.find(s => s.id === task.subjectId);
  const label = current ? `Поточна навчальна сесія${time ? ` · ${time}` : ''}` : `Можна взятися${shortReason(item.reasons) ? ` · ${shortReason(item.reasons)}` : ''}`;
  return <section className={`insight-banner next-up${current ? ' current' : ''}`} aria-label={current ? 'Поточна навчальна сесія' : 'Можна виконати'}
    style={subject ? { borderLeftColor: subjectColor(subject.color) } : undefined}>
    {current ? <Clock size={18} aria-hidden="true"/> : <Sparkles size={18} aria-hidden="true"/>}
    <div aria-live="polite">
      <small>{label}</small>
      <button className="next-up-title" disabled={busy} onClick={() => onEdit(task)}>{item.title}</button>
      <small>{[subject?.name, minutes > 0 ? `${minutes} хв за планом` : ''].filter(Boolean).join(' · ')}</small>
    </div>
    {task.timerStartedAt
      ? <div className="next-up-timer">
          <span className="next-up-clock" title="Таймер працює"><TimerClock since={task.timerStartedAt}/></span>
          <button className="icon" aria-label="Зупинити таймер" title="Зупинити" disabled={busy} onClick={() => onTimer(task)}><Square size={12} fill="currentColor"/></button>
        </div>
      : <button className="primary next-up-start" disabled={busy} onClick={() => onTimer(task)}><Play size={14}/>Почати</button>}
    {list.length > 1 && <nav aria-label="Гортати рекомендації">
      <button className="icon" aria-label="Попередня" onClick={() => go(-1)}><ChevronLeft size={17}/></button>
      <span>{Math.min(index, list.length - 1) + 1} / {list.length}</span>
      <button className="icon" aria-label="Наступна" onClick={() => go(1)}><ChevronRight size={17}/></button>
    </nav>}
  </section>;
}

export function resetNextUpCache() { cached = null; }
