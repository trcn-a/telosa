import type { ReactNode } from 'react';
import { CheckCircle2 } from 'lucide-react';

interface Props {
  icon: ReactNode;
  title: string;
  description: string;
  configured?: boolean;
  connected?: boolean;
  lastSync?: string | null;
  errors?: (string | null | undefined)[];
  notice?: string;
  details?: ReactNode;
  children?: ReactNode;
}

const syncLabel = (value: string) => new Date(value).toLocaleString('uk-UA', {
  day: 'numeric', month: 'long', hour: '2-digit', minute: '2-digit',
});

export function IntegrationCard({ icon, title, description, configured = true, connected, lastSync, errors = [], notice, details, children }: Props) {
  return <section className="settings-card integration-card" aria-label={title}>
    <header className="integration-heading"><span className="integration-icon" aria-hidden="true">{icon}</span><h3>{title}</h3></header>
    <p className="settings-hint">{description}</p>
    <div className={`integration-controls${connected ? ' is-connected' : ''}`}>
      <p className={`integration-state${connected ? ' on' : ''}`}>
        {!configured ? 'Не налаштовано на сервері'
          : connected ? <><CheckCircle2 size={14} aria-hidden="true"/>Підключено</>
          : <><i aria-hidden="true"/>{connected === undefined && !errors.some(Boolean) ? 'Перевіряємо підключення…' : 'Не підключено'}</>}
      </p>
      {connected && lastSync && <p className="settings-hint">Синхронізовано {syncLabel(lastSync)}</p>}
      {configured && children && <div className="integration-actions">{children}</div>}
    </div>
    {errors.filter(Boolean).map(e => <p key={e} className="error" role="alert">{e}</p>)}
    {notice && <p className="settings-hint" role="status">{notice}</p>}
    {details}
  </section>;
}
