import { Plus } from 'lucide-react';

import { type Column, DataTable } from '@/components/layout/data-table';
import { Button } from '@/components/ui/button';
import type { Page } from '@/lib/api/page';
import type { VacationPolicy } from '@/lib/api/vacation-policies';
import { formatDate } from '@/lib/dates';
import { PolicyFormDialog } from './policy-form-dialog';
import { PolicyRowActions } from './policy-row-actions';

const COLUMNS: Column<VacationPolicy>[] = [
  { key: 'year', header: 'Year', cell: (row) => row.year },
  { key: 'annualDays', header: 'Annual days', cell: (row) => row.annualDays },
  {
    key: 'carryOver',
    header: 'Carry-over',
    cell: (row) => (row.carryOverAllowed ? 'Yes' : 'No'),
  },
  {
    key: 'expiry',
    header: 'Carry-over expires',
    cell: (row) =>
      row.carryOverExpiryDate ? formatDate(row.carryOverExpiryDate) : '—',
  },
  {
    key: 'actions',
    header: 'Actions',
    align: 'right',
    cell: (row) => <PolicyRowActions policy={row} />,
  },
];

type PoliciesSectionProps = {
  companyId: number;
  companyName: string;
  policies: Page<VacationPolicy>;
  pageHref: (page: number) => string;
};

export function PoliciesSection({
  companyId,
  companyName,
  policies,
  pageHref,
}: PoliciesSectionProps) {
  return (
    <section aria-labelledby="policies-heading" className="mb-8">
      <div className="mb-4 flex flex-wrap items-end justify-between gap-4">
        <div className="space-y-1">
          <h2 id="policies-heading" className="text-lg">
            Vacation policies
          </h2>
          <p className="text-muted-foreground">
            Default vacation days per year, used to prefill entitlements.
          </p>
        </div>
        <PolicyFormDialog companyId={companyId}>
          <Button>
            <Plus aria-hidden />
            New policy
          </Button>
        </PolicyFormDialog>
      </div>
      <DataTable
        caption={`Vacation policies of ${companyName}`}
        columns={COLUMNS}
        rows={policies.content}
        rowKey={(row) => row.id}
        pageInfo={policies}
        pageHref={pageHref}
        empty={
          <p className="text-center text-muted-foreground">
            No vacation policies yet.
          </p>
        }
      />
    </section>
  );
}
