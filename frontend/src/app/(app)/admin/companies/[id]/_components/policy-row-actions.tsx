'use client';

import { Pencil, Trash2 } from 'lucide-react';

import { ConfirmDialog } from '@/components/forms/confirm-dialog';
import { Button } from '@/components/ui/button';
import type { VacationPolicy } from '@/lib/api/vacation-policies';
import { deleteVacationPolicy } from '../actions';
import { PolicyFormDialog } from './policy-form-dialog';

export function PolicyRowActions({ policy }: { policy: VacationPolicy }) {
  function handleDelete() {
    return deleteVacationPolicy(policy.companyId, policy.id);
  }

  return (
    <div className="flex justify-end gap-1">
      <PolicyFormDialog companyId={policy.companyId} policy={policy}>
        <Button
          variant="ghost"
          size="icon-sm"
          aria-label={`Edit the ${policy.year} policy`}
        >
          <Pencil aria-hidden />
        </Button>
      </PolicyFormDialog>
      <ConfirmDialog
        title={`Delete the ${policy.year} policy?`}
        description="This can't be undone. Entitlements already created keep their days."
        confirmLabel="Delete"
        successMessage="Policy deleted."
        onConfirm={handleDelete}
      >
        <Button
          variant="ghost"
          size="icon-sm"
          aria-label={`Delete the ${policy.year} policy`}
        >
          <Trash2 aria-hidden />
        </Button>
      </ConfirmDialog>
    </div>
  );
}
