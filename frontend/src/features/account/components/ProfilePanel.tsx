import { useState, type FormEvent } from 'react';
import { useAccount } from '../model/AccountContext';
import { accountApi } from '../api/accountApi';
export function AccountSettings() {
 const { account, update } = useAccount();
 const [busy, setBusy] = useState(false);
 const [message, setMessage] = useState('');
 async function save(event: FormEvent<HTMLFormElement>) {
  event.preventDefault(); const data = new FormData(event.currentTarget);
  const studyDays = data.getAll('studyDays').reduce<number>((mask, day) => mask | (1 << Number(day)), 0);
  if (!studyDays) { setMessage('Оберіть хоча б один навчальний день'); return; }
  setBusy(true); setMessage('');
  try { update(await accountApi.profile(String(data.get('name')), data.has('reminders'), Number(data.get('minutes')), studyDays)); setMessage('Зміни збережено'); }
  catch (e) { setMessage(e instanceof Error ? e.message : 'Не вдалося зберегти'); } finally { setBusy(false); }
 }
 return <form className="settings-form" onSubmit={save} onReset={() => setMessage('')} aria-label="Загальні налаштування"><fieldset disabled={busy}>
  <div className="settings-cards">
   <section className="settings-card" aria-label="Обліковий запис">
    <h3>Обліковий запис</h3>
    <label className="settings-field">Ім’я<input name="name" defaultValue={account.name} required maxLength={100}/></label>
    <label className="settings-field">Електронна пошта<input value={account.email} readOnly disabled/></label>
    <fieldset className="day-chips"><legend>Навчальні дні <small>рахуються в серію навчання</small></legend>
     {['Пн','Вт','Ср','Чт','Пт','Сб','Нд'].map((day, index) => <label key={day}><input type="checkbox" name="studyDays" value={index} defaultChecked={(account.studyDays & (1 << index)) !== 0}/><span>{day}</span></label>)}
    </fieldset>
   </section>
   <section className="settings-card" aria-label="Сповіщення">
    <h3>Сповіщення</h3>
    <label className="switch-row">Нагадування про заняття й дедлайни<input type="checkbox" role="switch" className="switch" name="reminders" defaultChecked={account.remindersEnabled}/></label>
    <label className="settings-field">Нагадувати за, хв<input type="number" name="minutes" defaultValue={account.reminderMinutes} min={5} max={1440} required/></label>
   </section>
  </div>
  <div className="settings-footer">
   {message && <p role="status">{message}</p>}
   <button type="reset" className="secondary">Скасувати</button>
   <button className="primary" disabled={busy}>{busy ? 'Збереження…' : 'Зберегти зміни'}</button>
  </div>
 </fieldset></form>;
}

export function AccountCard() {
 const { account, logout } = useAccount();
 const [busy, setBusy] = useState(false);
 const [error, setError] = useState('');
 return <section className="profile-panel account-card" aria-label="Профіль">
  <div className="profile-heading">
   <span className="account-avatar" aria-hidden="true">{account.name.trim().charAt(0).toUpperCase() || '?'}</span>
   <div><h2>{account.name}</h2><p>{account.email}</p></div>
   <button className="text-button" disabled={busy} onClick={async () => { setBusy(true); try { await logout(); } catch { setError('Не вдалося вийти'); setBusy(false); } }}>Вийти</button>
  </div>
  {error && <p role="alert">{error}</p>}
 </section>;
}
