'use client';

import type { ReactNode } from 'react';

import { Sheet, SheetContent } from '@/components/ui/sheet';

import { OrderDetailSkeleton } from './order-detail-skeleton';
import { useOrderSearchNavigation } from './order-search-navigation';

export function OrderDetailSheet({
	orderId,
	children,
}: {
	orderId: number | null;
	children: ReactNode;
}) {
	const { selectedOrderId, openOrder } = useOrderSearchNavigation();
	const loaded = selectedOrderId !== null && selectedOrderId === orderId;

	return (
		<Sheet
			modal={false}
			open={selectedOrderId !== null}
			onOpenChange={(open) => !open && openOrder(null)}>
			<SheetContent
				aria-describedby={undefined}
				onInteractOutside={(event) => {
					if (event.target instanceof Element && event.target.closest('[data-order-row]')) {
						event.preventDefault();
					}
				}}
				className='gap-0 overflow-y-auto bg-bg-surface data-[side=right]:w-full data-[side=right]:sm:max-w-[32rem]'>
				{loaded ? children : <OrderDetailSkeleton orderId={selectedOrderId} />}
			</SheetContent>
		</Sheet>
	);
}
