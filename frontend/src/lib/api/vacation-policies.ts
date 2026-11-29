export type VacationPolicy = {
  id: number;
  companyId: number;
  year: number;
  annualDays: number;
  carryOverAllowed: boolean;
  carryOverExpiryDate: string | null;
};
