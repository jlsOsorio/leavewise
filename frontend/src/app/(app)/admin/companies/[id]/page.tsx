import { ArrowLeft } from 'lucide-react';
import type { Metadata } from 'next';
import Link from 'next/link';
import { notFound } from 'next/navigation';

import { PageHeader } from '@/components/layout/page-header';
import { ApiError } from '@/lib/api/api-error';
import type { Company } from '@/lib/api/companies';
import type { LocationDetails } from '@/lib/api/locations';
import { resourceIdSchema } from '@/lib/api/mutate';
import type { Page } from '@/lib/api/page';
import { serverApi } from '@/lib/api/server';
import type { VacationPolicy } from '@/lib/api/vacation-policies';
import type { WorkSchedule } from '@/lib/api/work-schedules';
import { pageParam } from '@/lib/search-params';
import { LocationsSection } from './_components/locations-section';
import { PoliciesSection } from './_components/policies-section';
import { WorkScheduleCard } from './_components/work-schedule-card';

export const metadata: Metadata = { title: 'Company details' };

const COMPANIES_PATH = '/admin/companies';

export default async function CompanyDetailsPage({
  params,
  searchParams,
}: PageProps<'/admin/companies/[id]'>) {
  const parsedId = resourceIdSchema.safeParse(Number((await params).id));
  if (!parsedId.success) {
    notFound();
  }
  const companyId = parsedId.data;
  const query = await searchParams;
  const locationPage = pageParam(query.page);
  const policyPage = pageParam(query.policyPage);

  const [company, schedule, policies, locations] = await orNotFound(
    Promise.all([
      serverApi<Company>(`/companies/${companyId}`),
      findWorkSchedule(companyId),
      serverApi<Page<VacationPolicy>>(
        `/companies/${companyId}/vacation-policies`,
        { query: { page: policyPage, sort: 'year,desc' } },
      ),
      serverApi<Page<LocationDetails>>(`/companies/${companyId}/locations`, {
        query: { page: locationPage, sort: 'name,asc' },
      }),
    ]),
  );

  function pageHref(pages: { page: number; policyPage: number }): string {
    return `${COMPANIES_PATH}/${companyId}?page=${pages.page}&policyPage=${pages.policyPage}`;
  }

  function locationPageHref(target: number): string {
    return pageHref({ page: target, policyPage });
  }

  function policyPageHref(target: number): string {
    return pageHref({ page: locationPage, policyPage: target });
  }

  return (
    <>
      <Link
        href={COMPANIES_PATH}
        className="mb-4 inline-flex items-center gap-1 text-sm text-muted-foreground hover:text-foreground"
      >
        <ArrowLeft className="size-4" aria-hidden />
        Companies
      </Link>
      <PageHeader
        title={company.name}
        description="The company's work schedule, vacation policies and locations."
      />
      <WorkScheduleCard companyId={companyId} schedule={schedule} />
      <PoliciesSection
        companyId={companyId}
        companyName={company.name}
        policies={policies}
        pageHref={policyPageHref}
      />
      <LocationsSection
        companyId={companyId}
        companyName={company.name}
        locations={locations}
        pageHref={locationPageHref}
      />
    </>
  );
}

async function findWorkSchedule(
  companyId: number,
): Promise<WorkSchedule | null> {
  try {
    return await serverApi<WorkSchedule>(
      `/companies/${companyId}/work-schedule`,
    );
  } catch (error) {
    if (error instanceof ApiError && error.status === 404) {
      return null;
    }
    throw error;
  }
}

async function orNotFound<T>(request: Promise<T>): Promise<T> {
  try {
    return await request;
  } catch (error) {
    if (error instanceof ApiError && error.status === 404) {
      notFound();
    }
    throw error;
  }
}
