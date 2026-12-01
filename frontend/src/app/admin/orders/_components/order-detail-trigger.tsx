'use client';

import type { ReactNode } from 'react';

import { cn } from '@/lib/utils';

import { useOrderSearchNavigation } from './order-search-navigation';

export function OrderRowFrame({ orderId, children }: { orderId: number; children: ReactNode }) {
	const { selectedOrderId, openOrder } = useOrderSearchNavigation();
	const selected = selectedOrderId === orderId;

	return (
		<tr
			data-order-row
			aria-selected={selected}
			onClick={() => openOrder(orderId)}
			className={cn(
				'cursor-pointer border-b border-border-subtle transition-colors last:border-b-0 hover:bg-bg-subtle motion-reduce:transition-none',
				selected && 'bg-bg-muted hover:bg-bg-muted'
			)}>
			{children}
		</tr>
	);
}

export function OrderNumberButton({ orderId }: { orderId: number }) {
	const { openOrder } = useOrderSearchNavigation();

	return (
		<button
			type='button'
			aria-label={`주문 #${orderId} 상세 보기`}
			onClick={(event) => {
				event.stopPropagation();
				openOrder(orderId);
			}}
			className='rounded-sm tabular-nums underline-offset-2 hover:underline focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none'>
			#{orderId}
		</button>
	);
}
