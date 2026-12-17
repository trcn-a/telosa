import { useCallback, useEffect, useRef, useState } from 'react';
import { useMutation } from '../../../shared/hooks/useMutation';
import { goalsApi } from '../api/goalsApi';
import type { AlignMode, Goal, GoalEditor } from './types';

export function useGoals(revision: string, onChanged: () => void) {
    const [goals, setGoals] = useState<Goal[]>([]);
    const [loading, setLoading] = useState(true);
    const [editor, setEditor] = useState<GoalEditor | null>(null);
    const [showArchived, setShowArchived] = useState(false);
    const mutation = useMutation();
    const generation = useRef(0);
    const load = useCallback(async () => {
        const id = ++generation.current;
        try { const value = await goalsApi.list(); if (id === generation.current) setGoals(value); mutation.setError(''); }
        catch { if (id === generation.current) mutation.setError('Не вдалося завантажити цілі'); }
        finally { if (id === generation.current) setLoading(false); }
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, []);
    useEffect(() => { void load(); return () => { ++generation.current; }; }, [revision, load]);
    async function run(action: () => Promise<unknown>, close = false) {
        await mutation.mutate(async () => { await action(); if (close) setEditor(null); await load(); onChanged(); });
    }
    return {
        goals, loading, editor, setEditor, showArchived, setShowArchived, busy: mutation.busy, error: mutation.error,
        save: () => { if (editor) void run(() => editor.id ? goalsApi.update(editor.id, editor.input) : goalsApi.create(editor.subjectId, editor.input), true); },
        archive: (id: string) => void run(() => goalsApi.archive(id)),
        reopen: (id: string) => void run(() => goalsApi.reopen(id)),
        align: (id: string, mode: AlignMode) => void run(() => goalsApi.align(id, mode)),
    };
}
