import { useState } from 'react';
import { ActionMenu } from '../../../shared/ui/ActionMenu';
import { AlertTriangle, Archive, CalendarDays, CheckCircle2, ChevronDown, Circle, CircleDot, Clock, Pencil, Plus, RotateCcw, Trophy } from 'lucide-react';
import { formatMinutes } from '../../../shared/lib/duration';
import { dateLabel, today } from '../../../shared/lib/date';
import type { Subject } from '../../subjects/model/types';
import { subjectColor } from '../../subjects/model/colors';
import type { Task } from '../../tasks/model/types';
import { useGoals } from '../model/useGoals';
import { filterGoals, type GoalTab } from '../model/goalOrder';
import { GoalFormDialog } from './GoalFormDialog';
import type { Goal } from '../model/types';
import type { CSSProperties } from 'react';

interface Props { subjects: Subject[]; tasks: Task[]; revision: string; onChanged: () => void; onEditTask: (task: Task) => void }

const longDate = (value: string) => new Intl.DateTimeFormat('uk-UA', { day: 'numeric', month: 'long' }).format(new Date(value + 'T12:00:00'));
const daysUntil = (value: string) => Math.round((new Date(value + 'T12:00:00').getTime() - new Date(today() + 'T12:00:00').getTime()) / 86400000);
const tasksWord = (n: number) => n % 10 === 1 && n % 100 !== 11 ? 'завдання' : 'завдань';

function GoalCard({ goal, subject, tasks, busy, expanded, actions, onEditTask }: {
  goal: Goal; subject?: Subject; tasks: Task[]; busy: boolean; expanded: boolean; onEditTask: (task: Task) => void;
  actions: { edit: () => void; archive: () => void; reopen: () => void; align: (mode: 'TASKS_TO_GOAL' | 'GOAL_TO_TASKS') => void };
}) {
  const color = subject ? subjectColor(subject.color) : 'var(--text-3)';
  const days = goal.dueDate ? daysUntil(goal.dueDate) : null;
  const dueClass = goal.achieved || days === null ? '' : days < 0 ? ' overdue' : days <= 3 ? ' soon' : '';
  const dueText = goal.dueDate ? (days !== null && days < 0 && !goal.achieved ? `Прострочено: ${longDate(goal.dueDate)}` : `До ${longDate(goal.dueDate)}`) : 'Без дедлайну';
  return <article className={`goal-card${goal.achieved ? ' achieved' : ''}`} style={{ '--goal-color': goal.achieved ? 'var(--ok)' : color } as CSSProperties}>
    <header className="goal-heading">
      <div>
        <h3>{goal.title}</h3>
        <p className="goal-meta">
          <span className="goal-subject"><i style={{ background: color }}/>{subject?.name}</span>
          {goal.achieved ? <span className="goal-due done"><Trophy size={13}/>Ціль досягнуто</span>
            : <span className={`goal-due${dueClass}`}><CalendarDays size={13}/>{dueText}</span>}
        </p>
      </div>
      <ActionMenu label={`Дії з ціллю: ${goal.title}`} disabled={busy} items={[
        { label: 'Редагувати', icon: <Pencil size={14}/>, onClick: actions.edit },
        goal.archived ? { label: 'Відновити', icon: <RotateCcw size={14}/>, onClick: actions.reopen } : { label: 'В архів', icon: <Archive size={14}/>, onClick: actions.archive },
      ]}/>
    </header>
    {goal.description && <p className="goal-description">{goal.description}</p>}
    <div className="goal-progress">
      <div className="goal-progress-label">
        <span>{goal.totalTasks === 0 ? 'Додайте завдання до цілі' : `Виконано ${goal.doneTasks} з ${goal.totalTasks} ${tasksWord(goal.totalTasks)}`}</span>
        <strong>{goal.progressPercent}%</strong>
      </div>
      <div className="goal-bar" role="progressbar" aria-label={`Прогрес цілі: ${goal.title}`} aria-valuemin={0} aria-valuemax={100} aria-valuenow={goal.progressPercent}>
        <span style={{ width: `${goal.progressPercent}%` }}/>
      </div>
    </div>
    {!goal.achieved && goal.unallocatedMinutes > 0 && <p className="goal-note" role="status"><Clock size={14} aria-hidden="true"/>Не вистачає {formatMinutes(goal.unallocatedMinutes)} у розкладі</p>}
    {goal.conflicts.length > 0 && <div className="goal-note goal-conflicts" role="alert">
      <p><AlertTriangle size={14} aria-hidden="true"/>Дедлайни завдань пізніші за дату цілі{goal.dueDate ? ` (${dateLabel(goal.dueDate)})` : ''}:</p>
      <ul>{goal.conflicts.map(c => <li key={c.taskId}>{c.title}: {dateLabel(c.taskDueDate)}{c.imported ? ' (з Classroom, дату змінює лише джерело)' : ''}</li>)}</ul>
      <div className="goal-note-actions">
        <button className="secondary" disabled={busy} onClick={() => actions.align('TASKS_TO_GOAL')}>Підтягнути завдання</button>
        <button className="secondary" disabled={busy} onClick={() => actions.align('GOAL_TO_TASKS')}>Перенести ціль</button>
      </div>
    </div>}
    {tasks.length > 0 && <details className="goal-tasks" open={expanded}>
      <summary>Пов’язані завдання ({tasks.length})<ChevronDown size={15} aria-hidden="true"/></summary>
      <ul>{tasks.map(t => <li key={t.id} className={t.status === 'DONE' ? 'done' : undefined}>
        {t.status === 'DONE' ? <CheckCircle2 size={15} aria-label="Виконано"/> : t.status === 'IN_PROGRESS' ? <CircleDot size={15} aria-label="У роботі"/> : <Circle size={15} aria-label="Не розпочато"/>}
        <button className="text-button" onClick={() => onEditTask(t)}>{t.title}</button>
        {t.source === 'CLASSROOM' && <span className="badge-classroom">Classroom</span>}
      </li>)}</ul>
    </details>}
  </article>;
}

