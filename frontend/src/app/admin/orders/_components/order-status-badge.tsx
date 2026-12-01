import { ORDER_STATUS_LABELS, type OrderStatus } from '@/lib/admin-orders';
import { cn } from '@/lib/utils';

const BADGE_CLASS: Record<OrderStatus, string> = {
	PENDING: 'border-bg-inverse bg-bg-inverse text-text-inverse',
	CONFIRMED: 'border-border-strong text-text-primary',
	CANCELED: 'border-dashed border-border-disabled text-text-secondary',
};

export function OrderStatusBadge({ status }: { status: OrderStatus }) {
	return (
		<span
			className={cn(
				'inline-flex w-[72px] shrink-0 items-center justify-center rounded-full border py-0.5 text-label-badge',
				BADGE_CLASS[status]
			)}>
			{ORDER_STATUS_LABELS[status]}
		</span>
	);
}
