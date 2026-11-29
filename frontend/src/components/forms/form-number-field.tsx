'use client';

import type { ChangeEvent, ComponentProps } from 'react';
import {
  type Control,
  Controller,
  type FieldPath,
  type FieldValues,
} from 'react-hook-form';

import { Field, FieldError, FieldLabel } from '@/components/ui/field';
import { Input } from '@/components/ui/input';
import { RequiredMark } from './required-mark';

type FormNumberFieldProps<TValues extends FieldValues> = {
  control: Control<TValues>;
  name: FieldPath<TValues>;
  label: string;
  required?: boolean;
} & Omit<
  ComponentProps<'input'>,
  'name' | 'id' | 'type' | 'value' | 'defaultValue' | 'onChange'
>;

export function FormNumberField<TValues extends FieldValues>({
  control,
  name,
  label,
  required = false,
  ...inputProps
}: FormNumberFieldProps<TValues>) {
  return (
    <Controller
      control={control}
      name={name}
      render={({ field, fieldState }) => {
        const errorId = `${field.name}-error`;
        const value: unknown = field.value;

        function handleChange(event: ChangeEvent<HTMLInputElement>) {
          field.onChange(event.target.valueAsNumber);
        }

        return (
          <Field data-invalid={fieldState.invalid}>
            <FieldLabel htmlFor={field.name}>
              {label}
              {required && <RequiredMark />}
            </FieldLabel>
            <Input
              {...inputProps}
              ref={field.ref}
              id={field.name}
              name={field.name}
              type="number"
              inputMode="numeric"
              value={
                typeof value === 'number' && !Number.isNaN(value) ? value : ''
              }
              onChange={handleChange}
              onBlur={field.onBlur}
              required={required}
              aria-invalid={fieldState.invalid}
              aria-describedby={fieldState.invalid ? errorId : undefined}
            />
            {fieldState.invalid && (
              <FieldError id={errorId} errors={[fieldState.error]} />
            )}
          </Field>
        );
      }}
    />
  );
}
