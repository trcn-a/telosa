import { RiskSummary } from '../../planning/components/RiskSummary';
import { usePlanning } from '../../planning/model/usePlanning';
import { WeekSchedule } from './WeekSchedule';
import { NextUp } from '../../recommendations/components/NextUp';
import type { Subject } from '../../subjects/model/types';
import { subjectColor } from '../../subjects/model/colors';
import { useEffect, useState } from 'react';
import { ChevronLeft, ChevronRight, Plus, RefreshCw, Settings, ZoomIn, ZoomOut } from 'lucide-react';
import { scheduleChange } from '../../planning/model/scheduleChange';
import type { TaskActions } from '../../tasks/model/types';
import type { Task } from '../../tasks/model/types';
import { statuses } from '../../tasks/model/constants';
import { groupTasksByDate, monthDays, shiftMonth, weekDates, localDateKey } from '../model/calendar';
import { today } from '../../../shared/lib/date';

interface Props {
  subjects: Subject[];
  tasks: Task[];
  loading: boolean;
  busy: boolean;
  actions: TaskActions;
  onSettings: () => void;
  onMoved: () => void;
  onCreate: (date?: string, time?: string) => void;
}

const hourScales = [32, 44, 56, 72, 96, 128];
const scaleKey = 'telosa.calendar.hourHeight';
const savedScale = () => { const v = Number(localStorage.getItem(scaleKey)); return hourScales.includes(v) ? v : 56; };

const weekdays = ['Пн', 'Вт', 'Ср', 'Чт', 'Пт', 'Сб', 'Нд'];
const shortDate = (date: string) => new Intl.DateTimeFormat('uk-UA', { day: 'numeric', month: 'short' }).format(new Date(date + 'T12:00:00'));
const monthTitle = (date: string) => { const t = new Intl.DateTimeFormat('uk-UA', { month: 'long', year: 'numeric' }).format(new Date(date + 'T12:00:00')).replace(' р.', ''); return t[0].toUpperCase() + t.slice(1); };
const dayTitle = (date: string) => { const t = new Intl.DateTimeFormat('uk-UA', { weekday: 'long', day: 'numeric', month: 'long' }).format(new Date(date + 'T12:00:00')); return t[0].toUpperCase() + t.slice(1); };
const fullDate = (date: string) => new Intl.DateTimeFormat('uk-UA', {
  day: 'numeric', month: 'long', year: 'numeric',
}).format(new Date(date + 'T12:00:00'));

