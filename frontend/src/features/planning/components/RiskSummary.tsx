import { AlertTriangle, ChevronDown } from 'lucide-react';
import type { ReactNode } from 'react';
import type { Subject } from '../../subjects/model/types';
import type { Task } from '../../tasks/model/types';
import type { PlanningIssue, TaskCushion } from '../model/types';

type Kind = 'overdue' | 'late' | 'tight';
export interface Risk { taskId: string; title: string; kind: Kind }

const labels: Record<Kind, string> = { overdue: 'прострочено', late: 'не встигаєте', tight: 'мало часу' };
const order: Kind[] = ['overdue', 'late', 'tight'];

export function collectRisks(issues: PlanningIssue[], cushions: TaskCushion[]): Risk[] {
  const byTask = new Map<string, Risk>();
  const put = (risk: Risk) => {
    const known = byTask.get(risk.taskId);
    if (!known || order.indexOf(risk.kind) < order.indexOf(known.kind)) byTask.set(risk.taskId, risk);
  };
  for (const i of issues) put({ taskId: i.taskId, title: i.title, kind: i.reason.startsWith('Дедлайн минув') ? 'overdue' : 'late' });
  for (const c of cushions) if (c.level !== 'OK') put({ taskId: c.taskId, title: c.title, kind: c.level === 'LATE' ? 'late' : 'tight' });
  return [...byTask.values()].sort((a, b) => order.indexOf(a.kind) - order.indexOf(b.kind));
}

function summary(risks: Risk[]): string {
  const count = (kind: Kind) => risks.filter(r => r.kind === kind).length;
  return [
    count('overdue') && `${count('overdue')} прострочено`,
    count('late') && `${count('late')} не встигаєте`,
    count('tight') && `${count('tight')} мало часу`,
  ].filter(Boolean).join(' · ');
}

export function RiskSummary({ issues, cushions, tasks = [], subjects = [], action }: {
  issues: PlanningIssue[];
  cushions: TaskCushion[];
  tasks?: Pick<Task, 'id' | 'subjectId'>[];
  subjects?: Pick<Subject, 'id' | 'name'>[];
  action?: ReactNode;
}) {
  const risks = collectRisks(issues, cushions);
  if (!risks.length) return null;
  const subjectIds = new Map(tasks.map(task => [task.id, task.subjectId]));
  const subjectNames = new Map(subjects.map(subject => [subject.id, subject.name]));
  return <div className="risk-card">
    <details className="risk-summary">
      <summary>
        <AlertTriangle size={18} aria-hidden="true"/>
        <div><strong>Потребують уваги</strong><p>{summary(risks)}</p></div>
        <ChevronDown className="risk-chevron" size={17} aria-hidden="true"/>
      </summary>
      <ul>{risks.map(r => {
        const subjectId = subjectIds.get(r.taskId);
        const subject = subjectId ? subjectNames.get(subjectId) : undefined;
        return <li key={r.taskId} className={`risk-${r.kind}`}>
          <div className="risk-task"><span>{r.title}</span>{subject && <small>{subject}</small>}</div>
          <em>{labels[r.kind]}</em>
        </li>;
      })}</ul>
    </details>
    {action}
  </div>;
}
