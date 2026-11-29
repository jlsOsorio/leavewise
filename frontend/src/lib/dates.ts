import { format, isValid, parse } from 'date-fns';

const ISO_DATE = 'yyyy-MM-dd';
const DISPLAY_DATE = 'dd/MM/yyyy';

export function parseIsoDate(isoDate: string): Date | null {
  const date = parse(isoDate, ISO_DATE, new Date());
  return isValid(date) ? date : null;
}

export function toIsoDate(date: Date): string {
  return format(date, ISO_DATE);
}

export function formatDate(isoDate: string): string {
  const date = parseIsoDate(isoDate);
  return date ? format(date, DISPLAY_DATE) : isoDate;
}
