'use client';

import { RotateCcwIcon } from 'lucide-react';

import { hasSearchCondition } from '@/lib/admin-orders';

import { useOrderSearchNavigation } from './order-search-navigation';

export function OrderResetButton() {
	const { search, resetConditions } = useOrderSearchNavigation();

	return (
		<button
			type='button'
			disabled={!hasSearchCondition(search)}
			className='inline-flex h-9 shrink-0 items-center gap-2xs rounded-md px-xs text-body-medium text-text-secondary outline-none hover:text-text-primary focus-visible:ring-3 focus-visible:ring-ring/50 disabled:pointer-events-none disabled:text-text-placeholder'
			onClick={resetConditions}>
			<RotateCcwIcon aria-hidden='true' className='size-4' />
			조건 초기화
		</button>
	);
}
