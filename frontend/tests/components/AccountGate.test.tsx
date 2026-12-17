import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { AccountGate } from '../../src/features/account/components/AccountGate';

const account = { id: 'u1', email: 'test@telosa.app', name: 'Аліна', remindersEnabled: true, reminderMinutes: 30, studyDays: 31 };
const json = (status: number, body: unknown) => new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } });

describe('AccountGate', () => {
    it('shows the login form with the Telosa logo when there is no session', async () => {
        vi.spyOn(globalThis, 'fetch').mockResolvedValue(json(401, { message: 'Потрібен вхід' }));
        render(<AccountGate><p>Планувальник</p></AccountGate>);

        expect(await screen.findByRole('button', { name: 'Увійти' })).toBeInTheDocument();
        expect(screen.getByRole('heading', { name: 'Telosa' })).toBeInTheDocument();
        expect(screen.queryByText('Планувальник')).not.toBeInTheDocument();
    });

    it('explains that the server is unreachable instead of showing an empty form silently', async () => {
        vi.spyOn(globalThis, 'fetch').mockRejectedValue(new TypeError('Failed to fetch'));
        render(<AccountGate><p>Планувальник</p></AccountGate>);

        expect(await screen.findByRole('alert')).toHaveTextContent('Не вдалося з’єднатися із сервером');
    });

    it('opens the planner after a successful login', async () => {
        const fetch = vi.spyOn(globalThis, 'fetch').mockImplementation(async input => {
            const url = String(input);
            if (url.endsWith('/auth/me')) return json(401, {});
            if (url.endsWith('/auth/csrf')) return json(200, { headerName: 'X-XSRF-TOKEN', token: 't' });
            if (url.endsWith('/auth/login')) return json(200, account);
            return json(404, {});
        });
        render(<AccountGate><p>Планувальник</p></AccountGate>);

        await userEvent.type(await screen.findByLabelText('Електронна пошта'), 'test@telosa.app');
        await userEvent.type(screen.getByLabelText('Пароль'), 'telosa-test');
        await userEvent.click(screen.getByRole('button', { name: 'Увійти' }));

        expect(await screen.findByText('Планувальник')).toBeInTheDocument();
        const login = fetch.mock.calls.find(([url]) => String(url).endsWith('/auth/login'));
        expect(JSON.parse(String(login?.[1]?.body))).toEqual({ email: 'test@telosa.app', password: 'telosa-test' });
    });

    it('rejects mismatched passwords during registration without calling the server', async () => {
        const fetch = vi.spyOn(globalThis, 'fetch').mockResolvedValue(json(401, {}));
        render(<AccountGate><p>Планувальник</p></AccountGate>);
        await userEvent.click(await screen.findByRole('button', { name: 'Створити обліковий запис' }));

        await userEvent.type(screen.getByLabelText('Ім’я'), 'Аліна');
        await userEvent.type(screen.getByLabelText('Електронна пошта'), 'new@telosa.app');
        await userEvent.type(screen.getByLabelText('Пароль'), 'telosa-test-1');
        await userEvent.type(screen.getByLabelText('Повтори пароль'), 'telosa-test-2');
        await userEvent.click(screen.getByRole('button', { name: 'Зареєструватися' }));

        expect(await screen.findByRole('alert')).toHaveTextContent('Паролі не збігаються');
        expect(fetch).toHaveBeenCalledTimes(1);
    });
});
