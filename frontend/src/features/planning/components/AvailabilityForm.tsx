import { Plus, Trash2 } from 'lucide-react';
import type { PlanningSettings } from '../model/types';
import { formatMinutes } from '../../../shared/lib/duration';
import { invalidRange, nextRange, weeklyMinutes } from '../model/availability';

const days = [['Пн', 'Понеділок'], ['Вт', 'Вівторок'], ['Ср', 'Середа'], ['Чт', 'Четвер'], ['Пт', 'П’ятниця'], ['Сб', 'Субота'], ['Нд', 'Неділя']];
interface Props { draft: PlanningSettings; setDraft: (draft: PlanningSettings) => void }

export function WeeklyAvailability({ draft, setDraft }: Props) {
  const list = draft.availability;
  const change = (i: number, patch: Partial<PlanningSettings['availability'][number]>) => setDraft({ ...draft, availability: list.map((x, j) => j === i ? { ...x, ...patch } : x) });
  const add = (day: number) => setDraft({ ...draft, availability: [...list, nextRange(list, day)] });
  const remove = (i: number) => setDraft({ ...draft, availability: list.filter((_, j) => j !== i) });
  return <section className="settings-card" aria-label="Доступний час">
    <h3>Доступний час</h3>
    <p className="settings-hint">Години для самостійного навчання</p>
    <div className="week-availability">
      {days.map(([short, full], index) => {
        const day = index + 1;
        const ranges = list.map((a, i) => ({ a, i })).filter(x => x.a.dayOfWeek === day).sort((x, y) => x.a.start.localeCompare(y.a.start));
        return <div className="week-day" key={day}>
          <strong title={full}>{short}</strong>
          <div className="week-ranges">
            {ranges.length === 0 ? <span className="week-off">Вихідний</span> : ranges.map(({ a, i }) => <div className={`week-range${invalidRange(a) ? ' invalid' : ''}`} key={i}>
              <input aria-label={`${full}: початок`} required type="time" value={a.start.slice(0, 5)} onChange={e => change(i, { start: e.target.value })}/>
              <span aria-hidden="true">–</span>
              <input aria-label={`${full}: кінець`} required type="time" value={a.end.slice(0, 5)} onChange={e => change(i, { end: e.target.value })}/>
              <button type="button" className="icon" aria-label={`Видалити проміжок: ${full} ${a.start.slice(0, 5)}`} title="Видалити" onClick={() => remove(i)}><Trash2 size={14}/></button>
            </div>)}
          </div>
          <button type="button" className="icon week-add" aria-label={`Додати проміжок: ${full}`} title="Додати проміжок" onClick={() => add(day)}><Plus size={15}/></button>
        </div>;
      })}
    </div>
    {list.some(invalidRange) && <p className="error" role="alert">Кінець проміжку має бути пізніше за початок</p>}
    <div className="week-total"><span>Доступно на тиждень</span><strong>{formatMinutes(weeklyMinutes(list))}</strong></div>
  </section>;
}

export function PlanningParameters({ draft, setDraft }: Props) {
  return <section className="settings-card" aria-label="Параметри планування">
    <h3>Параметри планування</h3>
    <label className="settings-field">Горизонт планування, днів<input type="number" min="1" max="90" required value={draft.horizonDays} onChange={e => setDraft({ ...draft, horizonDays: Number(e.target.value) })}/></label>
    <label className="settings-field">Тривалість сесії, хв<input type="number" min="15" max="240" required value={draft.sessionMinutes} onChange={e => setDraft({ ...draft, sessionMinutes: Number(e.target.value) })}/></label>
    <label className="settings-field">Перерва між сесіями, хв<input type="number" min="0" max="120" required value={draft.breakMinutes ?? 0} onChange={e => setDraft({ ...draft, breakMinutes: Number(e.target.value) })}/></label>
    <label className="settings-field">Часовий пояс<input required value={draft.zoneId} onChange={e => setDraft({ ...draft, zoneId: e.target.value })}/></label>
    <div className="settings-switches">
      <label className="switch-row">Автоматичне перепланування<input type="checkbox" role="switch" className="switch" checked={draft.autoReplan} onChange={e => setDraft({ ...draft, autoReplan: e.target.checked })}/></label>
      <label className="switch-row">Враховувати навчальні звички<input type="checkbox" role="switch" className="switch" checked={draft.habitAware} onChange={e => setDraft({ ...draft, habitAware: e.target.checked })}/></label>
    </div>
  </section>;
}