export function TaskCalendar({ subjects, tasks, loading, busy, actions, onCreate, onSettings, onMoved }: Props) {
  const planning = usePlanning(JSON.stringify(tasks));
  const [month, setMonth] = useState(() => {
    const date = new Date(today() + 'T12:00:00');
    return { year: date.getFullYear(), month: date.getMonth() };
  });
  const [selectedDate, setSelectedDate] = useState(today);
  const [view, setView] = useState<'month' | 'week' | 'day'>('week');
  const [hourHeight, setHourHeight] = useState(savedScale);
  const scaleIndex = hourScales.indexOf(hourHeight);
  const zoom = (step: number) => {
    const next = hourScales[Math.max(0, Math.min(hourScales.length - 1, scaleIndex + step))];
    setHourHeight(next); localStorage.setItem(scaleKey, String(next));
  };
  const week = weekDates(selectedDate);
  const days = monthDays(month.year, month.month);
  const { byDate: calendarDates } = groupTasksByDate(tasks);
  const monthLabel = new Intl.DateTimeFormat('uk-UA', { month: 'long', year: 'numeric' })
    .format(new Date(month.year, month.month, 1, 12));
  const todayKey = today();
  const dueTasks = tasks.filter(task => task.dueDate === selectedDate);
  const deadlineHeading = selectedDate === todayKey ? 'Дедлайн сьогодні' : `Дедлайн: ${fullDate(selectedDate)}`;

  function navigate(offset: number) {
    if (view !== 'month') {
      const nextDate = new Date(selectedDate + 'T12:00:00');
      nextDate.setDate(nextDate.getDate() + offset * (view === 'day' ? 1 : 7));
      setSelectedDate(localDateKey(nextDate));
      setMonth({ year: nextDate.getFullYear(), month: nextDate.getMonth() });
      return;
    }
    const next = shiftMonth(month.year, month.month, offset);
    setMonth(next);
    setSelectedDate(`${next.year}-${String(next.month + 1).padStart(2, '0')}-01`);
  }

  function goToToday() {
    const currentDay = today();
    const now = new Date(currentDay + 'T12:00:00');
    setMonth({ year: now.getFullYear(), month: now.getMonth() });
    setSelectedDate(currentDay);
  }

  const [notice, setNotice] = useState('');
  useEffect(() => { if (!notice) return; const t = setTimeout(() => setNotice(''), 6000); return () => clearTimeout(t); }, [notice]);
  const hasSessions = !planning.state || planning.state.sessions.length > 0;
  async function refreshSchedule() {
    const before = planning.state?.sessions ?? [];
    const after = await planning.actions.generate();
    if (after) setNotice(scheduleChange(before, after.sessions));
  }
  const generate = <button className={hasSessions ? 'secondary' : 'primary'} disabled={planning.busy || !planning.state}
    title="Перерахувати заняття з урахуванням дедлайнів і вільного часу" onClick={() => void refreshSchedule()}>
    <RefreshCw size={15} className={planning.busy ? 'spin' : undefined}/>{planning.busy ? 'Оновлюємо…' : hasSessions ? 'Оновити графік' : 'Сформувати розклад'}
  </button>;
  const heading = view === 'month' ? monthTitle(`${month.year}-${String(month.month + 1).padStart(2, '0')}-01`)
    : view === 'day' ? dayTitle(selectedDate)
    : `${shortDate(week[0])} – ${shortDate(week[6])}`;

  return <>
  <div className="calendar-top">
    <NextUp revision={JSON.stringify(tasks)} tasks={tasks} subjects={subjects} busy={busy} onEdit={actions.onEdit} onTimer={actions.onTimer}/>
    {planning.state ? <RiskSummary issues={planning.state.issues} cushions={planning.state.cushions ?? []} tasks={tasks} subjects={subjects}/>
      : <div className="risk-card card-placeholder" aria-hidden="true"/>}
  </div>
  <section className="tasks-panel calendar-panel" aria-label="Календар">
    <header className="calendar-head">
      <div className="calendar-head-row">
        <h2 aria-live="polite">{heading}</h2>
        <div className="calendar-head-actions">
          {generate}
          <button className="primary" disabled={busy || loading || !subjects.length} onClick={() => onCreate(selectedDate)}><Plus size={16}/>Нове завдання</button>
        </div>
      </div>
      <div className="calendar-head-row calendar-head-bar">
        <div className="calendar-navigation">
          <button className="icon" aria-label={view === 'month' ? 'Попередній місяць' : view === 'day' ? 'Попередній день' : 'Попередній тиждень'} onClick={() => navigate(-1)}><ChevronLeft size={17}/></button>
          <button className="icon" aria-label={view === 'month' ? 'Наступний місяць' : view === 'day' ? 'Наступний день' : 'Наступний тиждень'} onClick={() => navigate(1)}><ChevronRight size={17}/></button>
          <button className="secondary" onClick={goToToday}>Сьогодні</button>
        </div>
        <div className="calendar-controls">
          <div className="task-view-switch calendar-mode" role="group" aria-label="Період календаря">
            <button aria-pressed={view === 'month'} onClick={() => { const date = new Date(selectedDate + 'T12:00:00'); setMonth({ year: date.getFullYear(), month: date.getMonth() }); setView('month'); }}>Місяць</button>
            <button aria-pressed={view === 'week'} onClick={() => setView('week')}>Тиждень</button>
            <button aria-pressed={view === 'day'} onClick={() => setView('day')}>День</button>
          </div>
          {view !== 'month' && <div className="calendar-zoom" role="group" aria-label="Масштаб годин">
            <button className="icon" aria-label="Зменшити масштаб" title="Зменшити" disabled={scaleIndex <= 0} onClick={() => zoom(-1)}><ZoomOut size={16}/></button>
            <button className="icon" aria-label="Збільшити масштаб" title="Збільшити" disabled={scaleIndex >= hourScales.length - 1} onClick={() => zoom(1)}><ZoomIn size={16}/></button>
          </div>}
          <button className="icon" title="Налаштування планування" aria-label="Налаштування планування" onClick={onSettings}><Settings size={16}/></button>
        </div>
      </div>
      {planning.error && <p className="error" role="alert">{planning.error}</p>}
      {notice && <p role="status" className="planning-hint">{notice}</p>}
      {planning.state && !planning.state.settings.availability.length && <p className="planning-hint">Задайте доступний час у профілі</p>}
    </header>
    {loading ? <div className="empty" role="status">Завантажуємо календар…</div> : <>
      {view !== 'month' ? <div className={view === 'day' ? 'calendar-day-layout' : undefined}>
        <WeekSchedule hourHeight={hourHeight} onMove={async (block,start)=>{if(await planning.actions.moveSession(block.id,start,block.source==='MANUAL'))onMoved();}} dayView={view === 'day'} planning={planning.state} date={selectedDate} tasks={tasks} subjects={subjects} busy={busy || planning.busy} onSelect={setSelectedDate} onEdit={actions.onEdit} onCreate={onCreate}/>
        {view === 'day' && <aside className="day-deadlines" aria-label={deadlineHeading}>
          <h3>{deadlineHeading} <span>{dueTasks.length}</span></h3>
          {dueTasks.length ? <ul>{dueTasks.map(task => {
            const subject = subjects.find(item => item.id === task.subjectId);
            return <li key={task.id}><button className={`day-deadline-task${task.status === 'DONE' ? ' is-done' : ''}`} disabled={busy} onClick={() => actions.onEdit(task)} aria-label={`Редагувати: ${task.title}`} style={{borderLeftColor:subjectColor(subject?.color ?? '')}}>
              <small>{subject?.name}{task.parentTaskId ? ' · Підзавдання' : ''}</small>
              <strong>{task.title}</strong>
              <span className={`status ${task.status.toLowerCase()}`}>{statuses[task.status]}</span>
            </button></li>;
          })}</ul> : <p className="calendar-empty">На цей день дедлайнів немає.</p>}
        </aside>}
      </div> : <>
      <div className="calendar-weekdays" aria-hidden="true">{weekdays.map(day => <span key={day}>{day}</span>)}</div>
      <div className="calendar-grid" aria-label={monthLabel}>
        {days.map(day => {
          const items = calendarDates[day.date] ?? [];
          return <div key={day.date} className={`calendar-cell${day.inMonth ? '' : ' outside-month'}${day.date === selectedDate ? ' selected-day' : ''}`}>
            <button className={`calendar-date${day.date === todayKey ? ' is-today' : ''}`}
              aria-label={`${fullDate(day.date)}. Завдань: ${items.length}`}
              aria-pressed={day.date === selectedDate} aria-current={day.date === todayKey ? 'date' : undefined}
              onClick={() => { setSelectedDate(day.date); setView('day'); }}>{day.day}</button>
            <div className="calendar-events">{items.slice(0, 2).map(task => <button key={task.id}
              className={`calendar-event ${task.status.toLowerCase()}${task.status !== 'DONE' && day.date < todayKey ? ' late' : ''}`}
              disabled={busy} onClick={() => actions.onEdit(task)}
              style={{ borderLeft: `3px solid ${subjectColor(subjects.find(subject => subject.id === task.subjectId)?.color ?? '')}` }}
              title={`${subjects.find(subject => subject.id === task.subjectId)?.name}: ${task.title} — ${statuses[task.status]}`}
              aria-label={`Редагувати: ${task.title}, ${fullDate(day.date)}`}>
                <small style={{ display: 'block' }}>{subjects.find(subject => subject.id === task.subjectId)?.name}</small>
                {task.parentTaskId && <span aria-hidden="true">↳ </span>}{task.title}
            </button>)}</div>
            {items.length > 2 && <button className="calendar-more" onClick={() => { setSelectedDate(day.date); setView('day'); }}>Ще {items.length - 2}</button>}
            {items.length > 0 && <span className="calendar-mobile-count" aria-hidden="true">{items.length}</span>}
          </div>;
        })}
      </div>
      </>}
    </>}
  </section>
  </>;
}
