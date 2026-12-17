import { useState } from 'react';
import { Plus, ChevronRight, CalendarDays, BarChart3, ListTodo, Columns3, UserRound, Target, Settings, PanelLeftClose, PanelLeftOpen } from 'lucide-react';
import type { LucideIcon } from 'lucide-react';
import type { Subject } from '../../../features/subjects/model/types';
import { subjectColor } from '../../../features/subjects/model/colors';
import { Logo } from '../../../shared/ui/Logo';
export type NavView = 'all' | 'calendar' | 'kanban' | 'goals' | 'analytics' | 'profile' | 'settings';
const NAV: { view: NavView; label: string; Icon: LucideIcon }[] = [
    { view: 'all', label: 'Усі завдання', Icon: ListTodo },
    { view: 'calendar', label: 'Календар', Icon: CalendarDays },
    { view: 'kanban', label: 'Канбан', Icon: Columns3 },
    { view: 'goals', label: 'Цілі', Icon: Target },
    { view: 'analytics', label: 'Аналітика', Icon: BarChart3 },
    { view: 'profile', label: 'Профіль', Icon: UserRound },
    { view: 'settings', label: 'Налаштування', Icon: Settings },
];
interface Props {
    view: string;
    onNavigate: (view: NavView) => void;
    subjects: Subject[];
    selectedId: string;
    initialLoading: boolean;
    onCreate: () => void;
    onSelect: (id: string) => void;
}
export function MenuSidebar({ view, onNavigate, subjects, selectedId, initialLoading, onCreate, onSelect }: Props) {
    const [collapsed, setCollapsed] = useState(() => localStorage.getItem('telosa.sidebar.collapsed') === '1');
    const toggle = () => setCollapsed(c => { localStorage.setItem('telosa.sidebar.collapsed', c ? '0' : '1'); return !c; });
    return <aside className={`sidebar${collapsed ? ' collapsed' : ''}`}>
    <div className="sidebar-top">
      <a className="brand" href="/" aria-label="Telosa — на головну"><Logo size={collapsed ? 30 : 34}/></a>
      <button className="icon sidebar-toggle" aria-label={collapsed ? 'Розгорнути меню' : 'Згорнути меню'} title={collapsed ? 'Розгорнути меню' : 'Згорнути меню'} aria-expanded={!collapsed} onClick={toggle}>{collapsed ? <PanelLeftOpen size={18}/> : <PanelLeftClose size={18}/>}</button>
    </div>
      {NAV.map(({ view: item, label, Icon }) => <button key={item} className={`subject-nav ${view === item ? 'active' : ''}`} title={collapsed ? label : undefined} onClick={() => onNavigate(item)} aria-current={view === item ? 'page' : undefined}><Icon size={18}/><span className="nav-label">{label}</span></button>)}
      <div className="sidebar-label">ПРЕДМЕТИ <button className="icon" aria-label="Створити предмет" onClick={onCreate}>
    <Plus size={18}/>
    </button>
    </div>
      <nav aria-label="Предмети">{subjects.map(s => <button key={s.id} className={`subject-nav ${selectedId === s.id ? 'active' : ''}`} title={collapsed ? s.name : undefined} onClick={() => onSelect(s.id)}>
        <span className="subject-dot" style={{ background: subjectColor(s.color) }}/>
        <span className="nav-label">{s.name}</span>{selectedId === s.id && <ChevronRight size={15}/>}</button>)}{!initialLoading && subjects.length === 0 && <p className="nav-empty">Додайте свій перший предмет</p>}</nav>
      <button className="add-subject" onClick={onCreate}>
    <Plus size={16}/><span className="nav-label">Новий предмет</span></button>
    </aside>;
}
