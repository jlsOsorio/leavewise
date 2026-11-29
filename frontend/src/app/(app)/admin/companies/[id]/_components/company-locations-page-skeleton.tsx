import { TableSkeleton } from '@/components/layout/table-skeleton';
import { Skeleton } from '@/components/ui/skeleton';

export function CompanyLocationsPageSkeleton() {
  return (
    <div aria-hidden>
      <Skeleton className="mb-4 h-5 w-24" />
      <div className="mb-6 space-y-2">
        <Skeleton className="h-8 w-56" />
        <Skeleton className="h-5 w-96 max-w-full" />
      </div>
      <WorkScheduleCardSkeleton />
      <div className="mb-8">
        <SectionHeaderSkeleton />
        <TableSkeleton columns={5} />
      </div>
      <SectionHeaderSkeleton />
      <TableSkeleton columns={4} />
    </div>
  );
}

function SectionHeaderSkeleton() {
  return (
    <div className="mb-4 flex flex-wrap items-end justify-between gap-4">
      <div className="space-y-2">
        <Skeleton className="h-6 w-36" />
        <Skeleton className="h-5 w-96 max-w-full" />
      </div>
      <Skeleton className="h-8 w-36" />
    </div>
  );
}

function WorkScheduleCardSkeleton() {
  return (
    <div className="mb-8 space-y-6 rounded-xl p-4 ring-1 ring-foreground/10">
      <div className="space-y-2">
        <Skeleton className="h-5 w-32" />
        <Skeleton className="h-4 w-80 max-w-full" />
      </div>
      <Skeleton className="h-8 w-full max-w-sm" />
      <div className="grid grid-cols-2 gap-3 sm:grid-cols-4 lg:grid-cols-7">
        {Array.from({ length: 7 }, (_, index) => (
          <Skeleton key={index} className="h-5 w-24" />
        ))}
      </div>
      <Skeleton className="h-8 w-32" />
    </div>
  );
}
