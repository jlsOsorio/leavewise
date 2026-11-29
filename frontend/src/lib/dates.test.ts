import { describe, expect, test } from 'vitest';

import { formatDate, parseIsoDate, toIsoDate } from './dates';

describe('parseIsoDate', () => {
  test('returns local midnight of that day', () => {
    const date = parseIsoDate('2028-04-30');

    expect(date?.getFullYear()).toBe(2028);
    expect(date?.getMonth()).toBe(3);
    expect(date?.getDate()).toBe(30);
    expect(date?.getHours()).toBe(0);
  });

  test('returns null for an invalid date', () => {
    expect(parseIsoDate('2028-02-30')).toBeNull();
  });
});

test('toIsoDate formats a local date as yyyy-MM-dd', () => {
  expect(toIsoDate(new Date(2028, 0, 5, 23, 59))).toBe('2028-01-05');
});

describe('formatDate', () => {
  test('formats an API date as dd/MM/yyyy', () => {
    expect(formatDate('2028-04-30')).toBe('30/04/2028');
  });

  test('returns the input unchanged when it is not a date', () => {
    expect(formatDate('not-a-date')).toBe('not-a-date');
  });
});
