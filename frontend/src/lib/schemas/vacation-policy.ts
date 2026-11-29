import * as z from 'zod';

const MIN_YEAR = 2021;

export const vacationPolicySchema = z
  .object({
    year: z
      .number({ error: 'Enter the year.' })
      .int('Enter a whole year.')
      .min(MIN_YEAR, `Enter ${MIN_YEAR} or later.`),
    annualDays: z
      .number({ error: 'Enter the annual days.' })
      .int('Enter whole days.')
      .min(1, 'Enter at least 1 day.'),
    carryOverAllowed: z.boolean(),
    carryOverExpiryDate: z.iso.date('Pick a valid date.').nullable(),
  })
  .superRefine((policy, context) => {
    const expiryDate = policy.carryOverExpiryDate;
    if (expiryDate === null) {
      return;
    }

    if (!policy.carryOverAllowed) {
      context.addIssue({
        code: 'custom',
        path: ['carryOverExpiryDate'],
        message: 'Leave empty when carry-over is not allowed.',
      });
      return;
    }

    if (Number(expiryDate.slice(0, 4)) <= policy.year) {
      context.addIssue({
        code: 'custom',
        path: ['carryOverExpiryDate'],
        message: `Pick a date after ${policy.year}.`,
      });
    }
  });

export type VacationPolicyInput = z.infer<typeof vacationPolicySchema>;
