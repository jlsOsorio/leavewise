import * as z from 'zod';

const NAME_MAX_LENGTH = 150;
const DAYS_PER_WEEK = 7;

const workScheduleDaySchema = z.object({
  dayOfWeek: z.number().int().min(1).max(DAYS_PER_WEEK),
  isWorkingDay: z.boolean(),
});

export const workScheduleSchema = z.object({
  name: z
    .string()
    .trim()
    .min(1, 'Enter the name.')
    .max(NAME_MAX_LENGTH, 'Name is too long.'),
  days: z
    .array(workScheduleDaySchema)
    .length(DAYS_PER_WEEK, 'Set all seven days of the week.')
    .refine(
      (days) => new Set(days.map((day) => day.dayOfWeek)).size === days.length,
      'Each day of the week must appear once.',
    ),
});

export type WorkScheduleInput = z.infer<typeof workScheduleSchema>;
