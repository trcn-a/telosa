interface Props { size?: number }

export function LogoMark({ size = 36 }: Props) {
    const heavy = size <= 24;
    const stroke = heavy ? 13 : 10;
    return <svg className="brand-mark" width={size} height={size} viewBox="0 0 96 96" aria-hidden="true">
        <rect width="96" height="96" rx="24" style={{ fill: 'var(--logo-bg)' }}/>
        <path d="M38 20 V58 C38 68, 44 74, 54 74" strokeWidth={stroke} strokeLinecap="round" fill="none" style={{ stroke: 'var(--logo-fg)' }}/>
        <path d="M24 38 H54" strokeWidth={stroke} strokeLinecap="round" style={{ stroke: 'var(--logo-fg)' }}/>
        <circle cx={heavy ? 72 : 70} cy="70" r={heavy ? 10 : 8} fill="#F0623A"/>
    </svg>;
}

export function Logo({ size = 36 }: Props) {
    return <><LogoMark size={size}/><span className="brand-word">telosa</span></>;
}
