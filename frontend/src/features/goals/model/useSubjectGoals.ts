import { useEffect, useState } from 'react';
import { goalsApi } from '../api/goalsApi';
import type { Goal } from './types';
export function useSubjectGoals(subjectId: string) {
    const [goals, setGoals] = useState<Goal[]>([]);
    useEffect(() => {
        let active = true;
        if (!subjectId) { setGoals([]); return; }
        goalsApi.bySubject(subjectId).then(v => { if (active) setGoals(v.filter(g => !g.archived)); }).catch(() => { if (active) setGoals([]); });
        return () => { active = false; };
    }, [subjectId]);
    return goals;
}
