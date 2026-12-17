import { CalendarDays, Plug, RefreshCw, Unplug } from 'lucide-react';
import { ActionMenu } from '../../../shared/ui/ActionMenu';
import { IntegrationCard } from '../../settings/components/IntegrationCard';
import { useGoogleCalendar } from '../model/useGoogleCalendar';
import { eventsWord } from '../../planning/model/importedGroups';

export function GoogleCalendarCard({ onChanged, events }: { onChanged: () => void; events: number }) {
  const { status, busy, error, perform } = useGoogleCalendar(onChanged);
  return <IntegrationCard icon={<CalendarDays size={18}/>} title="Google Calendar" description="Врахування подій календаря під час планування."
    configured={status?.configured ?? true} connected={status?.connected} lastSync={status?.lastSync} errors={[error, status?.error]}
    notice={status?.connected ? `Додано ${events} ${eventsWord(events)} з Google` : undefined}>
    {status?.connected ? <>
      <button className="secondary" disabled={busy} onClick={() => void perform('sync')}><RefreshCw size={14}/>Синхронізувати</button>
      <ActionMenu label="Інші дії з Google Calendar" disabled={busy} items={[
        { label: 'Підключити повторно', icon: <Plug size={14}/>, onClick: () => void perform('connect') },
        { label: 'Відключити', icon: <Unplug size={14}/>, danger: true, onClick: () => void perform('disconnect') },
      ]}/>
    </> : <button className="primary" disabled={busy || !status} onClick={() => void perform('connect')}>Підключити</button>}
  </IntegrationCard>;
}
