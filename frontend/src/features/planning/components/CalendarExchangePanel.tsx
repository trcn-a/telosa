import { useState, type ChangeEvent } from 'react';
import { ArrowLeftRight, ChevronDown, Download, Trash2, Upload } from 'lucide-react';
import { planningApi } from '../api/planningApi';
import type { ScheduleBlock, PlanningActions } from '../model/types';
import { eventsWord, groupImported, lessonsWord } from '../model/importedGroups';

interface Props { events: ScheduleBlock[]; busy: boolean; actions: PlanningActions; error?: string }

const day = (value: string) => new Intl.DateTimeFormat('uk-UA', { day: 'numeric', month: 'short' }).format(new Date(value));

export function CalendarExchangePanel({ events, busy, actions, error }: Props) {
  const [confirmAll, setConfirmAll] = useState(false);
  const [notice, onNotice] = useState('');
  const imported = events.filter(e => e.source !== 'GOOGLE');
  const groups = groupImported(imported);
  async function importFile(e: ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0]; e.target.value = ''; if (!file) return;
    if (file.size > 1000000) { onNotice('Файл має бути не більшим за 1 МБ'); return; }
    try { if (await actions.importCalendar(await file.text())) onNotice('Події імпортовано'); }
    catch { onNotice('Не вдалося прочитати файл'); }
  }
  async function removeAll() {
    setConfirmAll(false);
    if (await actions.removeImported()) onNotice('Імпортовані події видалено');
  }
  return <section className="settings-card calendar-exchange" aria-label="Імпорт та експорт календаря">
    <header className="integration-heading"><ArrowLeftRight size={18} aria-hidden="true"/><h3>Імпорт та експорт календаря</h3></header>
    <div className="calendar-exchange-section">
      <h4>Імпорт подій</h4>
      <p className="settings-hint">Додайте події з інших календарів у форматі .ics.</p>
      <div className="planning-actions">
        <label className="secondary"><Upload size={14} aria-hidden="true"/>Імпортувати файл<input aria-label="Імпортувати файл" type="file" accept=".ics,text/calendar" disabled={busy} onChange={importFile}/></label>
      </div>
      {imported.length > 0 && <p className="imported-summary">Додано {imported.length} {eventsWord(imported.length)}</p>}
      {error && <p className="error" role="alert">{error}</p>}
      {notice && <p className="settings-hint" role="status">{notice}</p>}
    </div>
    <div className="calendar-exchange-section">
      <h4>Експорт розкладу</h4>
      <p className="settings-hint">Завантажте навчальний розклад у форматі .ics.</p>
      <div className="planning-actions">
        <a className="secondary" href={planningApi.exportUrl} download="telosa.ics"><Download size={14}/>Експортувати розклад</a>
      </div>
    </div>
    {groups.length > 0 && <details className="imported-groups">
        <summary>Імпортовані події<ChevronDown size={15} aria-hidden="true"/></summary>
        <ul>{groups.map(g => <li key={g.title}>
          <span><strong>{g.title}</strong><small>{g.count} {lessonsWord(g.count)} · {g.count === 1 ? day(g.first) : `${day(g.first)} – ${day(g.last)}`}</small></span>
          <button className="icon" disabled={busy} title="Видалити всі повтори" aria-label={`Видалити: ${g.title}`} onClick={() => void actions.removeImported(g.title)}><Trash2 size={15}/></button>
        </li>)}</ul>
        {confirmAll
          ? <div className="imported-confirm" role="alert">Видалити всі {imported.length} {eventsWord(imported.length)}?
              <button className="danger" disabled={busy} onClick={() => void removeAll()}>Видалити</button>
              <button className="text-button" onClick={() => setConfirmAll(false)}>Скасувати</button></div>
          : <button className="text-button imported-clear" disabled={busy} onClick={() => setConfirmAll(true)}>Видалити всі імпортовані</button>}
      </details>}
  </section>;
}
