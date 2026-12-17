import { useEffect, useState } from 'react';
import { WifiOff } from 'lucide-react';

export function OfflineBanner() {
    const [offline, setOffline] = useState(false);
    useEffect(() => {
        const down = () => setOffline(true);
        const up = () => setOffline(false);
        window.addEventListener('server-unreachable', down);
        window.addEventListener('server-reachable', up);
        return () => { window.removeEventListener('server-unreachable', down); window.removeEventListener('server-reachable', up); };
    }, []);
    if (!offline) return null;
    return <div className="offline-banner" role="alert">
        <WifiOff size={16} aria-hidden="true"/>
        <span>Сервер не відповідає. Зміни не збережуться, доки зв’язок не відновиться.</span>
        <button type="button" onClick={() => window.location.reload()}>Спробувати ще раз</button>
    </div>;
}
