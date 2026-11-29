'use client';

import { CalendarIcon } from 'lucide-react';
import { type Ref, useState } from 'react';

import { Button } from '@/components/ui/button';
import { Calendar } from '@/components/ui/calendar';
import {
  Popover,
  PopoverContent,
  PopoverTrigger,
} from '@/components/ui/popover';
import { formatDate, parseIsoDate, toIsoDate } from '@/lib/dates';

const MONDAY = 1;

type DatePickerProps = {
  id: string;
  ref?: Ref<HTMLButtonElement>;
  value: string | null;
  onChange: (value: string | null) => void;
  placeholder?: string;
  disabled?: boolean;
  invalid?: boolean;
  describedBy?: string;
};

export function DatePicker({
  id,
  ref,
  value,
  onChange,
  placeholder = 'Pick a date',
  disabled = false,
  invalid = false,
  describedBy,
}: DatePickerProps) {
  const [open, setOpen] = useState(false);
  const selected = value ? (parseIsoDate(value) ?? undefined) : undefined;

  function handleSelect(date: Date | undefined) {
    onChange(date ? toIsoDate(date) : null);
    setOpen(false);
  }

  function handleClear() {
    onChange(null);
    setOpen(false);
  }

  return (
    <Popover open={open} onOpenChange={setOpen}>
      <PopoverTrigger asChild>
        <Button
          ref={ref}
          id={id}
          type="button"
          variant="outline"
          disabled={disabled}
          aria-invalid={invalid}
          aria-describedby={describedBy}
          className="w-full justify-between font-normal"
        >
          {value ? (
            formatDate(value)
          ) : (
            <span className="text-muted-foreground">{placeholder}</span>
          )}
          <CalendarIcon className="opacity-50" aria-hidden />
        </Button>
      </PopoverTrigger>
      <PopoverContent align="start" className="w-auto p-0">
        <Calendar
          mode="single"
          selected={selected}
          defaultMonth={selected}
          onSelect={handleSelect}
          weekStartsOn={MONDAY}
          autoFocus
        />
        {value && (
          <Button
            type="button"
            variant="ghost"
            size="sm"
            className="m-2 mt-0"
            onClick={handleClear}
          >
            Clear
          </Button>
        )}
      </PopoverContent>
    </Popover>
  );
}
