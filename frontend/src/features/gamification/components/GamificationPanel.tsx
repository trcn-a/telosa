import { useAccount } from '../../account/model/AccountContext';
import { Flame, Trophy, Star, LockKeyhole, Footprints, Rocket, Mountain, CalendarCheck, Gem, Target, Medal, AlarmClock, type LucideIcon } from 'lucide-react';

const badges: Record<string, { icon: LucideIcon; color: string }> = {
 first: { icon: Footprints, color: '#3b82f6' },
 ten: { icon: Rocket, color: '#8b5cf6' },
 fifty: { icon: Mountain, color: '#0d9488' },
 streak3: { icon: Flame, color: '#f97316' },
 streak7: { icon: CalendarCheck, color: '#ef4444' },
 streak30: { icon: Gem, color: '#ec4899' },
 goal_first: { icon: Target, color: '#16a34a' },
 goals_three: { icon: Medal, color: '#ca8a04' },
 goal_on_time: { icon: AlarmClock, color: '#0891b2' },
};
import { useGamification } from '../model/useGamification';

export function GamificationPanel({ revision }: { revision: string }) {
 const { account } = useAccount();
 const { data, error, notice, refresh } = useGamification(revision + ":" + account.studyDays);
 if (!data) return error ? <div className="error" role="alert">{error}<button className="text-button" onClick={() => void refresh()}>Спробувати ще</button></div> : null;
 return <section className="gamification" aria-label="Навчальні досягнення">
  <div className="gamification-summary">
   <div className="gamification-level"><Star size={22} aria-hidden="true"/><div><strong>Рівень {data.level}</strong><span>{data.points} балів</span></div><progress aria-label="Прогрес до наступного рівня" value={data.levelProgress} max={data.nextLevelPoints}/></div>
   <div className="gamification-streak"><Flame size={22} aria-hidden="true"/><div><strong>Серія: {data.currentStreak} навч. дн.</strong><span>Найдовша: {data.longestStreak} навч. дн.</span></div></div>
   {data.goalsAchieved ? <div className="gamification-streak"><Trophy size={22} aria-hidden="true"/><div><strong>Виконано цілей: {data.goalsAchieved}</strong></div></div> : null}
   <div className="gamification-week" aria-label="Активність за останні сім днів">{data.week.map(day => <span key={day.date} className={day.active ? 'active' : ''} title={`${day.date}: ${day.active ? 'є завершені завдання' : 'немає завершень'}`} aria-label={`${day.date}: ${day.active ? 'є завершені завдання' : 'немає завершень'}`}>{new Intl.DateTimeFormat('uk-UA', { weekday: 'short' }).format(new Date(day.date + 'T12:00:00'))}</span>)}</div>
  </div>
  {notice && <p className="gamification-notice" role="status">{notice}</p>}
  {error && <p role="alert">{error}<button className="text-button" onClick={() => void refresh()}>Оновити</button></p>}
  <h3 className="achievements-heading"><Trophy size={16} aria-hidden="true"/>Досягнення · {data.achievements.filter(a => a.unlocked).length}/{data.achievements.length}</h3>
   <div className="achievement-grid">{[...data.achievements].sort((a, b) => Number(b.unlocked) - Number(a.unlocked)).map(a => {
    const badge = badges[a.id] ?? { icon: Trophy, color: '#ca8a04' };
    const Icon = badge.icon;
    return <article key={a.id} className={`achievement ${a.unlocked ? 'unlocked' : ''}`}>
     <span className="achievement-badge" style={a.unlocked ? { background: badge.color } : undefined} aria-hidden="true"><Icon size={22}/>{!a.unlocked && <LockKeyhole className="achievement-lock" size={12}/>}</span>
     <div><strong>{a.title}</strong><p>{a.description}</p><span>{a.unlocked ? 'Отримано' : `${a.progress} / ${a.target}`}</span>{!a.unlocked && <progress aria-label={a.title} value={a.progress} max={a.target}/>}</div>
    </article>;
   })}</div>
 </section>;
}
