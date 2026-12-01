import { Suspense } from 'react';

import { OrderStatsErrorBoundary } from './_components/order-error-boundaries';
import { OrderSearchSection, OrderSearchSectionSkeleton } from './_components/order-search-section';
import { OrderStats, OrderStatsSkeleton } from './_components/order-stats';

export default function AdminOrdersPage({ searchParams }: PageProps<'/admin/orders'>) {
	return (
		<div className='grid grid-cols-1 gap-md'>
			<div>
				<h1 className='text-heading-h2'>주문 · 배송</h1>
				<p className='mt-2xs text-body-medium text-text-secondary'>
					매일 오후 2시에 집계되어 같은 이메일·주소의 주문이 하나의 배송으로 묶입니다. 배송 상태는
					시스템이 자동으로 바꿉니다.
				</p>
			</div>
			<OrderStatsErrorBoundary>
				<Suspense fallback={<OrderStatsSkeleton />}>
					<OrderStats />
				</Suspense>
			</OrderStatsErrorBoundary>
			<Suspense fallback={<OrderSearchSectionSkeleton />}>
				<OrderSearchSection searchParams={searchParams} />
			</Suspense>
		</div>
	);
}
