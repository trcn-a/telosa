import { useState } from 'react';
import { Check, Clock3, CalendarCheck, Flame } from 'lucide-react';
import type { ReactNode } from 'react';
import { useAnalytics } from '../model/useAnalytics';
import { shiftDate } from '../model/series';
import { ActivityChart, StackedBar, WeekdayChart } from './charts';
import { formatMinutes } from '../../../shared/lib/duration';
import { today } from '../../../shared/lib/date';
import { subjectColor } from '../../subjects/model/colors';
import { InsightsPanel } from './InsightsPanel';

const presets = [{ days: 7, label: '7 днів' }, { days: 30, label: '30 днів' }, { days: 90, label: '90 днів' }];
const percent = (value: number | null) => value === null ? '—' : `${value}%`;

function Card({ icon, title, value }: { icon: ReactNode; title: string; value: string }) {
    return <article className="analytics-card"><span className="analytics-icon" aria-hidden="true">{icon}</span><div><span>{title}</span><strong>{value}</strong></div></article>;
}

export function AnalyticsPage({ revision }: { revision: string }) {
    const [days, setDays] = useState<number | null>(30);
    const [from, setFrom] = useState(() => shiftDate(today(), -29));
    const [to, setTo] = useState(today);
    const { data, loading, error } = useAnalytics(from, to, revision);
    const choose = (count: number) => { setDays(count); setTo(today()); setFrom(shiftDate(today(), -(count - 1))); };
    const maxSubject = Math.max(1, ...(data?.subjects ?? []).map(s => s.actualMinutes));
    return <section className="analytics" aria-label="Аналітика навчальної діяльності">
        <InsightsPanel revision={revision}/>
        <div className="analytics-heading">
            <div className="analytics-period">
                <div className="segmented" role="group" aria-label="Період">
                    {presets.map(p => <button key={p.days} className={days === p.days ? 'active' : ''} onClick={() => choose(p.days)}>{p.label}</button>)}
                </div>
                <label>З<input type="date" value={from} max={to} onChange={e => { setDays(null); setFrom(e.target.value); }}/></label>
                <label>По<input type="date" value={to} min={from} onChange={e => { setDays(null); setTo(e.target.value); }}/></label>
            </div>
        </div>
        {error && <div className="error" role="alert">{error}</div>}
        {!data && loading && <div className="empty" role="status">Завантаження…</div>}
        {data && <div className={loading ? 'analytics-body stale' : 'analytics-body'}>
            <div className="analytics-cards">
                <Card icon={<Check size={20}/>} title="Виконано завдань" value={String(data.summary.completedTasks)}/>
                <Card icon={<Clock3 size={20}/>} title="Витрачено часу" value={formatMinutes(data.summary.actualMinutes)}/>
                <Card icon={<CalendarCheck size={20}/>} title="Дедлайни вчасно" value={percent(data.deadlines.onTimePercent)}/>
                <Card icon={<Flame size={20}/>} title="Активні дні" value={`${data.summary.activeDays} / ${data.summary.periodDays}`}/>
            </div>
            <section className="analytics-panel wide"><h3>Активність</h3>
                <ActivityChart days={data.days}/>
                <ul className="legend"><li><i className="bar-actual"/>Фактично витрачено</li><li><i className="bar-plan"/>Заплановано</li></ul>
                {data.summary.actualMinutes === 0 && data.plan.plannedMinutes === 0 && <p className="analytics-empty">Сесій за цей період немає</p>}
            </section>

            <div className="analytics-grid">
                <section className="analytics-panel analytics-plan"><h3>План</h3>
                    <StackedBar empty="Сесій немає" segments={[
                        { label: 'Виконано', value: data.plan.fulfilledMinutes, className: 'seg-done' },
                        { label: 'Пропущено', value: data.plan.missedMinutes, className: 'seg-missed' },
                        { label: 'Попереду', value: data.plan.futureMinutes, className: 'seg-future' }]} formatValue={formatMinutes}/>
                </section>
                <section className="analytics-panel"><h3>Дедлайни</h3>
                    <StackedBar empty="Дедлайнів немає" segments={[
                        { label: 'Вчасно', value: data.deadlines.onTime, className: 'seg-done' },
                        { label: 'Із запізненням', value: data.deadlines.late, className: 'seg-late' },
                        { label: 'Прострочено', value: data.deadlines.overdueOpen, className: 'seg-missed' },
                        { label: 'Попереду', value: data.deadlines.upcoming, className: 'seg-future' }]}/>
                </section>
                <section className="analytics-panel"><h3>За предметами</h3>
                    {data.subjects.length === 0 ? <p className="analytics-empty">Предметів ще немає.</p> : <ul className="subject-bars">
                        {data.subjects.map(s => <li key={s.id}>
                            <div><span><i style={{ background: subjectColor(s.color) }}/>{s.name}</span><b>{formatMinutes(s.actualMinutes)}</b></div>
                            <div className="track"><span style={{ width: `${(s.actualMinutes / maxSubject) * 100}%`, background: subjectColor(s.color) }}/></div>
                            <small>{s.doneTasks} / {s.totalTasks}</small>
                        </li>)}
                    </ul>}
                </section>
                <section className="analytics-panel"><h3>За днями тижня</h3>
                    <WeekdayChart weekdays={data.weekdays}/>
                </section>
            </div>
        </div>}
    </section>;
}
