'use client';

import { useId, useState, type ReactNode } from 'react';
import { ChevronDownIcon } from 'lucide-react';

import { cn } from '@/lib/utils';

import { useOrderSearchNavigation } from './order-search-navigation';

const PANEL_CLASS = 'rounded-lg border border-border-default bg-bg-surface';
const BODY_CLASS = 'flex flex-col gap-sm px-md py-sm max-md:border-t max-md:border-border-subtle';

function PanelToggle({
	open,
	summary,
	controls,
	onToggle,
}: {
	open: boolean;
	summary?: string;
	controls?: string;
	onToggle?: () => void;
}) {
	return (
		<button
			type='button'
			aria-expanded={open}
			aria-controls={controls}
			onClick={onToggle}
			className='flex h-11 w-full items-center justify-between gap-sm rounded-lg px-md text-body-medium-strong outline-none focus-visible:ring-3 focus-visible:ring-ring md:hidden'>
			<span>
				조회 조건
				{summary && <span className='ml-xs font-regular text-text-secondary'>{summary}</span>}
			</span>
			<ChevronDownIcon
				aria-hidden='true'
				className={cn(
					'size-4 text-text-secondary transition-transform motion-reduce:transition-none',
					open && 'rotate-180'
				)}
			/>
		</button>
	);
}

export function OrderFilterPanel({ children }: { children: ReactNode }) {
	const { search } = useOrderSearchNavigation();
	const [open, setOpen] = useState(false);
	const bodyId = useId();
	const activeCount = [search.status, search.startDate, search.keyword].filter(Boolean).length;

	return (
		<section aria-label='조회 조건' className={PANEL_CLASS}>
			<PanelToggle
				open={open}
				summary={activeCount > 0 ? `${activeCount}개 적용` : undefined}
				controls={bodyId}
				onToggle={() => setOpen((value) => !value)}
			/>
			<div id={bodyId} className={cn(BODY_CLASS, !open && 'max-md:hidden')}>
				{children}
			</div>
		</section>
	);
}

export function OrderFilterPanelSkeleton({ children }: { children: ReactNode }) {
	return (
		<section aria-label='조회 조건' className={PANEL_CLASS}>
			<PanelToggle open={false} />
			<div className={cn(BODY_CLASS, 'max-md:hidden')}>{children}</div>
		</section>
	);
}
