import { beforeAll, describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { SubjectFormDialog } from '../../src/features/subjects/components/SubjectFormDialog';
import type { SubjectEditor } from '../../src/features/subjects/model/types';

const input = { name: 'Бази даних', description: '', color: '#f0623a' };

beforeAll(() => {
    HTMLDialogElement.prototype.showModal = function (this: HTMLDialogElement) { this.setAttribute('open', ''); };
    HTMLDialogElement.prototype.close = function (this: HTMLDialogElement) { this.removeAttribute('open'); };
});

function setup(editor: SubjectEditor) {
    const handlers = { setSubjectEditor: vi.fn(), onSubmit: vi.fn(), onDelete: vi.fn(), onClose: vi.fn() };
    render(<SubjectFormDialog subjectEditor={editor} busy={false} error="" taskCount={5} {...handlers} />);
    return handlers;
}

describe('SubjectFormDialog', () => {
    it('offers no deletion while a new subject is being created', () => {
        setup({ input });
        expect(screen.queryByRole('button', { name: 'Видалити предмет' })).not.toBeInTheDocument();
    });

    it('deletes an existing subject only after confirmation', async () => {
        const handlers = setup({ id: 's1', input });
        await userEvent.click(screen.getByRole('button', { name: 'Видалити предмет' }));
        expect(screen.getByText(/разом з усіма завданнями \(5\)/)).toBeInTheDocument();
        expect(handlers.onDelete).not.toHaveBeenCalled();
        await userEvent.click(screen.getByRole('button', { name: 'Видалити' }));
        expect(handlers.onDelete).toHaveBeenCalledOnce();
    });

    it('returns to the form when deletion is cancelled', async () => {
        const handlers = setup({ id: 's1', input });
        await userEvent.click(screen.getByRole('button', { name: 'Видалити предмет' }));
        await userEvent.click(screen.getByRole('button', { name: 'Скасувати' }));
        expect(screen.getByRole('button', { name: 'Зберегти предмет' })).toBeInTheDocument();
        expect(handlers.onDelete).not.toHaveBeenCalled();
        expect(handlers.onClose).not.toHaveBeenCalled();
    });
});
