import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeEach, describe, expect, test, vi } from 'vitest';

import { Button } from '@/components/ui/button';
import type { VacationPolicy } from '@/lib/api/vacation-policies';
import { PolicyFormDialog } from './policy-form-dialog';

const actions = vi.hoisted(() => ({
  createVacationPolicy: vi.fn(),
  updateVacationPolicy: vi.fn(),
}));
vi.mock('../actions', () => actions);

const policy2027: VacationPolicy = {
  id: 21,
  companyId: 3,
  year: 2027,
  annualDays: 22,
  carryOverAllowed: true,
  carryOverExpiryDate: '2028-04-30',
};

afterEach(() => {
  vi.useRealTimers();
});

beforeEach(() => {
  actions.createVacationPolicy.mockReset();
  actions.updateVacationPolicy.mockReset();
});

async function openDialog(policy?: VacationPolicy) {
  const user = userEvent.setup();
  render(
    <PolicyFormDialog companyId={3} policy={policy}>
      <Button>Open</Button>
    </PolicyFormDialog>,
  );
  await user.click(screen.getByRole('button', { name: 'Open' }));
  return user;
}

describe('PolicyFormDialog', () => {
  test('creates a policy with numbers and an ISO expiry date, then closes', async () => {
    // Only Date is faked, so the calendar opens on April 2028 while user-event timers stay real
    vi.useFakeTimers({ toFake: ['Date'] });
    vi.setSystemTime(new Date(2028, 3, 10));
    actions.createVacationPolicy.mockResolvedValue({ ok: true });
    const user = await openDialog();

    await user.type(screen.getByLabelText(/Year/), '2027');
    await user.click(screen.getByRole('button', { name: /expire on/ }));
    await user.click(screen.getByRole('button', { name: /April 15th, 2028/ }));
    await user.click(screen.getByRole('button', { name: 'Save' }));

    expect(actions.createVacationPolicy).toHaveBeenCalledWith(3, {
      year: 2027,
      annualDays: 22,
      carryOverAllowed: true,
      carryOverExpiryDate: '2028-04-15',
    });
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

  test('clears and disables the expiry date when carry-over is turned off', async () => {
    actions.updateVacationPolicy.mockResolvedValue({ ok: true });
    const user = await openDialog(policy2027);

    await user.click(screen.getByRole('switch', { name: /carry over/ }));

    expect(screen.getByRole('button', { name: /expire on/ })).toBeDisabled();
    await user.click(screen.getByRole('button', { name: 'Save' }));
    expect(actions.updateVacationPolicy).toHaveBeenCalledWith(3, 21, {
      ...policy2027Input(),
      carryOverAllowed: false,
      carryOverExpiryDate: null,
    });
  });

  test('prefills the policy when editing', async () => {
    await openDialog(policy2027);

    expect(screen.getByLabelText(/Year/)).toHaveValue(2027);
    expect(screen.getByRole('button', { name: /expire on/ })).toHaveTextContent(
      '30/04/2028',
    );
  });

  test('shows a year already taken on the year field', async () => {
    actions.updateVacationPolicy.mockResolvedValue({
      ok: false,
      error: { code: 'DUPLICATE', message: 'This item already exists.' },
    });
    const user = await openDialog(policy2027);

    await user.click(screen.getByRole('button', { name: 'Save' }));

    expect(screen.getByLabelText(/Year/)).toHaveAccessibleDescription(
      'This company already has a policy for this year.',
    );
    expect(screen.getByRole('dialog')).toBeVisible();
  });

  test('rejects an empty year without calling the server', async () => {
    const user = await openDialog();

    await user.click(screen.getByRole('button', { name: 'Save' }));

    expect(screen.getByLabelText(/Year/)).toHaveAccessibleDescription(
      'Enter the year.',
    );
    expect(actions.createVacationPolicy).not.toHaveBeenCalled();
  });
});

function policy2027Input() {
  const { year, annualDays, carryOverAllowed, carryOverExpiryDate } =
    policy2027;
  return { year, annualDays, carryOverAllowed, carryOverExpiryDate };
}
