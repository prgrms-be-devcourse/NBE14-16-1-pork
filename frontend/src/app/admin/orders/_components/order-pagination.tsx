'use client';

import { ChevronLeftIcon, ChevronRightIcon } from 'lucide-react';

import { cn } from '@/lib/utils';

import { useOrderSearchNavigation } from './order-search-navigation';

const VISIBLE_PAGE_COUNT = 5;

const PAGE_BUTTON_CLASS =
	'inline-flex size-9 items-center justify-center rounded-md border border-border-default bg-bg-surface text-body-medium tabular-nums transition-colors hover:bg-bg-subtle outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50 disabled:pointer-events-none disabled:text-text-placeholder motion-reduce:transition-none';

function visiblePages(page: number, totalPages: number) {
	const lastPage = Math.max(totalPages, 1);
	const start = Math.max(
		1,
		Math.min(page - Math.floor(VISIBLE_PAGE_COUNT / 2), lastPage - VISIBLE_PAGE_COUNT + 1)
	);
	const end = Math.min(lastPage, start + VISIBLE_PAGE_COUNT - 1);
	return Array.from({ length: end - start + 1 }, (_, index) => start + index);
}

export function OrderPaginationSkeleton() {
	return (
		<div aria-hidden='true' className='flex justify-center gap-xs text-text-placeholder'>
			<span className={PAGE_BUTTON_CLASS}>
				<ChevronLeftIcon className='size-4' />
			</span>
			<span className={PAGE_BUTTON_CLASS}>1</span>
			<span className={PAGE_BUTTON_CLASS}>
				<ChevronRightIcon className='size-4' />
			</span>
		</div>
	);
}

export function OrderPagination({ page, totalPages }: { page: number; totalPages: number }) {
	const { search, navigate } = useOrderSearchNavigation();

	function goTo(nextPage: number) {
		navigate({ ...search, page: nextPage });
	}

	return (
		<nav aria-label='주문 목록 페이지' className='flex justify-center gap-xs'>
			<button
				type='button'
				aria-label='이전 페이지'
				className={PAGE_BUTTON_CLASS}
				disabled={page <= 1}
				onClick={() => goTo(page - 1)}>
				<ChevronLeftIcon aria-hidden='true' className='size-4' />
			</button>
			{visiblePages(page, totalPages).map((pageNumber) => {
				const current = pageNumber === page;
				return (
					<button
						key={pageNumber}
						type='button'
						aria-label={`${pageNumber}페이지`}
						aria-current={current ? 'page' : undefined}
						className={cn(
							PAGE_BUTTON_CLASS,
							current &&
								'border-bg-inverse bg-bg-inverse text-text-inverse hover:bg-bg-inverse disabled:text-text-inverse'
						)}
						disabled={current || pageNumber > totalPages}
						onClick={() => goTo(pageNumber)}>
						{pageNumber}
					</button>
				);
			})}
			<button
				type='button'
				aria-label='다음 페이지'
				className={PAGE_BUTTON_CLASS}
				disabled={page >= totalPages}
				onClick={() => goTo(page + 1)}>
				<ChevronRightIcon aria-hidden='true' className='size-4' />
			</button>
		</nav>
	);
}
