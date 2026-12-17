import { useState } from 'react';
import { ChevronDown, GraduationCap, RefreshCw, Unplug } from 'lucide-react';
import type { Subject } from '../../subjects/model/types';
import { subjectColor } from '../../subjects/model/colors';
import type { ClassroomCourse } from '../api/classroomApi';
import type { useClassroom } from '../model/useClassroom';
import { ActionMenu } from '../../../shared/ui/ActionMenu';
import { IntegrationCard } from '../../settings/components/IntegrationCard';

type Classroom = ReturnType<typeof useClassroom>;

export function ClassroomCard({ c, subjects }: { c: Classroom; subjects: Subject[] }) {
  const status = c.status;
  return <IntegrationCard icon={<GraduationCap size={18}/>} title="Google Classroom" description="Імпорт навчальних завдань із курсів."
    configured={status?.configured ?? true} connected={status?.connected} lastSync={status?.lastSync} errors={[c.error, status?.error]} notice={c.notice}
    details={status?.connected && <ClassroomCourses c={c} subjects={subjects}/>}>
    {status?.connected ? <>
      <button className="secondary" disabled={c.busy} onClick={() => void c.sync()}><RefreshCw size={14}/>Синхронізувати</button>
      <ActionMenu label="Інші дії з Google Classroom" disabled={c.busy} items={[
        { label: 'Оновити курси', icon: <RefreshCw size={14}/>, onClick: () => void c.refreshCourses() },
        { label: 'Відключити', icon: <Unplug size={14}/>, danger: true, onClick: () => void c.disconnect() },
      ]}/>
    </> : <button className="primary" disabled={c.busy || !status} onClick={() => void c.connect()}>Підключити</button>}
  </IntegrationCard>;
}

function CourseRow({ course, subjects, busy, onSave }: { course: ClassroomCourse; subjects: Subject[]; busy: boolean; onSave: (selected: boolean, subjectId: string | null, create: boolean) => void }) {
  const [selected, setSelected] = useState(course.selected);
  const [subject, setSubject] = useState(course.subjectId ?? '');
  const locked = !!course.subjectId && course.selected;
  const dirty = selected !== course.selected || (selected && subject !== (course.subjectId ?? ''));
  const discipline = subjects.find(item => item.id === subject);
  return <li className="classroom-course">
    <label className="switch-row classroom-course-heading">
      <span>
        <strong>{course.name}</strong>
        {course.section && <small>{course.section}</small>}
        {!course.available && <small>Недоступний у Classroom</small>}
      </span>
      <input className="switch" type="checkbox" role="switch" aria-label={`Імпортувати курс ${course.name}`} checked={selected} disabled={busy || !course.available} onChange={e => setSelected(e.target.checked)}/>
    </label>
    <div className="classroom-course-subject">
      {discipline && <span className="classroom-subject-dot" style={{ backgroundColor: subjectColor(discipline.color) }} aria-hidden="true"/>}
      <select aria-label={`Предмет для курсу ${course.name}`} title={locked ? 'Курс уже має імпортовані завдання' : undefined}
        className={discipline ? 'has-subject-color' : undefined} disabled={busy || locked || !selected} value={subject} onChange={e => setSubject(e.target.value)}>
        <option value="">Оберіть дисципліну…</option>
        <option value="__new">Нова дисципліна</option>
        {subject && subject !== '__new' && !discipline && <option value={subject}>Прив’язана дисципліна</option>}
        {subjects.map(s => <option key={s.id} value={s.id}>{s.name}</option>)}
      </select>
      <ChevronDown size={15} aria-hidden="true"/>
    </div>
    {dirty && <button className="secondary classroom-course-save" disabled={busy || (selected && !subject)}
      onClick={() => onSave(selected, subject === '__new' ? null : subject || null, subject === '__new')}>Зберегти</button>}
  </li>;
}

function ClassroomCourses({ c, subjects }: { c: Classroom; subjects: Subject[] }) {
  const status = c.status;
  if (!status?.connected) return null;
  return <section className="classroom-course-section" aria-label="Курси Google Classroom">
    <header className="settings-card-head">
      <h4>Курси ({status.courses.length})</h4>
      <button className="icon" aria-label="Оновити курси" title="Оновити курси" disabled={c.busy || !status.configured}
        onClick={() => void c.refreshCourses()}><RefreshCw size={14}/></button>
    </header>
    {status.courses.length === 0 ? <p className="settings-hint">Курсів немає</p> : <ul className="classroom-course-list">
      {status.courses.map(course => <CourseRow key={`${course.id}:${course.selected}:${course.subjectId}`} course={course} subjects={subjects} busy={c.busy}
        onSave={(selected, subjectId, create) => void c.configure(course.id, { selected, subjectId, createSubject: create })}/>)}
    </ul>}
  </section>;
}
