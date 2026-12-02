import type { ReactNode } from 'react';

import { countAdminOrders } from '@/lib/admin-orders';
import { formatCount } from '@/lib/format';
import { formatCutoff, getNextCutoffDate } from '@/lib/kst-date';
import { cn } from '@/lib/utils';

import { STAT_CARD_CLASS } from './order-layout';

const STAT_LABELS = {
	cutoff: '다음 집계',
	pending: '주문 접수',
	confirmed: '배송 완료',
} as const;

function StatCard({
	label,
	wide = false,
	children,
}: {
	label: string;
	wide?: boolean;
	children: ReactNode;
}) {
	return (
		<div className={cn(STAT_CARD_CLASS, wide && 'col-span-2 lg:col-span-1')}>
			<dt className='text-body-small text-text-secondary'>{label}</dt>
			<dd className='min-h-8 text-heading-h3 tabular-nums'>{children}</dd>
		</div>
	);
}

function StatsGrid({ children }: { children: ReactNode }) {
	return <dl className='grid grid-cols-2 gap-md lg:grid-cols-3'>{children}</dl>;
}

export async function OrderStats() {
	const [pendingCount, confirmedCount] = await Promise.all([
		countAdminOrders('PENDING'),
		countAdminOrders('CONFIRMED'),
	]);

	return (
		<StatsGrid>
			<StatCard label={STAT_LABELS.cutoff} wide>
				{formatCutoff(getNextCutoffDate())}
			</StatCard>
			<StatCard label={STAT_LABELS.pending}>{formatCount(pendingCount)}</StatCard>
			<StatCard label={STAT_LABELS.confirmed}>{formatCount(confirmedCount)}</StatCard>
		</StatsGrid>
	);
}

export function OrderStatsSkeleton() {
	return (
		<StatsGrid>
			{Object.values(STAT_LABELS).map((label) => (
				<StatCard key={label} label={label} wide={label === STAT_LABELS.cutoff}>
					<span className='inline-block h-6 w-28 rounded-sm bg-bg-placeholder align-middle' />
				</StatCard>
			))}
		</StatsGrid>
	);
}
