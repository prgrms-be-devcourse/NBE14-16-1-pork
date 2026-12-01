'use client';

import { ORDER_STATUS_LABELS, ORDER_STATUSES, type OrderStatus } from '@/lib/admin-orders';

import { FilterChip } from './filter-chip';
import { useOrderSearchNavigation } from './order-search-navigation';

const OPTIONS: { value: OrderStatus | undefined; label: string }[] = [
	{ value: undefined, label: '전체' },
	...ORDER_STATUSES.map((status) => ({ value: status, label: ORDER_STATUS_LABELS[status] })),
];

export function OrderStatusFilter({ labelledBy }: { labelledBy: string }) {
	const { search, updateCondition } = useOrderSearchNavigation();

	return (
		<div role='group' aria-labelledby={labelledBy} className='flex flex-wrap gap-2xs'>
			{OPTIONS.map(({ value, label }) => (
				<FilterChip
					key={label}
					active={search.status === value}
					onClick={() => updateCondition({ status: value })}>
					{label}
				</FilterChip>
			))}
		</div>
	);
}
