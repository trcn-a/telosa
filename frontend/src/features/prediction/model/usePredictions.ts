import { useEffect, useMemo, useState } from 'react';
import { predictionsApi } from '../api/predictionsApi';
import type { Prediction } from './types';

export function usePredictions(revision: string) {
    const [list, setList] = useState<Prediction[]>([]);
    useEffect(() => {
        let active = true;
        predictionsApi.report().then(report => {
            if (active) setList(report.predictions);
        }).catch(() => { if (active) setList([]); });
        return () => { active = false; };
    }, [revision]);
    const predictions = useMemo(() => Object.fromEntries(list.map(item => [item.taskId, item])) as Record<string, Prediction>, [list]);
    return { predictions };
}