export function GoalsPage({ subjects, tasks, revision, onChanged, onEditTask }: Props) {
  const g = useGoals(revision, onChanged);
  const [tab, setTab] = useState<GoalTab>('all');
  const current = g.goals.filter(goal => !goal.archived);
  const counts = { all: current.length, active: current.filter(x => !x.achieved).length, achieved: current.filter(x => x.achieved).length, archived: g.goals.length - current.length };
  const visible = filterGoals(g.goals, tab);
  const open = () => g.setEditor({ subjectId: subjects[0]?.id ?? '', input: { title: '', description: '', dueDate: null } });
  const edit = (goal: Goal) => g.setEditor({ id: goal.id, subjectId: goal.subjectId, input: { title: goal.title, description: goal.description, dueDate: goal.dueDate } });
  const tabs: [GoalTab, string][] = [['all', 'Усі'], ['active', 'Активні'], ['achieved', 'Досягнуті'], ['archived', 'Архів']];
  const empty = tab === 'archived' ? 'В архіві немає цілей.' : subjects.length === 0 ? 'Спершу створіть дисципліну.' : tab === 'achieved' ? 'Досягнутих цілей поки немає.' : 'Цілей поки немає.';
  return <section className="goals-page" aria-label="Навчальні цілі">
    <header className="goals-header">
      <div className="goals-tabs" role="tablist" aria-label="Фільтр цілей">
        {tabs.map(([id, label]) => <button key={id} role="tab" aria-selected={tab === id} onClick={() => setTab(id)}>{label}{!g.loading && <span>{counts[id]}</span>}</button>)}
      </div>
      <button className="primary" disabled={subjects.length === 0 || g.busy} onClick={open}><Plus size={16}/>Нова ціль</button>
    </header>
    {g.error && !g.editor && <p className="error" role="alert">{g.error}</p>}
    {g.loading ? <div className="empty">Завантаження…</div> : visible.length === 0 ? <div className="empty">{empty}</div>
      : <div className="goals-grid">{visible.map((goal, i) => <GoalCard key={goal.id} goal={goal} busy={g.busy}
          subject={subjects.find(s => s.id === goal.subjectId)} expanded={i === 0 && !goal.achieved}
          tasks={tasks.filter(t => t.goalId === goal.id && !t.parentTaskId)} onEditTask={onEditTask}
          actions={{ edit: () => edit(goal), archive: () => g.archive(goal.id), reopen: () => g.reopen(goal.id), align: mode => g.align(goal.id, mode) }}/>)}
        </div>}
    {g.editor && <GoalFormDialog editor={g.editor} setEditor={g.setEditor} subjects={subjects} busy={g.busy} error={g.error} onSave={g.save} onClose={() => g.setEditor(null)}/>}
  </section>;
}
