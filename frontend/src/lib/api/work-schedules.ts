export type WorkScheduleDay = {
  dayOfWeek: number;
  isWorkingDay: boolean;
};

export type WorkSchedule = {
  id: number;
  companyId: number;
  name: string;
  days: WorkScheduleDay[];
};

export const DEFAULT_WORK_SCHEDULE_DAYS: WorkScheduleDay[] = [
  1, 2, 3, 4, 5, 6, 7,
].map((dayOfWeek) => ({ dayOfWeek, isWorkingDay: dayOfWeek <= 5 }));
