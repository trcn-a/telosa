import { useEffect, useState } from 'react';
import { ChevronLeft, ChevronRight, Lightbulb } from 'lucide-react';
import { request } from '../../../shared/api/http';
interface Insight { id: string; title: string; text: string | null; enough: boolean }

const hidden = new Set(['forecast_trend']);

export function InsightsPanel({ revision }: { revision: string }) {
    const [items, setItems] = useState<Insight[]>([]);
    const [index, setIndex] = useState(0);
    useEffect(() => {
        let active = true;
        request<Insight[]>('/insights')
            .then(v => { if (active) { setItems(v.filter(i => i.enough && i.text && !hidden.has(i.id))); setIndex(0); } })
            .catch(() => undefined);
        return () => { active = false; };
    }, [revision]);
    if (!items.length) return null;
    const item = items[Math.min(index, items.length - 1)];
    const go = (step: number) => setIndex(i => (i + step + items.length) % items.length);
    return <section className="insight-banner" aria-label="Інсайти" aria-roledescription="carousel">
        <Lightbulb size={18} aria-hidden="true"/>
        <div aria-live="polite"><strong>{item.title}</strong><p>{item.text}</p></div>
        {items.length > 1 && <nav aria-label="Гортати інсайти">
            <button className="icon" aria-label="Попередній інсайт" onClick={() => go(-1)}><ChevronLeft size={17}/></button>
            <span>{index + 1} / {items.length}</span>
            <button className="icon" aria-label="Наступний інсайт" onClick={() => go(1)}><ChevronRight size={17}/></button>
        </nav>}
    </section>;
}
