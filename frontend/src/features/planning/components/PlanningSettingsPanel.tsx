import { useState, type FormEvent } from 'react';
import { usePlanning } from '../model/usePlanning';
import type { PlanningSettings } from '../model/types';
import { PlanningParameters, WeeklyAvailability } from './AvailabilityForm';
import { invalidRange } from '../model/availability';

export function PlanningSettingsPanel({ revision }: { revision: string }) {
  const planning = usePlanning(revision);
  const [draft, setDraft] = useState<PlanningSettings | null>(null);
  const [notice, setNotice] = useState('');
  async function save(event: FormEvent) {
    event.preventDefault();
    if (!draft) return;
    if (await planning.actions.saveSettings(draft)) { setDraft(null); setNotice('Зміни збережено, розклад оновлено'); }
  }
  if (!planning.state) return planning.error ? <p className="error" role="alert">{planning.error}</p> : <p className="empty" role="status">Завантаження…</p>;
  const current = draft ?? planning.state.settings;
  const edit = (value: PlanningSettings) => { setDraft(value); setNotice(''); };
  return <form className="settings-form" onSubmit={save} aria-label="Налаштування планування"><fieldset disabled={planning.busy}>
    <div className="settings-cards planning-cards">
      <WeeklyAvailability draft={current} setDraft={edit}/>
      <PlanningParameters draft={current} setDraft={edit}/>
    </div>
    <div className="settings-footer">
      {planning.error && <p className="error" role="alert">{planning.error}</p>}
      {notice && <p role="status">{notice}</p>}
      <button type="button" className="secondary" disabled={!draft} onClick={() => { setDraft(null); setNotice(''); }}>Скасувати</button>
      <button className="primary" disabled={!draft || current.availability.some(invalidRange)}>{planning.busy ? 'Збереження…' : 'Зберегти зміни'}</button>
    </div>
  </fieldset></form>;
}
