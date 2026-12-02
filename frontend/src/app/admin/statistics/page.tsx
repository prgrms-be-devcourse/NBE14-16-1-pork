import { Suspense } from 'react';
import { connection } from 'next/server';

import { parseStatisticsQuery, type StatisticsSearchParams } from '@/lib/admin-statistics';
import { getKstToday } from '@/lib/kst-date';

import { SalesSection, SalesSkeleton } from './_components/sales-section';
import { StatisticsErrorBoundary } from './_components/statistics-error-boundary';
import { StatisticsFilter } from './_components/statistics-filter';
import { TopProductsSection, TopProductsSkeleton } from './_components/top-products-section';

export default function AdminStatisticsPage({ searchParams }: PageProps<'/admin/statistics'>) {
	return (
		<div className='flex min-w-0 flex-col gap-md'>
			<div>
				<h1 className='text-heading-h2'>관리자 통계</h1>
				<p className='mt-2xs text-body-medium text-text-secondary'>
					주문 접수일 기준 매출 및 상품 판매 현황을 확인합니다.
				</p>
			</div>

			<Suspense
				fallback={
					<p role='status' className='text-body-medium text-text-secondary'>
						조회 조건을 불러오는 중…
					</p>
				}>
				<StatisticsContent searchParams={searchParams} />
			</Suspense>
		</div>
	);
}

async function StatisticsContent({
	searchParams,
}: {
	searchParams: Promise<StatisticsSearchParams>;
}) {
	const params = await searchParams;
	await connection();

	const today = getKstToday();
	const { query, error } = parseStatisticsQuery(params, today);
	const rangeKey = `${query.startDate}:${query.endDate}`;
	const queryKey = `${rangeKey}:${query.period}`;

	return (
		<>
			<StatisticsFilter key={queryKey} query={query} today={today} />

			{error ? (
				<p
					role='alert'
					className='rounded-lg border border-border-danger bg-bg-surface p-md text-text-danger'>
					{error} 조회 조건을 다시 선택해 주세요.
				</p>
			) : (
				<>
					<p className='text-body-small text-text-secondary'>
						조회 기간: {query.startDate} ~ {query.endDate} ·{' '}
						{query.period === 'DAILY' ? '일별' : '월별'}
					</p>

					<StatisticsErrorBoundary key={`sales:${queryKey}`}>
						<Suspense fallback={<SalesSkeleton />}>
							<SalesSection query={query} />
						</Suspense>
					</StatisticsErrorBoundary>

					<StatisticsErrorBoundary key={`products:${rangeKey}`}>
						<Suspense fallback={<TopProductsSkeleton />}>
							<TopProductsSection query={query} />
						</Suspense>
					</StatisticsErrorBoundary>
				</>
			)}
		</>
	);
}
