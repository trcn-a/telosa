import { Modal } from '../../../shared/ui/Modal';
import type { Subject } from '../../subjects/model/types';
import type { GoalEditor } from '../model/types';
interface Props { editor: GoalEditor; setEditor: (editor: GoalEditor) => void; subjects: Subject[]; busy: boolean; error: string; onSave: () => void; onClose: () => void }
export function GoalFormDialog({ editor, setEditor, subjects, busy, error, onSave, onClose }: Props) {
    const input = editor.input;
    return <Modal title={editor.id ? 'Редагувати ціль' : 'Нова ціль'} busy={busy} close={onClose}>
        <form className="task-form" onSubmit={event => { event.preventDefault(); onSave(); }}>
            <fieldset disabled={busy}>
                <label>Дисципліна<select required disabled={!!editor.id} value={editor.subjectId} onChange={e => setEditor({ ...editor, subjectId: e.target.value })}><option value="" disabled>Оберіть дисципліну</option>{subjects.map(s => <option key={s.id} value={s.id}>{s.name}</option>)}</select></label>
                <label>Назва<input autoFocus required maxLength={200} value={input.title} onChange={e => setEditor({ ...editor, input: { ...input, title: e.target.value } })} placeholder="Чого потрібно досягти?"/></label>
                <label>Опис<textarea rows={3} maxLength={5000} value={input.description} onChange={e => setEditor({ ...editor, input: { ...input, description: e.target.value } })}/></label>
                <label>Дедлайн цілі<input type="date" value={input.dueDate ?? ''} onChange={e => setEditor({ ...editor, input: { ...input, dueDate: e.target.value || null } })}/></label>
            </fieldset>
            {error && <p className="error" role="alert">{error}</p>}
            <div className="modal-footer"><button type="button" className="secondary" disabled={busy} onClick={onClose}>Скасувати</button><button className="primary" disabled={busy || !editor.subjectId || !input.title.trim()}>{busy ? 'Збереження…' : 'Зберегти ціль'}</button></div>
        </form>
    </Modal>;
}
