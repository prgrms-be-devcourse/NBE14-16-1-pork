import { Suspense, type ReactNode } from 'react';
import { connection } from 'next/server';

import { parseAdminOrderSearch, parseOrderId, type SearchParams } from '@/lib/admin-orders';
import { getKstToday } from '@/lib/kst-date';

import { OrderDateRangeFilter } from './order-date-range-filter';
import { OrderDetail } from './order-detail';
import { OrderDetailSheet } from './order-detail-sheet';
import { OrderDetailSkeleton } from './order-detail-skeleton';
import { OrderDetailErrorBoundary, OrderTableErrorBoundary } from './order-error-boundaries';
import { OrderFilterPanel, OrderFilterPanelSkeleton } from './order-filter-panel';
import { OrderResetButton } from './order-reset-button';
import { OrderSearchInput } from './order-search-input';
import { OrderSearchNavigationProvider, PendingArea } from './order-search-navigation';
import { OrderStatusFilter } from './order-status-filter';
import { OrderTable, OrderTableSkeleton } from './order-table';

const FILTER_ROWS = {
	status: { id: 'order-filter-status', label: '주문 상태' },
	date: { id: 'order-filter-date', label: '주문일' },
	keyword: { id: 'order-filter-keyword', label: '검색어' },
} as const;

function FilterRow({
	id,
	label,
	action,
	children,
}: {
	id: string;
	label: string;
	action?: ReactNode;
	children: ReactNode;
}) {
	return (
		<div className='grid grid-cols-[minmax(0,1fr)_auto] items-center gap-x-md gap-y-xs lg:min-h-9 lg:grid-cols-[4rem_minmax(0,1fr)_auto]'>
			<span id={id} className='col-start-1 row-start-1 text-body-medium-strong'>
				{label}
			</span>
			{action && <div className='col-start-2 row-start-1 lg:col-start-3'>{action}</div>}
			<div className='col-span-2 row-start-2 flex min-w-0 flex-wrap items-center gap-sm lg:col-span-1 lg:col-start-2 lg:row-start-1'>
				{children}
			</div>
		</div>
	);
}

export async function OrderSearchSection({
	searchParams,
}: {
	searchParams: Promise<SearchParams>;
}) {
	const params = await searchParams;
	const search = parseAdminOrderSearch(params);
	const orderId = parseOrderId(params);
	await connection();

	return (
		<OrderSearchNavigationProvider search={search} orderId={orderId}>
			<OrderFilterPanel>
				<FilterRow {...FILTER_ROWS.status} action={<OrderResetButton />}>
					<OrderStatusFilter labelledBy={FILTER_ROWS.status.id} />
				</FilterRow>
				<FilterRow {...FILTER_ROWS.date}>
					<OrderDateRangeFilter today={getKstToday()} labelledBy={FILTER_ROWS.date.id} />
				</FilterRow>
				<FilterRow {...FILTER_ROWS.keyword}>
					<OrderSearchInput />
				</FilterRow>
			</OrderFilterPanel>
			<PendingArea>
				<OrderTableErrorBoundary>
					<Suspense fallback={<OrderTableSkeleton />}>
						<OrderTable search={search} />
					</Suspense>
				</OrderTableErrorBoundary>
			</PendingArea>
			<OrderDetailSheet orderId={orderId}>
				{orderId !== null && (
					<OrderDetailErrorBoundary key={orderId} orderId={orderId}>
						<Suspense fallback={<OrderDetailSkeleton orderId={orderId} />}>
							<OrderDetail orderId={orderId} />
						</Suspense>
					</OrderDetailErrorBoundary>
				)}
			</OrderDetailSheet>
		</OrderSearchNavigationProvider>
	);
}

export function OrderSearchSectionSkeleton() {
	return (
		<>
			<OrderFilterPanelSkeleton>
				{Object.values(FILTER_ROWS).map(({ id, label }) => (
					<FilterRow key={id} id={`${id}-skeleton`} label={label}>
						<div className='h-9 w-full rounded-md bg-bg-placeholder' />
					</FilterRow>
				))}
			</OrderFilterPanelSkeleton>
			<OrderTableSkeleton />
		</>
	);
}
