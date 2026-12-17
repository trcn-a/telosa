import { useEffect, useRef, useState, type ReactNode } from 'react';
import { MoreHorizontal } from 'lucide-react';

export interface ActionItem { label: string; icon?: ReactNode; danger?: boolean; disabled?: boolean; onClick: () => void }

export function ActionMenu({ label, items, disabled }: { label: string; items: ActionItem[]; disabled?: boolean }) {
  const [open, setOpen] = useState(false);
  const ref = useRef<HTMLDivElement>(null);
  useEffect(() => {
    if (!open) return;
    const close = (e: MouseEvent) => { if (!ref.current?.contains(e.target as Node)) setOpen(false); };
    const esc = (e: KeyboardEvent) => { if (e.key === 'Escape') setOpen(false); };
    document.addEventListener('mousedown', close); document.addEventListener('keydown', esc);
    return () => { document.removeEventListener('mousedown', close); document.removeEventListener('keydown', esc); };
  }, [open]);
  return <div className="action-menu" ref={ref}>
    <button type="button" className="icon" aria-haspopup="menu" aria-expanded={open} aria-label={label} title={label} disabled={disabled} onClick={() => setOpen(!open)}><MoreHorizontal size={17}/></button>
    {open && <div role="menu" className="action-menu-list">
      {items.map(item => <button type="button" role="menuitem" key={item.label} className={item.danger ? 'danger-item' : undefined} disabled={item.disabled}
        onClick={() => { setOpen(false); item.onClick(); }}>{item.icon}{item.label}</button>)}
    </div>}
  </div>;
}
