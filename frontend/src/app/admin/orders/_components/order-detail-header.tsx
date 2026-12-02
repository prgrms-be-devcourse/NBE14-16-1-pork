import { SheetHeader, SheetTitle } from '@/components/ui/sheet';
import type { OrderStatus } from '@/lib/admin-orders';

import { OrderStatusBadge } from './order-status-badge';

export function OrderDetailHeader({
	orderId,
	status,
}: {
	orderId: number | null;
	status?: OrderStatus;
}) {
	return (
		<SheetHeader className='flex-row items-center gap-sm px-xl pt-lg pr-2xl pb-0'>
			<SheetTitle className='text-heading-h3'>
				{orderId === null ? '주문 상세' : `주문 #${orderId}`}
			</SheetTitle>
			{status && <OrderStatusBadge status={status} />}
		</SheetHeader>
	);
}
