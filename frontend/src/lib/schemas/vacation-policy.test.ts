import { describe, expect, test } from 'vitest';

import { vacationPolicySchema } from './vacation-policy';

const policy = {
  year: 2027,
  annualDays: 22,
  carryOverAllowed: true,
  carryOverExpiryDate: '2028-04-30',
};

function firstIssue(input: object) {
  return vacationPolicySchema.safeParse(input).error?.issues[0];
}

describe('vacationPolicySchema', () => {
  test('accepts a policy whose carry-over expires in a later year', () => {
    expect(vacationPolicySchema.parse(policy)).toEqual(policy);
  });

  test('accepts carry-over without an expiry date', () => {
    const input = { ...policy, carryOverExpiryDate: null };

    expect(vacationPolicySchema.safeParse(input).success).toBe(true);
  });

  test('rejects a year before 2021', () => {
    expect(firstIssue({ ...policy, year: 2020 })).toMatchObject({
      path: ['year'],
      message: 'Enter 2021 or later.',
    });
  });

  test('rejects an empty year', () => {
    expect(firstIssue({ ...policy, year: Number.NaN })).toMatchObject({
      path: ['year'],
      message: 'Enter the year.',
    });
  });

  test('rejects zero annual days', () => {
    expect(firstIssue({ ...policy, annualDays: 0 })).toMatchObject({
      path: ['annualDays'],
      message: 'Enter at least 1 day.',
    });
  });

  test('rejects an expiry date when carry-over is not allowed', () => {
    expect(firstIssue({ ...policy, carryOverAllowed: false })).toMatchObject({
      path: ['carryOverExpiryDate'],
      message: 'Leave empty when carry-over is not allowed.',
    });
  });

  test('rejects an expiry date within the policy year', () => {
    const input = { ...policy, carryOverExpiryDate: '2027-12-31' };

    expect(firstIssue(input)).toMatchObject({
      path: ['carryOverExpiryDate'],
      message: 'Pick a date after 2027.',
    });
  });
});
