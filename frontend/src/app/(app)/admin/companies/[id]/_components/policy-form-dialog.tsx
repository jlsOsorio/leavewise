'use client';

import { zodResolver } from '@hookform/resolvers/zod';
import { Loader2 } from 'lucide-react';
import { type ReactElement, useState } from 'react';
import { Controller, useForm, useWatch } from 'react-hook-form';
import { toast } from 'sonner';

import { DatePicker } from '@/components/forms/date-picker';
import { FormNumberField } from '@/components/forms/form-number-field';
import { showActionError } from '@/components/forms/show-action-error';
import { Button } from '@/components/ui/button';
import {
  Dialog,
  DialogClose,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from '@/components/ui/dialog';
import {
  Field,
  FieldDescription,
  FieldError,
  FieldLabel,
} from '@/components/ui/field';
import { Switch } from '@/components/ui/switch';
import type { ActionResult } from '@/lib/api/action-result';
import { errorMessage } from '@/lib/api/errors';
import type { VacationPolicy } from '@/lib/api/vacation-policies';
import {
  type VacationPolicyInput,
  vacationPolicySchema,
} from '@/lib/schemas/vacation-policy';
import { createVacationPolicy, updateVacationPolicy } from '../actions';

const DEFAULT_ANNUAL_DAYS = 22;

const FIELDS = [
  'year',
  'annualDays',
  'carryOverAllowed',
  'carryOverExpiryDate',
] as const satisfies (keyof VacationPolicyInput)[];

type PolicyFormDialogProps = {
  companyId: number;
  policy?: VacationPolicy;
  children: ReactElement;
};

export function PolicyFormDialog({
  companyId,
  policy,
  children,
}: PolicyFormDialogProps) {
  const [open, setOpen] = useState(false);

  function handleSaved() {
    setOpen(false);
  }

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>{children}</DialogTrigger>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>
            {policy ? 'Edit vacation policy' : 'New vacation policy'}
          </DialogTitle>
          <DialogDescription>
            Prefills the vacation entitlements of the company&apos;s users for
            that year.
          </DialogDescription>
        </DialogHeader>
        <PolicyForm
          companyId={companyId}
          policy={policy}
          onSaved={handleSaved}
        />
      </DialogContent>
    </Dialog>
  );
}

function PolicyForm({
  companyId,
  policy,
  onSaved,
}: {
  companyId: number;
  policy?: VacationPolicy;
  onSaved: () => void;
}) {
  const form = useForm<VacationPolicyInput>({
    resolver: zodResolver(vacationPolicySchema),
    defaultValues: {
      year: policy?.year,
      annualDays: policy?.annualDays ?? DEFAULT_ANNUAL_DAYS,
      carryOverAllowed: policy?.carryOverAllowed ?? true,
      carryOverExpiryDate: policy?.carryOverExpiryDate ?? null,
    },
  });

  async function onSubmit(values: VacationPolicyInput) {
    let result: ActionResult;
    try {
      result = policy
        ? await updateVacationPolicy(companyId, policy.id, values)
        : await createVacationPolicy(companyId, values);
    } catch {
      form.setError('root.server', {
        message: errorMessage('INTERNAL_ERROR'),
      });
      return;
    }

    if (result.ok) {
      toast.success(policy ? 'Policy updated.' : 'Policy created.');
      onSaved();
      return;
    }
    if (result.error.code === 'DUPLICATE') {
      form.setError('year', {
        message: 'This company already has a policy for this year.',
      });
      return;
    }
    showActionError(form, result.error, FIELDS);
  }

  function handleCarryOverChange(allowed: boolean) {
    form.setValue('carryOverAllowed', allowed, { shouldDirty: true });
    if (!allowed) {
      form.setValue('carryOverExpiryDate', null, { shouldDirty: true });
      form.clearErrors('carryOverExpiryDate');
    }
  }

  const { isSubmitting, errors } = form.formState;
  const carryOverAllowed = useWatch({
    control: form.control,
    name: 'carryOverAllowed',
  });

  return (
    <form
      noValidate
      onSubmit={form.handleSubmit(onSubmit)}
      className="space-y-4"
    >
      <div className="grid gap-4 sm:grid-cols-2">
        <FormNumberField
          control={form.control}
          name="year"
          label="Year"
          required
          min={2021}
          step={1}
        />
        <FormNumberField
          control={form.control}
          name="annualDays"
          label="Annual days"
          required
          min={1}
          step={1}
        />
      </div>
      <Controller
        control={form.control}
        name="carryOverAllowed"
        render={({ field }) => (
          <Field orientation="horizontal">
            <Switch
              id={field.name}
              ref={field.ref}
              checked={field.value}
              onCheckedChange={handleCarryOverChange}
              onBlur={field.onBlur}
            />
            <FieldLabel htmlFor={field.name}>
              Unused days carry over to the next year
            </FieldLabel>
          </Field>
        )}
      />
      <Controller
        control={form.control}
        name="carryOverExpiryDate"
        render={({ field, fieldState }) => {
          const descriptionId = `${field.name}-description`;
          const errorId = `${field.name}-error`;
          return (
            <Field data-invalid={fieldState.invalid}>
              <FieldLabel htmlFor={field.name}>
                Carried-over days expire on
              </FieldLabel>
              <DatePicker
                id={field.name}
                ref={field.ref}
                value={field.value}
                onChange={field.onChange}
                placeholder="Never"
                disabled={!carryOverAllowed}
                invalid={fieldState.invalid}
                describedBy={
                  fieldState.invalid
                    ? `${descriptionId} ${errorId}`
                    : descriptionId
                }
              />
              <FieldDescription id={descriptionId}>
                Optional. Must be after the policy year.
              </FieldDescription>
              {fieldState.invalid && (
                <FieldError id={errorId} errors={[fieldState.error]} />
              )}
            </Field>
          );
        }}
      />
      {errors.root?.server && (
        <FieldError>{errors.root.server.message}</FieldError>
      )}
      <DialogFooter>
        <DialogClose asChild>
          <Button variant="outline">Cancel</Button>
        </DialogClose>
        <Button type="submit" disabled={isSubmitting}>
          {isSubmitting && <Loader2 className="animate-spin" aria-hidden />}
          Save
        </Button>
      </DialogFooter>
    </form>
  );
}
