'use client';

import { zodResolver } from '@hookform/resolvers/zod';
import { Loader2 } from 'lucide-react';
import { Controller, useForm } from 'react-hook-form';
import { toast } from 'sonner';

import { FormTextField } from '@/components/forms/form-text-field';
import { showActionError } from '@/components/forms/show-action-error';
import { Button } from '@/components/ui/button';
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from '@/components/ui/card';
import {
  Field,
  FieldError,
  FieldLabel,
  FieldLegend,
  FieldSet,
} from '@/components/ui/field';
import { Switch } from '@/components/ui/switch';
import type { ActionResult } from '@/lib/api/action-result';
import { errorMessage } from '@/lib/api/errors';
import {
  DEFAULT_WORK_SCHEDULE_DAYS,
  type WorkSchedule,
} from '@/lib/api/work-schedules';
import {
  type WorkScheduleInput,
  workScheduleSchema,
} from '@/lib/schemas/work-schedule';
import { saveWorkSchedule } from '../actions';

const FIELDS = ['name'] as const satisfies (keyof WorkScheduleInput)[];

const DEFAULT_NAME = 'Standard week';

const DAY_NAMES = [
  'Monday',
  'Tuesday',
  'Wednesday',
  'Thursday',
  'Friday',
  'Saturday',
  'Sunday',
];

type WorkScheduleCardProps = {
  companyId: number;
  schedule: WorkSchedule | null;
};

export function WorkScheduleCard({
  companyId,
  schedule,
}: WorkScheduleCardProps) {
  const form = useForm<WorkScheduleInput>({
    resolver: zodResolver(workScheduleSchema),
    defaultValues: {
      name: schedule?.name ?? DEFAULT_NAME,
      days: schedule?.days ?? DEFAULT_WORK_SCHEDULE_DAYS,
    },
  });

  async function onSubmit(values: WorkScheduleInput) {
    let result: ActionResult;
    try {
      result = await saveWorkSchedule(companyId, values);
    } catch {
      form.setError('root.server', {
        message: errorMessage('INTERNAL_ERROR'),
      });
      return;
    }

    if (result.ok) {
      toast.success('Work schedule saved.');
      return;
    }
    showActionError(form, result.error, FIELDS);
  }

  const { isSubmitting, errors } = form.formState;
  const days = form.getValues('days');

  return (
    <Card className="mb-8">
      <CardHeader>
        <CardTitle>
          <h2>Work schedule</h2>
        </CardTitle>
        <CardDescription>
          {schedule
            ? 'Vacation days count only the days the company works.'
            : 'Not set yet: Monday to Friday count as working days until you save one.'}
        </CardDescription>
      </CardHeader>
      <CardContent>
        <form
          noValidate
          onSubmit={form.handleSubmit(onSubmit)}
          className="space-y-6"
        >
          <FormTextField
            control={form.control}
            name="name"
            label="Name"
            required
            autoComplete="off"
            className="max-w-sm"
          />
          <FieldSet>
            <FieldLegend variant="label">Working days</FieldLegend>
            <div className="grid grid-cols-2 gap-3 sm:grid-cols-4 lg:grid-cols-7">
              {days.map((day, index) => (
                <Controller
                  key={day.dayOfWeek}
                  control={form.control}
                  name={`days.${index}.isWorkingDay`}
                  render={({ field }) => (
                    <Field orientation="horizontal">
                      <Switch
                        id={field.name}
                        ref={field.ref}
                        checked={field.value}
                        onCheckedChange={field.onChange}
                        onBlur={field.onBlur}
                      />
                      <FieldLabel htmlFor={field.name}>
                        {DAY_NAMES[day.dayOfWeek - 1]}
                      </FieldLabel>
                    </Field>
                  )}
                />
              ))}
            </div>
          </FieldSet>
          {errors.root?.server && (
            <FieldError>{errors.root.server.message}</FieldError>
          )}
          <Button type="submit" disabled={isSubmitting}>
            {isSubmitting && <Loader2 className="animate-spin" aria-hidden />}
            Save schedule
          </Button>
        </form>
      </CardContent>
    </Card>
  );
}
