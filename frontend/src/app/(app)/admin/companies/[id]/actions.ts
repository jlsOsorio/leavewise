'use server';

import { type ActionResult, validationFailure } from '@/lib/api/action-result';
import { mutate, resourceIdSchema } from '@/lib/api/mutate';
import { serverApi } from '@/lib/api/server';
import { type LocationInput, locationSchema } from '@/lib/schemas/location';
import {
  type VacationPolicyInput,
  vacationPolicySchema,
} from '@/lib/schemas/vacation-policy';
import {
  type WorkScheduleInput,
  workScheduleSchema,
} from '@/lib/schemas/work-schedule';

function companyPath(companyId: number): string {
  return `/admin/companies/${companyId}`;
}

export async function createLocation(
  companyId: number,
  input: LocationInput,
): Promise<ActionResult> {
  const parsed = locationSchema.safeParse(input);
  if (!parsed.success) {
    return validationFailure(parsed.error);
  }
  const validCompanyId = resourceIdSchema.parse(companyId);
  return mutate(
    () =>
      serverApi(`/companies/${validCompanyId}/locations`, {
        method: 'POST',
        body: parsed.data,
      }),
    companyPath(validCompanyId),
  );
}

export async function updateLocation(
  companyId: number,
  id: number,
  input: LocationInput,
): Promise<ActionResult> {
  const parsed = locationSchema.safeParse(input);
  if (!parsed.success) {
    return validationFailure(parsed.error);
  }
  const validCompanyId = resourceIdSchema.parse(companyId);
  const locationId = resourceIdSchema.parse(id);
  return mutate(
    () =>
      serverApi(`/locations/${locationId}`, {
        method: 'PUT',
        body: parsed.data,
      }),
    companyPath(validCompanyId),
  );
}

export async function deleteLocation(
  companyId: number,
  id: number,
): Promise<ActionResult> {
  const validCompanyId = resourceIdSchema.parse(companyId);
  const locationId = resourceIdSchema.parse(id);
  return mutate(
    () => serverApi<void>(`/locations/${locationId}`, { method: 'DELETE' }),
    companyPath(validCompanyId),
  );
}

// Creates the company's schedule on the first save and replaces it afterwards
export async function saveWorkSchedule(
  companyId: number,
  input: WorkScheduleInput,
): Promise<ActionResult> {
  const parsed = workScheduleSchema.safeParse(input);
  if (!parsed.success) {
    return validationFailure(parsed.error);
  }
  const validCompanyId = resourceIdSchema.parse(companyId);
  return mutate(
    () =>
      serverApi(`/companies/${validCompanyId}/work-schedule`, {
        method: 'PUT',
        body: parsed.data,
      }),
    companyPath(validCompanyId),
  );
}

export async function createVacationPolicy(
  companyId: number,
  input: VacationPolicyInput,
): Promise<ActionResult> {
  const parsed = vacationPolicySchema.safeParse(input);
  if (!parsed.success) {
    return validationFailure(parsed.error);
  }
  const validCompanyId = resourceIdSchema.parse(companyId);
  return mutate(
    () =>
      serverApi(`/companies/${validCompanyId}/vacation-policies`, {
        method: 'POST',
        body: parsed.data,
      }),
    companyPath(validCompanyId),
  );
}

export async function updateVacationPolicy(
  companyId: number,
  id: number,
  input: VacationPolicyInput,
): Promise<ActionResult> {
  const parsed = vacationPolicySchema.safeParse(input);
  if (!parsed.success) {
    return validationFailure(parsed.error);
  }
  const validCompanyId = resourceIdSchema.parse(companyId);
  const policyId = resourceIdSchema.parse(id);
  return mutate(
    () =>
      serverApi(`/vacation-policies/${policyId}`, {
        method: 'PUT',
        body: parsed.data,
      }),
    companyPath(validCompanyId),
  );
}

export async function deleteVacationPolicy(
  companyId: number,
  id: number,
): Promise<ActionResult> {
  const validCompanyId = resourceIdSchema.parse(companyId);
  const policyId = resourceIdSchema.parse(id);
  return mutate(
    () =>
      serverApi<void>(`/vacation-policies/${policyId}`, { method: 'DELETE' }),
    companyPath(validCompanyId),
  );
}
