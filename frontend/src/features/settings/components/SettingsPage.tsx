import { useState } from 'react';
import { AccountSettings } from '../../account/components/ProfilePanel';
import { PlanningSettingsPanel } from '../../planning/components/PlanningSettingsPanel';
import { CalendarExchangePanel } from '../../planning/components/CalendarExchangePanel';
import { usePlanning } from '../../planning/model/usePlanning';
import { GoogleCalendarCard } from '../../google-calendar/components/GoogleCalendarPanel';
import { ClassroomCard } from '../../classroom/components/ClassroomPanel';
import { useClassroom } from '../../classroom/model/useClassroom';
import type { Subject } from '../../subjects/model/types';

type Tab = 'general' | 'planning' | 'integrations';
const tabs: [Tab, string][] = [['general', 'Загальні'], ['planning', 'Планування'], ['integrations', 'Інтеграції']];
const tabKey = 'telosa.settings.tab';
const savedTab = (): Tab => { const v = localStorage.getItem(tabKey); return v === 'planning' || v === 'integrations' ? v : 'general'; };

function IntegrationsTab({ revision, subjects, onChanged }: { revision: string; subjects: Subject[]; onChanged: () => void }) {
  const planning = usePlanning(revision);
  const classroom = useClassroom(onChanged);
  const events = planning.state?.externalEvents ?? [];
  return <div className="settings-integrations">
    <div className="settings-stack">
      <GoogleCalendarCard onChanged={() => void planning.actions.refresh()} events={events.filter(e => e.source === 'GOOGLE').length}/>
      <ClassroomCard c={classroom} subjects={subjects}/>
    </div>
    <CalendarExchangePanel events={events} busy={planning.busy || !planning.state} actions={planning.actions} error={planning.error}/>
  </div>;
}

export function SettingsPage({ revision, subjects, onChanged }: { revision: string; subjects: Subject[]; onChanged: () => void }) {
  const [tab, setTab] = useState<Tab>(savedTab);
  const select = (next: Tab) => { setTab(next); localStorage.setItem(tabKey, next); };
  return <div className="settings-page">
    <div className="settings-tabs" role="tablist" aria-label="Розділи налаштувань">
      {tabs.map(([id, label]) => <button key={id} role="tab" id={`settings-tab-${id}`} aria-selected={tab === id} aria-controls={`settings-panel-${id}`} onClick={() => select(id)}>{label}</button>)}
    </div>
    <div role="tabpanel" id={`settings-panel-${tab}`} aria-labelledby={`settings-tab-${tab}`}>
      {tab === 'general' ? <AccountSettings/>
        : tab === 'planning' ? <PlanningSettingsPanel revision={revision}/>
        : <IntegrationsTab revision={revision} subjects={subjects} onChanged={onChanged}/>}
    </div>
  </div>;
}
