import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, test, vi } from 'vitest';

import type { WorkSchedule } from '@/lib/api/work-schedules';
import { WorkScheduleCard } from './work-schedule-card';

const actions = vi.hoisted(() => ({ saveWorkSchedule: vi.fn() }));
vi.mock('../actions', () => actions);

const sixDayWeek: WorkSchedule = {
  id: 9,
  companyId: 3,
  name: 'Six-day week',
  days: [1, 2, 3, 4, 5, 6, 7].map((dayOfWeek) => ({
    dayOfWeek,
    isWorkingDay: dayOfWeek <= 6,
  })),
};

const workingDays = (count: number) =>
  [1, 2, 3, 4, 5, 6, 7].map((dayOfWeek) => ({
    dayOfWeek,
    isWorkingDay: dayOfWeek <= count,
  }));

beforeEach(() => {
  actions.saveWorkSchedule.mockReset();
});

describe('WorkScheduleCard', () => {
  test('starts from Monday to Friday when the company has no schedule', () => {
    render(<WorkScheduleCard companyId={3} schedule={null} />);

    expect(screen.getByRole('switch', { name: 'Friday' })).toBeChecked();
    expect(screen.getByRole('switch', { name: 'Saturday' })).not.toBeChecked();
    expect(screen.getByLabelText(/Name/)).toHaveValue('Standard week');
  });

  test('saves all seven days with the toggled day', async () => {
    actions.saveWorkSchedule.mockResolvedValue({ ok: true });
    const user = userEvent.setup();
    render(<WorkScheduleCard companyId={3} schedule={null} />);

    await user.click(screen.getByRole('switch', { name: 'Saturday' }));
    await user.click(screen.getByRole('button', { name: 'Save schedule' }));

    expect(actions.saveWorkSchedule).toHaveBeenCalledWith(3, {
      name: 'Standard week',
      days: workingDays(6),
    });
  });

  test('edits the existing schedule', async () => {
    actions.saveWorkSchedule.mockResolvedValue({ ok: true });
    const user = userEvent.setup();
    render(<WorkScheduleCard companyId={3} schedule={sixDayWeek} />);

    await user.click(screen.getByRole('switch', { name: 'Saturday' }));
    await user.click(screen.getByRole('button', { name: 'Save schedule' }));

    expect(actions.saveWorkSchedule).toHaveBeenCalledWith(3, {
      name: 'Six-day week',
      days: workingDays(5),
    });
  });

  test('shows a blank name error without saving', async () => {
    const user = userEvent.setup();
    render(<WorkScheduleCard companyId={3} schedule={null} />);

    await user.clear(screen.getByLabelText(/Name/));
    await user.click(screen.getByRole('button', { name: 'Save schedule' }));

    expect(await screen.findByText('Enter the name.')).toBeInTheDocument();
    expect(actions.saveWorkSchedule).not.toHaveBeenCalled();
  });

  test('shows the server error when saving fails', async () => {
    actions.saveWorkSchedule.mockResolvedValue({
      ok: false,
      error: { code: 'NOT_FOUND', message: 'This item no longer exists.' },
    });
    const user = userEvent.setup();
    render(<WorkScheduleCard companyId={3} schedule={null} />);

    await user.click(screen.getByRole('button', { name: 'Save schedule' }));

    expect(
      await screen.findByText('This item no longer exists.'),
    ).toBeInTheDocument();
  });
});
