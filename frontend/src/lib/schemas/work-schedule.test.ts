import { describe, expect, test } from 'vitest';

import { DEFAULT_WORK_SCHEDULE_DAYS } from '@/lib/api/work-schedules';
import { workScheduleSchema } from './work-schedule';

const week = DEFAULT_WORK_SCHEDULE_DAYS;

describe('workScheduleSchema', () => {
  test('accepts seven distinct days and trims the name', () => {
    const result = workScheduleSchema.parse({
      name: ' Standard week ',
      days: week,
    });

    expect(result).toEqual({ name: 'Standard week', days: week });
  });

  test('rejects a name made only of spaces', () => {
    const result = workScheduleSchema.safeParse({ name: '   ', days: week });

    expect(result.error?.issues[0]).toMatchObject({
      path: ['name'],
      message: 'Enter the name.',
    });
  });

  test('rejects fewer than seven days', () => {
    const result = workScheduleSchema.safeParse({
      name: 'Week',
      days: week.slice(0, 6),
    });

    expect(result.error?.issues[0]).toMatchObject({
      path: ['days'],
      message: 'Set all seven days of the week.',
    });
  });

  test('rejects a repeated day of the week', () => {
    const result = workScheduleSchema.safeParse({
      name: 'Week',
      days: [...week.slice(0, 6), { dayOfWeek: 1, isWorkingDay: true }],
    });

    expect(result.error?.issues[0]).toMatchObject({
      path: ['days'],
      message: 'Each day of the week must appear once.',
    });
  });

  test('rejects a day outside 1 to 7', () => {
    const result = workScheduleSchema.safeParse({
      name: 'Week',
      days: [...week.slice(0, 6), { dayOfWeek: 8, isWorkingDay: false }],
    });

    expect(result.error?.issues[0]?.path).toEqual(['days', 6, 'dayOfWeek']);
  });
});
