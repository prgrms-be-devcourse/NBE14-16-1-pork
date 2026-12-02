'use client';

import { Button } from '@/components/ui/button';

import { useOrderSearchNavigation } from './order-search-navigation';

export type EmptyReason = 'noOrders' | 'noMatch' | 'beyondLastPage';

const MESSAGES: Record<EmptyReason, string> = {
	noOrders: '아직 들어온 주문이 없습니다.',
	noMatch: '조건에 맞는 주문이 없습니다.',
	beyondLastPage: '이 페이지에는 주문이 없습니다.',
};

export function OrderEmptyState({ reason }: { reason: EmptyReason }) {
	const { search, navigate, resetConditions } = useOrderSearchNavigation();

	return (
		<div className='flex flex-col items-center gap-md text-center'>
			<p className='text-body-medium text-text-secondary'>{MESSAGES[reason]}</p>
			{reason === 'noMatch' && (
				<Button type='button' variant='outline' size='sm' onClick={resetConditions}>
					조건 초기화
				</Button>
			)}
			{reason === 'beyondLastPage' && (
				<Button
					type='button'
					variant='outline'
					size='sm'
					onClick={() => navigate({ ...search, page: 1 })}>
					첫 페이지로
				</Button>
			)}
		</div>
	);
}
