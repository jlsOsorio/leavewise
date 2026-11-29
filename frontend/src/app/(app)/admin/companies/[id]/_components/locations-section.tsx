import { Plus } from 'lucide-react';

import { type Column, DataTable } from '@/components/layout/data-table';
import { Button } from '@/components/ui/button';
import type { LocationDetails } from '@/lib/api/locations';
import type { Page } from '@/lib/api/page';
import { LocationFormDialog } from './location-form-dialog';
import { LocationRowActions } from './location-row-actions';
import { municipalityLabel } from './municipality-label';

const COLUMNS: Column<LocationDetails>[] = [
  { key: 'name', header: 'Name', cell: (row) => row.name },
  { key: 'address', header: 'Address', cell: (row) => row.address ?? '—' },
  {
    key: 'municipality',
    header: 'Municipality',
    cell: (row) => municipalityLabel(row.municipality),
  },
  {
    key: 'actions',
    header: 'Actions',
    align: 'right',
    cell: (row) => <LocationRowActions location={row} />,
  },
];

type LocationsSectionProps = {
  companyId: number;
  companyName: string;
  locations: Page<LocationDetails>;
  pageHref: (page: number) => string;
};

export function LocationsSection({
  companyId,
  companyName,
  locations,
  pageHref,
}: LocationsSectionProps) {
  return (
    <section aria-labelledby="locations-heading">
      <div className="mb-4 flex flex-wrap items-end justify-between gap-4">
        <div className="space-y-1">
          <h2 id="locations-heading" className="text-lg">
            Locations
          </h2>
          <p className="text-muted-foreground">
            The municipality of each location decides its municipal holiday.
          </p>
        </div>
        <LocationFormDialog companyId={companyId}>
          <Button>
            <Plus aria-hidden />
            New location
          </Button>
        </LocationFormDialog>
      </div>
      <DataTable
        caption={`Locations of ${companyName}`}
        columns={COLUMNS}
        rows={locations.content}
        rowKey={(row) => row.id}
        pageInfo={locations}
        pageHref={pageHref}
        empty={
          <p className="text-center text-muted-foreground">No locations yet.</p>
        }
      />
    </section>
  );
}
