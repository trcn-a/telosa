import { useCallback, useEffect, useRef, useState } from 'react';
import { planningApi } from '../api/planningApi';
import type { PlanningState, PlanningSettings } from './types';
let lastState: PlanningState | null = null;
export function usePlanning(revision: string) {
 const [state,setStateRaw]=useState<PlanningState | null>(lastState);
 const setState=useCallback((value:PlanningState)=>{lastState=value;setStateRaw(value);},[]);
 const [busy,setBusy]=useState(false);
 const [error,setError]=useState('');
 const version=useRef(0);
 const mounted=useRef(true);
 useEffect(()=>{mounted.current=true;return ()=>{mounted.current=false;version.current++;};},[]);
 const refresh=useCallback(async()=>{
  const current=++version.current;
  try { const value=await planningApi.refresh(); if(mounted.current && current===version.current){setState(value);setError('');} }
  catch(e){if(mounted.current && current===version.current)setError(e instanceof Error?e.message:'Не вдалося оновити розклад');}
 },[setState]);
 useEffect(()=>{void refresh();const timer=setInterval(()=>void refresh(),60000);return ()=>clearInterval(timer);},[revision,refresh]);
 async function perform(operation: () => Promise<PlanningState>): Promise<PlanningState | null>{
  setBusy(true);setError('');++version.current;
  try{const value=await operation();++version.current;if(mounted.current)setState(value);return value;}
  catch(e){if(mounted.current)setError(e instanceof Error?e.message:'Не вдалося зберегти розклад');return null;}
  finally{if(mounted.current)setBusy(false);}
 }
 return {state,busy,error,actions:{
  refresh,
  moveSession: async (id: string, start: string, manual: boolean) => !!await perform(() => planningApi.moveSession(id,start,manual)),
  saveSettings: async (settings: PlanningSettings) => !!await perform(() => planningApi.saveSettings(settings)),
  generate: () => perform(planningApi.generate),
  importCalendar: async (content: string) => !!await perform(() => planningApi.importCalendar(content)),
  removeEvent: async (id: string) => !!await perform(() => planningApi.removeEvent(id)),
  removeImported: async (title?: string) => !!await perform(() => planningApi.removeImported(title)),
 }};
}

export function resetPlanningCache() { lastState = null; }
