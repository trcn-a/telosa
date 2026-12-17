import { useCallback, useEffect, useState } from 'react';
import { classroomApi, type ClassroomStatus, type CourseInput } from '../api/classroomApi';

export function useClassroom(onChanged: () => void) {
    const [status, setStatus] = useState<ClassroomStatus | null>(null);
    const [busy, setBusy] = useState(false);
    const [error, setError] = useState('');
    const [notice, setNotice] = useState('');
    const refresh = useCallback(async () => {
        try { setStatus(await classroomApi.status()); } catch { setError('Не вдалося перевірити підключення Google Classroom'); }
    }, []);
    useEffect(() => {
        void refresh();
        const timer = setInterval(() => void refresh(), 60000);
        const params = new URLSearchParams(window.location.search);
        if (params.get('classroom') === 'error') setError('Підключення не завершене. Спробуйте ще раз.');
        if (params.has('classroom')) { params.delete('classroom'); window.history.replaceState(null, '', window.location.pathname + (params.size ? '?' + params : '') + window.location.hash); }
        return () => clearInterval(timer);
    }, [refresh]);
    async function run(action: () => Promise<void>) {
        setBusy(true); setError(''); setNotice('');
        try { await action(); } catch (e) { setError(e instanceof Error ? e.message : 'Не вдалося виконати дію'); } finally { setBusy(false); }
    }
    return {
        status, busy, error, notice,
        connect: () => run(async () => { window.location.assign((await classroomApi.connect()).url); }),
        disconnect: () => run(async () => { setStatus(await classroomApi.disconnect()); onChanged(); }),
        refreshCourses: () => run(async () => { setStatus(await classroomApi.refreshCourses()); }),
        configure: (id: string, input: CourseInput) => run(async () => { await classroomApi.configure(id, input); await refresh(); }),
        sync: () => run(async () => {
            const result = await classroomApi.sync();
            await refresh(); onChanged();
            if (result.error) setError(result.error);
            else setNotice(`Курсів: ${result.courses}, нових: ${result.created}, оновлено: ${result.updated}, відновлено: ${result.restored}, недоступних у джерелі: ${result.unavailable}`);
        }),
    };
}
