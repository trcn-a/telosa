import { minute, selectWeekSchedule, layoutDay } from '../model/weekSchedule';
import { CalendarDays } from 'lucide-react';
import { useEffect, useLayoutEffect, useRef, useState, type CSSProperties } from 'react';
import type { Task } from '../../tasks/model/types';
import type { Subject } from '../../subjects/model/types';
import type { PlanningState, ScheduleBlock } from '../../planning/model/types';
import { subjectColor } from '../../subjects/model/colors';
import { weekDates } from '../model/calendar';
import { today } from '../../../shared/lib/date';

const dayHead = (day: string) => {
  const d = new Date(day + 'T12:00:00');
  return { weekday: new Intl.DateTimeFormat('uk-UA', { weekday: 'short' }).format(d), num: d.getDate(), label: new Intl.DateTimeFormat('uk-UA', { weekday: 'long', day: 'numeric', month: 'long' }).format(d) };
};
interface Props { planning: PlanningState | null; date: string; tasks: Task[]; subjects: Subject[]; busy: boolean; dayView?: boolean; onSelect: (date: string) => void; onEdit: (task: Task) => void; onCreate: (date: string, time: string) => void; onMove: (block: ScheduleBlock,start: string) => Promise<void>; hourHeight?: number; }
export function WeekSchedule({planning,date,tasks,subjects,busy,dayView=false,onSelect,onEdit,onCreate,onMove,hourHeight=56}:Props){
 const HOUR_HEIGHT=hourHeight;
 const pixels=(minutes: number)=>minutes*HOUR_HEIGHT/60;
 const scroll=useRef<HTMLDivElement>(null);
 const shownHeight=useRef(hourHeight);
 const dragged=useRef<{block:ScheduleBlock;offset:number}|null>(null);
 const suppressClick=useRef(false);
 useEffect(()=>{const el=scroll.current;if(!el||shownHeight.current===hourHeight)return;const centre=(el.scrollTop+el.clientHeight/2)/shownHeight.current;el.scrollTop=centre*hourHeight-el.clientHeight/2;shownHeight.current=hourHeight;},[hourHeight]);
 const days=dayView ? [date] : weekDates(date);
 const todayKey=today();
 const [now,setNow]=useState(() => new Date());
 useEffect(()=>{const t=setInterval(()=>setNow(new Date()),60000);return()=>clearInterval(t);},[]);
 const nowMinute=now.getHours()*60+now.getMinutes();
 const range=days.join();
 useEffect(()=>{const el=scroll.current;if(!el)return;
  const starts=days.flatMap(day=>{const wd=(new Date(day+'T12:00:00').getDay()+6)%7+1;return planning?.settings.availability.filter(a=>a.dayOfWeek===wd).map(a=>minute(day+'T'+a.start))??[];});
  const target=days.includes(todayKey)?nowMinute-90:starts.length?Math.min(...starts)-30:8*60;
  el.scrollTop=Math.max(0,target)*hourHeight/60;
 },[range,!!planning]); // eslint-disable-line react-hooks/exhaustive-deps
 useLayoutEffect(()=>{const el=scroll.current;if(!el)return;
  const fit=()=>{const top=el.getBoundingClientRect().top+window.scrollY;el.style.maxHeight=`${Math.max(320,window.innerHeight-top-28)}px`;};
  fit();window.addEventListener('resize',fit);const host=el.closest('.page-content');const ro=host?new ResizeObserver(fit):null;if(host&&ro)ro.observe(host.firstElementChild??host);
  return()=>{window.removeEventListener('resize',fit);ro?.disconnect();};
 },[]);
 const { taskMap, blocks } = selectWeekSchedule(tasks, planning, now);
 return <section aria-label={dayView ? 'Денний розклад' : 'Тижневий розклад'}>
  <div className="schedule-scroll" ref={scroll}><div className={`schedule-grid${dayView?' schedule-grid-day':''}`} style={{'--hour-height': `${HOUR_HEIGHT}px`} as CSSProperties}>
   <div className="schedule-corner"/>
   {days.map(day=>{const h=dayHead(day);return <button key={day} className={`schedule-heading${day===todayKey?' is-today':''}`} aria-pressed={day===date} aria-label={h.label} onClick={()=>onSelect(day)}><span>{h.weekday}</span><b>{h.num}</b></button>;})}
   <div className="schedule-hours">{Array.from({length:24},(_,h)=><span key={h} style={{top:h*HOUR_HEIGHT}}>{h?`${h}:00`:''}</span>)}</div>
   {days.map(day=>{
    const { placed, laneCount, weekday } = layoutDay(day, blocks);
    return <div className={`schedule-day${day===todayKey?' is-today':''}`} key={day}
     onDragOver={event=>{if(dragged.current&&!busy){event.preventDefault();event.dataTransfer.dropEffect='move';}}}
     onDrop={event=>{if(!dragged.current||busy)return;event.preventDefault();const {block,offset}=dragged.current;dragged.current=null;const minuteOfDay=Math.max(0,Math.min(1425,Math.round(((event.clientY-event.currentTarget.getBoundingClientRect().top)*60/HOUR_HEIGHT-offset)/15)*15));void onMove(block,`${day}T${String(Math.floor(minuteOfDay/60)).padStart(2,'0')}:${String(minuteOfDay%60).padStart(2,'0')}:00`);}}>
     {planning?.settings.availability.filter(a=>a.dayOfWeek===weekday).map((a,i)=><div key={i} className="schedule-available" aria-hidden="true" style={{top:pixels(minute(day+'T'+a.start)),height:pixels(minute(day+'T'+a.end)-minute(day+'T'+a.start))}}/>)}
     {Array.from({length:24},(_,hour)=><button className="schedule-slot" key={hour} disabled={busy || !subjects.length || hour===23} aria-label={`Додати заняття: ${day}, ${hour}:00`} onClick={()=>onCreate(day,`${String(hour).padStart(2,'0')}:00`)}/>)}
     {day===todayKey&&<div className="schedule-now" style={{top:pixels(nowMinute)}} aria-hidden="true"/>}
     {placed.map(({block,start,end,lane})=>{
      const position = {top:pixels(start),height:Math.max(pixels(end-start),16),left:`${lane/laneCount*100}%`,width:`${100/laneCount}%`};
      const short = pixels(end-start) < 52;
      const compact = !short && pixels(end-start) < 80;
      const tiny = pixels(end-start) < 26;
      const timeRange = `${start===0?'00:00':block.start.slice(11,16)}–${end===1440?'24:00':block.end.slice(11,16)}`;
      if (block.source === 'EXTERNAL' || block.source === 'GOOGLE') {
       const source = block.source === 'GOOGLE' ? 'Google Calendar' : 'Імпортований розклад';
       return <div key={block.id} className={`schedule-event external-session${short ? ' short-session' : ''}`} style={position}
        title={`${source} · ${timeRange} · ${block.title}`}>
        <small>{timeRange}</small>
        <div className="schedule-external-title"><CalendarDays size={13} aria-hidden="true"/><strong>{block.title}</strong></div>
       </div>;
      }
      const task=block.taskId?taskMap.get(block.taskId):undefined;
      const subject=task?subjects.find(s=>s.id===task.subjectId):undefined;
      const movable=!!task&&task.status!=='DONE'&&['AUTO','MANUAL','PINNED'].includes(block.source);
      return <button key={block.id} className={`schedule-event ${movable?'movable-session':''} ${short?'short-session':''} ${tiny?'tiny-session':''} ${compact?'compact-session':''} ${block.source==='AUTO'?'auto-session':''} ${['MANUAL','PINNED'].includes(block.source)?'manual-session':''} ${block.source==='COMPLETED' || task?.status==='DONE'?'completed':''} ${subject?'has-subject':''}`} disabled={busy} onClick={()=>{if(!suppressClick.current&&task)onEdit(task);}}
       draggable={movable&&!busy} onDragStart={event=>{if(!movable)return;dragged.current={block,offset:(event.clientY-event.currentTarget.getBoundingClientRect().top)*60/HOUR_HEIGHT};suppressClick.current=true;event.dataTransfer.setData('text/plain',block.id);event.dataTransfer.effectAllowed='move';}}
       onDragEnd={()=>{dragged.current=null;setTimeout(()=>{suppressClick.current=false;},0);}}
       onKeyDown={event=>{if(!movable||!event.altKey||!['ArrowUp','ArrowDown','ArrowLeft','ArrowRight'].includes(event.key))return;event.preventDefault();const date=new Date(block.start);date.setMinutes(date.getMinutes()+({ArrowUp:-15,ArrowDown:15,ArrowLeft:-1440,ArrowRight:1440}[event.key]??0));const start=`${date.getFullYear()}-${String(date.getMonth()+1).padStart(2,'0')}-${String(date.getDate()).padStart(2,'0')}T${String(date.getHours()).padStart(2,'0')}:${String(date.getMinutes()).padStart(2,'0')}:00`;void onMove(block,start);}}
       style={{...position,...(subject?{'--subject':subjectColor(subject.color)}:{})} as CSSProperties}
       title={`${block.start.replace('T',' ')} — ${block.end.replace('T',' ')}${subject?` · ${subject.name}`:''} · ${block.title}`}>
       <small>{timeRange}</small><small>{subject?.name}{block.source==='COMPLETED'?' · Виконано':block.source==='RUNNING'?' · Таймер':''}</small><strong>{block.title}</strong>
      </button>;
     })}
    </div>;
   })}
  </div></div>
 </section>;
}
